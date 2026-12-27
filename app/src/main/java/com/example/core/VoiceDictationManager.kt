package com.example.core

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.ModelDownloadListener
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.annotation.RequiresApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.Executor

enum class DictationLanguage(val bcp47: String, val shortLabelAr: String, val shortLabelEn: String) {
    ARABIC("ar-SA", "العربية", "AR"),
    ENGLISH("en-US", "EN", "EN")
}

enum class VoicePackStatus {
    CHECKING,
    INSTALLED,
    DOWNLOADABLE,
    DOWNLOADING,
    SCHEDULED,
    UNSUPPORTED,
    NEEDS_SYSTEM_SETTINGS
}

data class VoicePackInfo(
    val language: DictationLanguage,
    val status: VoicePackStatus = VoicePackStatus.CHECKING,
    val resolvedLocaleTag: String = language.bcp47,
    val downloadProgressPercent: Int = 0
)

data class VoiceDictationState(
    val isListening: Boolean = false,
    val isAvailable: Boolean = true,
    val isOnDeviceSupported: Boolean = false,
    val isUsingOnDevice: Boolean = false,
    val language: DictationLanguage = DictationLanguage.ARABIC,
    val preferOffline: Boolean = true,
    val partialText: String = "",
    val rmsDb: Float = 0f,
    val errorMessage: String? = null,
    val needsPackDownloadForLanguage: DictationLanguage? = null,
    val packs: Map<DictationLanguage, VoicePackInfo> = mapOf(
        DictationLanguage.ARABIC to VoicePackInfo(DictationLanguage.ARABIC),
        DictationLanguage.ENGLISH to VoicePackInfo(DictationLanguage.ENGLISH)
    )
)

/**
 * Real Android SpeechRecognizer wrapper supporting:
 * - Strictly local on-device recognition (`createOnDeviceSpeechRecognizer`, API 31+)
 * - Real downloadable offline language pack inspection (`checkRecognitionSupport`, API 33+)
 * - In-app language pack downloads with live progress (`triggerModelDownload`, API 33+/34+)
 * - Graceful fallback to system Voice Input settings on older Android versions or unsupported OEMs.
 */
class VoiceDictationManager(
    context: Context,
    private val onFinalText: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val mainExecutor = Executor { command -> mainHandler.post(command) }

    private var recognizer: SpeechRecognizer? = null
    private var recognizerIsOnDevice: Boolean = false
    private val auxiliaryRecognizers = mutableSetOf<SpeechRecognizer>()

    private val onDeviceSupported: Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext) }
            .getOrDefault(false)
    } else {
        false
    }

    private val _state = MutableStateFlow(
        VoiceDictationState(
            isAvailable = runCatching { SpeechRecognizer.isRecognitionAvailable(appContext) }
                .getOrDefault(false) || onDeviceSupported,
            isOnDeviceSupported = onDeviceSupported
        )
    )
    val state: StateFlow<VoiceDictationState> = _state.asStateFlow()

    init {
        refreshVoicePacks()
    }

    fun setLanguage(language: DictationLanguage) {
        _state.update {
            it.copy(
                language = language,
                errorMessage = null,
                needsPackDownloadForLanguage = null
            )
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null, needsPackDownloadForLanguage = null) }
    }

    fun refreshVoicePacks() {
        mainHandler.post {
            val standardAvailable = runCatching { SpeechRecognizer.isRecognitionAvailable(appContext) }
                .getOrDefault(false)
            _state.update {
                it.copy(
                    isAvailable = standardAvailable || onDeviceSupported,
                    isOnDeviceSupported = onDeviceSupported
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && onDeviceSupported) {
                DictationLanguage.entries.forEach { lang ->
                    checkPackSupportApi33(lang)
                }
            } else {
                val fallbackStatus = if (onDeviceSupported || standardAvailable) {
                    VoicePackStatus.NEEDS_SYSTEM_SETTINGS
                } else {
                    VoicePackStatus.UNSUPPORTED
                }
                _state.update { current ->
                    current.copy(
                        packs = DictationLanguage.entries.associateWith { lang ->
                            VoicePackInfo(language = lang, status = fallbackStatus)
                        }
                    )
                }
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun checkPackSupportApi33(language: DictationLanguage) {
        updatePack(language) { it.copy(status = VoicePackStatus.CHECKING) }
        val checker = runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext) }
            .getOrNull()
        if (checker == null) {
            updatePack(language) { it.copy(status = VoicePackStatus.NEEDS_SYSTEM_SETTINGS) }
            return
        }
        auxiliaryRecognizers.add(checker)
        val intent = buildRecognitionIntent(language.bcp47, preferOffline = true)

        try {
            checker.checkRecognitionSupport(
                intent,
                mainExecutor,
                object : RecognitionSupportCallback {
                    override fun onSupportResult(recognitionSupport: RecognitionSupport) {
                        cleanupAuxRecognizer(checker)
                        val installedTag = resolveMatchingLanguageTag(
                            language,
                            recognitionSupport.installedOnDeviceLanguages
                        )
                        val pendingTag = resolveMatchingLanguageTag(
                            language,
                            recognitionSupport.pendingOnDeviceLanguages
                        )
                        val supportedTag = resolveMatchingLanguageTag(
                            language,
                            recognitionSupport.supportedOnDeviceLanguages
                        )
                        val nextInfo = when {
                            installedTag != null -> VoicePackInfo(
                                language = language,
                                status = VoicePackStatus.INSTALLED,
                                resolvedLocaleTag = installedTag,
                                downloadProgressPercent = 100
                            )
                            pendingTag != null -> VoicePackInfo(
                                language = language,
                                status = VoicePackStatus.SCHEDULED,
                                resolvedLocaleTag = pendingTag
                            )
                            supportedTag != null -> VoicePackInfo(
                                language = language,
                                status = VoicePackStatus.DOWNLOADABLE,
                                resolvedLocaleTag = supportedTag
                            )
                            else -> VoicePackInfo(
                                language = language,
                                status = VoicePackStatus.UNSUPPORTED
                            )
                        }
                        updatePack(language) { nextInfo }
                    }

                    override fun onError(error: Int) {
                        cleanupAuxRecognizer(checker)
                        updatePack(language) { it.copy(status = VoicePackStatus.NEEDS_SYSTEM_SETTINGS) }
                    }
                }
            )
        } catch (_: Exception) {
            cleanupAuxRecognizer(checker)
            updatePack(language) { it.copy(status = VoicePackStatus.NEEDS_SYSTEM_SETTINGS) }
        }
    }

    fun downloadLanguagePack(language: DictationLanguage, isArabicUi: Boolean) {
        mainHandler.post {
            if (!onDeviceSupported || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                openVoiceSettings()
                return@post
            }

            val pack = _state.value.packs[language] ?: VoicePackInfo(language)
            if (pack.status == VoicePackStatus.INSTALLED || pack.status == VoicePackStatus.DOWNLOADING) {
                return@post
            }

            val downloader = runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext) }
                .getOrNull()
            if (downloader == null) {
                openVoiceSettings()
                return@post
            }

            val localeTag = pack.resolvedLocaleTag.ifBlank { language.bcp47 }
            val intent = buildRecognitionIntent(localeTag, preferOffline = true)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                auxiliaryRecognizers.add(downloader)
                updatePack(language) {
                    it.copy(
                        status = VoicePackStatus.DOWNLOADING,
                        downloadProgressPercent = 0,
                        resolvedLocaleTag = localeTag
                    )
                }
                try {
                    downloader.triggerModelDownload(
                        intent,
                        mainExecutor,
                        object : ModelDownloadListener {
                            override fun onProgress(completedPercent: Int) {
                                updatePack(language) {
                                    it.copy(
                                        status = VoicePackStatus.DOWNLOADING,
                                        downloadProgressPercent = completedPercent.coerceIn(0, 100)
                                    )
                                }
                            }

                            override fun onSuccess() {
                                cleanupAuxRecognizer(downloader)
                                updatePack(language) {
                                    it.copy(
                                        status = VoicePackStatus.INSTALLED,
                                        downloadProgressPercent = 100
                                    )
                                }
                                _state.update { current ->
                                    if (current.needsPackDownloadForLanguage == language) {
                                        current.copy(errorMessage = null, needsPackDownloadForLanguage = null)
                                    } else {
                                        current
                                    }
                                }
                            }

                            override fun onScheduled() {
                                cleanupAuxRecognizer(downloader)
                                updatePack(language) {
                                    it.copy(status = VoicePackStatus.SCHEDULED)
                                }
                                _state.update {
                                    it.copy(
                                        errorMessage = if (isArabicUi) {
                                            ArabicStrings.voicePackScheduled
                                        } else {
                                            EnglishStrings.voicePackScheduled
                                        },
                                        needsPackDownloadForLanguage = null
                                    )
                                }
                            }

                            override fun onError(error: Int) {
                                cleanupAuxRecognizer(downloader)
                                updatePack(language) {
                                    it.copy(status = VoicePackStatus.DOWNLOADABLE, downloadProgressPercent = 0)
                                }
                                _state.update {
                                    it.copy(
                                        errorMessage = mapSpeechError(error, isArabicUi),
                                        needsPackDownloadForLanguage = language
                                    )
                                }
                            }
                        }
                    )
                } catch (_: Exception) {
                    cleanupAuxRecognizer(downloader)
                    updatePack(language) { it.copy(status = VoicePackStatus.NEEDS_SYSTEM_SETTINGS) }
                    openVoiceSettings()
                }
            } else {
                // Android 13 (API 33): fire-and-forget model download
                try {
                    downloader.triggerModelDownload(intent)
                    updatePack(language) { it.copy(status = VoicePackStatus.SCHEDULED) }
                    _state.update {
                        it.copy(
                            errorMessage = if (isArabicUi) {
                                ArabicStrings.voicePackScheduled
                            } else {
                                EnglishStrings.voicePackScheduled
                            },
                            needsPackDownloadForLanguage = null
                        )
                    }
                } catch (_: Exception) {
                    updatePack(language) { it.copy(status = VoicePackStatus.NEEDS_SYSTEM_SETTINGS) }
                    openVoiceSettings()
                } finally {
                    runCatching { downloader.destroy() }
                }
            }
        }
    }

    fun openVoiceSettings(): Boolean {
        val candidates = listOf(
            Intent(Settings.ACTION_VOICE_INPUT_SETTINGS),
            Intent(Settings.ACTION_LOCALE_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val launched = runCatching {
                appContext.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return false
    }

    fun startListening(preferOffline: Boolean, isArabicUi: Boolean) {
        mainHandler.post {
            val lang = _state.value.language
            val pack = _state.value.packs[lang] ?: VoicePackInfo(lang)
            val packInstalled = pack.status == VoicePackStatus.INSTALLED
            val standardAvailable = runCatching { SpeechRecognizer.isRecognitionAvailable(appContext) }
                .getOrDefault(false)

            if (!standardAvailable && !onDeviceSupported) {
                _state.update {
                    it.copy(
                        isAvailable = false,
                        isListening = false,
                        errorMessage = if (isArabicUi) ArabicStrings.voiceUnavailable else EnglishStrings.voiceUnavailable
                    )
                }
                return@post
            }

            // If user is offline and we know the on-device pack is not yet downloaded, guide them to download it.
            if (preferOffline && onDeviceSupported &&
                (pack.status == VoicePackStatus.DOWNLOADABLE || pack.status == VoicePackStatus.SCHEDULED)
            ) {
                _state.update {
                    it.copy(
                        isListening = false,
                        errorMessage = if (isArabicUi) {
                            ArabicStrings.voicePackRequiredOffline
                        } else {
                            EnglishStrings.voicePackRequiredOffline
                        },
                        needsPackDownloadForLanguage = lang
                    )
                }
                return@post
            }

            // Prioritize strictly local on-device recognition whenever the language pack is installed
            // (even when online), or when offline and the device supports on-device recognition.
            val useOnDevice = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                onDeviceSupported &&
                (packInstalled || (preferOffline && pack.status != VoicePackStatus.UNSUPPORTED) || !standardAvailable)

            if (recognizer == null || recognizerIsOnDevice != useOnDevice) {
                destroyMainRecognizer()
                recognizer = createRecognizer(useOnDevice = useOnDevice, isArabicUi = isArabicUi)
                recognizerIsOnDevice = useOnDevice
            }

            val localeTag = pack.resolvedLocaleTag.ifBlank { lang.bcp47 }
            val intent = buildRecognitionIntent(localeTag, preferOffline = useOnDevice || preferOffline)

            _state.update {
                it.copy(
                    isAvailable = true,
                    isListening = true,
                    isUsingOnDevice = useOnDevice,
                    preferOffline = preferOffline,
                    partialText = "",
                    rmsDb = 0f,
                    errorMessage = null,
                    needsPackDownloadForLanguage = null
                )
            }

            try {
                recognizer?.cancel()
                recognizer?.startListening(intent)
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isListening = false,
                        errorMessage = e.localizedMessage
                            ?: if (isArabicUi) ArabicStrings.voiceErrorGeneric else EnglishStrings.voiceErrorGeneric
                    )
                }
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                recognizer?.stopListening()
            } catch (_: Exception) {
            }
            _state.update { it.copy(isListening = false, rmsDb = 0f) }
        }
    }

    fun release() {
        mainHandler.post {
            destroyMainRecognizer()
            auxiliaryRecognizers.toList().forEach { aux ->
                runCatching {
                    aux.cancel()
                    aux.destroy()
                }
            }
            auxiliaryRecognizers.clear()
            _state.update { it.copy(isListening = false, partialText = "", rmsDb = 0f) }
        }
    }

    private fun destroyMainRecognizer() {
        try {
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
        recognizerIsOnDevice = false
    }

    private fun cleanupAuxRecognizer(aux: SpeechRecognizer) {
        auxiliaryRecognizers.remove(aux)
        runCatching { aux.destroy() }
    }

    private fun updatePack(language: DictationLanguage, transform: (VoicePackInfo) -> VoicePackInfo) {
        _state.update { current ->
            val existing = current.packs[language] ?: VoicePackInfo(language)
            current.copy(packs = current.packs + (language to transform(existing)))
        }
    }

    private fun buildRecognitionIntent(localeTag: String, preferOffline: Boolean): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            if (preferOffline) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }
    }

    private fun createRecognizer(useOnDevice: Boolean, isArabicUi: Boolean): SpeechRecognizer {
        val created = if (useOnDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext) }
                .getOrElse { SpeechRecognizer.createSpeechRecognizer(appContext) }
        } else {
            SpeechRecognizer.createSpeechRecognizer(appContext)
        }
        return created.apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.update { it.copy(isListening = true, errorMessage = null) }
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    _state.update { it.copy(rmsDb = rmsdB.coerceIn(0f, 12f)) }
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _state.update { it.copy(isListening = false, rmsDb = 0f) }
                }

                override fun onError(error: Int) {
                    val lang = _state.value.language
                    val suggestDownload = error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ||
                        error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                        error == SpeechRecognizer.ERROR_NETWORK ||
                        error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT
                    val msg = mapSpeechError(error, isArabicUi)
                    _state.update {
                        it.copy(
                            isListening = false,
                            rmsDb = 0f,
                            partialText = "",
                            errorMessage = msg,
                            needsPackDownloadForLanguage = if (suggestDownload && onDeviceSupported) lang else null
                        )
                    }
                }

                override fun onResults(results: Bundle?) {
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    _state.update { it.copy(isListening = false, partialText = "", rmsDb = 0f) }
                    if (text.isNotBlank()) {
                        onFinalText(text)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        _state.update { it.copy(partialText = partial) }
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
    }

    private fun mapSpeechError(code: Int, isArabicUi: Boolean): String = when (code) {
        SpeechRecognizer.ERROR_AUDIO ->
            if (isArabicUi) "خطأ في تسجيل الصوت من الميكروفون." else "Audio recording error."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
            if (isArabicUi) ArabicStrings.voicePermissionDenied else EnglishStrings.voicePermissionDenied
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            if (isArabicUi) "التعرّف على الصوت يحتاج إنترنت أو تنزيل حزمة اللغة المحلية على الجهاز." else "Speech recognition needs internet or a downloaded offline voice pack."
        SpeechRecognizer.ERROR_NO_MATCH ->
            if (isArabicUi) "لم يُلتقط كلام واضح. حاول مرة أخرى." else "No speech recognized. Please try again."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
            if (isArabicUi) "انتهت مهلة الاستماع. اضغط الميكروفون وتحدث مجدداً." else "Listening timed out. Tap the mic to speak again."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
            if (isArabicUi) "محرك التعرّف مشغول حالياً. انتظر لحظة." else "Speech recognizer is busy. Try again in a moment."
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
            if (isArabicUi) ArabicStrings.voicePackRequiredOffline else EnglishStrings.voicePackRequiredOffline
        else ->
            if (isArabicUi) ArabicStrings.voiceErrorGeneric else EnglishStrings.voiceErrorGeneric
    }

    companion object {
        /**
         * Matches a desired dictation language against Android's reported BCP-47 tags
         * (prefers exact match, then primary language prefix such as `ar-EG` or `en-GB`).
         */
        fun resolveMatchingLanguageTag(
            target: DictationLanguage,
            candidates: List<String>
        ): String? {
            if (candidates.isEmpty()) return null
            candidates.firstOrNull { it.equals(target.bcp47, ignoreCase = true) }?.let { return it }
            val targetLang = target.bcp47.substringBefore('-').lowercase()
            return candidates.firstOrNull {
                it.replace('_', '-').substringBefore('-').lowercase() == targetLang
            }
        }
    }
}
