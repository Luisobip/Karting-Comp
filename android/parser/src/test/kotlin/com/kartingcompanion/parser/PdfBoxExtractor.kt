package com.kartingcompanion.parser

import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.text.PDFTextStripper
import org.apache.pdfbox.text.TextPosition
import java.io.File

/** JVM-side mirror of the on-device extractor (PdfBox-Android is a port of this API). */
object PdfBoxExtractor {
    fun extract(file: File): List<PageGlyphs> = PDDocument.load(file).use { doc ->
        (1..doc.numberOfPages).map { pageNo ->
            val page = doc.getPage(pageNo - 1)
            val glyphs = ArrayList<Glyph>()
            val stripper = object : PDFTextStripper() {
                override fun processTextPosition(text: TextPosition) {
                    glyphs += Glyph(text.unicode ?: "", text.xDirAdj, text.yDirAdj, text.widthDirAdj, text.fontSizeInPt)
                }
            }
            stripper.startPage = pageNo
            stripper.endPage = pageNo
            stripper.getText(doc)
            PageGlyphs(pageNo - 1, page.mediaBox.width, page.mediaBox.height, glyphs)
        }
    }
}
