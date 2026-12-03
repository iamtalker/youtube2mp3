package com.example.share2mp3

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.documentfile.provider.DocumentFile
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDL.UpdateChannel
import java.util.concurrent.Executors
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var folderLabel: TextView
    private lateinit var updateLabel: TextView
    private lateinit var updateBar: ProgressBar
    private lateinit var updateButton: Button
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_FOLDER && resultCode == Activity.RESULT_OK) data?.data?.let { uri ->
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(FOLDER_URI, uri.toString()).apply()
            showFolder()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 48, 32, 24) }
        addLinkRows(layout)
        folderLabel = TextView(this).apply { textSize = 18f }
        layout.addView(folderLabel)
        layout.addView(Button(this).apply { text = getString(R.string.pick_folder); setOnClickListener {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), PICK_FOLDER)
        } })
        layout.addView(Button(this).apply { text = getString(R.string.update_ytdlp); setOnClickListener { updateYtDlp() } })
        addUpdateRows(layout)
        publishShareShortcut(this)
        layout.addView(Button(this).apply { text = getString(R.string.usage); setOnClickListener { showUsage() } })
        setContentView(ScrollView(this).apply { fitsSystemWindows = true; addView(layout) })
        Updater.justUpdated(this)?.let { Toast.makeText(this, getString(R.string.app_updated, it), Toast.LENGTH_LONG).show() }
        thread { Updater.check(applicationContext) }
        showFolder()
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 10)
        }
    }

    private fun addLinkRows(layout: LinearLayout) {
        val input = EditText(this).apply {
            hint = getString(R.string.link_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        }
        layout.addView(input)
        layout.addView(Button(this).apply { text = getString(R.string.save_mp3); setOnClickListener {
            // An empty box means "use the link I copied".
            val typed = input.text.toString().ifBlank { clipboardText() }
            val url = firstUrl(typed)
            if (url == null) Toast.makeText(this@MainActivity, R.string.no_link, Toast.LENGTH_LONG).show()
            else if (startSaving(this@MainActivity, url)) input.text.clear()
        } })
    }

    private fun clipboardText(): String =
        getSystemService(ClipboardManager::class.java).primaryClip
            ?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()

    private fun showUsage() {
        AlertDialog.Builder(this).setTitle(R.string.usage).setMessage(R.string.usage_text)
            .setPositiveButton(android.R.string.ok, null).show()
    }

    private fun addUpdateRows(layout: LinearLayout) {
        updateLabel = TextView(this)
        updateBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 100 }
        updateButton = Button(this).apply { setOnClickListener {
            val context = applicationContext
            thread { if (Updater.available == null) Updater.check(context, force = true) else Updater.updateNow(context) }
        } }
        layout.addView(updateLabel)
        layout.addView(updateBar)
        layout.addView(updateButton)
        layout.addView(CheckBox(this).apply {
            text = getString(R.string.auto_check)
            isChecked = Updater.autoCheck(this@MainActivity)
            setOnCheckedChangeListener { _, on -> Updater.setAutoCheck(this@MainActivity, on) }
        })
    }

    private fun showUpdate() {
        val info = Updater.available
        val message = Updater.status.ifEmpty { Updater.checkedMsg }
        val notes = if (Updater.step == 0) info?.notes.orEmpty() else ""
        updateLabel.text = listOf(getString(R.string.app_version, Updater.current(this)), message, notes)
            .filter { it.isNotBlank() }.joinToString("\n")
        updateBar.visibility = if (Updater.busy || Updater.step in 2..4) View.VISIBLE else View.GONE
        updateBar.isIndeterminate = Updater.progress < 0f
        if (Updater.progress >= 0f) updateBar.progress = (Updater.progress * 100).toInt()
        updateButton.isEnabled = !Updater.busy
        updateButton.text = if (info == null) getString(R.string.check_update) else getString(R.string.install_update, info.version)
    }

    override fun onResume() {
        super.onResume()
        Updater.onChange = ::showUpdate
        showUpdate()
    }

    override fun onPause() {
        Updater.onChange = null
        super.onPause()
    }

    private fun showFolder() {
        val raw = getSharedPreferences(PREFS, MODE_PRIVATE).getString(FOLDER_URI, null)
        val name = raw?.let { runCatching { DocumentFile.fromTreeUri(this, Uri.parse(it))?.name }.getOrNull() }
        folderLabel.text = name ?: getString(R.string.folder_none)
    }

    private fun updateYtDlp() {
        Toast.makeText(this, R.string.update_working, Toast.LENGTH_SHORT).show()
        Executors.newSingleThreadExecutor().execute {
            val result = runCatching { YoutubeDL.getInstance().init(applicationContext); YoutubeDL.getInstance().updateYoutubeDL(applicationContext, UpdateChannel.STABLE) }
            runOnUiThread { Toast.makeText(this, if (result.isSuccess) R.string.update_success else R.string.update_failed, Toast.LENGTH_LONG).show() }
        }
    }

    companion object {
        const val PREFS = "settings"
        const val FOLDER_URI = "folder_uri"
        private const val PICK_FOLDER = 11
    }
}
