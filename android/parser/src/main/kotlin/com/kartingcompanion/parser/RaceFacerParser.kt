package com.kartingcompanion.parser

import kotlin.math.abs

/**
 * Parser for RaceFacer heat result sheets printed to PDF from the browser (Chrome "Print to PDF").
 * Works on glyph coordinates: the lap matrix is transposed (one column per driver) and empty
 * cells vanish from the text stream, so reading order alone would misalign drivers.
 */
object RaceFacerParser {

    private val headerNames = listOf("Pos", "Grid", "Kart", "Name", "Laps", "Pits", "Total Time", "Gap", "Int", "Best Time", "Points")
    private val titleRegex = Regex("""(\d{2}\.\d{2}\.\d{4})\s+(\d{1,2}:\d{2})\s*\|\s*(.*)""")
    private val secLabel = Regex("""^\+\s*(\d+)\s*sec\.?$""", RegexOption.IGNORE_CASE)
    private val penaltyText = Regex("""^\[(\d+)]\s*(.*?)\s+-\s+(.*)$""")
    private val intRegex = Regex("""^\d+$""")
    private val signedRegex = Regex("""^[+-]?\d+$""")

    fun guessCategory(fileName: String): String? =
        Regex("""[+-]\s?(\d{2,3})(?!\d)""").find(fileName)?.let { "+" + it.groupValues[1] }

    fun sessionKind(name: String): SessionKind {
        val n = name.lowercase()
        return when {
            Regex("""qual|crono|clasif|superpole|pole""").containsMatchIn(n) -> SessionKind.QUALIFYING
            Regex("""race|carrera|final|heat|manga""").containsMatchIn(n) -> SessionKind.RACE
            Regex("""free|practice|training|libre|entren|warm""").containsMatchIn(n) -> SessionKind.FREE
            else -> SessionKind.UNKNOWN
        }
    }

    private class PageTable(
        val rows: List<RawRow>,
        val matrix: Map<Int, MatrixColumn>,
        val penalties: List<ParsedPenalty>,
        val duration: String?,
        val laps: Int?,
        val title: String?,
        val noPenaltiesText: Boolean,
    )

    private class RawRow(
        val pos: Int,
        val grid: String,
        val kart: Int,
        val name: String,
        val penaltyIcon: Boolean,
        val laps: Int,
        val pits: Int,
        val total: String,
        val gap: String,
        val int: String,
        val best: String,
        val points: String,
    )

    private class MatrixColumn(val pos: Int?, var kart: Int?, val laps: MutableMap<Int, Long> = sortedMapOf())

    fun parse(pages: List<PageGlyphs>, sourceFile: String): ParsedSheet {
        val warnings = ArrayList<String>()
        val parsedPages = pages.map { parsePage(it) }
        val titlePage = parsedPages.firstOrNull { it.title != null }
            ?: throw ParseException("No RaceFacer title line (date | event / session / ... ) found. Is this a RaceFacer results PDF?")
        val tablePages = parsedPages.filter { it.rows.isNotEmpty() }
        if (tablePages.isEmpty()) throw ParseException("No results table found in the PDF.")
        if (pages.size > 1) warnings += "PDF has ${pages.size} pages; only layouts verified on single-page sheets."

        val title = parseTitle(titlePage.title!!)
        val rawRows = tablePages.flatMap { it.rows }.distinctBy { it.pos to it.kart }.sortedBy { it.pos }
        val matrixByKart = HashMap<Int, MutableMap<Int, Long>>()
        val matrixByPos = HashMap<Int, MutableMap<Int, Long>>()
        for (p in parsedPages) for (col in p.matrix.values) {
            col.kart?.let { k -> matrixByKart.getOrPut(k) { sortedMapOf() }.putAll(col.laps) }
            col.pos?.let { k -> matrixByPos.getOrPut(k) { sortedMapOf() }.putAll(col.laps) }
        }
        if (matrixByKart.isEmpty() && matrixByPos.isEmpty()) warnings += "Lap matrix not found; lap times unavailable."

        val penalties = parsedPages.flatMap { it.penalties }
        val duration = parsedPages.firstNotNullOfOrNull { it.duration }
        val declared = parsedPages.firstNotNullOfOrNull { it.laps }
        val kind = sessionKind(title.session)

        val rows = rawRows.map { r ->
            val cleanName = cleanText(r.name)
            val lapMap = matrixByKart[r.kart] ?: matrixByPos[r.pos] ?: emptyMap()
            val lapTimes = lapMap.toSortedMap().values.toList()
            val rowPenalty = penalties.filter { it.kart == r.kart }.sumOf { it.seconds }
            val (gridDelta, gridStart) = grid(r.grid, r.pos)
            ParsedRow(
                pos = r.pos,
                gridDelta = gridDelta,
                gridStart = gridStart,
                kart = r.kart,
                driver = cleanName,
                laps = r.laps,
                pits = r.pits,
                totalTimeRaw = r.total,
                totalTimeMs = Times.parseTotal(r.total),
                gapRaw = r.gap,
                intRaw = r.int,
                bestLapMs = Times.parseLap(r.best),
                points = r.points,
                penaltyFlag = r.penaltyIcon || rowPenalty > 0,
                penaltySeconds = rowPenalty,
                lapTimesMs = lapTimes,
                lapTimesComplete = lapTimes.size >= r.laps,
                status = if (r.laps == 0) "dns" else "classified",
            )
        }

        val incomplete = rows.filter { it.laps > 0 && !it.lapTimesComplete }
        if (incomplete.isNotEmpty() && (matrixByKart.isNotEmpty() || matrixByPos.isNotEmpty())) {
            warnings += "Lap matrix incomplete for ${incomplete.size} driver(s): " +
                incomplete.joinToString { "${it.driver} (${it.lapTimesMs.size}/${it.laps})" } + ". Best time comes from the results table."
        }
        val positions = rows.map { it.pos }
        if (positions.sorted() != (1..positions.size).toList()) warnings += "Positions are not a contiguous 1..N sequence."
        for (pen in penalties) if (rows.none { it.kart == pen.kart }) warnings += "Penalty for kart ${pen.kart} matches no driver row."

        return ParsedSheet(
            sourceFile = sourceFile,
            date = title.date,
            headerTime = title.time,
            event = title.event,
            sessionName = title.session,
            sessionKind = kind.name,
            category = title.category,
            heat = title.heat,
            durationRaw = duration,
            durationS = duration?.let { Times.parseDurationSeconds(it) },
            declaredLaps = declared,
            penalties = penalties,
            rows = rows,
            warnings = warnings,
        )
    }

    private fun grid(raw: String, pos: Int): Pair<Int?, Int?> {
        val d = raw.trim().takeIf { signedRegex.matches(it) }?.removePrefix("+")?.toIntOrNull() ?: return null to null
        return d to (pos + d)
    }

    private class Title(
        val date: String?,
        val time: String?,
        val event: String,
        val session: String,
        val category: String?,
        val heat: String?,
    )

    private fun parseTitle(text: String): Title {
        val m = titleRegex.find(text) ?: return Title(null, null, text, text, null, null)
        val d = m.groupValues[1].split('.')
        val iso = "${d[2]}-${d[1]}-${d[0]}"
        val parts = m.groupValues[3].split('/').map { it.trim() }.toMutableList()
        var heat: String? = null
        if (parts.isNotEmpty() && Regex("""(?i)^heat\b""").containsMatchIn(parts.last())) {
            heat = parts.removeLast().replace(Regex("""(?i)^heat\s*"""), "").trim().ifEmpty { null }
        }
        var category: String? = null
        if (parts.size >= 3) category = parts.removeLast().ifEmpty { null }
        val session = if (parts.size >= 2) parts.removeLast() else ""
        val event = parts.joinToString(" / ")
        return Title(iso, m.groupValues[2], event, session.ifEmpty { event }, category, heat)
    }

    private fun parsePage(page: PageGlyphs): PageTable {
        val runs = buildRuns(page.glyphs)

        val titleRuns = runs.firstOrNull { titleRegex.containsMatchIn(cleanText(it.text)) }
        val titleText = titleRuns?.let { tr ->
            runs.filter { abs(it.y - tr.y) < 1.0f }.sortedBy { it.x }.joinToString(" ") { cleanText(it.text) }
        }?.let { cleanText(it) }

        val header = findHeader(runs)
        val rows = ArrayList<RawRow>()
        var sidebarX = Float.MAX_VALUE
        var matrixTop = Float.MAX_VALUE

        val driverLabel = runs.firstOrNull { cleanText(it.text).equals("Driver:", true) }
        val lapPosLabel = runs.firstOrNull { cleanText(it.text).startsWith("Lap") && cleanText(it.text).contains("Pos") }
        if (driverLabel != null) matrixTop = driverLabel.y - 14f
        if (lapPosLabel != null) matrixTop = minOf(matrixTop, lapPosLabel.y - 40f)

        if (header != null) {
            val (cols, headerY) = header
            val pointsX = cols["Points"] ?: (cols.values.max() + 30f)
            val infoRun = runs.firstOrNull { cleanText(it.text).startsWith("Race Info") }
            sidebarX = if (infoRun != null) {
                val icon = runs.firstOrNull { abs(it.y - infoRun.y) < 2f && it.xEnd <= infoRun.x + 1f && it.x > pointsX }
                (icon?.x ?: infoRun.x) - 4f
            } else pointsX + 24f

            fun colOf(r: Run): String = cols.minByOrNull { abs(it.value - r.x) }!!.key

            val bodyRuns = runs.filter { it.y > headerY + 3f && it.y < matrixTop && it.x < sidebarX }
            val anchors = bodyRuns.filter { colOf(it) == "Pos" && intRegex.matches(cleanText(it.text)) }.sortedBy { it.y }
            for (a in anchors) {
                val cells = bodyRuns.filter { abs(it.y - a.y) < 3f && it !== a }
                    .groupBy { colOf(it) }
                    .mapValues { (_, v) -> v.sortedBy { it.x } }
                fun raw(c: String) = cells[c]?.joinToString(" ") { it.text } ?: ""
                fun txt(c: String) = cleanText(raw(c))
                val kart = txt("Kart").toIntOrNull() ?: continue
                val rawName = raw("Name")
                rows += RawRow(
                    pos = cleanText(a.text).toInt(),
                    grid = txt("Grid"),
                    kart = kart,
                    name = rawName,
                    penaltyIcon = rawName.any { isPrivateUse(it) },
                    laps = txt("Laps").toIntOrNull() ?: 0,
                    pits = txt("Pits").toIntOrNull() ?: 0,
                    total = txt("Total Time"),
                    gap = txt("Gap"),
                    int = txt("Int"),
                    best = txt("Best Time"),
                    points = txt("Points"),
                )
            }
        }

        var duration: String? = null
        var laps: Int? = null
        val penalties = ArrayList<ParsedPenalty>()
        var noPenalties = false
        if (sidebarX != Float.MAX_VALUE) {
            val side = runs.filter { it.x >= sidebarX && it.y < matrixTop }.sortedWith(compareBy({ it.y }, { it.x }))
            for (r in side) {
                val t = cleanText(r.text)
                Regex("""(?i)Duration:\s*(\d+:\d{2}:\d{2})""").find(t)?.let { duration = it.groupValues[1] }
                Regex("""(?i)\bLaps:\s*(\d+)""").find(t)?.let { laps = it.groupValues[1].toInt() }
            }
            val penHeader = side.firstOrNull { cleanText(it.text).startsWith("Penalties") }
            if (penHeader != null) {
                val below = side.filter { it.y > penHeader.y + 2f }
                if (below.any { cleanText(it.text).startsWith("No penalties", true) }) {
                    noPenalties = true
                } else {
                    penalties += parsePenalties(below)
                }
            }
        }

        return PageTable(rows, parseMatrix(runs, lapPosLabel), penalties, duration, laps, titleText, noPenalties)
    }

    private fun findHeader(runs: List<Run>): Pair<Map<String, Float>, Float>? {
        val candidates = runs.filter { cleanText(it.text) in headerNames }
        val byLine = candidates.groupBy { Math.round(it.y) }
        val best = byLine.values.maxByOrNull { l -> l.map { cleanText(it.text) }.toSet().size } ?: return null
        val names = best.map { cleanText(it.text) }.toSet()
        if (names.size < 6 || "Pos" !in names || "Kart" !in names) return null
        val cols = LinkedHashMap<String, Float>()
        for (r in best.sortedBy { it.x }) cols.putIfAbsent(cleanText(r.text), r.x)
        return cols to best.map { it.y }.average().toFloat()
    }

    private fun parsePenalties(below: List<Run>): List<ParsedPenalty> {
        val labels = below.filter { secLabel.matches(cleanText(it.text)) }
        val labelX = labels.minOfOrNull { it.x } ?: return emptyList()
        val textRuns = below.filter { !secLabel.matches(cleanText(it.text)) && it.x > labelX + 10f && cleanText(it.text).isNotEmpty() }
        data class Entry(val lines: MutableList<Run>)
        val entries = ArrayList<Entry>()
        for (r in textRuns.sortedBy { it.y }) {
            val t = cleanText(r.text)
            if (t.startsWith("[") || entries.isEmpty()) entries += Entry(mutableListOf(r)) else entries.last().lines += r
        }
        val unused = labels.toMutableList()
        val out = ArrayList<ParsedPenalty>()
        for (e in entries) {
            val full = cleanText(e.lines.joinToString(" ") { it.text })
            val cy = e.lines.map { it.y }.average().toFloat()
            val label = unused.minByOrNull { abs(it.y - cy) }
            if (label != null) unused.remove(label)
            val secs = label?.let { secLabel.matchEntire(cleanText(it.text))?.groupValues?.get(1)?.toInt() } ?: 0
            val m = penaltyText.matchEntire(full)
            out += if (m != null) {
                ParsedPenalty(m.groupValues[1].toInt(), cleanText(m.groupValues[2]), secs, m.groupValues[3].trim())
            } else {
                ParsedPenalty(null, "", secs, full)
            }
        }
        return out
    }

    private fun parseMatrix(runs: List<Run>, lapPosLabel: Run?): Map<Int, MatrixColumn> {
        if (lapPosLabel == null) return emptyMap()
        val labelRight = lapPosLabel.xEnd
        val posRuns = runs.filter { abs(it.y - lapPosLabel.y) < 1.5f && it.x > labelRight && intRegex.matches(cleanText(it.text)) }.sortedBy { it.x }
        if (posRuns.isEmpty()) return emptyMap()
        val cols = posRuns.mapIndexed { i, r -> i to MatrixColumn(cleanText(r.text).toInt(), null) }.toMap()
        val centers = posRuns.map { it.cx }
        val pitch = if (centers.size > 1) (centers.last() - centers.first()) / (centers.size - 1) else 33f
        fun colOf(r: Run): Int? {
            val i = centers.indices.minByOrNull { abs(centers[it] - r.cx) }!!
            return if (abs(centers[i] - r.cx) <= pitch * 0.6f) i else null
        }

        val kartLabel = runs.firstOrNull { cleanText(it.text).equals("Kart:", true) && it.y < lapPosLabel.y && lapPosLabel.y - it.y < 30f }
        if (kartLabel != null) {
            for (r in runs.filter { abs(it.y - kartLabel.y) < 1.5f && it.x > kartLabel.xEnd && intRegex.matches(cleanText(it.text)) }) {
                colOf(r)?.let { cols[it]!!.kart = cleanText(r.text).toInt() }
            }
        }

        val firstColLeft = posRuns.first().x - pitch * 0.6f
        val lapLabels = runs.filter { it.y > lapPosLabel.y + 3f && it.xEnd < firstColLeft && intRegex.matches(cleanText(it.text)) }.sortedBy { it.y }
        val values = runs.filter { it.y > lapPosLabel.y + 3f && it.x >= firstColLeft && Times.isLapTime(cleanText(it.text)) }
        for (label in lapLabels) {
            val lapNo = cleanText(label.text).toInt()
            for (v in values.filter { abs(it.y - label.y) < 3f }) {
                val ci = colOf(v) ?: continue
                Times.parseLap(cleanText(v.text))?.let { cols[ci]!!.laps[lapNo] = it }
            }
        }
        return cols
    }
}
