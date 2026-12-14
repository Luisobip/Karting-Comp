package com.kartingcompanion.app.pdf

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.kartingcompanion.parser.Glyph
import com.kartingcompanion.parser.PageGlyphs
import com.kartingcompanion.parser.ParseException
import com.kartingcompanion.parser.ParsedSheet
import com.kartingcompanion.parser.RaceFacerParser
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream

/** Reads a PDF on device with PdfBox-Android and hands glyph coordinates to [RaceFacerParser]. */
class PdfImporter(context: Context) {
    private val appContext = context.applicationContext

    suspend fun parse(uri: Uri, fallbackName: String? = null): ParsedSheet = withContext(Dispatchers.Default) {
        val name = displayName(uri) ?: fallbackName ?: "results.pdf"
        val input = appContext.contentResolver.openInputStream(uri) ?: throw ParseException("Cannot open the selected file.")
        input.use { parse(it, name) }
    }

    fun parse(input: InputStream, fileName: String): ParsedSheet {
        PDFBoxResourceLoader.init(appContext)
        val pages = try {
            PDDocument.load(input).use { extractGlyphs(it) }
        } catch (e: ParseException) {
            throw e
        } catch (e: Exception) {
            throw ParseException("Could not read this file as a PDF (${e.message ?: e.javaClass.simpleName}).")
        }
        if (pages.all { it.glyphs.isEmpty() }) {
            throw ParseException("This PDF has no text layer (scanned image?). Only text PDFs from RaceFacer are supported.")
        }
        return RaceFacerParser.parse(pages, fileName)
    }

    private fun displayName(uri: Uri): String? = runCatching {
        appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    companion object {
        fun extractGlyphs(doc: PDDocument): List<PageGlyphs> =
            (1..doc.numberOfPages).map { pageNo ->
                val glyphs = ArrayList<Glyph>()
                val stripper = object : PDFTextStripper() {
                    override fun processTextPosition(text: TextPosition) {
                        glyphs += Glyph(text.unicode ?: "", text.xDirAdj, text.yDirAdj, text.widthDirAdj, text.fontSizeInPt)
                    }
                }
                stripper.startPage = pageNo
                stripper.endPage = pageNo
                stripper.getText(doc)
                val box = doc.getPage(pageNo - 1).mediaBox
                PageGlyphs(pageNo - 1, box.width, box.height, glyphs)
            }
    }
}
