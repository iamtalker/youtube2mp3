package com.example.share2mp3

enum class Stage(val label: Int) {
    PREPARE(R.string.stage_prepare),
    DOWNLOAD(R.string.stage_download),
    CONVERT(R.string.stage_convert),
    SAVE(R.string.stage_save),
}

/** Stage announced by a yt-dlp output line, or the current one if the line says nothing new. */
fun stageOf(line: String, current: Stage): Stage = when {
    line.startsWith("[download]") -> Stage.DOWNLOAD
    line.startsWith("[ExtractAudio]") -> Stage.CONVERT
    else -> current
}

/** "label 8% · 1:05"; the percentage is shown only while downloading. */
fun progressText(label: String, stage: Stage, percent: Int, seconds: Long): String {
    val detail = if (stage == Stage.DOWNLOAD) " $percent%" else ""
    val time = "%d:%02d".format(seconds / 60, seconds % 60)
    return "$label$detail · $time"
}

/** True once [signature] has not changed for [limitMs]. */
class StallDetector(private val limitMs: Long) {
    private var signature: Any? = null
    private var changedAt = 0L

    fun isStalled(current: Any, nowMs: Long): Boolean {
        if (current != signature) {
            signature = current
            changedAt = nowMs
        }
        return nowMs - changedAt >= limitMs
    }
}
