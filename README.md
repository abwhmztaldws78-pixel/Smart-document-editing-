# Smart Document Editor — محرر المستندات الذكي

تطبيق Android أصلي مبني بلغة **Kotlin** و**Jetpack Compose** وبنية **MVVM** للتحرير الغني وإدارة المستندات دون إنترنت، مع واجهة عربية كاملة (**RTL**) ودعم تبديل اللغة إلى الإنجليزية (**LTR**).

---

## البنية المعمارية (Architecture)

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # نقطة الدخول، تهيئة App Check، Navigation متجاوب، SAF & Photo Picker
├── core/
│   ├── AppCheckInit.kt              # تهيئة Firebase App Check (Debug commit + Release reCAPTCHA)
│   ├── AppContainer.kt              # حقن الاعتماديات اليدوي (Manual DI)
│   ├── AppPreferences.kt            # تفضيلات DataStore (اللغة، السمة، الخط، مزود AI، الحفظ التلقائي)
│   ├── AppStrings.kt                # قاموس نصوص ثنائي اللغة (العربية RTL والإنجليزية LTR)
│   ├── NetworkMonitor.kt            # مراقبة حالة الاتصال الحقيقية لفصل الميزات دون إنترنت
│   └── SecureKeyVault.kt            # تشفير مفتاح API الاختياري بـ Android Keystore (AES-256-GCM)
├── data/
│   ├── local/
│   │   ├── Entities.kt              # كيانات Room (FolderEntity, DocumentEntity مع حقول المسودات)
│   │   ├── Daos.kt                  # استعلامات DAO التفاعلية (Flow + suspend)
│   │   └── SmartDocDatabase.kt      # قاعدة بيانات Room المحلية
│   ├── model/
│   │   ├── RichDocument.kt          # نموذج الكتل الغنية، التراجع/الإعادة، البحث والاستبدال
│   │   └── DocumentSerializer.kt    # تسلسل Moshi JSON
│   ├── engine/
│   │   ├── DocxEngine.kt            # استيراد وتصدير OOXML (.docx) حقيقي (ZIP + XmlPullParser)
│   │   ├── PdfEngine.kt             # إنشاء PDF متعدد الصفحات (RTL)، عرض PdfRenderer، طباعة PrintManager
│   │   ├── OcrEngine.kt             # OCR مزدوج: ML Kit محلي للإنجليزية + Gemini Vision للعربية
│   │   └── FileExportHelper.kt      # إدارة ملفات آمنة وFileProvider للمشاركة الرسمية
│   └── repository/
│       ├── DocumentRepository.kt    # عمليات CRUD وإدارة المجلدات واستعادة المسودات
│       └── AiRepository.kt          # مساعد AI عبر Firebase AI Logic أو مزود OpenAI-Compatible اختياري
└── ui/
    ├── SmartDocViewModel.kt         # ViewModel المركزي وإدارة StateFlow
    ├── theme/                       # Material 3 Warm Editorial Theme + خطوط Google مضمنة محلياً
    ├── components/EditorDialogs.kt  # نوافذ إعادة التسمية، المجلدات، الروابط، الخطوط والألوان
    └── screens/                     # LibraryScreen, RichEditorScreen, OcrScreen, PdfViewerScreen, SettingsScreen
```

---

## الميزات المكتملة والمُنفّذة فعلياً

- **واجهة عربية RTL كاملة + تبديل فوري للإنجليزية LTR** دون إعادة تشغيل التطبيق.
- **قاعدة بيانات Room محلية (Offline-First)**:
  - إنشاء، فتح، حفظ، إعادة تسمية، نسخ مكرر، نقل بين المجلدات، تثبيت، تفضيل، حذف، بحث وفرز.
  - حفظ تلقائي للمسودات (**Auto-Save**) وشريط **استعادة المسودة / تجاهل** عند وجود مسودة غير محفوظة.
- **محرر مستندات غني**:
  - فقرات، عناوين (H1 / H2 / H3)، اقتباس، كود، قوائم نقطية ومرقمة وقوائم مهام تفاعلية.
  - خط عريض، مائل، تسطير، يتوسطه خط، خطوط محلية مضمّنة (`IBM Plex Sans Arabic`, `Cairo`, `Amiri`, `Inter`, `JetBrains Mono`)، أحجام (12–32sp)، ألوان نص وتمييز، محاذاة، وتبديل اتجاه RTL/LTR لكل فقرة.
  - جداول قابلة للتحرير (إضافة/حذف صفوف وأعمدة)، صور عبر Android Photo Picker (دون أذونات تخزين واسعة)، وروابط تشعبية قابلة للتحرير والفتح.
  - تراجع وإعادة (**Undo/Redo** حتى 50 حالة)، نسخ المستند ولصق من الحافظة، وبحث واستبدال داخل المستند (مفرد أو للكل).
- **استيراد وتصدير DOCX حقيقي (`.docx` / OOXML)**:
  - يستخدم `java.util.zip` و`XmlPullParser` بدون مكتبات ثقيلة.
  - يحافظ على العناوين، التنسيق الأساسي، المحاذاة، اتجاه RTL، القوائم، الجداول، الروابط، والصور المضمنة، مع حماية ضد ملفات ZIP الضخمة أو التالفة.
- **إنشاء وعرض وطباعة PDF**:
  - تصدير PDF متعدد الصفحات عبر `PdfDocument` و`StaticLayout` لدعم تشكيل العربية RTL بشكل سليم، مع ترقيم الصفحات.
  - عارض PDF حقيقي عبر `PdfRenderer` مع تكبير/تصغير، تنقل بين الصفحات، مشاركة، طباعة عبر `PrintManager`، وإرسال الصفحة مباشرةً إلى OCR.
- **استخراج النصوص (OCR)**:
  - **الإنجليزية (اللاتينية)**: يعمل **محلياً دون إنترنت** باستخدام Google ML Kit Text Recognition.
  - **العربية / ثنائي اللغة**: يعمل عبر رؤية **Gemini السحابية (Firebase AI Logic)** ويتطلب اتصالاً بالإنترنت (يظهر تنبيه واضح عند انقطاع الاتصال بدلاً من أي محاكاة شكلية).
- **مساعد الذكاء الاصطناعي (اختياري)**:
  - 6 مهام: كتابة، توسيع، تلخيص، تدقيق، إعادة صياغة (مع نبرة)، ترجمة.
  - **المزود الافتراضي**: Gemini عبر **Firebase AI Logic** (مؤمّن بـ App Check ولا يحتاج لإدخال مفتاح API).
  - **مزود مخصص اختياري (BYOK)**: دعم أي نقطة نهاية متوافقة مع OpenAI مع تشفير المفتاح محلياً باستخدام **Android Keystore (AES-256-GCM)**.
- **الوضع الليلي وإمكانية الوصول والتجاوب**:
  - دعم Light / Dark / System، أهداف لمس ≥ `48.dp`، و`NavigationBar` للهواتف / `NavigationRail` للشاشات العريضة.

---

## الميزات غير المنفذة أو القيود الحالية (بشفافية)

- **OCR العربي دون إنترنت**: مكتبة Google ML Kit On-Device الرسمية لا تدعم الخط العربي محلياً؛ لذلك يعتمد استخراج العربية على رؤية Gemini السحابية عند توفر الإنترنت، بينما يعمل الإنجليزي/اللاتيني محلياً دون إنترنت.
- **تنسيقات DOCX المعقدة المتقدمة**: لا يشمل المحلل حالياً التعليقات الجانبية، تتبع التغييرات، الرسوم البيانية المضمنة، الهوامش السفلية/الحواشي، أو الملفات المحمية بكلمة مرور.
- **التنسيق الجزئي داخل نفس الكتلة (Inline Mixed-Span Formatting)**: يعتمد المحرر على بنية الكتل الغنية (Block-level Rich Styling) لضمان الأداء والاستقرار وتحويل DOCX/PDF الموثوق، وليس على محرر HTML/WebView ثقيل.
- **اختبارات الأجهزة الحقيقية / المحاكي التفاعلي**: لا تتوفر بيئة `adb` أو محاكي Android لتشغيل اختبارات Espresso داخل هذا الحاوية؛ تم الاعتماد على اختبارات الوحدة و**Robolectric** المحلية.

---

## البناء والتشغيل في Android Studio

1. افتح مجلد المشروع في **Android Studio** (إصدار يدعم AGP 9.1 وJDK 17+).
2. يتطلب تشغيل ميزات Gemini السحابية إعداد Firebase خاصاً بالتطبيق في `app/google-services.json`. هذا الملف غير مرفق بالمستودع العام؛ من دونه تبقى ميزات التحرير والعمل دون اتصال متاحة، بينما لا يعمل Gemini.
3. لا توجد مفاتيح سرية مضمّنة داخل الكود أو `.env.example`.
4. لبناء نسخة التصحيح:
   ```bash
   gradle :app:assembleDebug
   ```
5. لتشغيل الاختبارات المحلية:
   ```bash
   gradle :app:testDebugUnitTest
   ```
6. ينفّذ GitHub Actions البناء والاختبارات عند كل دفع إلى `main`، ثم يتيح APK من تبويب **Actions** ضمن أثر `debug-apk`.

---

## الأمان والخصوصية

- لا توجد أي مفاتيح API مكتوبة داخل الشفرة المصدرية.
- يتم استخدام **Android Photo Picker** و**Storage Access Framework (SAF)** دون طلب أذونات تخزين شاملة (`READ_EXTERNAL_STORAGE` / `READ_MEDIA_IMAGES`).
- يتم حفظ مفتاح API الشخصي (في حال فعّل المستخدم مزوداً مخصصاً) مشفراً بواسطة **Android Keystore AES-256-GCM**.
- تتم مشاركة الملفات حصرياً عبر `FileProvider` المؤقتة بصلاحيات قراءة فقط.
