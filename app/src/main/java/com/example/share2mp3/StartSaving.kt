package com.example.share2mp3

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.documentfile.provider.DocumentFile

/** Queues [url] for saving. Returns false, after telling the user why, if the save folder is not usable. */
fun startSaving(context: Context, url: String): Boolean {
    val raw = context.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE).getString(MainActivity.FOLDER_URI, null)
    val uri = raw?.let(Uri::parse)
    val permitted = uri != null && context.contentResolver.persistedUriPermissions.any { it.uri == uri && it.isWritePermission }
    val usable = permitted && runCatching { DocumentFile.fromTreeUri(context, uri!!)?.canWrite() == true }.getOrDefault(false)
    if (!usable) {
        val message = if (raw == null) R.string.choose_folder_first else R.string.folder_permission_lost
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        return false
    }
    publishShareShortcut(context)
    context.startForegroundService(Intent(context, DownloadService::class.java).putExtra(DownloadService.EXTRA_URL, url))
    Toast.makeText(context, R.string.download_queued, Toast.LENGTH_SHORT).show()
    return true
}
