package com.example.share2mp3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    @Test fun stageFollowsYtDlpOutput() {
        assertEquals(Stage.PREPARE, stageOf("[youtube] abc: Downloading webpage", Stage.PREPARE))
        assertEquals(Stage.DOWNLOAD, stageOf("[download]  50.0% of 3MiB", Stage.PREPARE))
        assertEquals(Stage.CONVERT, stageOf("[ExtractAudio] Destination: a.mp3", Stage.DOWNLOAD))
    }

    @Test fun progressTextKeepsPercentSign() {
        assertEquals("받는 중 8% · 1:05", progressText("받는 중", Stage.DOWNLOAD, 8, 65))
        assertEquals("변환 중 · 0:09", progressText("변환 중", Stage.CONVERT, 100, 9))
    }

    @Test fun stallsOnlyWithoutChange() {
        val detector = StallDetector(100)
        assertFalse(detector.isStalled(1, 0))
        assertFalse(detector.isStalled(1, 99))
        assertFalse(detector.isStalled(2, 150))
        assertTrue(detector.isStalled(2, 250))
    }
}
