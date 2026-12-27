package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.LocalAppStrings
import com.example.data.model.PageBorderStyle
import com.example.data.model.PageMarginsPreset
import com.example.data.model.PageOrientation
import com.example.data.model.PageSetup
import com.example.data.model.PageSizePreset
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PageSetupSheet(
    pageSetup: PageSetup,
    estimatedPages: Int,
    onUpdate: ((PageSetup) -> PageSetup) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCustomPageColorDialog by remember { mutableStateOf(false) }
    var showCustomBorderColorDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.pageSetup, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${if (s.isArabic) pageSetup.sizePreset.labelAr else pageSetup.sizePreset.labelEn} • $estimatedPages ${s.pages}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("page_setup_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = s.close)
                }
            }

            // Live miniature Page Preview
            PagePreviewCard(pageSetup = pageSetup, estimatedPages = estimatedPages)

            // Paper Size
            SectionHeader(s.paperSizeLabel)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PageSizePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = pageSetup.sizePreset == preset,
                        onClick = { onUpdate { it.copy(sizePreset = preset) } },
                        label = { Text(preset.name) },
                        modifier = Modifier.testTag("paper_size_${preset.name.lowercase()}")
                    )
                }
            }

            // Orientation
            SectionHeader(s.orientationLabel)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = pageSetup.orientation == PageOrientation.PORTRAIT,
                    onClick = { onUpdate { it.copy(orientation = PageOrientation.PORTRAIT) } },
                    leadingIcon = { Icon(Icons.Rounded.StayCurrentPortrait, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(s.orientationPortrait) },
                    modifier = Modifier.testTag("orientation_portrait")
                )
                FilterChip(
                    selected = pageSetup.orientation == PageOrientation.LANDSCAPE,
                    onClick = { onUpdate { it.copy(orientation = PageOrientation.LANDSCAPE) } },
                    leadingIcon = { Icon(Icons.Rounded.StayCurrentLandscape, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(s.orientationLandscape) },
                    modifier = Modifier.testTag("orientation_landscape")
                )
            }

            // Margins
            SectionHeader(s.marginsLabel)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    PageMarginsPreset.NORMAL to s.marginNormal,
                    PageMarginsPreset.NARROW to s.marginNarrow,
                    PageMarginsPreset.MODERATE to s.marginModerate,
                    PageMarginsPreset.WIDE to s.marginWide,
                    PageMarginsPreset.CUSTOM to s.marginCustom
                ).forEach { (preset, label) ->
                    FilterChip(
                        selected = pageSetup.marginsPreset == preset,
                        onClick = {
                            onUpdate { current ->
                                if (preset == PageMarginsPreset.CUSTOM) {
                                    current.copy(
                                        marginsPreset = PageMarginsPreset.CUSTOM,
                                        marginTopMm = current.effectiveMarginTopMm,
                                        marginBottomMm = current.effectiveMarginBottomMm,
                                        marginStartMm = current.effectiveMarginStartMm,
                                        marginEndMm = current.effectiveMarginEndMm
                                    )
                                } else {
                                    current.copy(
                                        marginsPreset = preset,
                                        marginTopMm = preset.topMm,
                                        marginBottomMm = preset.bottomMm,
                                        marginStartMm = preset.startMm,
                                        marginEndMm = preset.endMm
                                    )
                                }
                            }
                        },
                        label = { Text(label) },
                        modifier = Modifier.testTag("margin_${preset.name.lowercase()}")
                    )
                }
            }

            // Margin sliders (always accessible, auto-switches to Custom on drag)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MarginSliderRow(
                        label = s.marginTop,
                        valueMm = pageSetup.effectiveMarginTopMm,
                        range = 5f..60f,
                        onValueChange = { v ->
                            onUpdate { it.copy(marginsPreset = PageMarginsPreset.CUSTOM, marginTopMm = v) }
                        }
                    )
                    MarginSliderRow(
                        label = s.marginBottom,
                        valueMm = pageSetup.effectiveMarginBottomMm,
                        range = 5f..60f,
                        onValueChange = { v ->
                            onUpdate { it.copy(marginsPreset = PageMarginsPreset.CUSTOM, marginBottomMm = v) }
                        }
                    )
                    MarginSliderRow(
                        label = s.marginStart,
                        valueMm = pageSetup.effectiveMarginStartMm,
                        range = 5f..65f,
                        onValueChange = { v ->
                            onUpdate { it.copy(marginsPreset = PageMarginsPreset.CUSTOM, marginStartMm = v) }
                        }
                    )
                    MarginSliderRow(
                        label = s.marginEnd,
                        valueMm = pageSetup.effectiveMarginEndMm,
                        range = 5f..65f,
                        onValueChange = { v ->
                            onUpdate { it.copy(marginsPreset = PageMarginsPreset.CUSTOM, marginEndMm = v) }
                        }
                    )
                }
            }

            HorizontalDivider()

            // Page Color
            SectionHeader(s.pageColorLabel)
            ColorSwatchRow(
                palette = EditorPageColorPalette,
                selectedHex = pageSetup.pageColorHex,
                onSelect = { hex -> onUpdate { it.copy(pageColorHex = hex) } },
                onOpenCustom = { showCustomPageColorDialog = true },
                customTestTag = "page_color_custom_button"
            )

            // Page Border
            SectionHeader(s.pageBorderLabel)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    PageBorderStyle.NONE to s.borderNone,
                    PageBorderStyle.THIN to s.borderThin,
                    PageBorderStyle.DOUBLE to s.borderDouble,
                    PageBorderStyle.THICK to s.borderThick
                ).forEach { (style, label) ->
                    FilterChip(
                        selected = pageSetup.borderStyle == style,
                        onClick = { onUpdate { it.copy(borderStyle = style) } },
                        label = { Text(label) },
                        modifier = Modifier.testTag("border_${style.name.lowercase()}")
                    )
                }
            }
            if (pageSetup.borderStyle != PageBorderStyle.NONE) {
                SectionHeader(s.borderColorLabel)
                ColorSwatchRow(
                    palette = EditorBorderColorPalette,
                    selectedHex = pageSetup.borderColorHex,
                    onSelect = { hex -> onUpdate { it.copy(borderColorHex = hex) } },
                    onOpenCustom = { showCustomBorderColorDialog = true },
                    customTestTag = "border_color_custom_button"
                )
            }

            HorizontalDivider()

            // Header / Footer / Page Numbers / Watermark
            OutlinedTextField(
                value = pageSetup.headerText,
                onValueChange = { txt -> onUpdate { it.copy(headerText = txt) } },
                label = { Text(s.headerLabel) },
                placeholder = { Text(s.headerHint) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("page_header_input")
            )
            OutlinedTextField(
                value = pageSetup.footerText,
                onValueChange = { txt -> onUpdate { it.copy(footerText = txt) } },
                label = { Text(s.footerLabel) },
                placeholder = { Text(s.footerHint) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("page_footer_input")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    s.showPageNumbersLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = pageSetup.showPageNumbers,
                    onCheckedChange = { checked -> onUpdate { it.copy(showPageNumbers = checked) } },
                    modifier = Modifier.testTag("show_page_numbers_switch")
                )
            }
            OutlinedTextField(
                value = pageSetup.watermarkText,
                onValueChange = { txt -> onUpdate { it.copy(watermarkText = txt) } },
                label = { Text(s.watermarkLabel) },
                placeholder = { Text(s.watermarkHint) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("page_watermark_input")
            )
        }
    }

    if (showCustomPageColorDialog) {
        ColorPickerDialog(
            title = s.pageColorLabel,
            selectedHex = pageSetup.pageColorHex,
            colors = EditorPageColorPalette,
            onDismiss = { showCustomPageColorDialog = false },
            onSelect = { hex ->
                if (hex != null) onUpdate { it.copy(pageColorHex = hex) }
                showCustomPageColorDialog = false
            }
        )
    }
    if (showCustomBorderColorDialog) {
        ColorPickerDialog(
            title = s.borderColorLabel,
            selectedHex = pageSetup.borderColorHex,
            colors = EditorBorderColorPalette,
            onDismiss = { showCustomBorderColorDialog = false },
            onSelect = { hex ->
                if (hex != null) onUpdate { it.copy(borderColorHex = hex) }
                showCustomBorderColorDialog = false
            }
        )
    }
}

@Composable
private fun PagePreviewCard(pageSetup: PageSetup, estimatedPages: Int) {
    val s = LocalAppStrings.current
    val bgColor = parseHexColorOrNull(pageSetup.pageColorHex) ?: Color.White
    val borderColor = parseHexColorOrNull(pageSetup.borderColorHex) ?: MaterialTheme.colorScheme.primary
    val isDark = pageSetup.isDarkPageColor()
    val inkColor = if (isDark) Color(0xFFF1F5F9) else Color(0xFF334155)
    val dashColor = if (isDark) Color(0x55FFFFFF) else Color(0x440F4C4A)

    val aspect = (pageSetup.effectiveWidthMm / pageSetup.effectiveHeightMm).coerceIn(0.6f, 1.6f)
    val previewHeight = if (pageSetup.orientation == PageOrientation.LANDSCAPE) 118.dp else 148.dp
    val previewWidth = previewHeight * aspect

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(previewWidth)
                    .height(previewHeight)
                    .background(bgColor, RoundedCornerShape(4.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(4.dp))
                    .drawBehind {
                        // Border preview
                        val bInset = 6.dp.toPx()
                        when (pageSetup.borderStyle) {
                            PageBorderStyle.THIN -> drawRect(
                                color = borderColor,
                                topLeft = Offset(bInset, bInset),
                                size = Size(size.width - bInset * 2, size.height - bInset * 2),
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                            PageBorderStyle.THICK -> drawRect(
                                color = borderColor,
                                topLeft = Offset(bInset, bInset),
                                size = Size(size.width - bInset * 2, size.height - bInset * 2),
                                style = Stroke(width = 3.dp.toPx())
                            )
                            PageBorderStyle.DOUBLE -> {
                                drawRect(
                                    color = borderColor,
                                    topLeft = Offset(bInset, bInset),
                                    size = Size(size.width - bInset * 2, size.height - bInset * 2),
                                    style = Stroke(width = 1.dp.toPx())
                                )
                                val inner = bInset + 3.dp.toPx()
                                drawRect(
                                    color = borderColor,
                                    topLeft = Offset(inner, inner),
                                    size = Size(size.width - inner * 2, size.height - inner * 2),
                                    style = Stroke(width = 1.dp.toPx())
                                )
                            }
                            PageBorderStyle.NONE -> Unit
                        }
                        // Dashed margin guides
                        val mTop = (pageSetup.effectiveMarginTopMm / pageSetup.effectiveHeightMm) * size.height
                        val mBottom = (pageSetup.effectiveMarginBottomMm / pageSetup.effectiveHeightMm) * size.height
                        val mStart = (pageSetup.effectiveMarginStartMm / pageSetup.effectiveWidthMm) * size.width
                        val mEnd = (pageSetup.effectiveMarginEndMm / pageSetup.effectiveWidthMm) * size.width
                        drawRoundRect(
                            color = dashColor,
                            topLeft = Offset(mStart, mTop),
                            size = Size(
                                (size.width - mStart - mEnd).coerceAtLeast(8f),
                                (size.height - mTop - mBottom).coerceAtLeast(8f)
                            ),
                            cornerRadius = CornerRadius(2f, 2f),
                            style = Stroke(
                                width = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
                            )
                        )
                    }
                    .padding(10.dp)
            ) {
                if (pageSetup.watermarkText.isNotBlank()) {
                    Text(
                        text = pageSetup.watermarkText,
                        color = inkColor.copy(alpha = 0.14f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .rotate(-30f)
                    )
                }
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = pageSetup.headerText.take(18),
                        fontSize = 7.sp,
                        color = inkColor.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .padding(vertical = 4.dp)
                    ) {
                        Box(Modifier.fillMaxWidth(0.8f).height(4.dp).background(inkColor.copy(alpha = 0.45f), RoundedCornerShape(2.dp)))
                        Box(Modifier.fillMaxWidth().height(3.dp).background(inkColor.copy(alpha = 0.22f), RoundedCornerShape(2.dp)))
                        Box(Modifier.fillMaxWidth(0.92f).height(3.dp).background(inkColor.copy(alpha = 0.22f), RoundedCornerShape(2.dp)))
                        Box(Modifier.fillMaxWidth(0.65f).height(3.dp).background(inkColor.copy(alpha = 0.22f), RoundedCornerShape(2.dp)))
                    }
                    val footerPreview = buildString {
                        if (pageSetup.footerText.isNotBlank()) append(pageSetup.footerText.take(12))
                        if (pageSetup.footerText.isNotBlank() && pageSetup.showPageNumbers) append(" • ")
                        if (pageSetup.showPageNumbers) append("1 / $estimatedPages")
                    }
                    Text(
                        text = footerPreview,
                        fontSize = 7.sp,
                        color = inkColor.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = s.pagePreviewLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun MarginSliderRow(
    label: String,
    valueMm: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.width(52.dp)
        )
        Slider(
            value = valueMm.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${valueMm.roundToInt()}mm",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(42.dp),
            textAlign = TextAlign.End
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSwatchRow(
    palette: List<Pair<String, Color>>,
    selectedHex: String,
    onSelect: (String) -> Unit,
    onOpenCustom: () -> Unit,
    customTestTag: String
) {
    val s = LocalAppStrings.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        palette.forEach { (hex, color) ->
            val isSelected = selectedHex.equals(hex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape
                    )
                    .clickable { onSelect(hex) },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (isDarkColor(color)) Color.White else Color(0xFF141818),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                .clickable(onClick = onOpenCustom)
                .testTag(customTestTag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Palette,
                contentDescription = s.customHexLabel,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
