package com.example.share2mp3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LinksTest {
    @Test fun findsFirstHttpUrlAndStripsPunctuation() {
        assertEquals("https://youtu.be/abc", firstUrl("봐 주세요 (https://youtu.be/abc). https://x.test"))
    }
    @Test fun errorReasonSkipsWarnings() {
        assertEquals("boom", errorReason("WARNING: old version\nERROR: boom\n"))
        assertEquals("plain", errorReason("plain"))
    }
    @Test fun supportsHttpAndReturnsNullWhenMissing() {
        assertEquals("http://example.com/a", firstUrl("http://example.com/a!"))
        assertNull(firstUrl("링크 없음"))
        assertNull(firstUrl(null))
    }
}
