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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.data.local.FolderEntity
import com.example.data.model.DocumentSearchUtils
import com.example.ui.theme.EditorFontOption

@Composable
fun RenameDialog(
    initialTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val s = LocalAppStrings.current
    var text by remember { mutableStateOf(initialTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.rename, style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text(s.docTitleHint) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rename_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { if (text.isNotBlank()) onConfirm(text.trim()) },
                modifier = Modifier.testTag("rename_confirm_button")
            ) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@Composable
fun NewFolderDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val s = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.newFolder, style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text(s.folderNameHint) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_folder_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim()) },
                modifier = Modifier.testTag("new_folder_confirm_button")
            ) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@Composable
fun MoveToFolderDialog(
    folders: List<FolderEntity>,
    currentFolderId: String?,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit
) {
    val s = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.moveToFolder, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FolderChoiceRow(
                    label = s.uncategorized,
                    selected = currentFolderId == null,
                    onClick = { onSelect(null) }
                )
                folders.forEach { folder ->
                    FolderChoiceRow(
                        label = folder.name,
                        selected = currentFolderId == folder.id,
                        onClick = { onSelect(folder.id) }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(s.close) } }
    )
}

@Composable
private fun FolderChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Folder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(12.dp))
            Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun DeleteConfirmDialog(
    title: String,
    body: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val s = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("delete_confirm_button")
            ) { Text(s.delete) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@Composable
fun LinkEditorDialog(
    initialText: String = "",
    initialUrl: String = "https://",
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    val s = LocalAppStrings.current
    var text by remember { mutableStateOf(initialText) }
    var url by remember { mutableStateOf(initialUrl) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.link, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(s.linkTextHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("link_text_input")
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        error = null
                    },
                    label = { Text(s.linkUrlHint) },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth().testTag("link_url_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = url.trim()
                    if (!DocumentSearchUtils.isValidUrl(trimmed)) {
                        error = s.invalidUrl
                    } else {
                        onConfirm(text.trim().ifBlank { trimmed }, trimmed)
                    }
                },
                modifier = Modifier.testTag("link_confirm_button")
            ) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPickerDialog(
    title: String,
    selectedHex: String?,
    allowClear: Boolean = false,
    colors: List<Pair<String, Color>>,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit
) {
    val s = LocalAppStrings.current
    var hexInput by remember(selectedHex) { mutableStateOf(selectedHex.orEmpty().uppercase()) }
    val parsedCustomColor = remember(hexInput) { parseHexColorOrNull(hexInput) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (allowClear) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(
                                    width = if (selectedHex == null) 2.5.dp else 1.dp,
                                    color = if (selectedHex == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable { onSelect(null) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = s.clearHighlight, modifier = Modifier.size(18.dp))
                        }
                    }
                    colors.forEach { (hex, color) ->
                        val isSelected = selectedHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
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
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            val filtered = raw.uppercase().filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(7)
                            hexInput = filtered
                        },
                        label = { Text(s.customHexLabel) },
                        singleLine = true,
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(parsedCustomColor ?: MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_hex_color_input")
                    )
                    Button(
                        onClick = {
                            val clean = normalizeHexInput(hexInput)
                            if (clean != null) onSelect(clean)
                        },
                        enabled = parsedCustomColor != null,
                        modifier = Modifier.testTag("apply_custom_hex_button")
                    ) {
                        Text(s.applyColor)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(s.close) } }
    )
}

@Composable
fun FontPickerDialog(
    selectedKey: String,
    onDismiss: () -> Unit,
    onSelect: (EditorFontOption) -> Unit
) {
    val s = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.fontLabel, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EditorFontOption.entries.forEach { option ->
                    val isSelected = option.key == selectedKey
                    Surface(
                        onClick = { onSelect(option) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (s.isArabic) option.labelAr else option.labelEn,
                                    fontFamily = option.fontFamily,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (s.isArabic) "أبجد هوز • Sample Text" else "Sample Text • أبجد هوز",
                                    fontFamily = option.fontFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(s.close) } }
    )
}

fun isDarkColor(color: Color): Boolean {
    val luminance = 0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
    return luminance < 0.52f
}

fun normalizeHexInput(raw: String): String? {
    val hex = raw.trim().removePrefix("#").uppercase()
    if (hex.length != 6 || !hex.all { it in '0'..'9' || it in 'A'..'F' }) return null
    return "#$hex"
}

fun parseHexColorOrNull(raw: String): Color? {
    val normalized = normalizeHexInput(raw) ?: return null
    return runCatching {
        Color(android.graphics.Color.parseColor(normalized))
    }.getOrNull()
}

val EditorTextColorPalette = listOf(
    "#1A2120" to Color(0xFF1A2120),
    "#334155" to Color(0xFF334155),
    "#64748B" to Color(0xFF64748B),
    "#0F4C4A" to Color(0xFF0F4C4A),
    "#0F766E" to Color(0xFF0F766E),
    "#1E3A8A" to Color(0xFF1E3A8A),
    "#1D4ED8" to Color(0xFF1D4ED8),
    "#0284C7" to Color(0xFF0284C7),
    "#15803D" to Color(0xFF15803D),
    "#B45309" to Color(0xFFB45309),
    "#C2410C" to Color(0xFFC2410C),
    "#B91C1C" to Color(0xFFB91C1C),
    "#BE185D" to Color(0xFFBE185D),
    "#6D28D9" to Color(0xFF6D28D9),
    "#78350F" to Color(0xFF78350F),
    "#FFFFFF" to Color(0xFFFFFFFF)
)

val EditorHighlightPalette = listOf(
    "#FEF08A" to Color(0xFFFEF08A),
    "#FDE68A" to Color(0xFFFDE68A),
    "#FED7AA" to Color(0xFFFED7AA),
    "#FECACA" to Color(0xFFFECACA),
    "#FBCFE8" to Color(0xFFFBCFE8),
    "#E9D5FF" to Color(0xFFE9D5FF),
    "#C7D2FE" to Color(0xFFC7D2FE),
    "#BAE6FD" to Color(0xFFBAE6FD),
    "#BBF7D0" to Color(0xFFBBF7D0),
    "#E2E8F0" to Color(0xFFE2E8F0)
)

val EditorPageColorPalette = listOf(
    "#FFFFFF" to Color(0xFFFFFFFF),
    "#FAF7F0" to Color(0xFFFAF7F0),
    "#F5EFE0" to Color(0xFFF5EFE0),
    "#ECFDF5" to Color(0xFFECFDF5),
    "#EFF6FF" to Color(0xFFEFF6FF),
    "#F5F3FF" to Color(0xFFF5F3FF),
    "#FFF1F2" to Color(0xFFFFF1F2),
    "#1E293B" to Color(0xFF1E293B)
)

val EditorBorderColorPalette = listOf(
    "#0F4C4A" to Color(0xFF0F4C4A),
    "#1E293B" to Color(0xFF1E293B),
    "#92400E" to Color(0xFF92400E),
    "#1E3A8A" to Color(0xFF1E3A8A),
    "#166534" to Color(0xFF166534),
    "#991B1B" to Color(0xFF991B1B),
    "#6B21A8" to Color(0xFF6B21A8),
    "#D08C1C" to Color(0xFFD08C1C)
)
