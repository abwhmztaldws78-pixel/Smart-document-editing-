package com.example.data.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.data.model.BlockDirection
import com.example.data.model.BlockType
import com.example.data.model.DocAlignment
import com.example.data.model.DocumentSearchUtils
import com.example.data.model.PageBorderStyle
import com.example.data.model.PageOrientation
import com.example.data.model.PageSetup
import com.example.data.model.PageSizePreset
import com.example.data.model.RichDocumentData
import com.example.ui.theme.EditorFontOption
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

sealed class PdfResult<out T> {
    data class Success<T>(val data: T) : PdfResult<T>()
    data class Error(val message: String, val cause: Throwable? = null) : PdfResult<Nothing>()
}

/**
 * Real multi-page PDF generator, PdfRenderer page decoder, and Android PrintManager integration.
 * Uses StaticLayout + TextDirectionHeuristics so Arabic RTL shaping renders accurately.
 * Supports full PageSetup: paper size, orientation, margins, background color, page borders,
 * header/footer text, exact X / Y page numbering, watermarks, manual page breaks, spacing, and indent.
 */
object PdfEngine {

    fun exportToStream(
        context: Context,
        document: RichDocumentData,
        outputStream: OutputStream
    ): PdfResult<Int> {
        val pdfDocument = PdfDocument()
        val bitmapsToRecycle = mutableListOf<Bitmap>()
        return try {
            val setup = document.pageSetup
            val pageWidth = setup.widthPt().toInt().coerceIn(280, 1400)
            val pageHeight = setup.heightPt().toInt().coerceIn(280, 1600)
            val marginTop = setup.marginTopPt().coerceIn(14f, pageHeight * 0.35f)
            val marginBottom = setup.marginBottomPt().coerceIn(14f, pageHeight * 0.35f)
            val marginStart = setup.marginStartPt().coerceIn(14f, pageWidth * 0.35f)
            val marginEnd = setup.marginEndPt().coerceIn(14f, pageWidth * 0.35f)
            val headerReserve = if (setup.headerText.isNotBlank()) 18f else 0f
            val footerReserve = if (setup.footerText.isNotBlank() || setup.showPageNumbers) 22f else 0f
            val contentWidth = (pageWidth - marginStart - marginEnd).coerceAtLeast(100f)
            val contentStartY = marginTop + headerReserve
            val maxContentY = (pageHeight - marginBottom - footerReserve).coerceAtLeast(contentStartY + 80f)
            val isDarkPage = setup.isDarkPageColor()
            val defaultTextColorHex = if (isDarkPage) "#F5F5F0" else "#1A2120"
            val headingColor = if (isDarkPage) Color.parseColor("#8FE0DA") else Color.parseColor("#0F4C4A")
            val mutedColor = if (isDarkPage) Color.parseColor("#B8C4C2") else Color.parseColor("#6E7775")
            val ruleColor = if (isDarkPage) Color.parseColor("#3E5056") else Color.parseColor("#E3DFD5")

            val typefaceCache = mutableMapOf<String, Typeface>()
            fun resolveTypeface(fontKey: String, bold: Boolean, italic: Boolean): Typeface {
                val base = typefaceCache.getOrPut(fontKey) {
                    val opt = EditorFontOption.fromKey(fontKey)
                    runCatching { ResourcesCompat.getFont(context, opt.fontResId) }.getOrNull()
                        ?: Typeface.DEFAULT
                }
                val style = when {
                    bold && italic -> Typeface.BOLD_ITALIC
                    bold -> Typeface.BOLD
                    italic -> Typeface.ITALIC
                    else -> Typeface.NORMAL
                }
                return Typeface.create(base, style)
            }

            // Record per-page draw ops so we know exact total page count for "X / Y" footers
            val pagesOps = mutableListOf<MutableList<(Canvas) -> Unit>>()
            var currentOps = mutableListOf<(Canvas) -> Unit>()
            pagesOps.add(currentOps)
            var y = contentStartY

            fun newPage() {
                currentOps = mutableListOf()
                pagesOps.add(currentOps)
                y = contentStartY
            }

            fun drawWrappedText(
                text: String,
                sizePx: Float,
                colorInt: Int,
                typeface: Typeface,
                alignment: DocAlignment,
                direction: BlockDirection,
                underline: Boolean = false,
                strike: Boolean = false,
                backgroundHex: String? = null,
                accentBarLeftHex: String? = null,
                lineSpacingMult: Float = 1.15f,
                indentPt: Float = 0f,
                extraPadTop: Float = 4f,
                extraPadBottom: Float = 8f
            ) {
                val isRtl = when (direction) {
                    BlockDirection.RTL -> true
                    BlockDirection.LTR -> false
                    BlockDirection.AUTO -> DocumentSearchUtils.detectsArabic(text)
                }
                val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.typeface = typeface
                    this.textSize = sizePx
                    this.color = colorInt
                    this.isUnderlineText = underline
                    this.isStrikeThruText = strike
                }
                val layoutAlign = when (alignment) {
                    DocAlignment.CENTER -> Layout.Alignment.ALIGN_CENTER
                    DocAlignment.END -> Layout.Alignment.ALIGN_OPPOSITE
                    else -> Layout.Alignment.ALIGN_NORMAL
                }
                val dirHeuristic = when {
                    direction == BlockDirection.RTL -> TextDirectionHeuristics.RTL
                    direction == BlockDirection.LTR -> TextDirectionHeuristics.LTR
                    isRtl -> TextDirectionHeuristics.FIRSTSTRONG_RTL
                    else -> TextDirectionHeuristics.FIRSTSTRONG_LTR
                }
                val innerPad = if (backgroundHex != null || accentBarLeftHex != null) 10f else 0f
                val safeIndent = indentPt.coerceIn(0f, contentWidth * 0.4f)
                val blockX = if (isRtl) marginStart else marginStart + safeIndent
                val blockWidth = (contentWidth - safeIndent).coerceAtLeast(80f)
                val availWidth = (blockWidth - innerPad * 2).toInt().coerceAtLeast(60)
                val layout = StaticLayout.Builder
                    .obtain(text, 0, text.length, textPaint, availWidth)
                    .setAlignment(layoutAlign)
                    .setTextDirection(dirHeuristic)
                    .setLineSpacing(1.5f, lineSpacingMult.coerceIn(1.0f, 3.0f))
                    .build()

                val neededHeight = layout.height + extraPadTop + extraPadBottom + innerPad * 2
                if (y + neededHeight > maxContentY && y > contentStartY + 10f) {
                    newPage()
                }

                val drawY = y + extraPadTop
                val targetOps = currentOps
                targetOps.add { canvas ->
                    if (backgroundHex != null) {
                        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = parseSafeColor(backgroundHex, if (isDarkPage) "#2A3544" else "#F4F1EA")
                        }
                        canvas.drawRoundRect(
                            RectF(blockX, drawY, blockX + blockWidth, drawY + layout.height + innerPad * 2),
                            6f, 6f, bgPaint
                        )
                    }
                    if (accentBarLeftHex != null) {
                        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = parseSafeColor(accentBarLeftHex, "#0F4C4A")
                        }
                        val barX = if (isRtl) blockX + blockWidth - 4f else blockX
                        canvas.drawRect(barX, drawY, barX + 4f, drawY + layout.height + innerPad * 2, barPaint)
                    }
                    canvas.save()
                    canvas.translate(blockX + innerPad, drawY + innerPad)
                    layout.draw(canvas)
                    canvas.restore()
                }

                y = drawY + layout.height + innerPad * 2 + extraPadBottom
            }

            // Document Title
            if (document.title.isNotBlank()) {
                drawWrappedText(
                    text = document.title,
                    sizePx = 22f,
                    colorInt = headingColor,
                    typeface = resolveTypeface("cairo", bold = true, italic = false),
                    alignment = DocAlignment.START,
                    direction = BlockDirection.AUTO,
                    extraPadTop = 2f,
                    extraPadBottom = 6f
                )
                val lineY = y
                currentOps.add { canvas ->
                    val rulePaint = Paint().apply {
                        color = Color.parseColor("#D08C1C")
                        strokeWidth = 1.6f
                    }
                    canvas.drawLine(marginStart, lineY, marginStart + contentWidth, lineY, rulePaint)
                }
                y += 14f
            }

            document.blocks.forEach { block ->
                when (block.type) {
                    BlockType.PAGE_BREAK -> {
                        newPage()
                    }
                    BlockType.TABLE -> {
                        if (block.tableRows.isEmpty()) return@forEach
                        val cols = block.tableRows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
                        val cellWidth = contentWidth / cols
                        block.tableRows.forEachIndexed { rIdx, row ->
                            val isHeader = rIdx == 0
                            val layouts = row.map { cell ->
                                val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                                    typeface = resolveTypeface(block.style.fontFamilyKey, bold = isHeader, italic = false)
                                    textSize = 10.5f
                                    color = parseSafeColor(defaultTextColorHex, "#1A2120")
                                }
                                StaticLayout.Builder
                                    .obtain(cell.text, 0, cell.text.length, tp, (cellWidth - 10f).toInt().coerceAtLeast(20))
                                    .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
                                    .build()
                            }
                            val rowHeight = (layouts.maxOfOrNull { it.height } ?: 14) + 12f
                            if (y + rowHeight > maxContentY && y > contentStartY + 10f) newPage()
                            val rowY = y
                            currentOps.add { canvas ->
                                val borderPaint = Paint().apply {
                                    color = if (isDarkPage) Color.parseColor("#475569") else Color.parseColor("#C9C3B8")
                                    style = Paint.Style.STROKE
                                    strokeWidth = 0.8f
                                }
                                val headerBg = Paint().apply {
                                    color = if (isDarkPage) Color.parseColor("#254A4A") else Color.parseColor("#E4EFEF")
                                }
                                row.forEachIndexed { cIdx, _ ->
                                    val x = marginStart + cIdx * cellWidth
                                    val rect = RectF(x, rowY, x + cellWidth, rowY + rowHeight)
                                    if (isHeader) canvas.drawRect(rect, headerBg)
                                    canvas.drawRect(rect, borderPaint)
                                    canvas.save()
                                    canvas.translate(x + 5f, rowY + 6f)
                                    layouts[cIdx].draw(canvas)
                                    canvas.restore()
                                }
                            }
                            y += rowHeight
                        }
                        y += 10f
                    }
                    BlockType.IMAGE -> {
                        val path = block.imagePath
                        if (!path.isNullOrBlank() && File(path).exists()) {
                            val bmp = BitmapFactory.decodeFile(path)
                            if (bmp != null) {
                                bitmapsToRecycle.add(bmp)
                                val scale = minOf(contentWidth / bmp.width.toFloat(), 320f / bmp.height.toFloat(), 1.5f)
                                val drawW = bmp.width * scale
                                val drawH = bmp.height * scale
                                if (y + drawH + 24f > maxContentY && y > contentStartY + 10f) newPage()
                                val left = marginStart + (contentWidth - drawW) / 2f
                                val drawY = y
                                currentOps.add { canvas ->
                                    canvas.drawBitmap(bmp, null, RectF(left, drawY, left + drawW, drawY + drawH), null)
                                }
                                y += drawH + 6f
                                if (block.imageCaption.isNotBlank()) {
                                    drawWrappedText(
                                        text = block.imageCaption,
                                        sizePx = 10f,
                                        colorInt = mutedColor,
                                        typeface = resolveTypeface(block.style.fontFamilyKey, false, true),
                                        alignment = DocAlignment.CENTER,
                                        direction = BlockDirection.AUTO,
                                        extraPadTop = 2f,
                                        extraPadBottom = 10f
                                    )
                                } else {
                                    y += 6f
                                }
                            }
                        }
                    }
                    else -> {
                        val displayText = when (block.type) {
                            BlockType.BULLET_LIST -> "• ${block.text}"
                            BlockType.NUMBERED_LIST -> "${block.listIndex}. ${block.text}"
                            BlockType.CHECKLIST -> "${if (block.isChecked) "☑" else "☐"} ${block.text}"
                            BlockType.LINK -> "${block.text}\n${block.linkUrl.orEmpty()}".trim()
                            else -> block.text
                        }
                        if (displayText.isBlank()) {
                            y += block.style.spaceAfterPt.coerceIn(4f, 18f)
                            return@forEach
                        }
                        val size = when (block.type) {
                            BlockType.HEADING_1 -> maxOf(block.style.fontSizeSp * 0.95f, 18f)
                            BlockType.HEADING_2 -> maxOf(block.style.fontSizeSp * 0.85f, 15f)
                            BlockType.HEADING_3 -> maxOf(block.style.fontSizeSp * 0.78f, 13.5f)
                            BlockType.CODE -> 10.5f
                            else -> (block.style.fontSizeSp * 0.74f).coerceIn(9f, 24f)
                        }
                        val fontKey = if (block.type == BlockType.CODE) "jetbrains_mono" else block.style.fontFamilyKey
                        val bold = block.style.bold || block.type == BlockType.HEADING_1 ||
                            block.type == BlockType.HEADING_2 || block.type == BlockType.HEADING_3
                        val italic = block.style.italic || block.type == BlockType.QUOTE
                        val blockHex = block.style.textColorHex
                        val effectiveHex = if (isDarkPage && blockHex.equals("#1A2120", ignoreCase = true)) {
                            defaultTextColorHex
                        } else blockHex
                        val color = when {
                            block.type == BlockType.HEADING_1 || block.type == BlockType.HEADING_2 -> headingColor
                            block.type == BlockType.LINK -> headingColor
                            else -> parseSafeColor(effectiveHex, defaultTextColorHex)
                        }
                        val bgHex = when {
                            block.type == BlockType.QUOTE -> if (isDarkPage) "#293545" else "#F4F1EA"
                            block.type == BlockType.CODE -> if (isDarkPage) "#16202C" else "#ECE9E1"
                            else -> block.style.highlightColorHex
                        }
                        val barHex = if (block.type == BlockType.QUOTE) "#D08C1C" else null
                        val indentPt = block.style.indentLevel.coerceIn(0, 4) * 18f
                        drawWrappedText(
                            text = displayText,
                            sizePx = size,
                            colorInt = color,
                            typeface = resolveTypeface(fontKey, bold, italic),
                            alignment = block.style.alignment,
                            direction = block.style.direction,
                            underline = block.style.underline || block.type == BlockType.LINK,
                            strike = block.style.strikethrough,
                            backgroundHex = bgHex,
                            accentBarLeftHex = barHex,
                            lineSpacingMult = block.style.lineSpacing,
                            indentPt = indentPt,
                            extraPadTop = if (block.type == BlockType.HEADING_1 || block.type == BlockType.HEADING_2) 8f else 2f,
                            extraPadBottom = block.style.spaceAfterPt.coerceIn(0f, 36f)
                        )
                    }
                }
            }

            val totalPages = pagesOps.size
            val bgColorInt = parseSafeColor(setup.pageColorHex, "#FFFFFF")
            val borderColorInt = parseSafeColor(setup.borderColorHex, "#0F4C4A")
            val watermarkText = setup.watermarkText.trim()
            val headerText = setup.headerText.trim()
            val footerText = setup.footerText.trim()

            pagesOps.forEachIndexed { idx, ops ->
                val pageNum = idx + 1
                val page = pdfDocument.startPage(
                    PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                )
                val canvas = page.canvas

                // 1. Page Background Color
                canvas.drawColor(bgColorInt)

                // 2. Page Border
                if (setup.borderStyle != PageBorderStyle.NONE) {
                    val inset = 14f
                    val outerRect = RectF(inset, inset, pageWidth - inset, pageHeight - inset)
                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = borderColorInt
                        style = Paint.Style.STROKE
                    }
                    when (setup.borderStyle) {
                        PageBorderStyle.THIN -> {
                            borderPaint.strokeWidth = 1.2f
                            canvas.drawRect(outerRect, borderPaint)
                        }
                        PageBorderStyle.THICK -> {
                            borderPaint.strokeWidth = 3.2f
                            canvas.drawRect(outerRect, borderPaint)
                        }
                        PageBorderStyle.DOUBLE -> {
                            borderPaint.strokeWidth = 1.2f
                            canvas.drawRect(outerRect, borderPaint)
                            canvas.drawRect(
                                RectF(inset + 4f, inset + 4f, pageWidth - inset - 4f, pageHeight - inset - 4f),
                                borderPaint
                            )
                        }
                        PageBorderStyle.NONE -> Unit
                    }
                }

                // 3. Watermark
                if (watermarkText.isNotEmpty()) {
                    val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (isDarkPage) Color.argb(32, 255, 255, 255) else Color.argb(26, 15, 76, 74)
                        textSize = (minOf(pageWidth, pageHeight) * 0.105f).coerceIn(32f, 68f)
                        textAlign = Paint.Align.CENTER
                        typeface = resolveTypeface("cairo", bold = true, italic = false)
                    }
                    canvas.save()
                    canvas.rotate(-35f, pageWidth / 2f, pageHeight / 2f)
                    canvas.drawText(watermarkText, pageWidth / 2f, pageHeight / 2f + 16f, wmPaint)
                    canvas.restore()
                }

                // 4. Header
                if (headerText.isNotEmpty()) {
                    val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = mutedColor
                        textSize = 9.5f
                        textAlign = Paint.Align.CENTER
                        typeface = resolveTypeface("ibm_plex_sans_arabic", bold = false, italic = false)
                    }
                    val headerY = (marginTop - 4f).coerceAtLeast(24f)
                    canvas.drawText(headerText, pageWidth / 2f, headerY, hPaint)
                    val linePaint = Paint().apply {
                        color = ruleColor
                        strokeWidth = 0.7f
                    }
                    canvas.drawLine(marginStart, headerY + 5f, marginStart + contentWidth, headerY + 5f, linePaint)
                }

                // 5. Content ops
                ops.forEach { op -> op(canvas) }

                // 6. Footer & Exact X / Y Page Number
                if (footerText.isNotEmpty() || setup.showPageNumbers) {
                    val lineY = (pageHeight - marginBottom + 2f).coerceAtMost(pageHeight - 28f)
                    val linePaint = Paint().apply {
                        color = ruleColor
                        strokeWidth = 0.7f
                    }
                    canvas.drawLine(marginStart, lineY, marginStart + contentWidth, lineY, linePaint)

                    val fPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = mutedColor
                        textSize = 9.5f
                        textAlign = Paint.Align.CENTER
                        typeface = resolveTypeface("ibm_plex_sans_arabic", bold = false, italic = false)
                    }
                    val label = buildString {
                        if (footerText.isNotEmpty()) append(footerText)
                        if (footerText.isNotEmpty() && setup.showPageNumbers) append("  •  ")
                        if (setup.showPageNumbers) append("$pageNum / $totalPages")
                    }
                    canvas.drawText(label, pageWidth / 2f, lineY + 14f, fPaint)
                }

                pdfDocument.finishPage(page)
            }

            pdfDocument.writeTo(outputStream)
            PdfResult.Success(totalPages)
        } catch (e: Exception) {
            PdfResult.Error(e.localizedMessage ?: "PDF export failed", e)
        } finally {
            bitmapsToRecycle.forEach { runCatching { if (!it.isRecycled) it.recycle() } }
            pdfDocument.close()
        }
    }

    private fun hasPdfHeader(file: File): Boolean {
        if (!file.exists() || !file.canRead() || file.length() < 5) return false
        return try {
            val header = ByteArray(5)
            file.inputStream().use { input ->
                val read = input.read(header)
                read == 5 && String(header, Charsets.US_ASCII) == "%PDF-"
            }
        } catch (_: Exception) {
            false
        }
    }

    fun getPageCount(pdfFile: File): Int {
        if (!hasPdfHeader(pdfFile)) return 0
        return try {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            }
        } catch (_: Exception) {
            0
        }
    }

    fun renderPageToBitmap(pdfFile: File, pageIndex: Int, targetWidthPx: Int = 1400): Bitmap? {
        if (!hasPdfHeader(pdfFile)) return null
        return try {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (pageIndex < 0 || pageIndex >= renderer.pageCount) return null
                    renderer.openPage(pageIndex).use { page ->
                        val scale = targetWidthPx.toFloat() / page.width.coerceAtLeast(1).toFloat()
                        val w = targetWidthPx.coerceIn(400, 2200)
                        val h = (page.height * scale).toInt().coerceIn(400, 3200)
                        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun printPdfFile(
        context: Context,
        pdfFile: File,
        jobName: String,
        pageSetup: PageSetup = PageSetup()
    ): PdfResult<Unit> {
        return try {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                ?: return PdfResult.Error("Print service unavailable on this device")
            val adapter = object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes?,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback?,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onLayoutCancelled()
                        return
                    }
                    val pageCount = getPageCount(pdfFile).coerceAtLeast(1)
                    val info = PrintDocumentInfo.Builder(pdfFile.name)
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(pageCount)
                        .build()
                    callback?.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor?,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback?
                ) {
                    if (destination == null) {
                        callback?.onWriteFailed("Null destination")
                        return
                    }
                    try {
                        pdfFile.inputStream().use { input ->
                            FileOutputStream(destination.fileDescriptor).use { output ->
                                input.copyTo(output)
                            }
                        }
                        callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback?.onWriteFailed(e.localizedMessage)
                    }
                }
            }
            val baseMedia = when (pageSetup.sizePreset) {
                PageSizePreset.LETTER -> PrintAttributes.MediaSize.NA_LETTER
                PageSizePreset.LEGAL -> PrintAttributes.MediaSize.NA_LEGAL
                PageSizePreset.A5 -> PrintAttributes.MediaSize.ISO_A5
                PageSizePreset.A4 -> PrintAttributes.MediaSize.ISO_A4
            }
            val mediaSize = if (pageSetup.orientation == PageOrientation.LANDSCAPE) {
                baseMedia.asLandscape()
            } else {
                baseMedia.asPortrait()
            }
            val printAttrs = PrintAttributes.Builder()
                .setMediaSize(mediaSize)
                .build()
            printManager.print(jobName.ifBlank { "Document" }, adapter, printAttrs)
            PdfResult.Success(Unit)
        } catch (e: Exception) {
            PdfResult.Error(e.localizedMessage ?: "Print failed", e)
        }
    }

    private fun parseSafeColor(hex: String?, fallback: String): Int = try {
        Color.parseColor(if (hex.isNullOrBlank()) fallback else if (hex.startsWith("#")) hex else "#$hex")
    } catch (_: Exception) {
        Color.parseColor(fallback)
    }
}
