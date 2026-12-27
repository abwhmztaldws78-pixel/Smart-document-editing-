package com.example.core

import androidx.compose.runtime.staticCompositionLocalOf

interface AppStrings {
    val isArabic: Boolean
    val appName: String
    val appSubtitle: String
    // Navigation
    val navDocuments: String
    val navOcr: String
    val navPdf: String
    val navSettings: String
    // Status
    val offlineReady: String
    val onlineConnected: String
    val offlineShort: String
    val onlineShort: String
    val saved: String
    val saving: String
    val unsavedChanges: String
    val draftRecoveredBanner: String
    val restoreDraft: String
    val discardDraft: String
    // Library
    val newDocument: String
    val importDocx: String
    val openPdf: String
    val searchDocumentsHint: String
    val allDocuments: String
    val favorites: String
    val newFolder: String
    val folderNameHint: String
    val uncategorized: String
    val sortBy: String
    val sortUpdated: String
    val sortCreated: String
    val sortTitle: String
    val sortWords: String
    val emptyLibraryTitle: String
    val emptyLibrarySubtitle: String
    val emptySearchTitle: String
    val words: String
    val chars: String
    val blocks: String
    val rename: String
    val duplicate: String
    val moveToFolder: String
    val delete: String
    val pin: String
    val unpin: String
    val favorite: String
    val unfavorite: String
    val deleteConfirmTitle: String
    val deleteConfirmBody: String
    val cancel: String
    val confirm: String
    val save: String
    val close: String
    val ok: String
    val untitledDoc: String
    val copySuffix: String
    val documentCreated: String
    val documentDuplicated: String
    val documentDeleted: String
    val documentMoved: String
    val documentRenamed: String
    val folderCreated: String
    val folderDeleted: String
    // Editor
    val docTitleHint: String
    val paragraphHint: String
    val heading1: String
    val heading2: String
    val heading3: String
    val normalText: String
    val quote: String
    val codeBlock: String
    val bulletList: String
    val numberedList: String
    val checklist: String
    val table: String
    val image: String
    val link: String
    val undo: String
    val redo: String
    val copyAll: String
    val pasteBlock: String
    val findInDoc: String
    val findHint: String
    val replaceHint: String
    val replaceOne: String
    val replaceAll: String
    val matchesFound: String
    val noMatches: String
    val exportDocx: String
    val exportPdf: String
    val printDoc: String
    val shareDoc: String
    val previewPdf: String
    val aiAssistant: String
    val fontLabel: String
    val sizeLabel: String
    val colorLabel: String
    val highlightLabel: String
    val alignStart: String
    val alignCenter: String
    val alignEnd: String
    val alignJustify: String
    val addBlock: String
    val addRow: String
    val removeRow: String
    val addColumn: String
    val removeColumn: String
    val moveUp: String
    val moveDown: String
    val deleteBlock: String
    val linkTextHint: String
    val linkUrlHint: String
    val invalidUrl: String
    val imageCaptionHint: String
    val openLink: String
    val copiedToClipboard: String
    val clipboardEmpty: String
    val exportSuccessDocx: String
    val exportSuccessPdf: String
    val importSuccessDocx: String
    val importErrorDocx: String
    val exportError: String
    val printError: String
    val draftRestoredMsg: String
    val docSavedMsg: String
    val moreOptions: String
    val insertMenu: String
    val formattingMenu: String
    val textDirectionRtl: String
    val textDirectionLtr: String
    // OCR
    val ocrTitle: String
    val ocrSubtitle: String
    val pickImage: String
    val pickScannedPdf: String
    val ocrLanguageLabel: String
    val ocrArabic: String
    val ocrEnglish: String
    val ocrBilingual: String
    val ocrModeOfflineLatin: String
    val ocrModeCloudArabic: String
    val ocrOfflineWarning: String
    val extractText: String
    val extracting: String
    val ocrResultTitle: String
    val copyExtracted: String
    val createDocFromOcr: String
    val appendToCurrentDoc: String
    val ocrEmptyResult: String
    val pdfPageIndicator: String
    // PDF Viewer
    val pdfViewerTitle: String
    val pdfPickHint: String
    val sendPageToOcr: String
    val pdfLoadError: String
    val prevPage: String
    val nextPage: String
    // AI Assistant
    val aiTitle: String
    val aiRequiresInternet: String
    val aiOfflineNotice: String
    val aiPromptHint: String
    val aiActionWrite: String
    val aiActionExpand: String
    val aiActionSummarize: String
    val aiActionProofread: String
    val aiActionRephrase: String
    val aiActionTranslate: String
    val aiToneLabel: String
    val toneFormal: String
    val toneSimple: String
    val toneAcademic: String
    val toneCreative: String
    val targetLangLabel: String
    val runAi: String
    val aiGenerating: String
    val aiInsertIntoDoc: String
    val aiReplaceSelected: String
    val aiCopyResult: String
    val aiProviderFirebaseLabel: String
    val aiProviderCustomLabel: String
    // Settings
    val settingsTitle: String
    val sectionAppearance: String
    val languageLabel: String
    val arabicLang: String
    val englishLang: String
    val themeLabel: String
    val themeSystem: String
    val themeLight: String
    val themeDark: String
    val sectionEditor: String
    val autoSaveLabel: String
    val autoSaveDesc: String
    val defaultFontLabel: String
    val sectionAi: String
    val aiProviderSelect: String
    val aiProviderFirebaseDesc: String
    val aiProviderCustomDesc: String
    val endpointUrlLabel: String
    val modelNameLabel: String
    val apiKeyLabel: String
    val apiKeyPlaceholder: String
    val apiKeySavedBadge: String
    val saveApiKey: String
    val clearApiKey: String
    val keyStoredSecurelyNote: String
    val testConnection: String
    val connectionSuccess: String
    val sectionStorage: String
    val storageOfflineNote: String
    val storageDocsCount: String
    val versionLabel: String
    val back: String
    val clearSearch: String
    val editDocument: String
    val noDocOpenForAppend: String
    val textAppended: String
    val cellHint: String
    val tableHeaderHint: String
    val bold: String
    val italic: String
    val underline: String
    val strikethrough: String
    val clearHighlight: String
    val settingsSaved: String
    val apiKeyCleared: String
    val apiKeySaveFailed: String
    val selectColor: String
    val exportToDevice: String
    val quickActions: String
    val recentDocuments: String
    val viewAll: String
    val folderAllFilter: String
    // Voice dictation
    val voiceDictation: String
    val voiceListening: String
    val voiceStop: String
    val voicePermissionDenied: String
    val voiceUnavailable: String
    val voiceErrorGeneric: String
    val voiceOfflineHint: String
    val sectionOfflineVoice: String
    val offlineVoiceDesc: String
    val voicePackArabicLabel: String
    val voicePackEnglishLabel: String
    val voicePackInstalled: String
    val voicePackChecking: String
    val voicePackDownload: String
    val voicePackDownloading: String
    val voicePackScheduled: String
    val voicePackUnsupported: String
    val voicePackOpenSettings: String
    val voicePackRefresh: String
    val voicePackLocalBadge: String
    val voicePackRequiredOffline: String
    val voicePackNeedsSystemNote: String
    // AI Assistant cloud voice input
    val aiCloudMic: String
    val aiCloudMicStop: String
    val aiCloudMicRecording: String
    val aiCloudMicTranscribing: String
    val aiCloudMicOfflineNote: String
    val aiCloudMicEmpty: String
    val aiCloudMicError: String
    // Page setup & Word-grade layout
    val pageSetup: String
    val pages: String
    val paperSizeLabel: String
    val orientationLabel: String
    val orientationPortrait: String
    val orientationLandscape: String
    val marginsLabel: String
    val marginNormal: String
    val marginNarrow: String
    val marginModerate: String
    val marginWide: String
    val marginCustom: String
    val marginTop: String
    val marginBottom: String
    val marginStart: String
    val marginEnd: String
    val pageColorLabel: String
    val pageBorderLabel: String
    val borderNone: String
    val borderThin: String
    val borderDouble: String
    val borderThick: String
    val borderColorLabel: String
    val headerLabel: String
    val headerHint: String
    val footerLabel: String
    val footerHint: String
    val showPageNumbersLabel: String
    val watermarkLabel: String
    val watermarkHint: String
    val pageBreak: String
    val pageBreakMarker: String
    val lineSpacingLabel: String
    val spaceAfterLabel: String
    val indentIncrease: String
    val indentDecrease: String
    val customHexLabel: String
    val applyColor: String
    val pagePreviewLabel: String
    // App UI Color Palettes
    val appColorPaletteLabel: String
    val paletteEmerald: String
    val paletteBlue: String
    val paletteBurgundy: String
    val palettePurple: String
    val paletteForest: String
    val paletteObsidian: String
}


object ArabicStrings : AppStrings {
    override val isArabic = true
    override val appName = "محرر المستندات الذكي"
    override val appSubtitle = "يعمل دون إنترنت • عربي RTL وإنجليزي"
    override val navDocuments = "المستندات"
    override val navOcr = "استخراج OCR"
    override val navPdf = "عارض PDF"
    override val navSettings = "الإعدادات"
    override val offlineReady = "جاهز للعمل دون إنترنت"
    override val onlineConnected = "متصل بالإنترنت"
    override val offlineShort = "دون إنترنت"
    override val onlineShort = "متصل"
    override val saved = "تم الحفظ"
    override val saving = "جارٍ الحفظ..."
    override val unsavedChanges = "تعديلات غير محفوظة"
    override val draftRecoveredBanner = "تم العثور على مسودة غير محفوظة لهذا المستند"
    override val restoreDraft = "استعادة المسودة"
    override val discardDraft = "تجاهل"
    override val newDocument = "مستند جديد"
    override val importDocx = "استيراد DOCX"
    override val openPdf = "فتح PDF"
    override val searchDocumentsHint = "ابحث في العناوين والمحتوى..."
    override val allDocuments = "الكل"
    override val favorites = "المفضلة"
    override val newFolder = "مجلد جديد"
    override val folderNameHint = "اسم المجلد"
    override val uncategorized = "بدون مجلد"
    override val sortBy = "فرز حسب"
    override val sortUpdated = "آخر تعديل"
    override val sortCreated = "تاريخ الإنشاء"
    override val sortTitle = "الاسم"
    override val sortWords = "عدد الكلمات"
    override val emptyLibraryTitle = "مساحتك الكتابية جاهزة"
    override val emptyLibrarySubtitle = "أنشئ مستنداً جديداً أو استورد ملف DOCX أو استخرج نصاً من صورة."
    override val emptySearchTitle = "لا توجد مستندات مطابقة للبحث"
    override val words = "كلمة"
    override val chars = "حرف"
    override val blocks = "فقرة"
    override val rename = "إعادة تسمية"
    override val duplicate = "إنشاء نسخة"
    override val moveToFolder = "نقل إلى مجلد"
    override val delete = "حذف"
    override val pin = "تثبيت"
    override val unpin = "إلغاء التثبيت"
    override val favorite = "إضافة للمفضلة"
    override val unfavorite = "إزالة من المفضلة"
    override val deleteConfirmTitle = "تأكيد الحذف"
    override val deleteConfirmBody = "سيتم حذف هذا المستند نهائياً من الجهاز. هل تريد المتابعة؟"
    override val cancel = "إلغاء"
    override val confirm = "تأكيد"
    override val save = "حفظ"
    override val close = "إغلاق"
    override val ok = "حسناً"
    override val untitledDoc = "مستند بدون عنوان"
    override val copySuffix = "(نسخة)"
    override val documentCreated = "تم إنشاء المستند"
    override val documentDuplicated = "تم إنشاء نسخة من المستند"
    override val documentDeleted = "تم حذف المستند"
    override val documentMoved = "تم نقل المستند"
    override val documentRenamed = "تمت إعادة التسمية"
    override val folderCreated = "تم إنشاء المجلد"
    override val folderDeleted = "تم حذف المجلد"
    override val docTitleHint = "عنوان المستند..."
    override val paragraphHint = "اكتب هنا..."
    override val heading1 = "عنوان 1"
    override val heading2 = "عنوان 2"
    override val heading3 = "عنوان 3"
    override val normalText = "فقرة"
    override val quote = "اقتباس"
    override val codeBlock = "كود"
    override val bulletList = "قائمة نقطية"
    override val numberedList = "قائمة مرقمة"
    override val checklist = "قائمة مهام"
    override val table = "جدول"
    override val image = "صورة"
    override val link = "رابط"
    override val undo = "تراجع"
    override val redo = "إعادة"
    override val copyAll = "نسخ المستند"
    override val pasteBlock = "لصق كفقرة"
    override val findInDoc = "بحث واستبدال"
    override val findHint = "ابحث داخل المستند..."
    override val replaceHint = "استبدال بـ..."
    override val replaceOne = "استبدال"
    override val replaceAll = "استبدال الكل"
    override val matchesFound = "نتيجة"
    override val noMatches = "لا توجد نتائج مطابقة"
    override val exportDocx = "تصدير DOCX"
    override val exportPdf = "تصدير PDF"
    override val printDoc = "طباعة"
    override val shareDoc = "مشاركة"
    override val previewPdf = "معاينة PDF"
    override val aiAssistant = "مساعد الذكاء الاصطناعي"
    override val fontLabel = "الخط"
    override val sizeLabel = "الحجم"
    override val colorLabel = "اللون"
    override val highlightLabel = "تمييز"
    override val alignStart = "بداية"
    override val alignCenter = "وسط"
    override val alignEnd = "نهاية"
    override val alignJustify = "ضبط"
    override val addBlock = "إضافة"
    override val addRow = "إضافة صف"
    override val removeRow = "حذف صف"
    override val addColumn = "إضافة عمود"
    override val removeColumn = "حذف عمود"
    override val moveUp = "تحريك لأعلى"
    override val moveDown = "تحريك لأسفل"
    override val deleteBlock = "حذف العنصر"
    override val linkTextHint = "نص الرابط"
    override val linkUrlHint = "https://example.com"
    override val invalidUrl = "الرجاء إدخال رابط صالح يبدأ بـ http:// أو https://"
    override val imageCaptionHint = "وصف الصورة (اختياري)"
    override val openLink = "فتح الرابط"
    override val copiedToClipboard = "تم النسخ إلى الحافظة"
    override val clipboardEmpty = "الحافظة فارغة"
    override val exportSuccessDocx = "تم تصدير ملف DOCX بنجاح"
    override val exportSuccessPdf = "تم تصدير ملف PDF بنجاح"
    override val importSuccessDocx = "تم استيراد ملف DOCX بنجاح"
    override val importErrorDocx = "تعذر قراءة ملف DOCX. تأكد أنه غير تالف أو محمي بكلمة مرور."
    override val exportError = "تعذر تصدير الملف"
    override val printError = "تعذر بدء الطباعة على هذا الجهاز"
    override val draftRestoredMsg = "تمت استعادة المسودة بنجاح"
    override val docSavedMsg = "تم حفظ المستند محلياً"
    override val moreOptions = "خيارات إضافية"
    override val insertMenu = "إدراج عنصر"
    override val formattingMenu = "التنسيق"
    override val textDirectionRtl = "يمين لليسار"
    override val textDirectionLtr = "يسار لليمين"
    override val ocrTitle = "استخراج النصوص (OCR)"
    override val ocrSubtitle = "استخرج النص من الصور أو ملفات PDF الممسوحة ضوئياً"
    override val pickImage = "اختيار صورة"
    override val pickScannedPdf = "اختيار PDF ممسوح"
    override val ocrLanguageLabel = "لغة النص"
    override val ocrArabic = "العربية"
    override val ocrEnglish = "الإنجليزية"
    override val ocrBilingual = "عربي + إنجليزي"
    override val ocrModeOfflineLatin = "يعمل محلياً دون إنترنت (ML Kit - إنجليزي/لاتيني)"
    override val ocrModeCloudArabic = "يستخدم رؤية Gemini السحابية للعربية (يتطلب إنترنت)"
    override val ocrOfflineWarning = "استخراج العربية يتطلب اتصالاً بالإنترنت. يمكنك التبديل للإنجليزية للعمل دون إنترنت."
    override val extractText = "استخراج النص"
    override val extracting = "جارٍ استخراج النص..."
    override val ocrResultTitle = "النص المستخرج"
    override val copyExtracted = "نسخ النص"
    override val createDocFromOcr = "حفظ كمستند جديد"
    override val appendToCurrentDoc = "إضافة للمستند المفتوح"
    override val ocrEmptyResult = "لم يتم العثور على نص واضح في الصورة."
    override val pdfPageIndicator = "صفحة"
    override val pdfViewerTitle = "عارض ملفات PDF"
    override val pdfPickHint = "اختر ملف PDF من جهازك لعرضه أو طباعته أو استخراج نصه"
    override val sendPageToOcr = "استخراج نص الصفحة"
    override val pdfLoadError = "تعذر فتح ملف PDF المحدد."
    override val prevPage = "السابقة"
    override val nextPage = "التالية"
    override val aiTitle = "مساعد الكتابة الذكي"
    override val aiRequiresInternet = "يتطلب اتصالاً بالإنترنت • لا يُخزَّن نصك داخل التطبيق"
    override val aiOfflineNotice = "لا يوجد اتصال بالإنترنت حالياً. يمكنك مواصلة تحرير المستندات محلياً دون انقطاع، وستعود ميزات الذكاء الاصطناعي فور عودة الاتصال."
    override val aiPromptHint = "اكتب تعليماتك أو الموضوع الذي تريد كتابته..."
    override val aiActionWrite = "كتابة"
    override val aiActionExpand = "توسيع"
    override val aiActionSummarize = "تلخيص"
    override val aiActionProofread = "تدقيق"
    override val aiActionRephrase = "إعادة صياغة"
    override val aiActionTranslate = "ترجمة"
    override val aiToneLabel = "الأسلوب"
    override val toneFormal = "رسمي"
    override val toneSimple = "مبسّط"
    override val toneAcademic = "أكاديمي"
    override val toneCreative = "إبداعي"
    override val targetLangLabel = "اللغة الهدف"
    override val runAi = "تنفيذ الطلب"
    override val aiGenerating = "جارٍ التوليد..."
    override val aiInsertIntoDoc = "إدراج في المستند"
    override val aiReplaceSelected = "استبدال الفقرة المحددة"
    override val aiCopyResult = "نسخ النتيجة"
    override val aiProviderFirebaseLabel = "Gemini المدمج (Firebase AI Logic)"
    override val aiProviderCustomLabel = "مزود مخصص (OpenAI-Compatible)"
    override val settingsTitle = "الإعدادات"
    override val sectionAppearance = "المظهر واللغة"
    override val languageLabel = "لغة الواجهة والاتجاه"
    override val arabicLang = "العربية (RTL)"
    override val englishLang = "English (LTR)"
    override val themeLabel = "السمة"
    override val themeSystem = "النظام"
    override val themeLight = "فاتح"
    override val themeDark = "داكن"
    override val sectionEditor = "المحرر والحفظ"
    override val autoSaveLabel = "الحفظ التلقائي للمسودات"
    override val autoSaveDesc = "يحفظ تعديلاتك تلقائياً في قاعدة Room لاستعادتها عند الإغلاق المفاجئ."
    override val defaultFontLabel = "الخط الافتراضي"
    override val sectionAi = "مزود الذكاء الاصطناعي (اختياري)"
    override val aiProviderSelect = "اختيار المزود"
    override val aiProviderFirebaseDesc = "يعمل عبر App Check دون الحاجة لإدخال مفتاح API. يتطلب إنترنت."
    override val aiProviderCustomDesc = "استخدم نقطة نهاية متوافقة مع OpenAI وأدخل مفتاحك الشخصي. يُشفَّر المفتاح بـ Android Keystore."
    override val endpointUrlLabel = "عنوان API Endpoint"
    override val modelNameLabel = "اسم النموذج"
    override val apiKeyLabel = "مفتاح API الشخصي"
    override val apiKeyPlaceholder = "أدخل مفتاحك (لا يُحفظ بنص مكشوف)"
    override val apiKeySavedBadge = "مفتاح محفوظ ومشفّر"
    override val saveApiKey = "حفظ المفتاح"
    override val clearApiKey = "مسح المفتاح"
    override val keyStoredSecurelyNote = "يُشفّر المفتاح محلياً باستخدام Android Keystore (AES-256-GCM) ولا يُدمج في ملف APK."
    override val testConnection = "اختبار الاتصال"
    override val connectionSuccess = "تم الاتصال بالمزود بنجاح"
    override val sectionStorage = "التخزين والعمل دون إنترنت"
    override val storageOfflineNote = "جميع مستنداتك ومجلداتك وصورك محفوظة محلياً داخل قاعدة بيانات Room وتخزين التطبيق الآمن."
    override val storageDocsCount = "عدد المستندات المحفوظة"
    override val versionLabel = "الإصدار"
    override val back = "رجوع"
    override val clearSearch = "مسح البحث"
    override val editDocument = "تحرير المستند"
    override val noDocOpenForAppend = "يرجى فتح مستند أولاً أو اختيار حفظ كمستند جديد."
    override val textAppended = "تمت إضافة النص إلى المستند"
    override val cellHint = "خلية"
    override val tableHeaderHint = "عنوان عمود"
    override val bold = "عريض"
    override val italic = "مائل"
    override val underline = "تسطير"
    override val strikethrough = "يتوسطه خط"
    override val clearHighlight = "بدون تمييز"
    override val settingsSaved = "تم حفظ الإعدادات"
    override val apiKeyCleared = "تم حذف المفتاح"
    override val apiKeySaveFailed = "تعذر تشفير المفتاح على هذا الجهاز"
    override val selectColor = "اختر لوناً"
    override val exportToDevice = "حفظ على الجهاز"
    override val quickActions = "إجراءات سريعة"
    override val recentDocuments = "مستنداتك"
    override val viewAll = "عرض الكل"
    override val folderAllFilter = "كل المجلدات"
    override val voiceDictation = "إملاء صوتي"
    override val voiceListening = "جارٍ الاستماع..."
    override val voiceStop = "إيقاف"
    override val voicePermissionDenied = "يلزم منح صلاحية الميكروفون لاستخدام الإملاء الصوتي."
    override val voiceUnavailable = "خدمة التعرّف على الصوت غير متوفرة على هذا الجهاز."
    override val voiceErrorGeneric = "تعذر تشغيل الإملاء الصوتي. حاول مجدداً."
    override val voiceOfflineHint = "يعمل محلياً إذا كانت حزمة اللغة الصوتية مثبتة على جهازك."
    override val sectionOfflineVoice = "حزم الإملاء الصوتي دون إنترنت"
    override val offlineVoiceDesc = "نزّل ملف اللغة مرة واحدة عبر نظام أندرويد ليعمل الإملاء الصوتي محلياً داخل التطبيق بدون إنترنت."
    override val voicePackArabicLabel = "اللغة العربية (ar)"
    override val voicePackEnglishLabel = "اللغة الإنجليزية (en)"
    override val voicePackInstalled = "مثبتة • تعمل دون إنترنت"
    override val voicePackChecking = "جارٍ التحقق..."
    override val voicePackDownload = "تنزيل"
    override val voicePackDownloading = "جارٍ التنزيل"
    override val voicePackScheduled = "تمت جدولة تنزيل حزمة اللغة عبر النظام. ستعمل دون إنترنت فور اكتمالها."
    override val voicePackUnsupported = "غير مدعومة محلياً على هذا الجهاز"
    override val voicePackOpenSettings = "إعدادات الصوت بالنظام"
    override val voicePackRefresh = "تحديث الحالة"
    override val voicePackLocalBadge = "محلي • دون إنترنت"
    override val voicePackRequiredOffline = "حزمة اللغة غير منزّلة على الجهاز بعد. اضغط «تنزيل» لتحميلها والعمل دون إنترنت."
    override val voicePackNeedsSystemNote = "يمكنك تنزيل حزمة الصوت دون إنترنت من إعدادات الإدخال الصوتي في جهازك."
    override val aiCloudMic = "إملاء سحابي للذكاء الاصطناعي"
    override val aiCloudMicStop = "إيقاف وتحويل إلى نص"
    override val aiCloudMicRecording = "جارٍ التسجيل السحابي..."
    override val aiCloudMicTranscribing = "جارٍ تحويل الصوت إلى نص عبر Gemini..."
    override val aiCloudMicOfflineNote = "الإملاء السحابي يحتاج إنترنت. يمكنك استخدام الميكروفون المحلي في المحرر عند الانقطاع."
    override val aiCloudMicEmpty = "لم يُلتقط كلام واضح. حاول التحدث مجدداً."
    override val aiCloudMicError = "تعذر تسجيل الصوت. حاول مجدداً."
    override val pageSetup = "إعداد الصفحة"
    override val pages = "صفحة"
    override val paperSizeLabel = "حجم الورقة"
    override val orientationLabel = "الاتجاه"
    override val orientationPortrait = "عمودي"
    override val orientationLandscape = "أفقي"
    override val marginsLabel = "الهوامش"
    override val marginNormal = "عادي"
    override val marginNarrow = "ضيق"
    override val marginModerate = "متوسط"
    override val marginWide = "واسع"
    override val marginCustom = "مخصص"
    override val marginTop = "أعلى"
    override val marginBottom = "أسفل"
    override val marginStart = "بداية"
    override val marginEnd = "نهاية"
    override val pageColorLabel = "لون الصفحة"
    override val pageBorderLabel = "إطار الصفحة"
    override val borderNone = "بدون"
    override val borderThin = "رفيع"
    override val borderDouble = "مزدوج"
    override val borderThick = "سميك"
    override val borderColorLabel = "لون الإطار"
    override val headerLabel = "رأس الصفحة"
    override val headerHint = "نص اختياري يظهر أعلى كل صفحة"
    override val footerLabel = "تذييل الصفحة"
    override val footerHint = "نص اختياري يظهر أسفل كل صفحة"
    override val showPageNumbersLabel = "إظهار أرقام الصفحات"
    override val watermarkLabel = "علامة مائية"
    override val watermarkHint = "مثال: مسودة / سري"
    override val pageBreak = "فاصل صفحة"
    override val pageBreakMarker = "فاصل صفحة — بداية صفحة جديدة"
    override val lineSpacingLabel = "تباعد الأسطر"
    override val spaceAfterLabel = "تباعد بعد الفقرة"
    override val indentIncrease = "زيادة المسافة البادئة"
    override val indentDecrease = "تقليل المسافة البادئة"
    override val customHexLabel = "لون مخصص (#RRGGBB)"
    override val applyColor = "تطبيق"
    override val pagePreviewLabel = "معاينة الصفحة"
    override val appColorPaletteLabel = "ألوان واجهة التطبيق"
    override val paletteEmerald = "زمردي"
    override val paletteBlue = "أزرق ملكي"
    override val paletteBurgundy = "عنابي"
    override val palettePurple = "أرجواني"
    override val paletteForest = "أخضر داكن"
    override val paletteObsidian = "رمادي داكن"
}


object EnglishStrings : AppStrings {
    override val isArabic = false
    override val appName = "Smart Document Editor"
    override val appSubtitle = "Offline-first • Arabic RTL & English"
    override val navDocuments = "Documents"
    override val navOcr = "OCR Scan"
    override val navPdf = "PDF Viewer"
    override val navSettings = "Settings"
    override val offlineReady = "Offline Ready"
    override val onlineConnected = "Online"
    override val offlineShort = "Offline"
    override val onlineShort = "Online"
    override val saved = "Saved"
    override val saving = "Saving..."
    override val unsavedChanges = "Unsaved changes"
    override val draftRecoveredBanner = "An unsaved draft was found for this document"
    override val restoreDraft = "Restore Draft"
    override val discardDraft = "Discard"
    override val newDocument = "New Document"
    override val importDocx = "Import DOCX"
    override val openPdf = "Open PDF"
    override val searchDocumentsHint = "Search titles and content..."
    override val allDocuments = "All"
    override val favorites = "Favorites"
    override val newFolder = "New Folder"
    override val folderNameHint = "Folder name"
    override val uncategorized = "No Folder"
    override val sortBy = "Sort by"
    override val sortUpdated = "Last Updated"
    override val sortCreated = "Created Date"
    override val sortTitle = "Title"
    override val sortWords = "Word Count"
    override val emptyLibraryTitle = "Your writing desk is ready"
    override val emptyLibrarySubtitle = "Create a new document, import a DOCX file, or extract text from an image."
    override val emptySearchTitle = "No documents match your search"
    override val words = "words"
    override val chars = "chars"
    override val blocks = "blocks"
    override val rename = "Rename"
    override val duplicate = "Duplicate"
    override val moveToFolder = "Move to Folder"
    override val delete = "Delete"
    override val pin = "Pin"
    override val unpin = "Unpin"
    override val favorite = "Add to Favorites"
    override val unfavorite = "Remove Favorite"
    override val deleteConfirmTitle = "Confirm Delete"
    override val deleteConfirmBody = "This document will be permanently removed from your device. Continue?"
    override val cancel = "Cancel"
    override val confirm = "Confirm"
    override val save = "Save"
    override val close = "Close"
    override val ok = "OK"
    override val untitledDoc = "Untitled Document"
    override val copySuffix = "(Copy)"
    override val documentCreated = "Document created"
    override val documentDuplicated = "Document duplicated"
    override val documentDeleted = "Document deleted"
    override val documentMoved = "Document moved"
    override val documentRenamed = "Document renamed"
    override val folderCreated = "Folder created"
    override val folderDeleted = "Folder deleted"
    override val docTitleHint = "Document title..."
    override val paragraphHint = "Start typing..."
    override val heading1 = "Heading 1"
    override val heading2 = "Heading 2"
    override val heading3 = "Heading 3"
    override val normalText = "Paragraph"
    override val quote = "Quote"
    override val codeBlock = "Code"
    override val bulletList = "Bullet List"
    override val numberedList = "Numbered List"
    override val checklist = "Checklist"
    override val table = "Table"
    override val image = "Image"
    override val link = "Link"
    override val undo = "Undo"
    override val redo = "Redo"
    override val copyAll = "Copy Document"
    override val pasteBlock = "Paste as Block"
    override val findInDoc = "Find & Replace"
    override val findHint = "Find in document..."
    override val replaceHint = "Replace with..."
    override val replaceOne = "Replace"
    override val replaceAll = "Replace All"
    override val matchesFound = "matches"
    override val noMatches = "No matches found"
    override val exportDocx = "Export DOCX"
    override val exportPdf = "Export PDF"
    override val printDoc = "Print"
    override val shareDoc = "Share"
    override val previewPdf = "Preview PDF"
    override val aiAssistant = "AI Assistant"
    override val fontLabel = "Font"
    override val sizeLabel = "Size"
    override val colorLabel = "Color"
    override val highlightLabel = "Highlight"
    override val alignStart = "Start"
    override val alignCenter = "Center"
    override val alignEnd = "End"
    override val alignJustify = "Justify"
    override val addBlock = "Add"
    override val addRow = "Add Row"
    override val removeRow = "Remove Row"
    override val addColumn = "Add Column"
    override val removeColumn = "Remove Column"
    override val moveUp = "Move Up"
    override val moveDown = "Move Down"
    override val deleteBlock = "Delete Block"
    override val linkTextHint = "Link text"
    override val linkUrlHint = "https://example.com"
    override val invalidUrl = "Please enter a valid http:// or https:// URL"
    override val imageCaptionHint = "Image caption (optional)"
    override val openLink = "Open Link"
    override val copiedToClipboard = "Copied to clipboard"
    override val clipboardEmpty = "Clipboard is empty"
    override val exportSuccessDocx = "DOCX exported successfully"
    override val exportSuccessPdf = "PDF exported successfully"
    override val importSuccessDocx = "DOCX imported successfully"
    override val importErrorDocx = "Could not read DOCX file. Make sure it is not corrupted or password-protected."
    override val exportError = "Export failed"
    override val printError = "Could not start printing on this device"
    override val draftRestoredMsg = "Draft restored"
    override val docSavedMsg = "Document saved locally"
    override val moreOptions = "More options"
    override val insertMenu = "Insert"
    override val formattingMenu = "Format"
    override val textDirectionRtl = "RTL"
    override val textDirectionLtr = "LTR"
    override val ocrTitle = "Text Extraction (OCR)"
    override val ocrSubtitle = "Extract text from images or scanned PDF pages"
    override val pickImage = "Pick Image"
    override val pickScannedPdf = "Pick Scanned PDF"
    override val ocrLanguageLabel = "Text Language"
    override val ocrArabic = "Arabic"
    override val ocrEnglish = "English"
    override val ocrBilingual = "Arabic + English"
    override val ocrModeOfflineLatin = "On-device offline OCR (ML Kit - English/Latin)"
    override val ocrModeCloudArabic = "Cloud Gemini Vision OCR for Arabic (requires internet)"
    override val ocrOfflineWarning = "Arabic OCR requires an internet connection. Switch to English for offline scanning."
    override val extractText = "Extract Text"
    override val extracting = "Extracting text..."
    override val ocrResultTitle = "Extracted Text"
    override val copyExtracted = "Copy Text"
    override val createDocFromOcr = "Save as New Document"
    override val appendToCurrentDoc = "Append to Open Document"
    override val ocrEmptyResult = "No readable text found in this image."
    override val pdfPageIndicator = "Page"
    override val pdfViewerTitle = "PDF Viewer"
    override val pdfPickHint = "Choose a PDF from your device to view, print, or run OCR"
    override val sendPageToOcr = "Run OCR on Page"
    override val pdfLoadError = "Could not open the selected PDF file."
    override val prevPage = "Previous"
    override val nextPage = "Next"
    override val aiTitle = "AI Writing Assistant"
    override val aiRequiresInternet = "Requires internet • Never claims offline AI"
    override val aiOfflineNotice = "You are offline. Document editing continues seamlessly on your device; AI features will resume once connected."
    override val aiPromptHint = "Enter instructions or a topic to write about..."
    override val aiActionWrite = "Write"
    override val aiActionExpand = "Expand"
    override val aiActionSummarize = "Summarize"
    override val aiActionProofread = "Proofread"
    override val aiActionRephrase = "Rephrase"
    override val aiActionTranslate = "Translate"
    override val aiToneLabel = "Tone"
    override val toneFormal = "Formal"
    override val toneSimple = "Simple"
    override val toneAcademic = "Academic"
    override val toneCreative = "Creative"
    override val targetLangLabel = "Target Language"
    override val runAi = "Generate"
    override val aiGenerating = "Generating..."
    override val aiInsertIntoDoc = "Insert into Document"
    override val aiReplaceSelected = "Replace Selected Block"
    override val aiCopyResult = "Copy Result"
    override val aiProviderFirebaseLabel = "Built-in Gemini (Firebase AI Logic)"
    override val aiProviderCustomLabel = "Custom Provider (OpenAI-Compatible)"
    override val settingsTitle = "Settings"
    override val sectionAppearance = "Appearance & Language"
    override val languageLabel = "Interface Language & Direction"
    override val arabicLang = "العربية (RTL)"
    override val englishLang = "English (LTR)"
    override val themeLabel = "Theme"
    override val themeSystem = "System"
    override val themeLight = "Light"
    override val themeDark = "Dark"
    override val sectionEditor = "Editor & Auto-Save"
    override val autoSaveLabel = "Automatic Draft Saving"
    override val autoSaveDesc = "Saves edits automatically to Room so unsaved drafts can be recovered."
    override val defaultFontLabel = "Default Font"
    override val sectionAi = "AI Provider (Optional)"
    override val aiProviderSelect = "Select Provider"
    override val aiProviderFirebaseDesc = "Secured by App Check with no API key required. Requires internet."
    override val aiProviderCustomDesc = "Connect an OpenAI-compatible endpoint with your own key stored encrypted in Android Keystore."
    override val endpointUrlLabel = "API Endpoint URL"
    override val modelNameLabel = "Model Name"
    override val apiKeyLabel = "Personal API Key"
    override val apiKeyPlaceholder = "Enter your key (never stored in plaintext)"
    override val apiKeySavedBadge = "Key saved & encrypted"
    override val saveApiKey = "Save Key"
    override val clearApiKey = "Clear Key"
    override val keyStoredSecurelyNote = "Keys are encrypted locally with Android Keystore (AES-256-GCM) and never hardcoded in the APK."
    override val testConnection = "Test Connection"
    override val connectionSuccess = "Provider connection succeeded"
    override val sectionStorage = "Offline Storage"
    override val storageOfflineNote = "All documents, folders, and inserted images live locally in Room and internal app storage."
    override val storageDocsCount = "Saved documents"
    override val versionLabel = "Version"
    override val back = "Back"
    override val clearSearch = "Clear search"
    override val editDocument = "Edit document"
    override val noDocOpenForAppend = "Open a document first or save as a new document."
    override val textAppended = "Text appended to document"
    override val cellHint = "Cell"
    override val tableHeaderHint = "Header"
    override val bold = "Bold"
    override val italic = "Italic"
    override val underline = "Underline"
    override val strikethrough = "Strikethrough"
    override val clearHighlight = "No highlight"
    override val settingsSaved = "Settings saved"
    override val apiKeyCleared = "API key cleared"
    override val apiKeySaveFailed = "Failed to encrypt API key on this device"
    override val selectColor = "Pick a color"
    override val exportToDevice = "Save to device"
    override val quickActions = "Quick Actions"
    override val recentDocuments = "Your Documents"
    override val viewAll = "View All"
    override val folderAllFilter = "All Folders"
    override val voiceDictation = "Voice dictation"
    override val voiceListening = "Listening..."
    override val voiceStop = "Stop"
    override val voicePermissionDenied = "Microphone permission is required for voice dictation."
    override val voiceUnavailable = "Speech recognition service is not available on this device."
    override val voiceErrorGeneric = "Could not start voice dictation. Please try again."
    override val voiceOfflineHint = "Works offline when the language speech pack is installed on your device."
    override val sectionOfflineVoice = "Offline Voice Packs"
    override val offlineVoiceDesc = "Download a language pack once via Android to run voice dictation locally without internet."
    override val voicePackArabicLabel = "Arabic (ar)"
    override val voicePackEnglishLabel = "English (en)"
    override val voicePackInstalled = "Installed • Offline Ready"
    override val voicePackChecking = "Checking..."
    override val voicePackDownload = "Download"
    override val voicePackDownloading = "Downloading"
    override val voicePackScheduled = "Language pack download scheduled by the system. Offline dictation will work once complete."
    override val voicePackUnsupported = "Not supported offline on this device"
    override val voicePackOpenSettings = "System Voice Settings"
    override val voicePackRefresh = "Refresh Status"
    override val voicePackLocalBadge = "Local • Offline"
    override val voicePackRequiredOffline = "Language pack is not downloaded yet. Tap Download to use dictation offline."
    override val voicePackNeedsSystemNote = "Download offline voice packs from your device's voice input settings."
    override val aiCloudMic = "Cloud voice input (AI)"
    override val aiCloudMicStop = "Stop & transcribe"
    override val aiCloudMicRecording = "Recording for cloud AI..."
    override val aiCloudMicTranscribing = "Transcribing audio with Gemini..."
    override val aiCloudMicOfflineNote = "Cloud voice needs internet. Use the local mic in the editor when offline."
    override val aiCloudMicEmpty = "No clear speech detected. Please try again."
    override val aiCloudMicError = "Could not record audio. Please try again."
    override val pageSetup = "Page Setup"
    override val pages = "pages"
    override val paperSizeLabel = "Paper Size"
    override val orientationLabel = "Orientation"
    override val orientationPortrait = "Portrait"
    override val orientationLandscape = "Landscape"
    override val marginsLabel = "Margins"
    override val marginNormal = "Normal"
    override val marginNarrow = "Narrow"
    override val marginModerate = "Moderate"
    override val marginWide = "Wide"
    override val marginCustom = "Custom"
    override val marginTop = "Top"
    override val marginBottom = "Bottom"
    override val marginStart = "Start"
    override val marginEnd = "End"
    override val pageColorLabel = "Page Color"
    override val pageBorderLabel = "Page Border"
    override val borderNone = "None"
    override val borderThin = "Thin"
    override val borderDouble = "Double"
    override val borderThick = "Thick"
    override val borderColorLabel = "Border Color"
    override val headerLabel = "Header"
    override val headerHint = "Optional text shown at top of each page"
    override val footerLabel = "Footer"
    override val footerHint = "Optional text shown at bottom of each page"
    override val showPageNumbersLabel = "Show page numbers"
    override val watermarkLabel = "Watermark"
    override val watermarkHint = "e.g. DRAFT / CONFIDENTIAL"
    override val pageBreak = "Page Break"
    override val pageBreakMarker = "Page Break — New Page Starts Here"
    override val lineSpacingLabel = "Line Spacing"
    override val spaceAfterLabel = "Space After"
    override val indentIncrease = "Increase Indent"
    override val indentDecrease = "Decrease Indent"
    override val customHexLabel = "Custom Hex (#RRGGBB)"
    override val applyColor = "Apply"
    override val pagePreviewLabel = "Page Preview"
    override val appColorPaletteLabel = "App Color Theme"
    override val paletteEmerald = "Emerald"
    override val paletteBlue = "Royal Blue"
    override val paletteBurgundy = "Burgundy"
    override val palettePurple = "Purple"
    override val paletteForest = "Forest"
    override val paletteObsidian = "Graphite"
}


val LocalAppStrings = staticCompositionLocalOf<AppStrings> { ArabicStrings }
