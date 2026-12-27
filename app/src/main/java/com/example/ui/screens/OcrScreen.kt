package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.core.OcrLanguage
import com.example.ui.OcrUiState

@Composable
fun OcrScreen(
    state: OcrUiState,
    isOnline: Boolean,
    onPickImage: () -> Unit,
    onPickPdf: () -> Unit,
    onLanguageChange: (OcrLanguage) -> Unit,
    onPdfPageChange: (Int) -> Unit,
    onExtract: () -> Unit,
    onResultTextChange: (String) -> Unit,
    onCopyResult: () -> Unit,
    onCreateDoc: () -> Unit,
    onAppendToOpenDoc: () -> Unit
) {
    val s = LocalAppStrings.current
    val requiresInternet = state.selectedLanguage != OcrLanguage.ENGLISH

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(s.ocrTitle, style = MaterialTheme.typography.headlineMedium)
                Text(
                    s.ocrSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Source picker buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onPickImage,
                        modifier = Modifier.weight(1f).testTag("ocr_pick_image_button")
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.pickImage)
                    }
                    OutlinedButton(
                        onClick = onPickPdf,
                        modifier = Modifier.weight(1f).testTag("ocr_pick_pdf_button")
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.pickScannedPdf)
                    }
                }

                // Language selection + honest engine indicator
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(s.ocrLanguageLabel, style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = state.selectedLanguage == OcrLanguage.ARABIC,
                                onClick = { onLanguageChange(OcrLanguage.ARABIC) },
                                label = { Text(s.ocrArabic) },
                                modifier = Modifier.testTag("ocr_lang_ar")
                            )
                            FilterChip(
                                selected = state.selectedLanguage == OcrLanguage.ENGLISH,
                                onClick = { onLanguageChange(OcrLanguage.ENGLISH) },
                                label = { Text(s.ocrEnglish) },
                                modifier = Modifier.testTag("ocr_lang_en")
                            )
                            FilterChip(
                                selected = state.selectedLanguage == OcrLanguage.BILINGUAL,
                                onClick = { onLanguageChange(OcrLanguage.BILINGUAL) },
                                label = { Text(s.ocrBilingual) },
                                modifier = Modifier.testTag("ocr_lang_both")
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (!requiresInternet) Icons.Rounded.OfflineBolt
                                else if (isOnline) Icons.Rounded.Cloud
                                else Icons.Rounded.WifiOff,
                                contentDescription = null,
                                tint = if (!requiresInternet || isOnline) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when {
                                    !requiresInternet -> s.ocrModeOfflineLatin
                                    isOnline -> s.ocrModeCloudArabic
                                    else -> s.ocrOfflineWarning
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (!requiresInternet || isOnline) MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                // Image / PDF Page preview
                if (state.sourceBitmap != null) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                bitmap = state.sourceBitmap.asImageBitmap(),
                                contentDescription = s.ocrTitle,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            if (state.pdfPageCount > 1) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onPdfPageChange(state.pdfPageIndex - 1) },
                                        enabled = state.pdfPageIndex > 0
                                    ) {
                                        Icon(Icons.Rounded.ChevronLeft, contentDescription = s.prevPage)
                                    }
                                    Text(
                                        text = "${s.pdfPageIndicator} ${state.pdfPageIndex + 1} / ${state.pdfPageCount}",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    IconButton(
                                        onClick = { onPdfPageChange(state.pdfPageIndex + 1) },
                                        enabled = state.pdfPageIndex < state.pdfPageCount - 1
                                    ) {
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = s.nextPage)
                                    }
                                }
                            }
                            Button(
                                onClick = onExtract,
                                enabled = !state.isExtracting && (!requiresInternet || isOnline),
                                modifier = Modifier.fillMaxWidth().testTag("ocr_extract_button")
                            ) {
                                if (state.isExtracting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(s.extracting)
                                } else {
                                    Icon(Icons.Outlined.DocumentScanner, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(s.extractText)
                                }
                            }
                        }
                    }
                }

                // Error notice
                state.errorMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(8.dp))
                            Text(msg, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Extracted result
                if (state.extractedText.isNotEmpty() || state.engineBadge != null) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(s.ocrResultTitle, style = MaterialTheme.typography.titleMedium)
                                state.engineBadge?.let { badge ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = state.extractedText,
                                onValueChange = onResultTextChange,
                                minLines = 5,
                                maxLines = 12,
                                modifier = Modifier.fillMaxWidth().testTag("ocr_result_input")
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onCreateDoc,
                                    modifier = Modifier.testTag("ocr_create_doc_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.NoteAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.createDocFromOcr)
                                }
                                OutlinedButton(onClick = onAppendToOpenDoc) {
                                    Icon(Icons.Rounded.PostAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.appendToCurrentDoc)
                                }
                                TextButton(onClick = onCopyResult) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.copyExtracted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
