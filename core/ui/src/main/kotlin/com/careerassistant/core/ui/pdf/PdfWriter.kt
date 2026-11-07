package com.careerassistant.core.ui.pdf

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.OutputStream

/** A simple text document: what [PdfWriter] lays out on A4 pages. */
class PdfContent(val blocks: List<Block>) {
    sealed interface Block {
        val text: String

        /** The document title, e.g. a name. */
        data class Title(override val text: String) : Block

        /** A muted line under the title, e.g. contact details. */
        data class Subtitle(override val text: String) : Block

        data class Heading(override val text: String) : Block

        /** A bold line, e.g. "Senior Android Developer · Fintory". */
        data class Strong(override val text: String) : Block

        /** A muted, small line, e.g. dates. */
        data class Note(override val text: String) : Block

        data class Paragraph(override val text: String) : Block
        data class Bullet(override val text: String) : Block
    }
}

/**
 * Writes [PdfContent] as an A4 PDF using the platform's PdfDocument: real text (searchable
 * and readable by ATS software), automatic line wrapping and page breaks, no extra library.
 */
object PdfWriter {
    private const val PAGE_WIDTH = 595 // A4 in points (1/72 inch)
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 56f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - 2 * MARGIN).toInt()
    private const val BULLET_INDENT = 14f

    fun write(content: PdfContent, output: OutputStream) {
        val document = PdfDocument()
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var y = MARGIN
        try {
            content.blocks.forEach { block ->
                val style = styleOf(block)
                val indent = if (block is PdfContent.Block.Bullet) BULLET_INDENT else 0f
                val text = if (block is PdfContent.Block.Bullet) "•  ${block.text}" else block.text
                val layout = StaticLayout.Builder.obtain(text, 0, text.length, style.paint, (CONTENT_WIDTH - indent).toInt())
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(0f, style.lineSpacing)
                    .build()
                y += style.spaceBefore
                // Lines are drawn one by one so long paragraphs can flow onto the next page.
                for (line in 0 until layout.lineCount) {
                    val lineHeight = (layout.getLineBottom(line) - layout.getLineTop(line)).toFloat()
                    if (y + lineHeight > PAGE_HEIGHT - MARGIN) {
                        document.finishPage(page)
                        pageNumber++
                        page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                        y = MARGIN
                    }
                    val canvas = page.canvas
                    canvas.save()
                    canvas.translate(MARGIN + indent, y - layout.getLineTop(line))
                    canvas.clipRect(0f, layout.getLineTop(line).toFloat(), CONTENT_WIDTH.toFloat(), layout.getLineBottom(line).toFloat())
                    layout.draw(canvas)
                    canvas.restore()
                    y += lineHeight
                }
                if (block is PdfContent.Block.Heading) {
                    page.canvas.drawLine(MARGIN, y + 2f, PAGE_WIDTH - MARGIN, y + 2f, RULE)
                    y += 6f
                }
                y += style.spaceAfter
            }
            document.finishPage(page)
            document.writeTo(output)
        } finally {
            document.close()
        }
    }

    // Colours first: the styles below are initialised in declaration order.
    private const val INK = Color.BLACK
    private val MUTED_COLOR = Color.rgb(0x55, 0x5B, 0x6E)
    private val ACCENT_COLOR = Color.rgb(0x3F, 0x51, 0xD6)

    private class Style(val paint: TextPaint, val spaceBefore: Float, val spaceAfter: Float, val lineSpacing: Float = 1.15f)

    private fun paint(size: Float, bold: Boolean = false, color: Int = INK) = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    private val TITLE = Style(paint(22f, bold = true), 0f, 4f)
    private val SUBTITLE = Style(paint(10f, color = MUTED_COLOR), 0f, 10f)
    private val HEADING = Style(paint(12.5f, bold = true, color = ACCENT_COLOR), 14f, 4f)
    private val STRONG = Style(paint(11f, bold = true), 6f, 0f)
    private val NOTE = Style(paint(9.5f, color = MUTED_COLOR), 0f, 2f)
    private val PARAGRAPH = Style(paint(10.5f), 0f, 8f, lineSpacing = 1.25f)
    private val BULLET = Style(paint(10.5f), 0f, 2f, lineSpacing = 1.2f)

    private fun styleOf(block: PdfContent.Block) = when (block) {
        is PdfContent.Block.Title -> TITLE
        is PdfContent.Block.Subtitle -> SUBTITLE
        is PdfContent.Block.Heading -> HEADING
        is PdfContent.Block.Strong -> STRONG
        is PdfContent.Block.Note -> NOTE
        is PdfContent.Block.Paragraph -> PARAGRAPH
        is PdfContent.Block.Bullet -> BULLET
    }

    private val RULE = android.graphics.Paint().apply {
        color = Color.rgb(0xD5, 0xD9, 0xE6)
        strokeWidth = 0.8f
    }
}
