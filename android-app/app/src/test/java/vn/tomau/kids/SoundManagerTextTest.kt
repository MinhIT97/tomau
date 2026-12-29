package vn.tomau.kids

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import vn.tomau.kids.data.SoundManager

class SoundManagerTextTest {

    @Test
    fun normalizeForSpeechRemovesEmojisAndSmoothsPunctuation() {
        assertEquals(
            "Chữ A, Quả Táo",
            SoundManager.normalizeForSpeech("Chữ A · Quả Táo", isVietnamese = true)
        )
        assertEquals(
            "Số 1, 2, 3",
            SoundManager.normalizeForSpeech("Số 1 · 2 · 3", isVietnamese = true)
        )
        assertEquals(
            "3 sao, Mới",
            SoundManager.normalizeForSpeech("3★ · ✨ Mới", isVietnamese = true)
        )
        assertEquals(
            "3 stars, Nice",
            SoundManager.normalizeForSpeech("3★ / 🌟 Nice", isVietnamese = false)
        )
    }

    @Test
    fun splitBilingualIfCombinedSeparatesCombinedHintsCleanly() {
        val (vi, en) = SoundManager.splitBilingualIfCombined(
            "Tô xong 3 tranh · Finish 3 pages",
            "Tô xong 3 tranh · Finish 3 pages"
        )
        assertEquals("Tô xong 3 tranh", vi)
        assertEquals("Finish 3 pages", en)

        val (v2, e2) = SoundManager.splitBilingualIfCombined("Chú Cá Nhỏ", "Happy Fish")
        assertEquals("Chú Cá Nhỏ", v2)
        assertEquals("Happy Fish", e2)
    }
}
