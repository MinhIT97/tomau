package vn.tomau.kids

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.tomau.kids.data.ColoringPagesRepository
import vn.tomau.kids.data.PageCategory

class ColoringPagesRepositoryTest {

    @Test
    fun pagesRepositoryHas73UniqueValidBilingualPagesAcrossAll7Themes() {
        val pages = ColoringPagesRepository.pages
        assertEquals(73, pages.size)
        assertEquals(73, pages.map { it.id }.toSet().size)

        assertTrue(pages.all {
            !it.isFreeDraw &&
                it.id.isNotBlank() &&
                it.titleVi.isNotBlank() && it.titleEn.isNotBlank() &&
                it.factVi.isNotBlank() && it.factEn.isNotBlank() &&
                it.lineResId != 0 && it.previewResId != 0
        })

        assertEquals(12, pages.count { it.category == PageCategory.ANIMALS })
        assertEquals(13, pages.count { it.category == PageCategory.VIETNAM })
        assertEquals(12, pages.count { it.category == PageCategory.ZODIAC })
        assertEquals(6, pages.count { it.category == PageCategory.TET_DONG_HO })
        assertEquals(8, pages.count { it.category == PageCategory.VEHICLES })
        assertEquals(10, pages.count { it.category == PageCategory.NATURE })
        assertEquals(12, pages.count { it.category == PageCategory.LETTERS_NUMBERS })
    }

    @Test
    fun findByIdResolvesFreeDrawAndFallsBackCleanly() {
        val free = ColoringPagesRepository.findById("free_draw")
        assertTrue(free.isFreeDraw)

        val unknown = ColoringPagesRepository.findById("non_existent_page")
        assertFalse(unknown.isFreeDraw)
        assertEquals(ColoringPagesRepository.pages.first().id, unknown.id)
    }
}
