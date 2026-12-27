package com.appzx.manager.ui.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.appzx.manager.data.AppCategory
import com.appzx.manager.data.PdfReportDocument
import com.appzx.manager.data.PdfReportRow
import com.appzx.manager.data.PdfTheme
import java.io.ByteArrayOutputStream

object PdfExportGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2f)
    private const val FOOTER_RESERVED = 34f
    private const val MAX_Y = PAGE_HEIGHT - MARGIN - FOOTER_RESERVED

    private const val CARD_PADDING_H = 12f
    private const val CARD_PADDING_V = 9f
    private const val CARD_GAP = 7f
    private const val SECTION_HEADER_HEIGHT = 24f
    private const val MIN_SPACE_FOR_SECTION = 76f

    private data class Palette(
        val background: Int,
        val headerBg: Int,
        val cardBg: Int,
        val border: Int,
        val textPrimary: Int,
        val textSecondary: Int,
        val accent: Int,
        val user: Int,
        val bloatware: Int,
        val system: Int,
        val disabled: Int,
        val pillAlpha: Int
    ) {
        fun categoryColor(category: AppCategory): Int = when (category) {
            AppCategory.USER -> user
            AppCategory.BLOATWARE -> bloatware
            AppCategory.SYSTEM -> system
        }
    }

    private fun paletteFor(theme: PdfTheme): Palette = when (theme) {
        PdfTheme.LIGHT -> Palette(
            background = Color.parseColor("#FFFFFF"),
            headerBg = Color.parseColor("#F1F5F9"),
            cardBg = Color.parseColor("#F8FAFC"),
            border = Color.parseColor("#CBD5E1"),
            textPrimary = Color.parseColor("#0F172A"),
            textSecondary = Color.parseColor("#475569"),
            accent = Color.parseColor("#6C63FF"),
            user = Color.parseColor("#059669"),
            bloatware = Color.parseColor("#D97706"),
            system = Color.parseColor("#475569"),
            disabled = Color.parseColor("#DC2626"),
            pillAlpha = 36
        )
        PdfTheme.DARK -> Palette(
            background = Color.parseColor("#0B0E17"),
            headerBg = Color.parseColor("#131826"),
            cardBg = Color.parseColor("#131826"),
            border = Color.parseColor("#28314A"),
            textPrimary = Color.parseColor("#F8FAFC"),
            textSecondary = Color.parseColor("#94A3B8"),
            accent = Color.parseColor("#6C63FF"),
            user = Color.parseColor("#10B981"),
            bloatware = Color.parseColor("#F59E0B"),
            system = Color.parseColor("#64748B"),
            disabled = Color.parseColor("#EF4444"),
            pillAlpha = 48
        )
    }

    fun generateBytes(
        report: PdfReportDocument,
        theme: PdfTheme = PdfTheme.LIGHT
    ): ByteArray {
        val palette = paletteFor(theme)
        val document = PdfDocument()

        try {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 0.75f
                color = palette.border
            }
            val titleHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textPrimary
                textSize = 18f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textSecondary
                textSize = 9.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val summaryValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textPrimary
                textSize = 13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val summaryLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textSecondary
                textSize = 8.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textPrimary
                textSize = 12f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val cardTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textPrimary
                textSize = 10.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val cardSubtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textSecondary
                textSize = 8.5f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            }
            val cardDetailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textSecondary
                textSize = 8.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 7.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textSecondary
                textSize = 8f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }

            var pageNumber = 0
            var currentPage: PdfDocument.Page? = null
            var canvas: Canvas? = null
            var y = MARGIN

            fun startNewPage() {
                pageNumber += 1
                val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                val page = document.startPage(info)
                currentPage = page
                canvas = page.canvas
                fillPaint.color = palette.background
                canvas?.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), fillPaint)
                y = MARGIN
            }

            fun finishCurrentPage() {
                val c = canvas ?: return
                val page = currentPage ?: return
                val footerY = PAGE_HEIGHT - MARGIN
                strokePaint.color = palette.border
                strokePaint.strokeWidth = 0.6f
                c.drawLine(MARGIN, footerY - 14f, PAGE_WIDTH - MARGIN, footerY - 14f, strokePaint)
                c.drawText("AppzX", MARGIN, footerY, footerPaint)
                val pageLabel = "Página $pageNumber"
                val labelWidth = footerPaint.measureText(pageLabel)
                c.drawText(pageLabel, PAGE_WIDTH - MARGIN - labelWidth, footerY, footerPaint)
                document.finishPage(page)
                currentPage = null
                canvas = null
            }

            startNewPage()

            if (report.includeHeader) {
                val headerRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 98f)
                fillPaint.color = palette.headerBg
                canvas?.drawRoundRect(headerRect, 10f, 10f, fillPaint)
                strokePaint.color = palette.border
                strokePaint.strokeWidth = 0.75f
                canvas?.drawRoundRect(headerRect, 10f, 10f, strokePaint)

                // Left accent bar
                fillPaint.color = palette.accent
                val accentRect = RectF(MARGIN, y, MARGIN + 5f, y + 98f)
                canvas?.drawRoundRect(accentRect, 3f, 3f, fillPaint)

                val hx = MARGIN + 16f
                canvas?.drawText(report.title, hx, y + 27f, titleHeaderPaint)

                val metaParts = buildList {
                    if (report.deviceLabel.isNotBlank()) add(report.deviceLabel)
                    add("Exportado em ${report.exportedAtLabel}")
                    add("Escopo: ${report.scopeLabel}")
                }
                val metaText = metaParts.joinToString("  ·  ")
                val metaLines = wrapText(metaText, metaPaint, CONTENT_WIDTH - 28f)
                canvas?.drawText(metaLines.firstOrNull().orEmpty(), hx, y + 44f, metaPaint)

                // 4-column summary row
                val summaryY = y + 60f
                val colWidth = (CONTENT_WIDTH - 28f) / 4f
                val items = listOf(
                    Triple("Total", report.totalApps.toString(), palette.accent),
                    Triple("Usuário", report.userCount.toString(), palette.user),
                    Triple("Bloatware", report.bloatwareCount.toString(), palette.bloatware),
                    Triple("Sistema", report.systemCount.toString(), palette.system)
                )
                items.forEachIndexed { idx, (label, value, dotColor) ->
                    val colX = hx + (colWidth * idx)
                    fillPaint.color = dotColor
                    canvas?.drawCircle(colX + 4f, summaryY + 9f, 3.5f, fillPaint)
                    canvas?.drawText(value, colX + 12f, summaryY + 13f, summaryValuePaint)
                    canvas?.drawText(label, colX + 12f, summaryY + 25f, summaryLabelPaint)
                }

                y += 112f
            }

            report.sections.forEach { section ->
                val sectionTitle = section.title
                if (sectionTitle != null) {
                    if (MAX_Y - y < MIN_SPACE_FOR_SECTION) {
                        finishCurrentPage()
                        startNewPage()
                    }
                    val dotColor = section.category?.let { palette.categoryColor(it) } ?: palette.accent
                    fillPaint.color = dotColor
                    canvas?.drawCircle(MARGIN + 5f, y + 10f, 4f, fillPaint)
                    canvas?.drawText(sectionTitle, MARGIN + 15f, y + 14f, sectionPaint)
                    y += SECTION_HEADER_HEIGHT
                }

                section.rows.forEach { row ->
                    val cardLayout = measureRow(
                        row = row,
                        titlePaint = cardTitlePaint,
                        subtitlePaint = cardSubtitlePaint,
                        detailPaint = cardDetailPaint,
                        pillPaint = pillTextPaint
                    )

                    if (y + cardLayout.height > MAX_Y && y > MARGIN) {
                        finishCurrentPage()
                        startNewPage()
                    }

                    canvas?.let { c ->
                        drawRow(
                            canvas = c,
                            topY = y,
                            row = row,
                            layout = cardLayout,
                            palette = palette,
                            fillPaint = fillPaint,
                            strokePaint = strokePaint,
                            titlePaint = cardTitlePaint,
                            subtitlePaint = cardSubtitlePaint,
                            detailPaint = cardDetailPaint,
                            pillPaint = pillTextPaint
                        )
                    }
                    y += cardLayout.height + CARD_GAP
                }

                if (sectionTitle != null) {
                    y += 4f
                }
            }

            finishCurrentPage()

            val out = ByteArrayOutputStream()
            document.writeTo(out)
            return out.toByteArray()
        } finally {
            document.close()
        }
    }

    private data class MeasuredRow(
        val titleLines: List<String>,
        val subtitleLines: List<String>,
        val detailLines: List<String>,
        val categoryLabel: String,
        val categoryPillWidth: Float,
        val disabledPillWidth: Float,
        val height: Float
    )

    private fun measureRow(
        row: PdfReportRow,
        titlePaint: Paint,
        subtitlePaint: Paint,
        detailPaint: Paint,
        pillPaint: Paint
    ): MeasuredRow {
        val innerWidth = CONTENT_WIDTH - (CARD_PADDING_H * 2f)
        val catLabel = row.category.label
        val catPillWidth = pillPaint.measureText(catLabel) + 14f
        val disabledPillWidth = if (!row.isEnabled) {
            pillPaint.measureText("Desativado") + 14f
        } else {
            0f
        }
        val badgesTotalWidth = catPillWidth + (if (disabledPillWidth > 0f) disabledPillWidth + 6f else 0f) + 10f
        val titleMaxWidth = (innerWidth - badgesTotalWidth).coerceAtLeast(120f)

        val titleLines = wrapText(row.title, titlePaint, titleMaxWidth).take(2)
        val subtitleLines = if (row.subtitle.isNotBlank()) {
            wrapText(row.subtitle, subtitlePaint, innerWidth).take(2)
        } else {
            emptyList()
        }

        val combinedDetails = row.details.joinToString("  ·  ")
        val detailLines = if (combinedDetails.isNotBlank()) {
            wrapText(combinedDetails, detailPaint, innerWidth)
        } else {
            emptyList()
        }

        val titleHeight = titleLines.size * 13.5f
        val subtitleHeight = if (subtitleLines.isNotEmpty()) subtitleLines.size * 11f + 2f else 0f
        val detailHeight = if (detailLines.isNotEmpty()) detailLines.size * 11.5f + 3f else 0f
        val totalHeight = (CARD_PADDING_V * 2f) + titleHeight + subtitleHeight + detailHeight

        return MeasuredRow(
            titleLines = titleLines,
            subtitleLines = subtitleLines,
            detailLines = detailLines,
            categoryLabel = catLabel,
            categoryPillWidth = catPillWidth,
            disabledPillWidth = disabledPillWidth,
            height = totalHeight
        )
    }

    private fun drawRow(
        canvas: Canvas,
        topY: Float,
        row: PdfReportRow,
        layout: MeasuredRow,
        palette: Palette,
        fillPaint: Paint,
        strokePaint: Paint,
        titlePaint: Paint,
        subtitlePaint: Paint,
        detailPaint: Paint,
        pillPaint: Paint
    ) {
        val cardRect = RectF(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + layout.height)
        fillPaint.color = palette.cardBg
        canvas.drawRoundRect(cardRect, 7f, 7f, fillPaint)
        strokePaint.color = palette.border
        strokePaint.strokeWidth = 0.65f
        canvas.drawRoundRect(cardRect, 7f, 7f, strokePaint)

        val leftX = MARGIN + CARD_PADDING_H
        var textY = topY + CARD_PADDING_V + 9.5f

        // Right-aligned category pill
        val catColor = palette.categoryColor(row.category)
        val catRight = PAGE_WIDTH - MARGIN - CARD_PADDING_H
        val catLeft = catRight - layout.categoryPillWidth
        val pillTop = topY + CARD_PADDING_V - 1f
        val pillBottom = pillTop + 14f

        fillPaint.color = Color.argb(
            palette.pillAlpha,
            Color.red(catColor),
            Color.green(catColor),
            Color.blue(catColor)
        )
        canvas.drawRoundRect(RectF(catLeft, pillTop, catRight, pillBottom), 7f, 7f, fillPaint)
        pillPaint.color = catColor
        canvas.drawText(layout.categoryLabel, catLeft + 7f, pillBottom - 4f, pillPaint)

        if (!row.isEnabled && layout.disabledPillWidth > 0f) {
            val disRight = catLeft - 6f
            val disLeft = disRight - layout.disabledPillWidth
            fillPaint.color = Color.argb(
                palette.pillAlpha,
                Color.red(palette.disabled),
                Color.green(palette.disabled),
                Color.blue(palette.disabled)
            )
            canvas.drawRoundRect(RectF(disLeft, pillTop, disRight, pillBottom), 7f, 7f, fillPaint)
            pillPaint.color = palette.disabled
            canvas.drawText("Desativado", disLeft + 7f, pillBottom - 4f, pillPaint)
        }

        layout.titleLines.forEachIndexed { idx, line ->
            canvas.drawText(line, leftX, textY, titlePaint)
            if (idx < layout.titleLines.lastIndex) textY += 13.5f
        }
        textY += 13.5f

        if (layout.subtitleLines.isNotEmpty()) {
            textY -= 1.5f
            layout.subtitleLines.forEach { line ->
                canvas.drawText(line, leftX, textY, subtitlePaint)
                textY += 11f
            }
            textY += 1.5f
        }

        if (layout.detailLines.isNotEmpty()) {
            layout.detailLines.forEach { line ->
                canvas.drawText(line, leftX, textY, detailPaint)
                textY += 11.5f
            }
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val sanitized = text.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ').trim()
        if (sanitized.isEmpty()) return emptyList()
        if (maxWidth <= 20f) return listOf(sanitized)

        val lines = mutableListOf<String>()
        var start = 0
        val length = sanitized.length

        while (start < length) {
            val count = paint.breakText(sanitized, start, length, true, maxWidth, null)
            if (count <= 0) break

            var end = start + count
            if (end < length) {
                val lastSpace = sanitized.lastIndexOf(' ', startIndex = end)
                if (lastSpace > start) {
                    end = lastSpace
                }
            }

            val line = sanitized.substring(start, end).trim()
            if (line.isNotEmpty()) {
                lines.add(line)
            }
            start = end
            while (start < length && sanitized[start] == ' ') {
                start++
            }
        }

        return lines
    }
}
