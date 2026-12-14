package com.kartingcompanion.parser

object Times {
    private val lap = Regex("""^(?:(\d+):)?(\d{1,2}):(\d{2})\.(\d{1,3})$|^(\d+)\.(\d{1,3})$""")
    private val total = Regex("""^(\d+):(\d{2}):(\d{2})\.(\d{1,3})$""")
    private val duration = Regex("""^(\d+):(\d{2}):(\d{2})$""")

    private fun millis(frac: String): Long = frac.padEnd(3, '0').toLong()

    /** Lap / best time grammar: `SS.mmm`, `M:SS.mmm`, `H:MM:SS.mmm`. Returns null for anything else (including `-`). */
    fun parseLap(s: String): Long? {
        val t = s.trim()
        val m = lap.matchEntire(t) ?: return null
        return if (m.groups[5] != null) {
            m.groupValues[5].toLong() * 1000 + millis(m.groupValues[6])
        } else {
            val h = m.groupValues[1].ifEmpty { "0" }.toLong()
            val min = m.groupValues[2].toLong()
            val sec = m.groupValues[3].toLong()
            ((h * 60 + min) * 60 + sec) * 1000 + millis(m.groupValues[4])
        }
    }

    /** `HH:MM:SS.mmm` total time. */
    fun parseTotal(s: String): Long? {
        val m = total.matchEntire(s.trim()) ?: return parseLap(s)
        val (h, mi, se, f) = m.destructured
        return ((h.toLong() * 60 + mi.toLong()) * 60 + se.toLong()) * 1000 + millis(f)
    }

    /** `HH:MM:SS` duration in seconds. */
    fun parseDurationSeconds(s: String): Int? {
        val m = duration.matchEntire(s.trim()) ?: return null
        val (h, mi, se) = m.destructured
        return h.toInt() * 3600 + mi.toInt() * 60 + se.toInt()
    }

    fun isLapTime(s: String): Boolean = parseLap(s) != null

    fun format(ms: Long?): String {
        if (ms == null) return "-"
        val totalSec = ms / 1000
        val frac = ms % 1000
        val min = totalSec / 60
        val sec = totalSec % 60
        return if (min > 0) "%d:%02d.%03d".format(min, sec, frac) else "%d.%03d".format(sec, frac)
    }
}
