package vn.tomau.kids.data

import kotlin.math.roundToInt

data class RegionInfo(
    val id: Int,
    val pixelCount: Int,
    val labelX: Float,
    val labelY: Float,
    val touchesBorder: Boolean
)

/**
 * Pure Kotlin connected-region segmentation, geometric label center calculation,
 * age-adaptive Color-by-Number assignment, and progress evaluation.
 * Kept free of android.* framework types so it can be thoroughly unit-tested on JVM.
 */
object RegionAnalyzer {

    fun analyzeLineArt(argbPixels: IntArray, w: Int, h: Int): Pair<IntArray, List<RegionInfo>> {
        val n = w * h
        if (n <= 0 || argbPixels.size < n) return IntArray(0) to emptyList()

        val map = IntArray(n)
        val wall = BooleanArray(n) { i -> ((argbPixels[i] ushr 24) and 0xFF) >= 105 }
        val queue = IntArray(n)
        val counts = ArrayList<Int>(64)
        val touchesBorderList = ArrayList<Boolean>(64)
        var nextId = 0

        for (start in 0 until n) {
            if (wall[start] || map[start] != 0) continue
            nextId++
            var head = 0
            var tail = 0
            queue[tail++] = start
            map[start] = nextId
            var count = 0
            var touchesBorder = false
            while (head < tail) {
                val curr = queue[head++]
                count++
                val x = curr % w
                val y = curr / w
                if (x == 0 || x == w - 1 || y == 0 || y == h - 1) {
                    touchesBorder = true
                }
                if (x > 0) {
                    val left = curr - 1
                    if (!wall[left] && map[left] == 0) {
                        map[left] = nextId
                        queue[tail++] = left
                    }
                }
                if (x + 1 < w) {
                    val right = curr + 1
                    if (!wall[right] && map[right] == 0) {
                        map[right] = nextId
                        queue[tail++] = right
                    }
                }
                if (y > 0) {
                    val up = curr - w
                    if (!wall[up] && map[up] == 0) {
                        map[up] = nextId
                        queue[tail++] = up
                    }
                }
                if (y + 1 < h) {
                    val down = curr + w
                    if (!wall[down] && map[down] == 0) {
                        map[down] = nextId
                        queue[tail++] = down
                    }
                }
            }
            counts.add(count)
            touchesBorderList.add(touchesBorder)
        }

        if (nextId == 0) return map to emptyList()

        // Find the widest & tallest inner slice per region so badges/hints sit safely inside curved/hollow shapes
        val bestScore = IntArray(nextId + 1)
        val bestX = FloatArray(nextId + 1)
        val bestY = FloatArray(nextId + 1)
        for (y in 0 until h) {
            var x = 0
            val rowOffset = y * w
            while (x < w) {
                val id = map[rowOffset + x]
                if (id <= 0) {
                    x++
                    continue
                }
                val runStart = x
                while (x < w && map[rowOffset + x] == id) {
                    x++
                }
                val runLen = x - runStart
                if (runLen >= 6) {
                    val midX = runStart + runLen / 2
                    var up = 0
                    while (up < 36 && y - up - 1 >= 0 && map[(y - up - 1) * w + midX] == id) up++
                    var down = 0
                    while (down < 36 && y + down + 1 < h && map[(y + down + 1) * w + midX] == id) down++
                    val score = minOf(runLen, up + down + 1)
                    if (score > bestScore[id] || (score == bestScore[id] && runLen > bestScore[id])) {
                        bestScore[id] = score
                        bestX[id] = midX.toFloat()
                        bestY[id] = ((y - up) + (y + down)) / 2f
                    }
                } else if (bestScore[id] == 0) {
                    bestScore[id] = 1
                    bestX[id] = runStart + runLen / 2f
                    bestY[id] = y.toFloat()
                }
            }
        }

        val infos = ArrayList<RegionInfo>(nextId)
        for (id in 1..nextId) {
            infos.add(
                RegionInfo(
                    id = id,
                    pixelCount = counts[id - 1],
                    labelX = bestX[id],
                    labelY = bestY[id],
                    touchesBorder = touchesBorderList[id - 1]
                )
            )
        }
        return map to infos
    }

    fun selectInteriorRegions(meta: List<RegionInfo>): List<RegionInfo> {
        val enclosed = meta.filter { !it.touchesBorder && it.pixelCount >= 200 }
        if (enclosed.isNotEmpty()) return enclosed

        val maxCount = meta.maxOfOrNull { it.pixelCount } ?: 0
        return meta.filter { region ->
            region.pixelCount in 220..220_000 &&
                !(region.touchesBorder && region.pixelCount >= maxCount / 2)
        }
    }

    fun assignColorByNumberSlots(
        interior: List<RegionInfo>,
        slotCount: Int,
        preferredMinPixels: Int
    ): Map<Int, Int> {
        if (interior.isEmpty() || slotCount <= 0) return emptyMap()
        val largePool = interior.filter { it.pixelCount >= preferredMinPixels }
        val chosenPool = if (largePool.size >= 2) {
            largePool
        } else {
            interior.filter { it.pixelCount >= 260 }.ifEmpty { interior }
        }
        val ordered = chosenPool.sortedWith(compareBy({ (it.labelY / 45f).toInt() }, { it.labelX }))
        return ordered.mapIndexed { idx, info -> info.id to (idx % slotCount) }.toMap()
    }

    fun evaluateProgress(
        fillPixels: IntArray,
        overlayPixels: IntArray,
        regionMap: IntArray?,
        interior: List<RegionInfo>,
        totalRegionCount: Int,
        w: Int,
        h: Int,
        isFreeDraw: Boolean,
        stride: Int = 2
    ): Pair<Int, Set<Int>> {
        if (isFreeDraw || regionMap == null || interior.isEmpty()) {
            var painted = 0
            var sampled = 0
            for (y in 0 until h step stride) {
                val row = y * w
                for (x in 0 until w step stride) {
                    val idx = row + x
                    sampled++
                    val fillNonWhite = (fillPixels[idx] and 0x00FFFFFF) != 0x00FFFFFF
                    val overlayOpaque = ((overlayPixels[idx] ushr 24) and 0xFF) >= 40
                    if (fillNonWhite || overlayOpaque) painted++
                }
            }
            val scaled = if (sampled == 0) 0 else ((painted * 100f) / (sampled * 0.25f)).roundToInt().coerceIn(0, 100)
            return scaled to emptySet()
        }

        val maxId = (interior.maxOfOrNull { it.id } ?: 0).coerceAtLeast(totalRegionCount)
        val isTarget = BooleanArray(maxId + 1)
        for (r in interior) {
            if (r.id in 1..maxId) isTarget[r.id] = true
        }
        val regionSampled = IntArray(maxId + 1)
        val regionColored = IntArray(maxId + 1)
        var totalTarget = 0
        var totalColored = 0
        for (y in 0 until h step stride) {
            val row = y * w
            for (x in 0 until w step stride) {
                val idx = row + x
                val regId = regionMap[idx]
                if (regId in 1..maxId && isTarget[regId]) {
                    totalTarget++
                    regionSampled[regId]++
                    val fillNonWhite = (fillPixels[idx] and 0x00FFFFFF) != 0x00FFFFFF
                    val overlayOpaque = ((overlayPixels[idx] ushr 24) and 0xFF) >= 40
                    if (fillNonWhite || overlayOpaque) {
                        totalColored++
                        regionColored[regId]++
                    }
                }
            }
        }
        val ids = HashSet<Int>()
        for (r in interior) {
            val s = regionSampled[r.id]
            if (s > 0 && regionColored[r.id] * 100 >= s * 55) {
                ids.add(r.id)
            }
        }
        val pctVal = if (totalTarget == 0) 0 else ((totalColored * 100f) / totalTarget).roundToInt().coerceIn(0, 100)
        return pctVal to ids
    }
}
