package com.example.share2mp3

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.os.Build

private const val ID = "save-mp3"

/**
 * Offers the app in the share sheet's direct share row (see res/xml/shortcuts.xml).
 * The system still decides the order; calling this on every share tells it the target is used.
 */
fun publishShareShortcut(context: Context) {
    if (Build.VERSION.SDK_INT < 29) return
    runCatching {
        val shortcut = ShortcutInfo.Builder(context, ID)
            .setShortLabel(context.getString(R.string.shortcut_label))
            .setIcon(Icon.createWithResource(context, R.drawable.ic_app))
            .setIntent(Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW))
            .setCategories(setOf("com.example.share2mp3.SHARE"))
            .setLongLived(true)
            .build()
        val manager = context.getSystemService(ShortcutManager::class.java)
        if (Build.VERSION.SDK_INT >= 30) manager.pushDynamicShortcut(shortcut) else manager.addDynamicShortcuts(listOf(shortcut))
    }
}
