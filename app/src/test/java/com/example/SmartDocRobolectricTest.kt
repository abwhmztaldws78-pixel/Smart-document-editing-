package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.engine.DocxEngine
import com.example.data.engine.DocxResult
import com.example.data.engine.PdfEngine
import com.example.data.engine.PdfResult
import com.example.data.local.SmartDocDatabase
import com.example.data.model.BlockDirection
import com.example.data.model.BlockType
import com.example.data.model.DocAlignment
import com.example.data.model.DocBlock
import com.example.data.model.DocumentSerializer
import com.example.data.model.PageBorderStyle
import com.example.data.model.PageMarginsPreset
import com.example.data.model.PageOrientation
import com.example.data.model.PageSetup
import com.example.data.model.PageSizePreset
import com.example.data.model.RichDocumentData
import com.example.data.model.TableCellData
import com.example.data.model.TextStyleSpec
import com.example.core.AppContainer
import com.example.core.DictationLanguage
import com.example.core.VoiceDictationManager
import com.example.data.repository.DocumentRepository
import com.example.ui.SmartDocViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SmartDocRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: SmartDocDatabase
    private lateinit var repository: DocumentRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, SmartDocDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = DocumentRepository(db.documentDao(), db.folderDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app name string resource matches Smart Document Editor`() {
        assertEquals("Smart Document Editor", context.getString(R.string.app_name))
    }

    @Test
    fun `manifest launcher activity com_example_MainActivity exists`() {
        val activityClass = Class.forName("com.example.MainActivity")
        assertNotNull(activityClass)
    }

    @Test
    fun `localized string singletons initialize cleanly with voice strings`() {
        assertTrue(com.example.core.ArabicStrings.isArabic)
        assertFalse(com.example.core.EnglishStrings.isArabic)
        assertTrue(com.example.core.ArabicStrings.aiCloudMic.isNotBlank())
        assertTrue(com.example.core.EnglishStrings.aiCloudMic.isNotBlank())
        assertTrue(com.example.core.ArabicStrings.voicePackDownload.isNotBlank())
        assertTrue(com.example.core.EnglishStrings.voicePackDownload.isNotBlank())
    }

    @Test
    fun `room crud save reopen draft recovery duplicate move and delete`() = runTest {
        val folder = repository.createFolder("العمل")
        val created = repository.createDocument(
            title = "خطة الإطلاق",
            blocks = listOf(DocBlock(text = "المسودة الأولى")),
            folderId = null
        )

        // Move and save
        repository.moveDocument(created.id, folder.id)
        repository.saveDocument(
            created.id,
            "خطة الإطلاق المحدثة",
            listOf(
                DocBlock(type = BlockType.HEADING_2, text = "الأهداف"),
                DocBlock(text = "بناء محرر مستندات عربي حقيقي.")
            )
        )

        val reopened = repository.getDocumentById(created.id)
        assertNotNull(reopened)
        assertEquals("خطة الإطلاق المحدثة", reopened!!.title)
        assertEquals(folder.id, reopened.folderId)
        assertFalse(reopened.hasPendingDraft)
        assertEquals(2, DocumentSerializer.fromJson(reopened.blocksJson).size)

        // Save draft & verify recovery
        repository.saveDraft(
            created.id,
            "خطة الإطلاق (مسودة)",
            listOf(DocBlock(text = "نص لم يتم حفظه نهائياً بعد"))
        )
        val withDraft = repository.getDocumentById(created.id)!!
        assertTrue(withDraft.hasPendingDraft)

        val restored = repository.restoreDraft(created.id)!!
        assertEquals("خطة الإطلاق (مسودة)", restored.title)
        assertFalse(restored.hasPendingDraft)
        assertTrue(restored.blocksJson.contains("نص لم يتم حفظه"))

        // Duplicate & rename
        val copy = repository.duplicateDocument(created.id, "(نسخة)")!!
        assertEquals("خطة الإطلاق (مسودة) (نسخة)", copy.title)
        repository.renameDocument(copy.id, "نسخة نهائية")
        assertEquals("نسخة نهائية", repository.getDocumentById(copy.id)!!.title)

        // Delete folder detaches document without deleting it
        repository.deleteFolder(folder.id)
        assertNull(repository.getDocumentById(created.id)!!.folderId)

        // Delete documents
        repository.deleteDocument(created.id)
        repository.deleteDocument(copy.id)
        assertTrue(repository.allDocuments.first().isEmpty())
    }

    @Test
    fun `docx real export and import round trip preserves rich formatting`() {
        val original = RichDocumentData(
            title = "اختبار المستند الذكي",
            blocks = listOf(
                DocBlock(
                    type = BlockType.HEADING_2,
                    text = "مقدمة عامة",
                    style = TextStyleSpec(bold = true, direction = BlockDirection.RTL)
                ),
                DocBlock(
                    type = BlockType.PARAGRAPH,
                    text = "فقرة عربية مع تنسيق غني وألوان.",
                    style = TextStyleSpec(
                        bold = true,
                        italic = true,
                        underline = true,
                        strikethrough = true,
                        textColorHex = "#0F4C4A",
                        fontSizeSp = 18f,
                        alignment = DocAlignment.CENTER,
                        direction = BlockDirection.RTL
                    )
                ),
                DocBlock(type = BlockType.BULLET_LIST, text = "عنصر نقطي"),
                DocBlock(type = BlockType.CHECKLIST, text = "مهمة مكتملة", isChecked = true),
                DocBlock(
                    type = BlockType.LINK,
                    text = "مرجع التوثيق",
                    linkUrl = "https://developer.android.com"
                ),
                DocBlock(
                    type = BlockType.TABLE,
                    tableRows = listOf(
                        listOf(TableCellData("الميزة"), TableCellData("الحالة")),
                        listOf(TableCellData("DOCX"), TableCellData("جاهز"))
                    )
                )
            )
        )

        val outBytes = ByteArrayOutputStream()
        val exportResult = DocxEngine.exportToStream(original, outBytes)
        assertTrue("Export failed: $exportResult", exportResult is DocxResult.Success)
        val zipBytes = outBytes.toByteArray()
        assertTrue(zipBytes.size > 500)

        // Verify valid OOXML archive entries
        val entryNames = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                entryNames.add(e.name)
                e = zis.nextEntry
            }
        }
        assertTrue(entryNames.contains("[Content_Types].xml"))
        assertTrue(entryNames.contains("word/document.xml"))
        assertTrue(entryNames.contains("word/styles.xml"))
        assertTrue(entryNames.contains("word/_rels/document.xml.rels"))

        // Import back
        val tempImagesDir = File(context.cacheDir, "test_docx_images").apply { mkdirs() }
        val importResult = DocxEngine.importFromStream(
            ByteArrayInputStream(zipBytes),
            tempImagesDir,
            "Fallback"
        )
        assertTrue("Import failed: $importResult", importResult is DocxResult.Success)
        val imported = (importResult as DocxResult.Success).data

        assertEquals("اختبار المستند الذكي", imported.title)
        assertTrue(imported.blocks.any { it.type == BlockType.HEADING_2 && it.text == "مقدمة عامة" })
        val richPara = imported.blocks.first { it.text.contains("فقرة عربية") }
        assertTrue(richPara.style.bold)
        assertTrue(richPara.style.italic)
        assertTrue(richPara.style.underline)
        assertTrue(richPara.style.strikethrough)
        assertEquals(DocAlignment.CENTER, richPara.style.alignment)
        assertEquals(BlockDirection.RTL, richPara.style.direction)

        assertTrue(imported.blocks.any { it.type == BlockType.BULLET_LIST && it.text == "عنصر نقطي" })
        assertTrue(imported.blocks.any { it.type == BlockType.CHECKLIST && it.isChecked && it.text == "مهمة مكتملة" })
        assertTrue(imported.blocks.any { it.type == BlockType.LINK && it.linkUrl == "https://developer.android.com" })

        val table = imported.blocks.first { it.type == BlockType.TABLE }
        assertEquals(2, table.tableRows.size)
        assertEquals("الميزة", table.tableRows[0][0].text)
        assertEquals("جاهز", table.tableRows[1][1].text)
    }

    @Test
    fun `docx import handles corrupted bytes gracefully`() {
        val tempImagesDir = File(context.cacheDir, "test_bad_docx").apply { mkdirs() }
        val result = DocxEngine.importFromStream(
            ByteArrayInputStream("NOT_A_VALID_DOCX_FILE".toByteArray()),
            tempImagesDir,
            "Bad"
        )
        assertTrue(result is DocxResult.Error)
    }

    @Test
    fun `document serializer round trips complex rich blocks losslessly`() {
        val blocks = listOf(
            DocBlock(type = BlockType.HEADING_1, text = "عنوان رئيسي"),
            DocBlock(
                type = BlockType.PARAGRAPH,
                text = "فقرة عربية",
                style = TextStyleSpec(bold = true, highlightColorHex = "#FEF08A", fontFamilyKey = "cairo")
            ),
            DocBlock(
                type = BlockType.TABLE,
                tableRows = listOf(listOf(TableCellData("أ"), TableCellData("ب")))
            ),
            DocBlock(type = BlockType.LINK, text = "رابط", linkUrl = "https://example.com")
        )
        val json = DocumentSerializer.toJson(blocks)
        val decoded = DocumentSerializer.fromJson(json)
        assertEquals(blocks.size, decoded.size)
        assertEquals("عنوان رئيسي", decoded[0].text)
        assertTrue(decoded[1].style.bold)
        assertEquals("#FEF08A", decoded[1].style.highlightColorHex)
        assertEquals("ب", decoded[2].tableRows[0][1].text)
        assertEquals("https://example.com", decoded[3].linkUrl)
    }

    @Test
    fun `pdf engine safely handles missing and corrupted pdf files`() {
        val missingFile = File(context.cacheDir, "does_not_exist.pdf")
        assertEquals(0, PdfEngine.getPageCount(missingFile))
        assertNull(PdfEngine.renderPageToBitmap(missingFile, 0))

        val corruptFile = File(context.cacheDir, "corrupt_test.pdf").apply {
            writeText("NOT_A_PDF")
        }
        assertEquals(0, PdfEngine.getPageCount(corruptFile))
        assertNull(PdfEngine.renderPageToBitmap(corruptFile, 0))
    }

    @Test
    fun `pdf export does not crash when native pdfium is unavailable on jvm`() {
        val doc = RichDocumentData(
            title = "PDF Test Document - اختبار PDF",
            blocks = listOf(
                DocBlock(type = BlockType.HEADING_2, text = "Section 1"),
                DocBlock(type = BlockType.PARAGRAPH, text = "Hello from Smart Document Editor! مرحباً بكم.")
            )
        )
        val out = ByteArrayOutputStream()
        val result = PdfEngine.exportToStream(context, doc, out)
        // Robolectric 4.16.1 returns a closed native stub for PdfDocument; verify graceful PdfResult handling.
        assertTrue(result is PdfResult.Success || result is PdfResult.Error)
    }

    @Test
    fun `voice dictation manager toggles language and handles missing recognition service safely`() {
        val manager = VoiceDictationManager(context) {}
        assertEquals(DictationLanguage.ARABIC, manager.state.value.language)

        manager.setLanguage(DictationLanguage.ENGLISH)
        assertEquals(DictationLanguage.ENGLISH, manager.state.value.language)
        assertNull(manager.state.value.errorMessage)

        // Start listening and verify clean state handling whether or not the test runtime exposes a service
        manager.startListening(preferOffline = true, isArabicUi = true)
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val afterStart = manager.state.value
        if (!afterStart.isAvailable) {
            assertFalse(afterStart.isListening)
            assertNotNull(afterStart.errorMessage)
        } else {
            assertTrue(afterStart.isListening || afterStart.errorMessage != null)
            manager.stopListening()
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            assertFalse(manager.state.value.isListening)
        }

        manager.clearError()
        assertNull(manager.state.value.errorMessage)
        assertTrue(manager.state.value.packs.containsKey(DictationLanguage.ARABIC))
        assertTrue(manager.state.value.packs.containsKey(DictationLanguage.ENGLISH))
        manager.release()
    }

    @Test
    fun `voice language tag matcher resolves exact dialect and misses cleanly`() {
        assertEquals(
            "ar-SA",
            VoiceDictationManager.resolveMatchingLanguageTag(
                DictationLanguage.ARABIC,
                listOf("ar-EG", "ar-SA", "en-US")
            )
        )
        assertEquals(
            "ar-EG",
            VoiceDictationManager.resolveMatchingLanguageTag(
                DictationLanguage.ARABIC,
                listOf("fr-FR", "ar-EG")
            )
        )
        assertEquals(
            "en_GB",
            VoiceDictationManager.resolveMatchingLanguageTag(
                DictationLanguage.ENGLISH,
                listOf("es-ES", "en_GB")
            )
        )
        assertNull(
            VoiceDictationManager.resolveMatchingLanguageTag(
                DictationLanguage.ARABIC,
                listOf("en-US", "fr-FR")
            )
        )
        assertNull(
            VoiceDictationManager.resolveMatchingLanguageTag(
                DictationLanguage.ARABIC,
                emptyList()
            )
        )
    }

    @Test
    fun `appendDictatedText appends with smart spacing respects undo and inserts new block after table`() {
        val vm = SmartDocViewModel(AppContainer(context))

        // Start with an empty focused paragraph
        vm.insertBlockAfterFocused(BlockType.PARAGRAPH, text = "")
        vm.appendDictatedText("مرحباً")
        assertEquals("مرحباً", vm.editorState.value.focusedBlock?.text)
        assertTrue(vm.editorState.value.canUndo)

        // Appending again adds a single space
        vm.appendDictatedText("بالعالم")
        assertEquals("مرحباً بالعالم", vm.editorState.value.focusedBlock?.text)

        // Trailing space should not double-space
        val blockId = vm.editorState.value.focusedBlock!!.id
        vm.updateBlockText(blockId, "مرحباً ")
        vm.appendDictatedText("بك")
        assertEquals("مرحباً بك", vm.editorState.value.focusedBlock?.text)

        // Blank dictation is ignored
        val countBeforeBlank = vm.editorState.value.blocks.size
        vm.appendDictatedText("   ")
        assertEquals(countBeforeBlank, vm.editorState.value.blocks.size)

        // Undo reverts the last dictated append
        vm.undo()
        assertEquals("مرحباً ", vm.editorState.value.focusedBlock?.text)

        // When focused on a TABLE, dictation inserts a new paragraph block instead of mutating the table
        vm.insertBlockAfterFocused(BlockType.TABLE)
        val tableId = vm.editorState.value.focusedBlock!!.id
        vm.appendDictatedText("ملاحظة صوتية")
        val after = vm.editorState.value.focusedBlock!!
        assertTrue(after.id != tableId)
        assertEquals(BlockType.PARAGRAPH, after.type)
        assertEquals("ملاحظة صوتية", after.text)
    }

    @Test
    fun `ai prompt cloud voice append and close sheet reset work cleanly`() {
        val vm = SmartDocViewModel(AppContainer(context))
        vm.openAiSheet("")
        assertEquals("", vm.aiState.value.promptText)

        vm.appendAiPromptText("اكتب ملخصاً")
        assertEquals("اكتب ملخصاً", vm.aiState.value.promptText)

        vm.appendAiPromptText("عن الذكاء الاصطناعي")
        assertEquals("اكتب ملخصاً عن الذكاء الاصطناعي", vm.aiState.value.promptText)

        vm.appendAiPromptText("   ")
        assertEquals("اكتب ملخصاً عن الذكاء الاصطناعي", vm.aiState.value.promptText)

        vm.setAiVoiceRecording(true, 12)
        assertTrue(vm.aiState.value.isVoiceRecording)
        assertEquals(12, vm.aiState.value.voiceRecordingSeconds)

        vm.closeAiSheet()
        assertFalse(vm.aiState.value.isOpen)
        assertFalse(vm.aiState.value.isVoiceRecording)
        assertEquals(0, vm.aiState.value.voiceRecordingSeconds)
        assertFalse(vm.aiState.value.isVoiceTranscribing)
        assertNull(vm.aiState.value.voiceErrorMessage)
    }

    @Test
    fun `gemini cloud audio transcription rejects offline empty and oversized clips cleanly`() = runTest {
        val container = AppContainer(context)
        val offlineRes = container.aiRepository.transcribeAudioWithGemini(
            audioBytes = byteArrayOf(1, 2, 3),
            isOnline = false
        )
        assertTrue(offlineRes.isFailure)

        val emptyRes = container.aiRepository.transcribeAudioWithGemini(
            audioBytes = byteArrayOf(),
            isOnline = true
        )
        assertTrue(emptyRes.isFailure)

        val tooLargeRes = container.aiRepository.transcribeAudioWithGemini(
            audioBytes = ByteArray(19 * 1024 * 1024),
            isOnline = true
        )
        assertTrue(tooLargeRes.isFailure)
    }

    @Test
    fun `page setup serializer and room draft recovery preserve all layout fields`() = runTest {
        val customSetup = PageSetup(
            sizePreset = PageSizePreset.LETTER,
            orientation = PageOrientation.LANDSCAPE,
            marginsPreset = PageMarginsPreset.CUSTOM,
            marginTopMm = 18f,
            marginBottomMm = 20f,
            marginStartMm = 22f,
            marginEndMm = 15f,
            pageColorHex = "#FAF7F0",
            borderStyle = PageBorderStyle.DOUBLE,
            borderColorHex = "#0F4C4A",
            headerText = "تقرير سري",
            footerText = "محرر المستندات",
            showPageNumbers = true,
            watermarkText = "مسودة"
        )
        val json = DocumentSerializer.pageSetupToJson(customSetup)
        val decoded = DocumentSerializer.pageSetupFromJson(json)
        assertEquals(customSetup, decoded)
        assertEquals(PageSetup(), DocumentSerializer.pageSetupFromJson(""))

        val created = repository.createDocument(
            title = "اختبار الصفحة",
            blocks = listOf(DocBlock(text = "محتوى")),
            pageSetup = customSetup
        )
        val saved = repository.getDocumentById(created.id)!!
        assertEquals(customSetup, DocumentSerializer.pageSetupFromJson(saved.pageSetupJson))

        val draftSetup = customSetup.copy(pageColorHex = "#EFF6FF", watermarkText = "مراجعة")
        repository.saveDraft(created.id, "اختبار الصفحة (مسودة)", listOf(DocBlock(text = "نص")), draftSetup)
        val restored = repository.restoreDraft(created.id)!!
        assertEquals("#EFF6FF", DocumentSerializer.pageSetupFromJson(restored.pageSetupJson).pageColorHex)
        assertEquals("مراجعة", DocumentSerializer.pageSetupFromJson(restored.pageSetupJson).watermarkText)
    }

    @Test
    fun `docx export and import round trip preserves page setup headers footers page breaks and spacing`() {
        val setup = PageSetup(
            sizePreset = PageSizePreset.LETTER,
            orientation = PageOrientation.LANDSCAPE,
            marginsPreset = PageMarginsPreset.CUSTOM,
            marginTopMm = 15f,
            marginBottomMm = 18f,
            marginStartMm = 20f,
            marginEndMm = 25f,
            pageColorHex = "#FAF7F0",
            borderStyle = PageBorderStyle.DOUBLE,
            borderColorHex = "#1E3A8A",
            headerText = "Annual Report",
            footerText = "Confidential",
            showPageNumbers = true
        )
        val original = RichDocumentData(
            title = "Layout Test",
            blocks = listOf(
                DocBlock(
                    type = BlockType.PARAGRAPH,
                    text = "First page paragraph",
                    style = TextStyleSpec(lineSpacing = 1.5f, spaceAfterPt = 12f, indentLevel = 2)
                ),
                DocBlock(type = BlockType.PAGE_BREAK),
                DocBlock(type = BlockType.PARAGRAPH, text = "Second page paragraph")
            ),
            pageSetup = setup
        )

        val outBytes = ByteArrayOutputStream()
        val exportResult = DocxEngine.exportToStream(original, outBytes)
        assertTrue(exportResult is DocxResult.Success)
        val zipBytes = outBytes.toByteArray()

        val entryNames = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                entryNames.add(e.name)
                e = zis.nextEntry
            }
        }
        assertTrue(entryNames.contains("word/settings.xml"))
        assertTrue(entryNames.contains("word/header1.xml"))
        assertTrue(entryNames.contains("word/footer1.xml"))

        val tempImagesDir = File(context.cacheDir, "test_docx_layout").apply { mkdirs() }
        val importResult = DocxEngine.importFromStream(ByteArrayInputStream(zipBytes), tempImagesDir, "Fallback")
        assertTrue(importResult is DocxResult.Success)
        val imported = (importResult as DocxResult.Success).data

        assertEquals(PageSizePreset.LETTER, imported.pageSetup.sizePreset)
        assertEquals(PageOrientation.LANDSCAPE, imported.pageSetup.orientation)
        assertEquals("#FAF7F0", imported.pageSetup.pageColorHex.uppercase())
        assertEquals(PageBorderStyle.DOUBLE, imported.pageSetup.borderStyle)
        assertEquals("#1E3A8A", imported.pageSetup.borderColorHex.uppercase())
        assertTrue(imported.blocks.any { it.type == BlockType.PAGE_BREAK })
        val firstPara = imported.blocks.first { it.text == "First page paragraph" }
        assertEquals(1.5f, firstPara.style.lineSpacing, 0.05f)
        assertEquals(12f, firstPara.style.spaceAfterPt, 0.5f)
        assertEquals(2, firstPara.style.indentLevel)
    }

    @Test
    fun `view model updatePageSetup supports undo redo and updates estimated page count`() {
        val vm = SmartDocViewModel(AppContainer(context))
        assertEquals(PageSizePreset.A4, vm.editorState.value.pageSetup.sizePreset)
        assertEquals(1, vm.editorState.value.estimatedPageCount)

        vm.updatePageSetup { it.copy(pageColorHex = "#FAF7F0", sizePreset = PageSizePreset.LETTER) }
        assertEquals("#FAF7F0", vm.editorState.value.pageSetup.pageColorHex)
        assertEquals(PageSizePreset.LETTER, vm.editorState.value.pageSetup.sizePreset)
        assertTrue(vm.editorState.value.canUndo)

        vm.insertBlockAfterFocused(BlockType.PAGE_BREAK)
        assertEquals(2, vm.editorState.value.estimatedPageCount)

        vm.undo() // undo page break
        assertEquals(1, vm.editorState.value.estimatedPageCount)
        vm.undo() // undo page setup
        assertEquals("#FFFFFF", vm.editorState.value.pageSetup.pageColorHex)
        assertEquals(PageSizePreset.A4, vm.editorState.value.pageSetup.sizePreset)
        vm.redo() // redo page setup
        assertEquals("#FAF7F0", vm.editorState.value.pageSetup.pageColorHex)
    }
}
