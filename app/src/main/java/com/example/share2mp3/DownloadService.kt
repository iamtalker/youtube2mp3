package com.example.share2mp3

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.IBinder
import androidx.documentfile.provider.DocumentFile
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yausername.ffmpeg.FFmpeg
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

class DownloadService : Service() {
    private val executor = Executors.newSingleThreadExecutor()
    // pending and latestStartId are touched on the main thread only.
    private var pending = 0
    private var latestStartId = 0
    private val mainHandler = Handler(Looper.getMainLooper())
    private val notificationManager by lazy { getSystemService(NOTIFICATION_SERVICE) as NotificationManager }

    override fun onCreate() {
        super.onCreate()
        val channel = NotificationChannel(CHANNEL, getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW)
        notificationManager.createNotificationChannel(channel)
        startForeground(ONGOING_ID, notification(getString(R.string.progress_title), getString(R.string.progress_text), true))
        executor.execute {
            runCatching { YoutubeDL.getInstance().init(applicationContext); FFmpeg.getInstance().init(applicationContext) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        latestStartId = startId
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
        try {
            if (!jobDir.mkdirs()) error("임시 폴더를 만들 수 없습니다")
            val request = YoutubeDLRequest(url).apply {
                addOption("-x")
                addOption("--audio-format", "mp3")
                addOption("--audio-quality", "0")
                addOption("--no-playlist")
                addOption("-o", File(jobDir, "%(title).80B.%(ext)s").absolutePath)
            }
            YoutubeDL.getInstance().execute(request) { progress, _, _ ->
                notificationManager.notify(ONGOING_ID, notification(getString(R.string.progress_title), "${progress.toInt().coerceAtLeast(0)}%", true))
            }
            val mp3 = jobDir.walkTopDown().firstOrNull { it.isFile && it.extension.equals("mp3", true) }
                ?: error("MP3 파일을 찾지 못했습니다")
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
            contentResolver.openOutputStream(target!!.uri, "wt")!!.use { output -> mp3.inputStream().use { it.copyTo(output) } }
            postResult(getString(R.string.done_title), name)
        } catch (error: Throwable) {
            runCatching { target?.delete() }
            val reason = errorReason(error.message ?: error.javaClass.simpleName)
            postResult(getString(R.string.failed_title), reason)
        } finally {
            jobDir.deleteRecursively()
        }
    }

    private fun postResult(title: String, text: String) {
        val id = nextNotificationId.incrementAndGet()
        notificationManager.notify(id, notification(title, text, false))
    }

    private fun notification(title: String, text: String, ongoing: Boolean): Notification {
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL) else Notification.Builder(this)
        return builder.setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title).setContentText(text).setStyle(Notification.BigTextStyle().bigText(text)).setOngoing(ongoing).build()
    }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { executor.shutdown(); super.onDestroy() }

    companion object {
        const val EXTRA_URL = "url"
        private const val CHANNEL = "downloads"
        private const val ONGOING_ID = 1
        private val nextNotificationId = AtomicInteger((System.currentTimeMillis() and 0x3fffffff).toInt())
    }
}
