package com.kartingcompanion.parser

import kotlin.math.abs

/** A contiguous piece of text on one baseline, as laid out by the PDF producer. */
data class Run(val text: String, val x: Float, val xEnd: Float, val y: Float, val fontSize: Float) {
    val cx: Float get() = (x + xEnd) / 2f
}

internal fun isPrivateUse(c: Char): Boolean = c.code in 0xE000..0xF8FF

internal fun cleanText(s: String): String =
    s.filterNot { isPrivateUse(it) }
        .replace('\u00A0', ' ')
        .replace(Regex("""\s+"""), " ")
        .trim()

/**
 * Builds runs from glyphs in content-stream order. Chrome prints each table cell as its own text
 * run, so following stream order keeps cells separated even when two rows sit within a point of each
 * other vertically (table rows vs. the penalties sidebar).
 */
internal fun buildRuns(glyphs: List<Glyph>): List<Run> {
    val runs = ArrayList<Run>()
    val sb = StringBuilder()
    var x0 = 0f
    var xEnd = 0f
    var y = 0f
    var fs = 0f
    var open = false

    fun flush() {
        if (open && sb.isNotEmpty()) runs += Run(sb.toString(), x0, xEnd, y, fs)
        sb.setLength(0)
        open = false
    }

    for (g in glyphs) {
        if (g.text.isEmpty()) continue
        val sameLine = open && abs(g.y - y) < 0.4f
        val gap = g.x - xEnd
        if (open && sameLine && gap > -0.5f * fs && gap < 0.6f * fs) {
            val lastIsSpace = sb.isNotEmpty() && sb.last() == ' '
            val thisIsSpace = g.text.isBlank()
            if (gap > 0.15f * fs && !lastIsSpace && !thisIsSpace) sb.append(' ')
            sb.append(g.text)
            xEnd = maxOf(xEnd, g.x + g.width)
        } else {
            flush()
            sb.append(g.text)
            x0 = g.x
            xEnd = g.x + g.width
            y = g.y
            fs = g.fontSize
            open = true
        }
    }
    flush()
    return runs.filter { it.text.isNotBlank() }
}
