package com.example.share2mp3

private val URL_PATTERN = Regex("https?://[^\\s<>\\\"']+", RegexOption.IGNORE_CASE)

fun firstUrl(text: String?): String? {
    val found = URL_PATTERN.find(text ?: "")?.value ?: return null
    return found.trimEnd('.', ',', '!', '?', ';', ':', ')', ']', '}', '…').takeIf { it.isNotEmpty() }
}

/** yt-dlp prints warnings before the real cause, so prefer its "ERROR:" line. */
fun errorReason(message: String): String =
    (message.lineSequence().firstOrNull { it.startsWith("ERROR:") }?.removePrefix("ERROR:") ?: message).trim().take(200)
