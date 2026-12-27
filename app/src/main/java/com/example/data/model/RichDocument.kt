package com.example.data.model

import com.squareup.moshi.JsonClass
import java.util.UUID
import kotlin.math.ceil

enum class BlockType {
    PARAGRAPH,
    HEADING_1,
    HEADING_2,
    HEADING_3,
    QUOTE,
    CODE,
    BULLET_LIST,
    NUMBERED_LIST,
    CHECKLIST,
    TABLE,
    IMAGE,
    LINK,
    PAGE_BREAK
}

enum class DocAlignment {
    START, CENTER, END, JUSTIFY
}

enum class BlockDirection {
    AUTO, RTL, LTR
}

enum class PageSizePreset(
    val widthMm: Float,
    val heightMm: Float,
    val labelEn: String,
    val labelAr: String
) {
    A4(210f, 297f, "A4 (210×297 mm)", "A4 (210×297 مم)"),
    LETTER(215.9f, 279.4f, "Letter (8.5×11 in)", "Letter (8.5×11 بوصة)"),
    LEGAL(215.9f, 355.6f, "Legal (8.5×14 in)", "Legal (8.5×14 بوصة)"),
    A5(148f, 210f, "A5 (148×210 mm)", "A5 (148×210 مم)")
}

enum class PageOrientation {
    PORTRAIT, LANDSCAPE
}

enum class PageMarginsPreset(
    val topMm: Float,
    val bottomMm: Float,
    val startMm: Float,
    val endMm: Float
) {
    NORMAL(25.4f, 25.4f, 25.4f, 25.4f),
    NARROW(12.7f, 12.7f, 12.7f, 12.7f),
    MODERATE(25.4f, 25.4f, 19.05f, 19.05f),
    WIDE(25.4f, 25.4f, 50.8f, 50.8f),
    CUSTOM(25.4f, 25.4f, 25.4f, 25.4f)
}

enum class PageBorderStyle {
    NONE, THIN, DOUBLE, THICK
}

@JsonClass(generateAdapter = true)
data class PageSetup(
    val sizePreset: PageSizePreset = PageSizePreset.A4,
    val orientation: PageOrientation = PageOrientation.PORTRAIT,
    val marginsPreset: PageMarginsPreset = PageMarginsPreset.NORMAL,
    val marginTopMm: Float = 25.4f,
    val marginBottomMm: Float = 25.4f,
    val marginStartMm: Float = 25.4f,
    val marginEndMm: Float = 25.4f,
    val pageColorHex: String = "#FFFFFF",
    val borderStyle: PageBorderStyle = PageBorderStyle.NONE,
    val borderColorHex: String = "#0F4C4A",
    val headerText: String = "",
    val footerText: String = "",
    val showPageNumbers: Boolean = true,
    val watermarkText: String = ""
) {
    val effectiveWidthMm: Float
        get() = if (orientation == PageOrientation.LANDSCAPE) sizePreset.heightMm else sizePreset.widthMm

    val effectiveHeightMm: Float
        get() = if (orientation == PageOrientation.LANDSCAPE) sizePreset.widthMm else sizePreset.heightMm

    val effectiveMarginTopMm: Float
        get() = if (marginsPreset == PageMarginsPreset.CUSTOM) marginTopMm.coerceIn(5f, 60f) else marginsPreset.topMm

    val effectiveMarginBottomMm: Float
        get() = if (marginsPreset == PageMarginsPreset.CUSTOM) marginBottomMm.coerceIn(5f, 60f) else marginsPreset.bottomMm

    val effectiveMarginStartMm: Float
        get() = if (marginsPreset == PageMarginsPreset.CUSTOM) marginStartMm.coerceIn(5f, 65f) else marginsPreset.startMm

    val effectiveMarginEndMm: Float
        get() = if (marginsPreset == PageMarginsPreset.CUSTOM) marginEndMm.coerceIn(5f, 65f) else marginsPreset.endMm

    fun widthPt(): Float = mmToPt(effectiveWidthMm)
    fun heightPt(): Float = mmToPt(effectiveHeightMm)
    fun marginTopPt(): Float = mmToPt(effectiveMarginTopMm)
    fun marginBottomPt(): Float = mmToPt(effectiveMarginBottomMm)
    fun marginStartPt(): Float = mmToPt(effectiveMarginStartMm)
    fun marginEndPt(): Float = mmToPt(effectiveMarginEndMm)

    fun widthTwips(): Int = mmToTwips(effectiveWidthMm)
    fun heightTwips(): Int = mmToTwips(effectiveHeightMm)
    fun marginTopTwips(): Int = mmToTwips(effectiveMarginTopMm)
    fun marginBottomTwips(): Int = mmToTwips(effectiveMarginBottomMm)
    fun marginStartTwips(): Int = mmToTwips(effectiveMarginStartMm)
    fun marginEndTwips(): Int = mmToTwips(effectiveMarginEndMm)

    fun isDarkPageColor(): Boolean {
        val hex = pageColorHex.removePrefix("#")
        if (hex.length != 6) return false
        return try {
            val r = hex.substring(0, 2).toInt(16)
            val g = hex.substring(2, 4).toInt(16)
            val b = hex.substring(4, 6).toInt(16)
            (0.299 * r + 0.587 * g + 0.114 * b) < 130
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        const val MM_TO_PT = 72f / 25.4f
        const val MM_TO_TWIPS = 1440f / 25.4f

        fun mmToPt(mm: Float): Float = mm * MM_TO_PT
        fun mmToTwips(mm: Float): Int = (mm * MM_TO_TWIPS).toInt()
        fun twipsToMm(twips: Int): Float = (twips / MM_TO_TWIPS).coerceIn(5f, 65f)
    }
}

@JsonClass(generateAdapter = true)
data class TextStyleSpec(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val fontFamilyKey: String = "ibm_plex_sans_arabic",
    val fontSizeSp: Float = 16f,
    val textColorHex: String = "#1A2120",
    val highlightColorHex: String? = null,
    val alignment: DocAlignment = DocAlignment.START,
    val direction: BlockDirection = BlockDirection.AUTO,
    val lineSpacing: Float = 1.15f,
    val spaceAfterPt: Float = 6f,
    val indentLevel: Int = 0
)

@JsonClass(generateAdapter = true)
data class TableCellData(
    val text: String = ""
)

@JsonClass(generateAdapter = true)
data class DocBlock(
    val id: String = UUID.randomUUID().toString(),
    val type: BlockType = BlockType.PARAGRAPH,
    val text: String = "",
    val style: TextStyleSpec = TextStyleSpec(),
    val isChecked: Boolean = false,
    val listIndex: Int = 1,
    val linkUrl: String? = null,
    val imagePath: String? = null,
    val imageCaption: String = "",
    val tableRows: List<List<TableCellData>> = emptyList()
)

data class RichDocumentData(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val blocks: List<DocBlock> = listOf(DocBlock()),
    val pageSetup: PageSetup = PageSetup()
) {
    fun plainText(): String = buildString {
        if (title.isNotBlank()) {
            append(title.trim())
            append("\n\n")
        }
        blocks.forEachIndexed { idx, block ->
            val chunk = when (block.type) {
                BlockType.TABLE -> block.tableRows.joinToString("\n") { row ->
                    row.joinToString(" | ") { it.text }
                }
                BlockType.LINK -> "${block.text} (${block.linkUrl.orEmpty()})".trim()
                BlockType.IMAGE -> block.imageCaption.ifBlank { "[Image]" }
                BlockType.BULLET_LIST -> "• ${block.text}"
                BlockType.NUMBERED_LIST -> "${block.listIndex}. ${block.text}"
                BlockType.CHECKLIST -> "${if (block.isChecked) "[x]" else "[ ]"} ${block.text}"
                BlockType.PAGE_BREAK -> "———"
                else -> block.text
            }
            append(chunk)
            if (idx < blocks.lastIndex) append("\n")
        }
    }

    fun wordCount(): Int {
        val text = buildString {
            append(title)
            append(' ')
            blocks.forEach { block ->
                if (block.type == BlockType.PAGE_BREAK) return@forEach
                append(block.text).append(' ')
                if (block.type == BlockType.TABLE) {
                    block.tableRows.forEach { row ->
                        row.forEach { cell -> append(cell.text).append(' ') }
                    }
                }
                if (block.imageCaption.isNotBlank()) append(block.imageCaption).append(' ')
            }
        }
        return text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    fun charCount(): Int = blocks.sumOf { block ->
        if (block.type == BlockType.PAGE_BREAK) 0
        else block.text.length + block.tableRows.sumOf { row -> row.sumOf { it.text.length } }
    }

    fun estimatedPageCount(): Int = PageEstimator.estimatePageCount(title, blocks, pageSetup)

    fun previewSnippet(maxChars: Int = 140): String {
        val snippet = blocks.asSequence()
            .filter { it.type != BlockType.PAGE_BREAK }
            .mapNotNull { block ->
                when (block.type) {
                    BlockType.IMAGE -> block.imageCaption.takeIf { it.isNotBlank() }
                    BlockType.TABLE -> block.tableRows.firstOrNull()
                        ?.joinToString(" · ") { it.text }
                        ?.takeIf { it.isNotBlank() }
                    else -> block.text.trim().takeIf { it.isNotBlank() }
                }
            }
            .joinToString(" ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return if (snippet.length > maxChars) snippet.take(maxChars) + "…" else snippet
    }
}

/**
 * Computes realistic pagination counts respecting page size, orientation, margins,
 * line spacing, paragraph spacing, tables, images, and explicit manual PAGE_BREAK blocks.
 */
object PageEstimator {
    fun estimatePageCount(
        title: String,
        blocks: List<DocBlock>,
        pageSetup: PageSetup
    ): Int {
        val headerOverhead = if (pageSetup.headerText.isNotBlank()) 20f else 0f
        val footerOverhead = if (pageSetup.footerText.isNotBlank() || pageSetup.showPageNumbers) 24f else 0f
        val usableHeightPt = (pageSetup.heightPt() - pageSetup.marginTopPt() - pageSetup.marginBottomPt() - headerOverhead - footerOverhead)
            .coerceAtLeast(120f)
        val usableWidthPt = (pageSetup.widthPt() - pageSetup.marginStartPt() - pageSetup.marginEndPt())
            .coerceAtLeast(120f)

        var pages = 1
        var usedHeight = if (title.isNotBlank()) 44f else 0f

        blocks.forEach { block ->
            if (block.type == BlockType.PAGE_BREAK) {
                pages += 1
                usedHeight = 0f
                return@forEach
            }
            val blockHeight = estimateBlockHeightPt(block, usableWidthPt)
            if (usedHeight + blockHeight > usableHeightPt && usedHeight > 0f) {
                pages += 1
                usedHeight = blockHeight
            } else {
                usedHeight += blockHeight
            }
            while (usedHeight > usableHeightPt) {
                pages += 1
                usedHeight -= usableHeightPt
            }
        }
        return pages.coerceAtLeast(1)
    }

    private fun estimateBlockHeightPt(block: DocBlock, usableWidthPt: Float): Float {
        return when (block.type) {
            BlockType.PAGE_BREAK -> 0f
            BlockType.IMAGE -> if (block.imageCaption.isNotBlank()) 240f else 210f
            BlockType.TABLE -> (block.tableRows.size.coerceAtLeast(1) * 28f) + 14f
            else -> {
                val fontSizePt = when (block.type) {
                    BlockType.HEADING_1 -> maxOf(block.style.fontSizeSp * 0.95f, 18f)
                    BlockType.HEADING_2 -> maxOf(block.style.fontSizeSp * 0.85f, 15f)
                    BlockType.HEADING_3 -> maxOf(block.style.fontSizeSp * 0.78f, 13.5f)
                    BlockType.CODE -> 10.5f
                    else -> (block.style.fontSizeSp * 0.74f).coerceIn(9f, 24f)
                }
                val indentPt = (block.style.indentLevel.coerceIn(0, 4) * 18f)
                val availW = (usableWidthPt - indentPt).coerceAtLeast(80f)
                val avgCharW = (fontSizePt * 0.54f).coerceAtLeast(4f)
                val charsPerLine = (availW / avgCharW).toInt().coerceAtLeast(10)
                val explicitLines = block.text.split("\n")
                val totalLines = explicitLines.sumOf { line ->
                    if (line.isEmpty()) 1 else ceil(line.length.toFloat() / charsPerLine).toInt()
                }.coerceAtLeast(1)
                val lineHeightPt = fontSizePt * block.style.lineSpacing.coerceIn(1.0f, 3.0f) * 1.12f
                val extraAfter = block.style.spaceAfterPt.coerceIn(0f, 36f) +
                    if (block.type == BlockType.HEADING_1 || block.type == BlockType.HEADING_2) 10f else 4f
                totalLines * lineHeightPt + extraAfter
            }
        }
    }
}

data class SearchMatch(
    val blockId: String,
    val startIndex: Int,
    val endIndex: Int,
    val isTableCell: Boolean = false,
    val rowIndex: Int = -1,
    val colIndex: Int = -1
)

object DocumentSearchUtils {
    fun findMatches(blocks: List<DocBlock>, query: String, ignoreCase: Boolean = true): List<SearchMatch> {
        if (query.isBlank()) return emptyList()
        val results = mutableListOf<SearchMatch>()
        blocks.forEach { block ->
            if (block.type == BlockType.PAGE_BREAK) return@forEach
            if (block.type == BlockType.TABLE) {
                block.tableRows.forEachIndexed { r, row ->
                    row.forEachIndexed { c, cell ->
                        var idx = cell.text.indexOf(query, 0, ignoreCase)
                        while (idx >= 0) {
                            results.add(
                                SearchMatch(
                                    blockId = block.id,
                                    startIndex = idx,
                                    endIndex = idx + query.length,
                                    isTableCell = true,
                                    rowIndex = r,
                                    colIndex = c
                                )
                            )
                            idx = cell.text.indexOf(query, idx + query.length.coerceAtLeast(1), ignoreCase)
                        }
                    }
                }
            } else {
                var idx = block.text.indexOf(query, 0, ignoreCase)
                while (idx >= 0) {
                    results.add(
                        SearchMatch(
                            blockId = block.id,
                            startIndex = idx,
                            endIndex = idx + query.length
                        )
                    )
                    idx = block.text.indexOf(query, idx + query.length.coerceAtLeast(1), ignoreCase)
                }
            }
        }
        return results
    }

    fun replaceAll(
        blocks: List<DocBlock>,
        query: String,
        replacement: String,
        ignoreCase: Boolean = true
    ): Pair<List<DocBlock>, Int> {
        if (query.isBlank()) return blocks to 0
        var count = 0
        val regex = Regex(Regex.escape(query), if (ignoreCase) setOf(RegexOption.IGNORE_CASE) else emptySet())
        val updated = blocks.map { block ->
            if (block.type == BlockType.PAGE_BREAK) {
                block
            } else if (block.type == BlockType.TABLE) {
                val newRows = block.tableRows.map { row ->
                    row.map { cell ->
                        val local = regex.findAll(cell.text).count()
                        if (local > 0) {
                            count += local
                            cell.copy(text = regex.replace(cell.text, Regex.escapeReplacement(replacement)))
                        } else cell
                    }
                }
                block.copy(tableRows = newRows)
            } else {
                val local = regex.findAll(block.text).count()
                if (local > 0) {
                    count += local
                    block.copy(text = regex.replace(block.text, Regex.escapeReplacement(replacement)))
                } else block
            }
        }
        return updated to count
    }

    fun replaceSingle(
        blocks: List<DocBlock>,
        match: SearchMatch,
        replacement: String
    ): List<DocBlock> = blocks.map { block ->
        if (block.id != match.blockId) return@map block
        if (match.isTableCell) {
            val newRows = block.tableRows.mapIndexed { r, row ->
                if (r != match.rowIndex) row
                else row.mapIndexed { c, cell ->
                    if (c != match.colIndex || match.endIndex > cell.text.length) cell
                    else cell.copy(text = cell.text.replaceRange(match.startIndex, match.endIndex, replacement))
                }
            }
            block.copy(tableRows = newRows)
        } else {
            if (match.endIndex > block.text.length) block
            else block.copy(text = block.text.replaceRange(match.startIndex, match.endIndex, replacement))
        }
    }

    fun defaultTable(rows: Int = 3, cols: Int = 3): List<List<TableCellData>> =
        List(rows) { List(cols) { TableCellData("") } }

    fun renumberLists(blocks: List<DocBlock>): List<DocBlock> {
        var counter = 0
        return blocks.map { block ->
            if (block.type == BlockType.NUMBERED_LIST) {
                counter++
                block.copy(listIndex = counter)
            } else {
                counter = 0
                block
            }
        }
    }

    fun isValidUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
    }

    fun detectsArabic(text: String): Boolean =
        text.any { ch -> ch in '\u0600'..'\u06FF' || ch in '\u0750'..'\u077F' || ch in '\u08A0'..'\u08FF' }
}

/**
 * Immutable snapshot undo/redo stack for the rich editor.
 */
class UndoRedoStack<T>(private val maxCapacity: Int = 50) {
    private val undoStack = ArrayDeque<T>()
    private val redoStack = ArrayDeque<T>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun pushState(previousState: T) {
        if (undoStack.lastOrNull() == previousState) return
        undoStack.addLast(previousState)
        if (undoStack.size > maxCapacity) undoStack.removeFirst()
        redoStack.clear()
    }

    fun undo(currentState: T): T? {
        if (undoStack.isEmpty()) return null
        val prev = undoStack.removeLast()
        redoStack.addLast(currentState)
        return prev
    }

    fun redo(currentState: T): T? {
        if (redoStack.isEmpty()) return null
        val next = redoStack.removeLast()
        undoStack.addLast(currentState)
        return next
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }
}
