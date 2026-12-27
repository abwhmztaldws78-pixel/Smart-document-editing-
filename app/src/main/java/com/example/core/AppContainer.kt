package com.example.core

import android.content.Context
import com.example.data.engine.OcrEngine
import com.example.data.local.SmartDocDatabase
import com.example.data.repository.AiRepository
import com.example.data.repository.DocumentRepository

/**
 * Simple manual Dependency Injection container for clean MVVM wiring without annotation overhead.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: SmartDocDatabase by lazy { SmartDocDatabase.getInstance(appContext) }
    val preferencesRepository: AppPreferencesRepository by lazy { AppPreferencesRepository(appContext) }
    val secureKeyVault: SecureKeyVault by lazy { SecureKeyVault(appContext) }
    val networkMonitor: NetworkMonitor by lazy { NetworkMonitor(appContext) }
    val documentRepository: DocumentRepository by lazy {
        DocumentRepository(database.documentDao(), database.folderDao())
    }
    val aiRepository: AiRepository by lazy { AiRepository(secureKeyVault) }
    val ocrEngine: OcrEngine by lazy { OcrEngine() }
}
