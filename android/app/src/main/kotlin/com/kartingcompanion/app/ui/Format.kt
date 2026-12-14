package com.kartingcompanion.app.ui

import com.kartingcompanion.app.data.RaceListItem
import com.kartingcompanion.parser.Times
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

fun formatLap(ms: Long?): String = Times.format(ms)

private val prettyDate = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())

fun prettyDate(iso: String): String =
    runCatching { LocalDate.parse(iso).format(prettyDate) }.getOrDefault(iso)

fun raceTitle(name: String, date: String, category: String, group: String): String =
    name.ifBlank {
        listOf(if (date.isNotBlank()) prettyDate(date) else "", category, group).filter { it.isNotBlank() }
            .joinToString(" ").ifBlank { "Race" }
    }

fun RaceListItem.title(): String = raceTitle(name, date, category, raceGroup)

fun sessionTitle(name: String, typeLabel: String, heat: String): String =
    name.ifBlank { typeLabel } + if (heat.isNotBlank()) " - Heat $heat" else ""
