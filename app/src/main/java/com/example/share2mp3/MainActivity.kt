package com.example.share2mp3

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.documentfile.provider.DocumentFile
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDL.UpdateChannel
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private lateinit var folderLabel: TextView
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
        folderLabel = TextView(this).apply { textSize = 18f }
        layout.addView(folderLabel)
        layout.addView(Button(this).apply { text = getString(R.string.pick_folder); setOnClickListener {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), PICK_FOLDER)
        } })
        layout.addView(Button(this).apply { text = getString(R.string.update_ytdlp); setOnClickListener { updateYtDlp() } })
        setContentView(layout)
        showFolder()
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 10)
        }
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
