package vn.tomau.kids

import androidx.compose.ui.graphics.Color
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.tomau.kids.data.ColorPalette

class ColorPaletteTest {

    @Test
    fun defaultAndToddlerPalettesHaveValidBilingualColors() {
        assertEquals(19, ColorPalette.defaultColors.size)
        assertEquals(12, ColorPalette.toddlerColors.size)
        assertEquals(19, ColorPalette.defaultColors.map { it.id }.toSet().size)
        assertTrue(ColorPalette.defaultColors.all { it.nameVi.isNotBlank() && it.nameEn.isNotBlank() })

        // Verify Color-by-Number core IDs exist in BOTH toddler & explorer palettes
        val requiredNumberIds = listOf("coral", "orange", "yellow", "green", "sky", "purple")
        val defaultIds = ColorPalette.defaultColors.map { it.id }.toSet()
        val toddlerIds = ColorPalette.toddlerColors.map { it.id }.toSet()
        assertTrue(requiredNumberIds.all { it in defaultIds && it in toddlerIds })
    }

    @Test
    fun exactMixIsOrderIndependentAndHandlesIdenticalColors() {
        val red = ColorPalette.labBaseColors.first { it.id == "red" }
        val yellow = ColorPalette.labBaseColors.first { it.id == "yellow" }

        val ry = ColorPalette.mix(red, yellow)
        val yr = ColorPalette.mix(yellow, red)
        assertEquals(Color(0xFFFF8C2B), ry.color)
        assertEquals(ry, yr)

        val rr = ColorPalette.mix(red, red)
        assertEquals(red.color, rr.color)
    }

    @Test
    fun themedPalettesArePopulatedAndUnique() {
        assertEquals(12, ColorPalette.candyPastelColors.size)
        assertEquals(12, ColorPalette.candyPastelColors.map { it.id }.toSet().size)
        assertTrue(ColorPalette.candyPastelColors.all { it.nameVi.isNotBlank() && it.nameEn.isNotBlank() })

        assertEquals(12, ColorPalette.galaxyNeonColors.size)
        assertEquals(12, ColorPalette.galaxyNeonColors.map { it.id }.toSet().size)
        assertTrue(ColorPalette.galaxyNeonColors.all { it.nameVi.isNotBlank() && it.nameEn.isNotBlank() })
    }
}
