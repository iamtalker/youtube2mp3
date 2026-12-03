package com.example.share2mp3

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.system.Os
import android.util.Log
import android.os.IBinder
import androidx.documentfile.provider.DocumentFile
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yausername.ffmpeg.FFmpeg
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

class DownloadService : Service() {
    private val executor = Executors.newSingleThreadExecutor()
    // pending and latestStartId are touched on the main thread only.
    private var pending = 0
    private var latestStartId = 0
    private val mainHandler = Handler(Looper.getMainLooper())
    private val watchdog = Executors.newSingleThreadScheduledExecutor()

    // State of the running job, shared with the watchdog.
    @Volatile private var stage = Stage.PREPARE
    @Volatile private var percent = 0
    @Volatile private var lastLine = ""
    @Volatile private var copied = 0L
    @Volatile private var abortReason: String? = null
    @Volatile private var processId: String? = null

    private val notificationManager by lazy { getSystemService(NOTIFICATION_SERVICE) as NotificationManager }

    override fun onCreate() {
        super.onCreate()
        val channel = NotificationChannel(CHANNEL, getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW)
        notificationManager.createNotificationChannel(channel)
        startForeground(ONGOING_ID, notification(getString(R.string.progress_title), getString(R.string.progress_text), true))
        executor.execute {
            // A killed process (force stop) leaves its job folder behind.
            cacheDir.listFiles { file -> file.name.startsWith("job-") }?.forEach { it.deleteRecursively() }
            runCatching { YoutubeDL.getInstance().init(applicationContext); FFmpeg.getInstance().init(applicationContext) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        latestStartId = startId
        if (intent?.action == ACTION_CANCEL) {
            if (processId != null) abort(getString(R.string.canceled))
            if (pending == 0) stopSelf(startId)
            return START_NOT_STICKY
        }
        val url = intent?.getStringExtra(EXTRA_URL)
        if (!url.isNullOrBlank()) {
            pending++
            executor.execute { process(url); mainHandler.post { if (--pending == 0) stopSelf(latestStartId) } }
        } else if (pending == 0) stopSelf(startId)
        return START_NOT_STICKY
    }

    private fun process(url: String) {
        val jobDir = File(cacheDir, "job-${System.nanoTime()}")
        var target: DocumentFile? = null
        updateEngineIfDue()
        val id = jobDir.name
        stage = Stage.PREPARE
        percent = 0
        lastLine = ""
        copied = 0
        abortReason = null
        processId = id
        val startedAt = SystemClock.elapsedRealtime()
        val stall = StallDetector(STALL_LIMIT_MS)
        // An exception would silently cancel the schedule and with it the stall check.
        val ticker = watchdog.scheduleWithFixedDelay({ runCatching {
            val now = SystemClock.elapsedRealtime()
            if (processId != id || abortReason != null) return@runCatching
            if (stall.isStalled(listOf(stage, lastLine, copied, files(jobDir)), now)) {
                abort(getString(R.string.stalled, STALL_LIMIT_MS / 60_000))
            } else {
                showProgress((now - startedAt) / 1000)
            }
        }.onFailure { Log.w("Share2MP3", "progress update failed", it) } }, 0, 2, TimeUnit.SECONDS)
        try {
            if (!jobDir.mkdirs()) error("임시 폴더를 만들 수 없습니다")
            val request = YoutubeDLRequest(url).apply {
                addOption("-x")
                addOption("--audio-format", "mp3")
                addOption("--audio-quality", "0")
                addOption("--no-playlist")
                addOption("-o", File(jobDir, "%(title).80B.%(ext)s").absolutePath)
            }
            YoutubeDL.getInstance().execute(request, id) { progress, _, line ->
                lastLine = line
                stage = stageOf(line, stage)
                percent = progress.toInt().coerceAtLeast(0)
            }
            checkAborted()
            val mp3 = jobDir.walkTopDown().firstOrNull { it.isFile && it.extension.equals("mp3", true) }
                ?: error("MP3 파일을 찾지 못했습니다")
            stage = Stage.SAVE
            val raw = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE).getString(MainActivity.FOLDER_URI, null)
                ?: error(getString(R.string.choose_folder_first))
            val tree = DocumentFile.fromTreeUri(this, Uri.parse(raw)) ?: error(getString(R.string.folder_permission_lost))
            if (!tree.canWrite()) error(getString(R.string.folder_permission_lost))
            val base = mp3.name ?: "audio.mp3"
            var name = base
            var suffix = 1
            while (tree.findFile(name) != null) {
                val stem = base.removeSuffix(".mp3")
                name = "$stem ($suffix).mp3"
                suffix++
            }
            target = tree.createFile("audio/mpeg", name) ?: error("저장 파일을 만들 수 없습니다")
            contentResolver.openOutputStream(target!!.uri, "wt")!!.use { output -> mp3.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    checkAborted()
                    val count = input.read(buffer)
                    if (count < 0) break
                    output.write(buffer, 0, count)
                    copied += count
                }
            } }
            postResult(getString(R.string.done_title), name)
        } catch (error: Throwable) {
            runCatching { target?.delete() }
            val aborted = abortReason
            val reason = if (aborted == null) errorReason(error.message ?: error.javaClass.simpleName)
                else "$aborted\n${getString(R.string.diagnosis, getString(stage.label), lastLine.take(200), files(jobDir))}"
            postResult(getString(R.string.failed_title), reason)
        } finally {
            ticker.cancel(false)
            processId = null
            jobDir.deleteRecursively()
        }
    }

    /** Keeps yt-dlp current without the user pressing anything: once a day, and right after an app update. */
    private fun updateEngineIfDue() {
        val prefs = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE)
        val key = "engineChecked-${Updater.current(this)}"
        val now = System.currentTimeMillis()
        if (now - prefs.getLong(key, 0L) < ENGINE_CHECK_MS) return
        notificationManager.notify(ONGOING_ID, notification(getString(R.string.progress_title), getString(R.string.stage_engine), true))
        // The library sets no network timeout, so do not let a hung check block the download.
        val update = FutureTask { YoutubeDL.getInstance().updateYoutubeDL(applicationContext, YoutubeDL.UpdateChannel.STABLE) }
        thread(isDaemon = true) { update.run() }
        runCatching { update.get(60, TimeUnit.SECONDS) }
            .onSuccess { prefs.edit().putLong(key, now).apply() }
            .onFailure { Log.w("Share2MP3", "engine update failed, using the current one", it) }
    }

    private fun checkAborted() {
        abortReason?.let { error(it) }
    }

    private fun files(dir: File): String =
        dir.listFiles().orEmpty().joinToString { "${it.extension} ${it.length() / 1024}KB" }

    private fun abort(reason: String) {
        abortReason = reason
        processId?.let { YoutubeDL.getInstance().destroyProcessById(it) }
        killChildProcesses()
    }

    // Destroying yt-dlp can leave ffmpeg running and holding the output pipe open.
    private fun killChildProcesses() {
        val myPid = android.os.Process.myPid()
        File("/proc").list().orEmpty().mapNotNull { it.toIntOrNull() }.filter { it != myPid }.forEach { pid ->
            val mine = runCatching { Os.stat("/proc/$pid").st_uid == android.os.Process.myUid() }.getOrDefault(false)
            if (mine) android.os.Process.killProcess(pid)
        }
    }

    private fun showProgress(seconds: Long) {
        val current = stage
        val text = progressText(getString(current.label), current, percent, seconds)
        val cancel = PendingIntent.getService(
            this, 0, Intent(this, DownloadService::class.java).setAction(ACTION_CANCEL), PendingIntent.FLAG_IMMUTABLE
        )
        val action = Notification.Action.Builder(null, getString(R.string.cancel), cancel).build()
        notificationManager.notify(ONGOING_ID, builder(getString(R.string.progress_title), text, true).addAction(action).setOnlyAlertOnce(true).build())
    }

    private fun postResult(title: String, text: String) {
        val id = nextNotificationId.incrementAndGet()
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val result = builder(title, text, false).setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentIntent(open).setAutoCancel(true).build()
        notificationManager.notify(id, result)
    }

    private fun notification(title: String, text: String, ongoing: Boolean): Notification =
        builder(title, text, ongoing).build()

    private fun builder(title: String, text: String, ongoing: Boolean): Notification.Builder =
        Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title).setContentText(text).setStyle(Notification.BigTextStyle().bigText(text)).setOngoing(ongoing)

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { executor.shutdown(); watchdog.shutdown(); super.onDestroy() }

    companion object {
        const val EXTRA_URL = "url"
        private const val ACTION_CANCEL = "cancel"
        private const val ENGINE_CHECK_MS = 24 * 3600_000L
        private const val STALL_LIMIT_MS = 3 * 60_000L
        private const val CHANNEL = "downloads"
        private const val ONGOING_ID = 1
        private val nextNotificationId = AtomicInteger((System.currentTimeMillis() and 0x3fffffff).toInt())
    }
}
