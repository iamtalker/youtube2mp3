package com.example.share2mp3

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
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
        if (!startSaving(this, url)) startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
