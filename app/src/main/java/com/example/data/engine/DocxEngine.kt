package com.example.data.engine

import android.graphics.BitmapFactory
import com.example.data.model.BlockDirection
import com.example.data.model.BlockType
import com.example.data.model.DocAlignment
import com.example.data.model.DocBlock
import com.example.data.model.DocumentSearchUtils
import com.example.data.model.PageBorderStyle
import com.example.data.model.PageMarginsPreset
import com.example.data.model.PageOrientation
import com.example.data.model.PageSetup
import com.example.data.model.PageSizePreset
import com.example.data.model.RichDocumentData
import com.example.data.model.TableCellData
import com.example.data.model.TextStyleSpec
import com.example.ui.theme.EditorFontOption
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

sealed class DocxResult<out T> {
    data class Success<T>(val data: T) : DocxResult<T>()
    data class Error(val message: String, val cause: Throwable? = null) : DocxResult<Nothing>()
}

/**
 * Real OOXML (.docx) importer & exporter built on standard java.util.zip and XmlPullParser.
 * Supports paragraphs, headings (H1-H3), quotes, code, RTL/LTR bidi, alignment, font family/size,
 * bold/italic/underline/strikethrough, colors, shading, lists, tables, hyperlinks, inline images,
 * page size, orientation, margins, page background color, page borders, headers, footers, page numbers,
 * manual page breaks, line/paragraph spacing, and indentation.
 */
object DocxEngine {

    private const val MAX_ENTRY_BYTES = 25 * 1024 * 1024 // 25 MB safety limit (zip-bomb guard)
    private const val MAX_TOTAL_BYTES = 60 * 1024 * 1024 // 60 MB total uncompressed limit

    private data class EmbeddedMedia(
        val rId: String,
        val zipPath: String,
        val contentType: String,
        val file: File,
        val widthEmu: Long,
        val heightEmu: Long,
        val docPrId: Int
    )

    private data class HyperlinkRel(
        val rId: String,
        val url: String
    )

    fun exportToStream(document: RichDocumentData, outputStream: OutputStream): DocxResult<Unit> {
        return try {
            val mediaItems = mutableListOf<EmbeddedMedia>()
            val hyperlinkRels = mutableListOf<HyperlinkRel>()
            var relCounter = 1
            var docPrId = 1

            val mediaByBlockId = mutableMapOf<String, EmbeddedMedia>()
            val linkByBlockId = mutableMapOf<String, HyperlinkRel>()

            document.blocks.forEach { block ->
                if (block.type == BlockType.IMAGE && !block.imagePath.isNullOrBlank()) {
                    val imgFile = File(block.imagePath)
                    if (imgFile.exists() && imgFile.canRead() && imgFile.length() > 0) {
                        val ext = imgFile.extension.lowercase().let {
                            if (it == "png" || it == "jpg" || it == "jpeg" || it == "webp") it else "png"
                        }
                        val contentType = when (ext) {
                            "jpg", "jpeg" -> "image/jpeg"
                            "webp" -> "image/webp"
                            else -> "image/png"
                        }
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(imgFile.absolutePath, bounds)
                        val pxW = bounds.outWidth.coerceAtLeast(320)
                        val pxH = bounds.outHeight.coerceAtLeast(240)
                        // Fit within 5.5 inches wide (~5,029,200 EMU)
                        val maxWidthEmu = 5_029_200L
                        val widthEmu = maxWidthEmu
                        val heightEmu = (maxWidthEmu.toDouble() * pxH.toDouble() / pxW.toDouble()).toLong()
                            .coerceIn(600_000L, 6_500_000L)
                        val rId = "rId${++relCounter}"
                        val zipPath = "word/media/image${mediaItems.size + 1}.$ext"
                        val media = EmbeddedMedia(
                            rId = rId,
                            zipPath = zipPath,
                            contentType = contentType,
                            file = imgFile,
                            widthEmu = widthEmu,
                            heightEmu = heightEmu,
                            docPrId = docPrId++
                        )
                        mediaItems.add(media)
                        mediaByBlockId[block.id] = media
                    }
                } else if (block.type == BlockType.LINK && !block.linkUrl.isNullOrBlank()) {
                    val url = block.linkUrl.trim()
                    if (DocumentSearchUtils.isValidUrl(url)) {
                        val rel = HyperlinkRel(rId = "rId${++relCounter}", url = url)
                        hyperlinkRels.add(rel)
                        linkByBlockId[block.id] = rel
                    }
                }
            }

            val setup = document.pageSetup
            val hasBackground = !normalizeHex(setup.pageColorHex, "FFFFFF").equals("FFFFFF", ignoreCase = true)
            val hasHeader = setup.headerText.isNotBlank()
            val hasFooter = setup.footerText.isNotBlank() || setup.showPageNumbers
            val headerRId = if (hasHeader) "rId${++relCounter}" else null
            val footerRId = if (hasFooter) "rId${++relCounter}" else null
            val settingsRId = if (hasBackground) "rId${++relCounter}" else null

            val documentXml = buildDocumentXml(document, mediaByBlockId, linkByBlockId, headerRId, footerRId)
            val contentTypesXml = buildContentTypesXml(mediaItems, hasHeader, hasFooter, hasBackground)
            val rootRelsXml = buildRootRelsXml()
            val docRelsXml = buildDocumentRelsXml(mediaItems, hyperlinkRels, headerRId, footerRId, settingsRId)
            val stylesXml = buildStylesXml()

            ZipOutputStream(outputStream).use { zos ->
                writeZipText(zos, "[Content_Types].xml", contentTypesXml)
                writeZipText(zos, "_rels/.rels", rootRelsXml)
                writeZipText(zos, "word/_rels/document.xml.rels", docRelsXml)
                writeZipText(zos, "word/styles.xml", stylesXml)
                if (hasBackground) {
                    writeZipText(zos, "word/settings.xml", buildSettingsXml())
                }
                if (hasHeader) {
                    writeZipText(zos, "word/header1.xml", buildHeaderXml(setup.headerText))
                }
                if (hasFooter) {
                    writeZipText(zos, "word/footer1.xml", buildFooterXml(setup.footerText, setup.showPageNumbers))
                }
                writeZipText(zos, "word/document.xml", documentXml)

                mediaItems.forEach { media ->
                    zos.putNextEntry(ZipEntry(media.zipPath))
                    media.file.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
            DocxResult.Success(Unit)
        } catch (e: Exception) {
            DocxResult.Error(e.localizedMessage ?: "DOCX export failed", e)
        }
    }

    private fun writeZipText(zos: ZipOutputStream, entryName: String, content: String) {
        zos.putNextEntry(ZipEntry(entryName))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun buildContentTypesXml(
        mediaItems: List<EmbeddedMedia>,
        hasHeader: Boolean,
        hasFooter: Boolean,
        hasSettings: Boolean
    ): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        val addedExts = mutableSetOf<String>()
        mediaItems.forEach { item ->
            val ext = item.zipPath.substringAfterLast('.')
            if (addedExts.add(ext)) {
                append("""<Default Extension="$ext" ContentType="${item.contentType}"/>""")
            }
        }
        append("""<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>""")
        append("""<Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>""")
        if (hasSettings) {
            append("""<Override PartName="/word/settings.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.settings+xml"/>""")
        }
        if (hasHeader) {
            append("""<Override PartName="/word/header1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml"/>""")
        }
        if (hasFooter) {
            append("""<Override PartName="/word/footer1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml"/>""")
        }
        append("</Types>")
    }

    private fun buildRootRelsXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
            """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>""" +
            """</Relationships>"""

    private fun buildDocumentRelsXml(
        mediaItems: List<EmbeddedMedia>,
        hyperlinks: List<HyperlinkRel>,
        headerRId: String?,
        footerRId: String?,
        settingsRId: String?
    ): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        append("""<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        if (settingsRId != null) {
            append("""<Relationship Id="$settingsRId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/settings" Target="settings.xml"/>""")
        }
        if (headerRId != null) {
            append("""<Relationship Id="$headerRId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/header" Target="header1.xml"/>""")
        }
        if (footerRId != null) {
            append("""<Relationship Id="$footerRId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer" Target="footer1.xml"/>""")
        }
        mediaItems.forEach { media ->
            val target = media.zipPath.removePrefix("word/")
            append("""<Relationship Id="${media.rId}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="$target"/>""")
        }
        hyperlinks.forEach { link ->
            append("""<Relationship Id="${link.rId}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/hyperlink" Target="${escapeXml(link.url)}" TargetMode="External"/>""")
        }
        append("</Relationships>")
    }

    private fun buildSettingsXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<w:settings xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">""" +
            """<w:displayBackgroundShape/>""" +
            """</w:settings>"""

    private fun buildHeaderXml(headerText: String): String = buildString {
        val isRtl = DocumentSearchUtils.detectsArabic(headerText)
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<w:hdr xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">""")
        append("<w:p><w:pPr><w:jc w:val=\"center\"/>")
        if (isRtl) append("<w:bidi/>")
        append("</w:pPr><w:r><w:rPr><w:sz w:val=\"18\"/><w:szCs w:val=\"18\"/><w:color w:val=\"6E7775\"/>")
        if (isRtl) append("<w:rtl/>")
        append("</w:rPr><w:t xml:space=\"preserve\">${escapeXml(headerText)}</w:t></w:r></w:p>")
        append("</w:hdr>")
    }

    private fun buildFooterXml(footerText: String, showPageNumbers: Boolean): String = buildString {
        val isRtl = DocumentSearchUtils.detectsArabic(footerText)
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<w:ftr xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">""")
        append("<w:p><w:pPr><w:jc w:val=\"center\"/>")
        if (isRtl) append("<w:bidi/>")
        append("</w:pPr>")
        if (footerText.isNotBlank()) {
            append("<w:r><w:rPr><w:sz w:val=\"18\"/><w:szCs w:val=\"18\"/><w:color w:val=\"6E7775\"/>")
            if (isRtl) append("<w:rtl/>")
            append("</w:rPr><w:t xml:space=\"preserve\">${escapeXml(footerText)}${if (showPageNumbers) "  •  " else ""}</w:t></w:r>")
        }
        if (showPageNumbers) {
            append("""<w:r><w:rPr><w:sz w:val="18"/><w:szCs w:val="18"/><w:color w:val="6E7775"/></w:rPr><w:fldChar w:fldCharType="begin"/></w:r>""")
            append("""<w:r><w:rPr><w:sz w:val="18"/><w:szCs w:val="18"/><w:color w:val="6E7775"/></w:rPr><w:instrText xml:space="preserve"> PAGE </w:instrText></w:r>""")
            append("""<w:r><w:rPr><w:sz w:val="18"/><w:szCs w:val="18"/><w:color w:val="6E7775"/></w:rPr><w:fldChar w:fldCharType="separate"/></w:r>""")
            append("""<w:r><w:rPr><w:sz w:val="18"/><w:szCs w:val="18"/><w:color w:val="6E7775"/></w:rPr><w:t>1</w:t></w:r>""")
            append("""<w:r><w:rPr><w:sz w:val="18"/><w:szCs w:val="18"/><w:color w:val="6E7775"/></w:rPr><w:fldChar w:fldCharType="end"/></w:r>""")
            append("""<w:r><w:rPr><w:sz w:val="18"/><w:szCs w:val="18"/><w:color w:val="6E7775"/></w:rPr><w:t xml:space="preserve"> / </w:t></w:r>""")
            append("""<w:r><w:rPr><w:sz w:val="18"/><w:szCs w:val="18"/><w:color w:val="6E7775"/></w:rPr><w:fldChar w:fldCharType="begin"/></w:r>""")
            append("""<w:r><w:rPr><w:sz w:val="18"/><w:szCs w:val="18"/><w:color w:val="6E7775"/></w:rPr><w:instrText xml:space="preserve"> NUMPAGES </w:instrText></w:r>""")
            append("""<w:r><w:rPr><w:sz w:val="18"/><w:szCs w:val="18"/><w:color w:val="6E7775"/></w:rPr><w:fldChar w:fldCharType="separate"/></w:r>""")
            append("""<w:r><w:rPr><w:sz w:val="18"/><w:szCs w:val="18"/><w:color w:val="6E7775"/></w:rPr><w:t>1</w:t></w:r>""")
            append("""<w:r><w:rPr><w:sz w:val="18"/><w:szCs w:val="18"/><w:color w:val="6E7775"/></w:rPr><w:fldChar w:fldCharType="end"/></w:r>""")
        }
        append("</w:p></w:ftr>")
    }

    private fun buildStylesXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">""" +
            """<w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/></w:style>""" +
            """<w:style w:type="paragraph" w:styleId="Heading1"><w:name w:val="heading 1"/><w:basedOn w:val="Normal"/><w:rPr><w:b/><w:sz w:val="48"/><w:szCs w:val="48"/><w:color w:val="0F4C4A"/></w:rPr></w:style>""" +
            """<w:style w:type="paragraph" w:styleId="Heading2"><w:name w:val="heading 2"/><w:basedOn w:val="Normal"/><w:rPr><w:b/><w:sz w:val="38"/><w:szCs w:val="38"/><w:color w:val="0F4C4A"/></w:rPr></w:style>""" +
            """<w:style w:type="paragraph" w:styleId="Heading3"><w:name w:val="heading 3"/><w:basedOn w:val="Normal"/><w:rPr><w:b/><w:sz w:val="32"/><w:szCs w:val="32"/></w:rPr></w:style>""" +
            """<w:style w:type="paragraph" w:styleId="Quote"><w:name w:val="Quote"/><w:basedOn w:val="Normal"/><w:rPr><w:i/><w:color w:val="43616E"/></w:rPr></w:style>""" +
            """<w:style w:type="paragraph" w:styleId="Code"><w:name w:val="Code"/><w:basedOn w:val="Normal"/><w:pPr><w:shd w:val="clear" w:color="auto" w:fill="F0EDE5"/></w:pPr><w:rPr><w:rFonts w:ascii="Courier New" w:hAnsi="Courier New"/></w:rPr></w:style>""" +
            """</w:styles>"""

    private fun buildDocumentXml(
        document: RichDocumentData,
        mediaByBlockId: Map<String, EmbeddedMedia>,
        linkByBlockId: Map<String, HyperlinkRel>,
        headerRId: String?,
        footerRId: String?
    ): String = buildString {
        val setup = document.pageSetup
        val bgHex = normalizeHex(setup.pageColorHex, "FFFFFF")
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" """)
        append("""xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" """)
        append("""xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" """)
        append("""xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" """)
        append("""xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">""")
        if (!bgHex.equals("FFFFFF", ignoreCase = true)) {
            append("""<w:background w:color="$bgHex"/>""")
        }
        append("<w:body>")

        if (document.title.isNotBlank()) {
            val isRtlTitle = DocumentSearchUtils.detectsArabic(document.title)
            val titleColor = if (setup.isDarkPageColor()) "E2F1EF" else "0F4C4A"
            append("<w:p><w:pPr><w:pStyle w:val=\"Heading1\"/>")
            if (isRtlTitle) append("<w:bidi/>")
            append("</w:pPr><w:r><w:rPr><w:b/><w:sz w:val=\"48\"/><w:szCs w:val=\"48\"/>")
            append("<w:color w:val=\"$titleColor\"/>")
            if (isRtlTitle) append("<w:rtl/>")
            append("</w:rPr><w:t xml:space=\"preserve\">${escapeXml(document.title)}</w:t></w:r></w:p>")
        }

        document.blocks.forEach { block ->
            when (block.type) {
                BlockType.PAGE_BREAK -> {
                    append("""<w:p><w:r><w:br w:type="page"/></w:r></w:p>""")
                }
                BlockType.TABLE -> appendTableXml(this, block)
                BlockType.IMAGE -> {
                    val media = mediaByBlockId[block.id]
                    if (media != null) {
                        appendImageXml(this, media)
                        if (block.imageCaption.isNotBlank()) {
                            appendParagraphXml(
                                this,
                                block.copy(
                                    type = BlockType.QUOTE,
                                    text = block.imageCaption,
                                    style = block.style.copy(italic = true, fontSizeSp = 12f, alignment = DocAlignment.CENTER)
                                ),
                                null
                            )
                        }
                    }
                }
                else -> appendParagraphXml(this, block, linkByBlockId[block.id])
            }
        }

        append("<w:sectPr>")
        if (headerRId != null) {
            append("""<w:headerReference w:type="default" r:id="$headerRId"/>""")
        }
        if (footerRId != null) {
            append("""<w:footerReference w:type="default" r:id="$footerRId"/>""")
        }
        val orientAttr = if (setup.orientation == PageOrientation.LANDSCAPE) """ w:orient="landscape"""" else ""
        append("""<w:pgSz w:w="${setup.widthTwips()}" w:h="${setup.heightTwips()}"$orientAttr/>""")
        append(
            """<w:pgMar w:top="${setup.marginTopTwips()}" w:right="${setup.marginEndTwips()}" """ +
                """w:bottom="${setup.marginBottomTwips()}" w:left="${setup.marginStartTwips()}" """ +
                """w:header="720" w:footer="720"/>"""
        )
        if (setup.borderStyle != PageBorderStyle.NONE) {
            val borderVal = when (setup.borderStyle) {
                PageBorderStyle.DOUBLE -> "double"
                PageBorderStyle.THICK -> "single"
                else -> "single"
            }
            val borderSz = when (setup.borderStyle) {
                PageBorderStyle.DOUBLE -> 12
                PageBorderStyle.THICK -> 24
                else -> 8
            }
            val borderColor = normalizeHex(setup.borderColorHex, "0F4C4A")
            append("""<w:pgBorders w:offsetFrom="page">""")
            listOf("top", "left", "bottom", "right").forEach { side ->
                append("""<w:$side w:val="$borderVal" w:sz="$borderSz" w:space="24" w:color="$borderColor"/>""")
            }
            append("""</w:pgBorders>""")
        }
        append("</w:sectPr>")
        append("</w:body></w:document>")
    }

    private fun appendParagraphXml(
        sb: StringBuilder,
        block: DocBlock,
        hyperlinkRel: HyperlinkRel?
    ) {
        val styleId = when (block.type) {
            BlockType.HEADING_1 -> "Heading1"
            BlockType.HEADING_2 -> "Heading2"
            BlockType.HEADING_3 -> "Heading3"
            BlockType.QUOTE -> "Quote"
            BlockType.CODE -> "Code"
            else -> "Normal"
        }
        val isRtl = when (block.style.direction) {
            BlockDirection.RTL -> true
            BlockDirection.LTR -> false
            BlockDirection.AUTO -> DocumentSearchUtils.detectsArabic(block.text)
        }
        val jc = when (block.style.alignment) {
            DocAlignment.CENTER -> "center"
            DocAlignment.JUSTIFY -> "both"
            DocAlignment.END -> if (isRtl) "left" else "right"
            DocAlignment.START -> if (isRtl) "right" else "left"
        }
        val fontOption = EditorFontOption.fromKey(block.style.fontFamilyKey)
        val effectiveSizeSp = when (block.type) {
            BlockType.HEADING_1 -> maxOf(block.style.fontSizeSp, 24f)
            BlockType.HEADING_2 -> maxOf(block.style.fontSizeSp, 19f)
            BlockType.HEADING_3 -> maxOf(block.style.fontSizeSp, 16f)
            else -> block.style.fontSizeSp
        }
        val halfPoints = (effectiveSizeSp * 2f).toInt().coerceIn(16, 96)
        val colorHex = normalizeHex(block.style.textColorHex, "1A2120")

        val displayText = when (block.type) {
            BlockType.BULLET_LIST -> "• ${block.text}"
            BlockType.NUMBERED_LIST -> "${block.listIndex}. ${block.text}"
            BlockType.CHECKLIST -> "${if (block.isChecked) "☑" else "☐"} ${block.text}"
            else -> block.text
        }

        sb.append("<w:p><w:pPr>")
        sb.append("""<w:pStyle w:val="$styleId"/>""")
        sb.append("""<w:jc w:val="$jc"/>""")
        if (isRtl) sb.append("<w:bidi/>")
        val afterTwips = (block.style.spaceAfterPt.coerceIn(0f, 36f) * 20f).toInt()
        val lineVal = (block.style.lineSpacing.coerceIn(1.0f, 3.0f) * 240f).toInt()
        sb.append("""<w:spacing w:after="$afterTwips" w:line="$lineVal" w:lineRule="auto"/>""")
        val indentTwips = block.style.indentLevel.coerceIn(0, 4) * 360
        if (indentTwips > 0) {
            sb.append("""<w:ind w:left="$indentTwips" w:start="$indentTwips"/>""")
        }
        if (block.type == BlockType.QUOTE) {
            sb.append("""<w:shd w:val="clear" w:color="auto" w:fill="F4F1EA"/>""")
        } else if (block.type == BlockType.CODE) {
            sb.append("""<w:shd w:val="clear" w:color="auto" w:fill="EDEAE2"/>""")
        } else if (!block.style.highlightColorHex.isNullOrBlank()) {
            sb.append("""<w:shd w:val="clear" w:color="auto" w:fill="${normalizeHex(block.style.highlightColorHex, "FFF59D")}"/>""")
        }
        sb.append("</w:pPr>")

        val runXml = buildString {
            append("<w:r><w:rPr>")
            append("""<w:rFonts w:ascii="${fontOption.docxFontName}" w:hAnsi="${fontOption.docxFontName}" w:cs="${fontOption.docxFontName}"/>""")
            if (block.style.bold || block.type == BlockType.HEADING_1 || block.type == BlockType.HEADING_2) {
                append("<w:b/>")
            }
            if (block.style.italic || block.type == BlockType.QUOTE) append("<w:i/>")
            if (block.style.underline || hyperlinkRel != null) append("""<w:u w:val="single"/>""")
            if (block.style.strikethrough) append("<w:strike/>")
            append("""<w:sz w:val="$halfPoints"/><w:szCs w:val="$halfPoints"/>""")
            val runColor = if (hyperlinkRel != null) "0F4C4A" else colorHex
            append("""<w:color w:val="$runColor"/>""")
            if (isRtl) append("<w:rtl/>")
            append("</w:rPr>")
            val lines = displayText.split("\n")
            lines.forEachIndexed { idx, line ->
                if (idx > 0) append("<w:br/>")
                append("""<w:t xml:space="preserve">${escapeXml(line)}</w:t>""")
            }
            append("</w:r>")
        }

        if (hyperlinkRel != null) {
            sb.append("""<w:hyperlink r:id="${hyperlinkRel.rId}">$runXml</w:hyperlink>""")
        } else {
            sb.append(runXml)
        }
        sb.append("</w:p>")
    }

    private fun appendTableXml(sb: StringBuilder, block: DocBlock) {
        if (block.tableRows.isEmpty()) return
        sb.append("<w:tbl>")
        sb.append(
            """<w:tblPr><w:tblBorders>""" +
                """<w:top w:val="single" w:sz="6" w:color="C8C3B8"/>""" +
                """<w:left w:val="single" w:sz="6" w:color="C8C3B8"/>""" +
                """<w:bottom w:val="single" w:sz="6" w:color="C8C3B8"/>""" +
                """<w:right w:val="single" w:sz="6" w:color="C8C3B8"/>""" +
                """<w:insideH w:val="single" w:sz="4" w:color="D8D3C8"/>""" +
                """<w:insideV w:val="single" w:sz="4" w:color="D8D3C8"/>""" +
                """</w:tblBorders></w:tblPr>"""
        )
        block.tableRows.forEachIndexed { rIdx, row ->
            sb.append("<w:tr>")
            row.forEach { cell ->
                val isHeader = rIdx == 0
                val isRtl = DocumentSearchUtils.detectsArabic(cell.text)
                sb.append("<w:tc><w:tcPr>")
                if (isHeader) {
                    sb.append("""<w:shd w:val="clear" w:color="auto" w:fill="E4EFEF"/>""")
                }
                sb.append("</w:tcPr><w:p><w:pPr>")
                if (isRtl) sb.append("<w:bidi/>")
                sb.append("</w:pPr><w:r><w:rPr>")
                if (isHeader) sb.append("<w:b/>")
                if (isRtl) sb.append("<w:rtl/>")
                sb.append("""<w:sz w:val="22"/><w:szCs w:val="22"/>""")
                sb.append("</w:rPr>")
                sb.append("""<w:t xml:space="preserve">${escapeXml(cell.text)}</w:t>""")
                sb.append("</w:r></w:p></w:tc>")
            }
            sb.append("</w:tr>")
        }
        sb.append("</w:tbl>")
    }

    private fun appendImageXml(sb: StringBuilder, media: EmbeddedMedia) {
        sb.append("<w:p><w:pPr><w:jc w:val=\"center\"/></w:pPr><w:r><w:drawing>")
        sb.append("""<wp:inline distT="0" distB="0" distL="0" distR="0">""")
        sb.append("""<wp:extent cx="${media.widthEmu}" cy="${media.heightEmu}"/>""")
        sb.append("""<wp:docPr id="${media.docPrId}" name="Image ${media.docPrId}"/>""")
        sb.append("""<a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">""")
        sb.append("""<pic:pic><pic:nvPicPr><pic:cNvPr id="${media.docPrId}" name="image${media.docPrId}"/><pic:cNvPicPr/></pic:nvPicPr>""")
        sb.append("""<pic:blipFill><a:blip r:embed="${media.rId}"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>""")
        sb.append("""<pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="${media.widthEmu}" cy="${media.heightEmu}"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr>""")
        sb.append("</pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>")
    }

    fun importFromStream(
        inputStream: InputStream,
        imagesDir: File,
        fallbackTitle: String
    ): DocxResult<RichDocumentData> {
        return try {
            val entries = mutableMapOf<String, ByteArray>()
            var totalBytes = 0L

            ZipInputStream(inputStream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name.replace('\\', '/')
                    if (!entry.isDirectory && !name.contains("..")) {
                        val buffer = ByteArrayOutputStream()
                        val chunk = ByteArray(8192)
                        var read: Int
                        var entryBytes = 0L
                        while (zis.read(chunk).also { read = it } != -1) {
                            entryBytes += read
                            totalBytes += read
                            if (entryBytes > MAX_ENTRY_BYTES || totalBytes > MAX_TOTAL_BYTES) {
                                return DocxResult.Error("DOCX file exceeds safe size limit.")
                            }
                            buffer.write(chunk, 0, read)
                        }
                        entries[name] = buffer.toByteArray()
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            val documentBytes = entries["word/document.xml"]
                ?: return DocxResult.Error("Invalid DOCX: missing word/document.xml")

            val relsMap = entries["word/_rels/document.xml.rels"]?.let { parseRels(it) } ?: emptyMap()
            val (blocks, parsedPageSetup) = parseDocumentXml(documentBytes, relsMap, entries, imagesDir)

            val title: String
            val finalBlocks: List<DocBlock>
            if (blocks.isNotEmpty() && blocks.first().type == BlockType.HEADING_1 && blocks.first().text.isNotBlank()) {
                title = blocks.first().text.trim()
                finalBlocks = blocks.drop(1).ifEmpty { listOf(DocBlock()) }
            } else {
                title = fallbackTitle
                finalBlocks = blocks.ifEmpty { listOf(DocBlock()) }
            }

            DocxResult.Success(
                RichDocumentData(
                    title = title,
                    blocks = DocumentSearchUtils.renumberLists(finalBlocks),
                    pageSetup = parsedPageSetup
                )
            )
        } catch (e: Exception) {
            DocxResult.Error(e.localizedMessage ?: "Failed to parse DOCX archive", e)
        }
    }

    private data class RelEntry(val target: String, val isExternal: Boolean)

    private fun parseRels(bytes: ByteArray): Map<String, RelEntry> {
        val result = mutableMapOf<String, RelEntry>()
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = false
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "Relationship") {
                val id = parser.getAttributeValue(null, "Id")
                val target = parser.getAttributeValue(null, "Target")
                val mode = parser.getAttributeValue(null, "TargetMode")
                if (!id.isNullOrBlank() && !target.isNullOrBlank()) {
                    result[id] = RelEntry(
                        target = target,
                        isExternal = mode.equals("External", ignoreCase = true)
                    )
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun parseDocumentXml(
        bytes: ByteArray,
        rels: Map<String, RelEntry>,
        entries: Map<String, ByteArray>,
        imagesDir: File
    ): Pair<List<DocBlock>, PageSetup> {
        val blocks = mutableListOf<DocBlock>()
        var pageSetup = PageSetup()
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = false
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        var inSectPr = false
        var inPgBorders = false
        var inTable = false
        var inTableRow = false
        var inTableCell = false
        val currentTableRows = mutableListOf<MutableList<TableCellData>>()
        var currentRow = mutableListOf<TableCellData>()
        val currentCellText = StringBuilder()

        var inParagraph = false
        var inRun = false
        var inText = false
        var pStyle = "Normal"
        var pIsList = false
        var pIsRtl = false
        var pAlign = DocAlignment.START
        var pHighlight: String? = null
        val pText = StringBuilder()
        var pBold = false
        var pItalic = false
        var pUnderline = false
        var pStrike = false
        var pFontSizeSp = 16f
        var pColorHex = "#1A2120"
        var pFontKey = "ibm_plex_sans_arabic"
        var pHyperlinkUrl: String? = null
        var pImagePath: String? = null
        var pHasPageBreak = false
        var pLineSpacing = 1.15f
        var pSpaceAfterPt = 6f
        var pIndentLevel = 0

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = localName(parser.name)
                    when (tag) {
                        "background" -> {
                            val color = getAttr(parser, "color")
                            if (!color.isNullOrBlank() && !color.equals("auto", true)) {
                                pageSetup = pageSetup.copy(pageColorHex = "#${normalizeHex(color, "FFFFFF")}")
                            }
                        }
                        "sectPr" -> inSectPr = true
                        "pgBorders" -> if (inSectPr) inPgBorders = true
                        "pgSz" -> if (inSectPr) {
                            val w = getAttr(parser, "w")?.toIntOrNull()
                            val h = getAttr(parser, "h")?.toIntOrNull()
                            val orient = getAttr(parser, "orient")
                            val isLandscape = orient.equals("landscape", true) || (w != null && h != null && w > h)
                            val longSideMm = if (w != null && h != null) maxOf(w, h) / PageSetup.MM_TO_TWIPS else 297f
                            val shortSideMm = if (w != null && h != null) minOf(w, h) / PageSetup.MM_TO_TWIPS else 210f
                            val preset = when {
                                kotlin.math.abs(shortSideMm - 148f) < 12f -> PageSizePreset.A5
                                kotlin.math.abs(longSideMm - 355.6f) < 15f -> PageSizePreset.LEGAL
                                kotlin.math.abs(longSideMm - 279.4f) < 10f -> PageSizePreset.LETTER
                                else -> PageSizePreset.A4
                            }
                            pageSetup = pageSetup.copy(
                                sizePreset = preset,
                                orientation = if (isLandscape) PageOrientation.LANDSCAPE else PageOrientation.PORTRAIT
                            )
                        }
                        "pgMar" -> if (inSectPr) {
                            val top = getAttr(parser, "top")?.toIntOrNull()?.let { PageSetup.twipsToMm(it) }
                            val bottom = getAttr(parser, "bottom")?.toIntOrNull()?.let { PageSetup.twipsToMm(it) }
                            val left = getAttr(parser, "left")?.toIntOrNull()?.let { PageSetup.twipsToMm(it) }
                            val right = getAttr(parser, "right")?.toIntOrNull()?.let { PageSetup.twipsToMm(it) }
                            if (top != null && bottom != null && left != null && right != null) {
                                pageSetup = pageSetup.copy(
                                    marginsPreset = PageMarginsPreset.CUSTOM,
                                    marginTopMm = top.coerceIn(5f, 60f),
                                    marginBottomMm = bottom.coerceIn(5f, 60f),
                                    marginStartMm = left.coerceIn(5f, 65f),
                                    marginEndMm = right.coerceIn(5f, 65f)
                                )
                            }
                        }
                        "top", "left", "bottom", "right" -> if (inPgBorders) {
                            val styleVal = getAttr(parser, "val")?.lowercase()
                            val colorVal = getAttr(parser, "color")
                            val szVal = getAttr(parser, "sz")?.toIntOrNull() ?: 8
                            val parsedBorder = when {
                                styleVal == null || styleVal == "none" -> PageBorderStyle.NONE
                                styleVal == "double" -> PageBorderStyle.DOUBLE
                                szVal >= 18 -> PageBorderStyle.THICK
                                else -> PageBorderStyle.THIN
                            }
                            if (parsedBorder != PageBorderStyle.NONE) {
                                pageSetup = pageSetup.copy(
                                    borderStyle = parsedBorder,
                                    borderColorHex = if (!colorVal.isNullOrBlank() && !colorVal.equals("auto", true)) {
                                        "#${normalizeHex(colorVal, "0F4C4A")}"
                                    } else pageSetup.borderColorHex
                                )
                            }
                        }
                        "tbl" -> {
                            inTable = true
                            currentTableRows.clear()
                        }
                        "tr" -> if (inTable) {
                            inTableRow = true
                            currentRow = mutableListOf()
                        }
                        "tc" -> if (inTableRow) {
                            inTableCell = true
                            currentCellText.clear()
                        }
                        "p" -> if (!inTableCell) {
                            inParagraph = true
                            pStyle = "Normal"
                            pIsList = false
                            pIsRtl = false
                            pAlign = DocAlignment.START
                            pHighlight = null
                            pText.clear()
                            pBold = false
                            pItalic = false
                            pUnderline = false
                            pStrike = false
                            pFontSizeSp = 16f
                            pColorHex = "#1A2120"
                            pFontKey = "ibm_plex_sans_arabic"
                            pHyperlinkUrl = null
                            pImagePath = null
                            pHasPageBreak = false
                            pLineSpacing = 1.15f
                            pSpaceAfterPt = 6f
                            pIndentLevel = 0
                        }
                        "r" -> inRun = true
                        "t" -> if (inRun) inText = true
                        "br" -> {
                            val brType = getAttr(parser, "type")
                            if (brType.equals("page", ignoreCase = true) && inParagraph && !inTableCell) {
                                pHasPageBreak = true
                            } else if (inTableCell) {
                                currentCellText.append('\n')
                            } else if (inParagraph) {
                                pText.append('\n')
                            }
                        }
                        "pStyle" -> if (inParagraph && !inTableCell) {
                            pStyle = getAttr(parser, "val") ?: "Normal"
                        }
                        "spacing" -> if (inParagraph && !inTableCell) {
                            getAttr(parser, "after")?.toFloatOrNull()?.let { twips ->
                                pSpaceAfterPt = (twips / 20f).coerceIn(0f, 36f)
                            }
                            getAttr(parser, "line")?.toFloatOrNull()?.let { lineVal ->
                                val rule = getAttr(parser, "lineRule")
                                if (rule == null || rule.equals("auto", true)) {
                                    pLineSpacing = (lineVal / 240f).coerceIn(1.0f, 3.0f)
                                }
                            }
                        }
                        "ind" -> if (inParagraph && !inTableCell) {
                            val rawInd = (getAttr(parser, "start") ?: getAttr(parser, "left"))?.toIntOrNull()
                            if (rawInd != null && rawInd > 0) {
                                pIndentLevel = (rawInd / 360).coerceIn(0, 4)
                            }
                        }
                        "numPr" -> if (inParagraph && !inTableCell) pIsList = true
                        "bidi" -> if (inParagraph && !inTableCell) pIsRtl = true
                        "rtl" -> if (inParagraph && !inTableCell) pIsRtl = true
                        "jc" -> if (inParagraph && !inTableCell) {
                            pAlign = when (getAttr(parser, "val")?.lowercase()) {
                                "center" -> DocAlignment.CENTER
                                "both", "distribute" -> DocAlignment.JUSTIFY
                                "right", "end" -> if (pIsRtl) DocAlignment.START else DocAlignment.END
                                "left", "start" -> if (pIsRtl) DocAlignment.END else DocAlignment.START
                                else -> DocAlignment.START
                            }
                        }
                        "b" -> if (inRun && !inTableCell) {
                            val v = getAttr(parser, "val")
                            if (v == null || v != "0" && !v.equals("false", true)) pBold = true
                        }
                        "i" -> if (inRun && !inTableCell) {
                            val v = getAttr(parser, "val")
                            if (v == null || v != "0" && !v.equals("false", true)) pItalic = true
                        }
                        "u" -> if (inRun && !inTableCell) {
                            val v = getAttr(parser, "val")
                            if (v == null || !v.equals("none", true)) pUnderline = true
                        }
                        "strike" -> if (inRun && !inTableCell) pStrike = true
                        "sz", "szCs" -> if (inRun && !inTableCell) {
                            getAttr(parser, "val")?.toFloatOrNull()?.let { halfPts ->
                                pFontSizeSp = (halfPts / 2f).coerceIn(10f, 36f)
                            }
                        }
                        "color" -> if (inRun && !inTableCell) {
                            val hex = getAttr(parser, "val")
                            if (!hex.isNullOrBlank() && !hex.equals("auto", true)) {
                                pColorHex = "#${normalizeHex(hex, "1A2120")}"
                            }
                        }
                        "shd" -> if (inParagraph && !inTableCell) {
                            val fill = getAttr(parser, "fill")
                            if (!fill.isNullOrBlank() && !fill.equals("auto", true) && !fill.equals("FFFFFF", true)) {
                                pHighlight = "#${normalizeHex(fill, "FFF59D")}"
                            }
                        }
                        "rFonts" -> if (inRun && !inTableCell) {
                            val name = (getAttr(parser, "cs") ?: getAttr(parser, "ascii") ?: "").lowercase()
                            pFontKey = when {
                                "amiri" in name -> "amiri"
                                "cairo" in name -> "cairo"
                                "mono" in name || "courier" in name -> "jetbrains_mono"
                                "inter" in name -> "inter"
                                else -> "ibm_plex_sans_arabic"
                            }
                        }
                        "hyperlink" -> if (inParagraph && !inTableCell) {
                            val rId = getAttr(parser, "id")
                            val rel = rels[rId]
                            if (rel != null && rel.isExternal && DocumentSearchUtils.isValidUrl(rel.target)) {
                                pHyperlinkUrl = rel.target
                            }
                        }
                        "blip" -> if (inParagraph && !inTableCell) {
                            val rId = getAttr(parser, "embed")
                            val rel = rels[rId]
                            if (rel != null && !rel.isExternal) {
                                val zipKey = if (rel.target.startsWith("word/")) rel.target else "word/${rel.target.removePrefix("/")}"
                                val imgBytes = entries[zipKey]
                                if (imgBytes != null && imgBytes.isNotEmpty()) {
                                    imagesDir.mkdirs()
                                    val ext = zipKey.substringAfterLast('.', "png")
                                    val outFile = File(imagesDir, "docx_${UUID.randomUUID()}.$ext")
                                    outFile.writeBytes(imgBytes)
                                    pImagePath = outFile.absolutePath
                                }
                            }
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inText) {
                        if (inTableCell) currentCellText.append(parser.text)
                        else if (inParagraph) pText.append(parser.text)
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = localName(parser.name)
                    when (tag) {
                        "pgBorders" -> inPgBorders = false
                        "sectPr" -> inSectPr = false
                        "t" -> inText = false
                        "r" -> inRun = false
                        "p" -> if (inTableCell) {
                            if (currentCellText.isNotEmpty()) currentCellText.append("\n")
                        } else if (inParagraph) {
                            inParagraph = false
                            val textValue = pText.toString().trimEnd()
                            if (pHasPageBreak && textValue.isBlank() && pImagePath == null) {
                                blocks.add(DocBlock(type = BlockType.PAGE_BREAK))
                            } else {
                                if (pImagePath != null) {
                                    blocks.add(
                                        DocBlock(
                                            type = BlockType.IMAGE,
                                            imagePath = pImagePath,
                                            imageCaption = textValue
                                        )
                                    )
                                } else if (textValue.isNotBlank()) {
                                    val inferredType = inferBlockType(pStyle, pIsList, textValue, pHyperlinkUrl)
                                    val cleanedText = cleanListPrefix(inferredType, textValue)
                                    val isChecked = inferredType == BlockType.CHECKLIST && textValue.startsWith("☑")
                                    blocks.add(
                                        DocBlock(
                                            type = inferredType,
                                            text = cleanedText,
                                            isChecked = isChecked,
                                            linkUrl = pHyperlinkUrl,
                                            style = TextStyleSpec(
                                                bold = pBold,
                                                italic = pItalic,
                                                underline = pUnderline,
                                                strikethrough = pStrike,
                                                fontFamilyKey = pFontKey,
                                                fontSizeSp = pFontSizeSp,
                                                textColorHex = pColorHex,
                                                highlightColorHex = if (inferredType == BlockType.QUOTE || inferredType == BlockType.CODE) null else pHighlight,
                                                alignment = pAlign,
                                                direction = if (pIsRtl) BlockDirection.RTL else BlockDirection.AUTO,
                                                lineSpacing = pLineSpacing,
                                                spaceAfterPt = pSpaceAfterPt,
                                                indentLevel = pIndentLevel
                                            )
                                        )
                                    )
                                }
                                if (pHasPageBreak) {
                                    blocks.add(DocBlock(type = BlockType.PAGE_BREAK))
                                }
                            }
                        }
                        "tc" -> if (inTableCell) {
                            inTableCell = false
                            currentRow.add(TableCellData(currentCellText.toString().trim()))
                        }
                        "tr" -> if (inTableRow) {
                            inTableRow = false
                            if (currentRow.isNotEmpty()) currentTableRows.add(currentRow)
                        }
                        "tbl" -> if (inTable) {
                            inTable = false
                            if (currentTableRows.isNotEmpty()) {
                                blocks.add(
                                    DocBlock(
                                        type = BlockType.TABLE,
                                        tableRows = currentTableRows.map { it.toList() }
                                    )
                                )
                            }
                        }
                    }
                }
            }
            event = parser.next()
        }
        return blocks to pageSetup
    }

    private fun inferBlockType(
        pStyle: String,
        isList: Boolean,
        text: String,
        hyperlinkUrl: String?
    ): BlockType {
        val styleLower = pStyle.lowercase()
        return when {
            hyperlinkUrl != null -> BlockType.LINK
            styleLower.contains("heading1") || styleLower == "title" -> BlockType.HEADING_1
            styleLower.contains("heading2") || styleLower == "subtitle" -> BlockType.HEADING_2
            styleLower.contains("heading3") -> BlockType.HEADING_3
            styleLower.contains("quote") -> BlockType.QUOTE
            styleLower.contains("code") -> BlockType.CODE
            text.startsWith("☑ ") || text.startsWith("☐ ") -> BlockType.CHECKLIST
            text.startsWith("• ") || isList -> BlockType.BULLET_LIST
            Regex("^\\d+\\.\\s+").containsMatchIn(text) -> BlockType.NUMBERED_LIST
            else -> BlockType.PARAGRAPH
        }
    }

    private fun cleanListPrefix(type: BlockType, text: String): String = when (type) {
        BlockType.BULLET_LIST -> text.removePrefix("• ").trimStart()
        BlockType.CHECKLIST -> text.removePrefix("☑ ").removePrefix("☐ ").trimStart()
        BlockType.NUMBERED_LIST -> text.replaceFirst(Regex("^\\d+\\.\\s+"), "")
        else -> text
    }

    private fun localName(raw: String): String = raw.substringAfter(':')

    private fun getAttr(parser: XmlPullParser, local: String): String? {
        for (i in 0 until parser.attributeCount) {
            if (localName(parser.getAttributeName(i)) == local) {
                return parser.getAttributeValue(i)
            }
        }
        return null
    }

    private fun normalizeHex(raw: String?, fallback: String): String {
        val cleaned = raw.orEmpty().trim().removePrefix("#")
        return when (cleaned.length) {
            6 -> cleaned.uppercase()
            8 -> cleaned.substring(2).uppercase()
            else -> fallback
        }
    }

    private fun escapeXml(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (ch.code >= 0x20 || ch == '\n' || ch == '\r' || ch == '\t') append(ch)
            }
        }
    }
}
