package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.data.engine.FileExportHelper
import com.example.data.engine.PdfEngine
import com.example.ui.PdfViewerUiState

@Composable
fun PdfViewerScreen(
    state: PdfViewerUiState,
    onPickPdf: () -> Unit,
    onPageChange: (Int) -> Unit,
    onSendPageToOcr: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    var zoom by remember(state.currentPageIndex, state.pdfFile) { mutableFloatStateOf(1f) }
    var offsetX by remember(state.currentPageIndex, state.pdfFile) { mutableFloatStateOf(0f) }
    var offsetY by remember(state.currentPageIndex, state.pdfFile) { mutableFloatStateOf(0f) }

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
                    .widthIn(max = 840.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.pdfViewerTitle, style = MaterialTheme.typography.headlineMedium)
                        if (state.displayTitle.isNotBlank()) {
                            Text(
                                state.displayTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onPickPdf,
                        modifier = Modifier.testTag("pdf_pick_button")
                    ) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.openPdf)
                    }
                }

                if (state.errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(state.errorMessage, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (state.currentPageBitmap == null && !state.isLoading) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Outlined.PictureAsPdf,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(Modifier.size(16.dp))
                            Text(s.pdfPickHint, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.size(20.dp))
                            Button(onClick = onPickPdf) {
                                Icon(Icons.Rounded.FileOpen, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(s.openPdf)
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .pointerInput(state.currentPageIndex) {
                                    detectTransformGestures { _, pan, gestureZoom, _ ->
                                        zoom = (zoom * gestureZoom).coerceIn(1f, 3.5f)
                                        if (zoom > 1f) {
                                            offsetX += pan.x
                                            offsetY += pan.y
                                        } else {
                                            offsetX = 0f
                                            offsetY = 0f
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.isLoading) {
                                CircularProgressIndicator()
                            } else {
                                state.currentPageBitmap?.let { bmp ->
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "${s.pdfPageIndicator} ${state.currentPageIndex + 1}",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(8.dp)
                                            .graphicsLayer(
                                                scaleX = zoom,
                                                scaleY = zoom,
                                                translationX = offsetX,
                                                translationY = offsetY
                                            )
                                    )
                                }
                            }
                        }
                    }

                    // Bottom controls bar
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onPageChange(state.currentPageIndex - 1) },
                                    enabled = state.currentPageIndex > 0
                                ) {
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = s.prevPage)
                                }
                                Text(
                                    text = "${state.currentPageIndex + 1} / ${state.pageCount}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                IconButton(
                                    onClick = { onPageChange(state.currentPageIndex + 1) },
                                    enabled = state.currentPageIndex < state.pageCount - 1
                                ) {
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = s.nextPage)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onSendPageToOcr,
                                    modifier = Modifier.testTag("pdf_send_ocr_button")
                                ) {
                                    Icon(Icons.Outlined.DocumentScanner, contentDescription = s.sendPageToOcr)
                                }
                                IconButton(
                                    onClick = {
                                        state.pdfFile?.let { file ->
                                            PdfEngine.printPdfFile(context, file, state.displayTitle)
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.Print, contentDescription = s.printDoc)
                                }
                                IconButton(
                                    onClick = {
                                        state.pdfFile?.let { file ->
                                            FileExportHelper.shareFile(context, file, "application/pdf", s.shareDoc)
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = s.shareDoc)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
