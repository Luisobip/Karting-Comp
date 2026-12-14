package com.kartingcompanion.parser

import kotlinx.serialization.Serializable

/** A single glyph as reported by a PDF text extractor. Coordinates are in points, y grows downward. */
data class Glyph(
    val text: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val fontSize: Float,
)

/** A page of glyphs. Extractors (PdfBox-Android on device, Apache PDFBox in tests) produce this. */
data class PageGlyphs(val pageIndex: Int, val width: Float, val height: Float, val glyphs: List<Glyph>)

enum class SessionKind { QUALIFYING, RACE, FREE, UNKNOWN }

@Serializable
data class ParsedPenalty(
    val kart: Int?,
    val driver: String,
    val seconds: Int,
    val reason: String,
)

@Serializable
data class ParsedRow(
    val pos: Int,
    val gridDelta: Int?,
    val gridStart: Int?,
    val kart: Int,
    val driver: String,
    val laps: Int,
    val pits: Int,
    val totalTimeRaw: String,
    val totalTimeMs: Long?,
    val gapRaw: String,
    val intRaw: String,
    val bestLapMs: Long?,
    val points: String,
    val penaltyFlag: Boolean,
    val penaltySeconds: Int,
    val lapTimesMs: List<Long>,
    val lapTimesComplete: Boolean,
    val status: String,
)

@Serializable
data class ParsedSheet(
    val sourceFile: String,
    val date: String?,
    val headerTime: String?,
    val event: String,
    val sessionName: String,
    val sessionKind: String,
    val category: String?,
    val heat: String?,
    val durationRaw: String?,
    val durationS: Int?,
    val declaredLaps: Int?,
    val penalties: List<ParsedPenalty>,
    val rows: List<ParsedRow>,
    val warnings: List<String>,
)

class ParseException(message: String) : Exception(message)
