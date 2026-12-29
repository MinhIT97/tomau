package vn.tomau.kids

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.tomau.kids.data.RegionAnalyzer

class RegionAnalyzerTest {

    private fun wallPixel(): Int = (0xFF shl 24) or 0x2C3E50
    private fun transparentPixel(): Int = 0x00000000

    @Test
    fun analyzeLineArt_separatesBorderFromEnclosedBox() {
        val w = 80
        val h = 80
        val pixels = IntArray(w * h) { transparentPixel() }

        // Closed box walls from (20,20) to (60,60)
        for (x in 20..60) {
            pixels[20 * w + x] = wallPixel()
            pixels[60 * w + x] = wallPixel()
        }
        for (y in 20..60) {
            pixels[y * w + 20] = wallPixel()
            pixels[y * w + 60] = wallPixel()
        }

        val (map, infos) = RegionAnalyzer.analyzeLineArt(pixels, w, h)
        assertEquals(2, infos.size)

        val borderRegion = infos.first { it.touchesBorder }
        val innerRegion = infos.first { !it.touchesBorder }

        assertEquals(39 * 39, innerRegion.pixelCount)
        val lx = innerRegion.labelX.toInt()
        val ly = innerRegion.labelY.toInt()
        assertEquals(innerRegion.id, map[ly * w + lx])
        assertFalse(innerRegion.id == borderRegion.id)

        val interior = RegionAnalyzer.selectInteriorRegions(infos)
        assertEquals(listOf(innerRegion), interior)
    }

    @Test
    fun analyzeLineArt_donutLabelLandsInsideRingNotCenterHole() {
        val w = 100
        val h = 100
        val pixels = IntArray(w * h) { transparentPixel() }

        // Outer box 10..90, inner hole box 35..65 -> thick hollow ring between them
        for (y in 10..90) {
            for (x in 10..90) {
                val isOuterWall = (x == 10 || x == 90 || y == 10 || y == 90)
                val isHoleWall = (x in 35..65 && y in 35..65 && (x == 35 || x == 65 || y == 35 || y == 65))
                if (isOuterWall || isHoleWall) {
                    pixels[y * w + x] = wallPixel()
                }
            }
        }

        val (map, infos) = RegionAnalyzer.analyzeLineArt(pixels, w, h)
        val interior = infos.filter { !it.touchesBorder && it.pixelCount >= 200 }
        assertEquals(2, interior.size)

        for (reg in interior) {
            val lx = reg.labelX.toInt()
            val ly = reg.labelY.toInt()
            assertEquals(reg.id, map[ly * w + lx], "Label (${lx},${ly}) must sit inside region ${reg.id}")
        }
    }

    @Test
    fun assignColorByNumberSlots_adaptsSlotCountAndSizeThreshold() {
        val w = 100
        val h = 100
        val pixels = IntArray(w * h) { transparentPixel() }

        // Region A (large ~1400 px): x 10..50, y 10..48
        for (x in 10..50) { pixels[10 * w + x] = wallPixel(); pixels[48 * w + x] = wallPixel() }
        for (y in 10..48) { pixels[y * w + 10] = wallPixel(); pixels[y * w + 50] = wallPixel() }
        // Region B (large ~1400 px): x 54..92, y 10..48
        for (x in 54..92) { pixels[10 * w + x] = wallPixel(); pixels[48 * w + x] = wallPixel() }
        for (y in 10..48) { pixels[y * w + 54] = wallPixel(); pixels[y * w + 92] = wallPixel() }
        // Region C (medium ~361 px): x 10..30, y 56..76
        for (x in 10..30) { pixels[56 * w + x] = wallPixel(); pixels[76 * w + x] = wallPixel() }
        for (y in 56..76) { pixels[y * w + 10] = wallPixel(); pixels[y * w + 30] = wallPixel() }

        val (_, infos) = RegionAnalyzer.analyzeLineArt(pixels, w, h)
        val interior = RegionAnalyzer.selectInteriorRegions(infos)
        assertEquals(3, interior.size)

        val toddlerSlots = RegionAnalyzer.assignColorByNumberSlots(interior, slotCount = 4, preferredMinPixels = 600)
        assertEquals(2, toddlerSlots.size) // Skips medium region C for toddlers
        assertTrue(toddlerSlots.values.all { it in 0..3 })

        val explorerSlots = RegionAnalyzer.assignColorByNumberSlots(interior, slotCount = 6, preferredMinPixels = 260)
        assertEquals(3, explorerSlots.size)
        assertTrue(explorerSlots.values.all { it in 0..5 })
    }

    @Test
    fun evaluateProgress_reportsRegionCompletionAndPercentage() {
        val w = 60
        val h = 60
        val pixels = IntArray(w * h) { transparentPixel() }
        for (x in 10..50) { pixels[10 * w + x] = wallPixel(); pixels[50 * w + x] = wallPixel() }
        for (y in 10..50) { pixels[y * w + 10] = wallPixel(); pixels[y * w + 50] = wallPixel() }

        val (map, infos) = RegionAnalyzer.analyzeLineArt(pixels, w, h)
        val interior = RegionAnalyzer.selectInteriorRegions(infos)
        val fill = IntArray(w * h) { 0xFFFFFFFF.toInt() }
        val overlay = IntArray(w * h) { 0 }

        val (initialPct, initialColored) = RegionAnalyzer.evaluateProgress(
            fill, overlay, map, interior, infos.size, w, h, isFreeDraw = false, stride = 1
        )
        assertEquals(0, initialPct)
        assertTrue(initialColored.isEmpty())

        // Color inner box completely in fillPixels
        val innerId = interior.first().id
        for (i in map.indices) {
            if (map[i] == innerId) {
                fill[i] = 0xFFFF5A5F.toInt()
            }
        }
        val (donePct, doneColored) = RegionAnalyzer.evaluateProgress(
            fill, overlay, map, interior, infos.size, w, h, isFreeDraw = false, stride = 1
        )
        assertEquals(100, donePct)
        assertEquals(setOf(innerId), doneColored)
    }

    @Test
    fun analyzeLineArt_handlesFull800x800GridWithinFastBudget() {
        val w = 800
        val h = 800
        val pixels = IntArray(w * h) { transparentPixel() }

        // Build a 5x5 grid of 25 enclosed boxes across 800x800 canvas
        val step = 120
        for (row in 0 until 5) {
            for (col in 0 until 5) {
                val x0 = 100 + col * step
                val y0 = 100 + row * step
                val x1 = x0 + 90
                val y1 = y0 + 90
                for (x in x0..x1) {
                    pixels[y0 * w + x] = wallPixel()
                    pixels[y1 * w + x] = wallPixel()
                }
                for (y in y0..y1) {
                    pixels[y * w + x0] = wallPixel()
                    pixels[y * w + x1] = wallPixel()
                }
            }
        }

        val startNs = System.nanoTime()
        val (map, infos) = RegionAnalyzer.analyzeLineArt(pixels, w, h)
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L

        val interior = RegionAnalyzer.selectInteriorRegions(infos).filter { it.pixelCount >= 200 }
        assertEquals(25, interior.size)
        assertEquals(w * h, map.size)
        assertTrue(elapsedMs < 2000L, "800x800 segmentation took ${elapsedMs}ms")
    }
}
