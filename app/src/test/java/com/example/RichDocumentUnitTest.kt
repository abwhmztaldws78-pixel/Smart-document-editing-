package com.example

import com.example.core.AppColorPalette
import com.example.core.ArabicStrings
import com.example.core.EnglishStrings
import com.example.data.engine.FileExportHelper
import com.example.data.model.BlockType
import com.example.data.model.DocBlock
import com.example.data.model.DocumentSearchUtils
import com.example.ui.theme.accentColor
import com.example.ui.theme.swatchColor
import com.example.data.model.PageBorderStyle
import com.example.data.model.PageEstimator
import com.example.data.model.PageMarginsPreset
import com.example.data.model.PageOrientation
import com.example.data.model.PageSetup
import com.example.data.model.PageSizePreset
import com.example.data.model.RichDocumentData
import com.example.data.model.TableCellData
import com.example.data.model.TextStyleSpec
import com.example.data.model.UndoRedoStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RichDocumentUnitTest {

    @Test
    fun `word count and preview handle Arabic and tables`() {
        val doc = RichDocumentData(
            title = "تقرير المشروع",
            blocks = listOf(
                DocBlock(type = BlockType.PARAGRAPH, text = "هذا نص تجريبي باللغة العربية"),
                DocBlock(
                    type = BlockType.TABLE,
                    tableRows = listOf(
                        listOf(TableCellData("البند"), TableCellData("الحالة")),
                        listOf(TableCellData("المحرر"), TableCellData("مكتمل"))
                    )
                )
            )
        )
        assertEquals(11, doc.wordCount())
        assertTrue(doc.previewSnippet().contains("تجريبي"))
        assertTrue(doc.plainText().contains("تقرير المشروع"))
    }

    @Test
    fun `undo redo stack preserves immutable history and capacity`() {
        val stack = UndoRedoStack<String>(maxCapacity = 3)
        assertFalse(stack.canUndo)
        assertFalse(stack.canRedo)

        stack.pushState("v1")
        stack.pushState("v2")
        stack.pushState("v3")
        stack.pushState("v4") // drops v1

        assertTrue(stack.canUndo)
        assertEquals("v4", stack.undo("v5"))
        assertTrue(stack.canRedo)
        assertEquals("v5", stack.redo("v4"))

        assertEquals("v4", stack.undo("v5"))
        assertEquals("v3", stack.undo("v4"))
        assertEquals("v2", stack.undo("v3"))
        assertNull(stack.undo("v2"))
    }

    @Test
    fun `search and replace work across paragraphs and tables`() {
        val blocks = listOf(
            DocBlock(id = "b1", text = "مرحبا بالعالم. مرحبا بالجميع."),
            DocBlock(
                id = "b2",
                type = BlockType.TABLE,
                tableRows = listOf(listOf(TableCellData("مرحبا من الجدول")))
            )
        )
        val matches = DocumentSearchUtils.findMatches(blocks, "مرحبا")
        assertEquals(3, matches.size)
        assertTrue(matches.last().isTableCell)

        val (replaced, count) = DocumentSearchUtils.replaceAll(blocks, "مرحبا", "أهلاً")
        assertEquals(3, count)
        assertEquals("أهلاً بالعالم. أهلاً بالجميع.", replaced[0].text)
        assertEquals("أهلاً من الجدول", replaced[1].tableRows[0][0].text)
    }

    @Test
    fun `replace single updates only targeted occurrence`() {
        val blocks = listOf(DocBlock(id = "b1", text = "alpha beta alpha"))
        val matches = DocumentSearchUtils.findMatches(blocks, "alpha")
        assertEquals(2, matches.size)
        val updated = DocumentSearchUtils.replaceSingle(blocks, matches[1], "gamma")
        assertEquals("alpha beta gamma", updated[0].text)
    }

    @Test
    fun `renumber lists resets across non-numbered blocks`() {
        val blocks = listOf(
            DocBlock(type = BlockType.NUMBERED_LIST, text = "One", listIndex = 9),
            DocBlock(type = BlockType.NUMBERED_LIST, text = "Two", listIndex = 9),
            DocBlock(type = BlockType.PARAGRAPH, text = "Break"),
            DocBlock(type = BlockType.NUMBERED_LIST, text = "Again One", listIndex = 5)
        )
        val renumbered = DocumentSearchUtils.renumberLists(blocks)
        assertEquals(1, renumbered[0].listIndex)
        assertEquals(2, renumbered[1].listIndex)
        assertEquals(1, renumbered[3].listIndex)
    }

    @Test
    fun `url validation and Arabic detection`() {
        assertTrue(DocumentSearchUtils.isValidUrl("https://example.com"))
        assertTrue(DocumentSearchUtils.isValidUrl("http://example.org/doc"))
        assertFalse(DocumentSearchUtils.isValidUrl("javascript:alert(1)"))
        assertFalse(DocumentSearchUtils.isValidUrl("not-a-url"))

        assertTrue(DocumentSearchUtils.detectsArabic("بسم الله"))
        assertFalse(DocumentSearchUtils.detectsArabic("Smart Document Editor"))
    }

    @Test
    fun `sanitizeFileName strips dangerous path characters`() {
        assertEquals("report_2026_final", FileExportHelper.sanitizeFileName("../report:2026*final?"))
        assertEquals("document", FileExportHelper.sanitizeFileName("   ///   "))
    }

    @Test
    fun `page estimator respects page size orientation margins and page breaks`() {
        val longParagraph = "Smart document editor line text for pagination test. ".repeat(40)
        val blocks = listOf(DocBlock(type = BlockType.PARAGRAPH, text = longParagraph))

        val a4Portrait = PageSetup(sizePreset = PageSizePreset.A4, orientation = PageOrientation.PORTRAIT)
        val a5Portrait = PageSetup(sizePreset = PageSizePreset.A5, orientation = PageOrientation.PORTRAIT)
        val wideMargins = a4Portrait.copy(marginsPreset = PageMarginsPreset.WIDE)
        val narrowMargins = a4Portrait.copy(marginsPreset = PageMarginsPreset.NARROW)

        val a4Pages = PageEstimator.estimatePageCount("Title", blocks, a4Portrait)
        val a5Pages = PageEstimator.estimatePageCount("Title", blocks, a5Portrait)
        val widePages = PageEstimator.estimatePageCount("Title", blocks, wideMargins)
        val narrowPages = PageEstimator.estimatePageCount("Title", blocks, narrowMargins)

        assertTrue(a5Pages >= a4Pages)
        assertTrue(widePages >= narrowPages)

        val withBreak = listOf(
            DocBlock(type = BlockType.PARAGRAPH, text = "Page 1"),
            DocBlock(type = BlockType.PAGE_BREAK),
            DocBlock(type = BlockType.PARAGRAPH, text = "Page 2"),
            DocBlock(type = BlockType.PAGE_BREAK),
            DocBlock(type = BlockType.PARAGRAPH, text = "Page 3")
        )
        assertEquals(3, PageEstimator.estimatePageCount("Title", withBreak, a4Portrait))
        assertEquals(1, RichDocumentData("1", "Title", listOf(DocBlock(type = BlockType.PAGE_BREAK))).wordCount())
    }

    @Test
    fun `page setup detects dark page colors and computes landscape dimensions`() {
        val dark = PageSetup(pageColorHex = "#1E293B", borderStyle = PageBorderStyle.DOUBLE)
        val light = PageSetup(pageColorHex = "#FAF7F0")
        assertTrue(dark.isDarkPageColor())
        assertFalse(light.isDarkPageColor())

        val landscape = PageSetup(sizePreset = PageSizePreset.LETTER, orientation = PageOrientation.LANDSCAPE)
        assertTrue(landscape.effectiveWidthMm > landscape.effectiveHeightMm)
        assertTrue(landscape.widthTwips() > landscape.heightTwips())
    }

    @Test
    fun `app color palettes resolve cleanly with distinct swatches and labels`() {
        assertEquals(AppColorPalette.EMERALD, AppColorPalette.fromKey(null))
        assertEquals(AppColorPalette.EMERALD, AppColorPalette.fromKey("unknown"))
        AppColorPalette.entries.forEach { palette ->
            assertEquals(palette, AppColorPalette.fromKey(palette.key))
        }
        assertEquals(
            AppColorPalette.entries.size,
            AppColorPalette.entries.map { it.swatchColor() }.distinct().size
        )
        assertEquals(
            AppColorPalette.entries.size,
            AppColorPalette.entries.map { it.accentColor() }.distinct().size
        )
        listOf(ArabicStrings, EnglishStrings).forEach { s ->
            assertTrue(s.appColorPaletteLabel.isNotBlank())
            assertTrue(s.paletteEmerald.isNotBlank())
            assertTrue(s.paletteBlue.isNotBlank())
            assertTrue(s.paletteBurgundy.isNotBlank())
            assertTrue(s.palettePurple.isNotBlank())
            assertTrue(s.paletteForest.isNotBlank())
            assertTrue(s.paletteObsidian.isNotBlank())
        }
    }
}
