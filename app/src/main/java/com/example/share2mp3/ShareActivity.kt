package com.example.share2mp3

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.documentfile.provider.DocumentFile
import android.app.Activity

class ShareActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = firstUrl(intent?.getStringExtra(Intent.EXTRA_TEXT))
        if (url == null) {
            Toast.makeText(this, R.string.no_url, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        val prefs = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE)
        val raw = prefs.getString(MainActivity.FOLDER_URI, null)
        val uri = raw?.let(android.net.Uri::parse)
        val hasPermission = uri != null && contentResolver.persistedUriPermissions.any { it.uri == uri && it.isWritePermission }
        val folderValid = hasPermission && runCatching { DocumentFile.fromTreeUri(this, uri!!)?.canWrite() == true }.getOrDefault(false)
        if (!folderValid) {
            Toast.makeText(this, if (raw == null) R.string.choose_folder_first else R.string.folder_permission_lost, Toast.LENGTH_LONG).show()
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }
        publishShareShortcut(this)
        startForegroundService(Intent(this, DownloadService::class.java).putExtra(DownloadService.EXTRA_URL, url))
        Toast.makeText(this, R.string.download_queued, Toast.LENGTH_SHORT).show()
        finish()
    }
}
