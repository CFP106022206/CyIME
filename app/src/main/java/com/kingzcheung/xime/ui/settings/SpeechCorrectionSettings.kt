package com.kingzcheung.xime.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text as RawText
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.service.VoiceCorrections
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.i18n.Text

internal data class VoiceCorrectionEntry(
    val wrong: String,
    val right: String,
)

/** 解析底层持久化的多行纠错文本为有序条目（保持与 [VoiceCorrections.parse] 完全相同的去重语义）。 */
internal fun parseVoiceCorrectionEntries(raw: String): List<VoiceCorrectionEntry> {
    val map = LinkedHashMap<String, String>()
    raw.lineSequence()
        .mapNotNull(VoiceCorrections::parseLine)
        .forEach { (wrong, right) ->
            map.remove(wrong)
            map[wrong] = right
        }
    return map.entries.map { (w, r) -> VoiceCorrectionEntry(w, r) }
}

private val RULE_SEPARATORS = listOf("->", "→", "=", "\t")

internal fun isValidVoiceCorrectionKey(wrong: String): Boolean {
    val w = wrong.trim()
    return w.isNotEmpty() && RULE_SEPARATORS.none { it in w }
}

/** 将条目表序列化回 [VoiceCorrections] 识别的逐行文本格式。 */
internal fun serializeVoiceCorrectionEntries(entries: List<VoiceCorrectionEntry>): String {
    val map = LinkedHashMap<String, String>()
    for (entry in entries) {
        val w = entry.wrong.trim().replace("\n", " ").replace("\r", "")
        val r = entry.right.trim().replace("\n", " ").replace("\r", "")
        if (!isValidVoiceCorrectionKey(w) || r.isEmpty() || w == r) continue
        map.remove(w)
        map[w] = r
    }
    return map.entries.joinToString("\n") { (w, r) ->
        val needsArrow = w.any { it.isWhitespace() } || r.any { it.isWhitespace() } ||
            RULE_SEPARATORS.any { it in w || it in r }
        if (needsArrow) "$w -> $r" else "$w $r"
    }
}

/**
 * 自定义纠错详情子页：将原先混在多行文本框里的空格分隔规则改为结构化条目表格，
 * 每条「识别错词 → 正确写法」独立成行，支持分栏添加、单条编辑、单条删除与批量粘贴导入。
 */
@Composable
internal fun SpeechCorrectionSubPage(onStateChanged: () -> Unit = {}) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val palette = rememberSpeechUiPalette()
    var enabled by remember { mutableStateOf(SettingsPreferences.isSttCorrections(context)) }
    var rawRules by remember { mutableStateOf(SettingsPreferences.getSttCorrectionsText(context)) }
    val entries = remember(rawRules) { parseVoiceCorrectionEntries(rawRules) }

    var draftWrong by remember { mutableStateOf("") }
    var draftRight by remember { mutableStateOf("") }
    var editingKey by remember { mutableStateOf<String?>(null) }
    var editWrong by remember { mutableStateOf("") }
    var editRight by remember { mutableStateOf("") }
    var batchDialogOpen by remember { mutableStateOf(false) }

    fun persist(next: List<VoiceCorrectionEntry>) {
        val text = serializeVoiceCorrectionEntries(next)
        rawRules = text
        SettingsPreferences.setSttCorrectionsText(context, text)
        onStateChanged()
    }

    fun startInlineEdit(wrongKey: String) {
        val target = entries.firstOrNull { it.wrong == wrongKey } ?: return
        editingKey = target.wrong
        editWrong = target.wrong
        editRight = target.right
    }

    fun saveInlineEdit() {
        val key = editingKey ?: return
        val w = editWrong.trim()
        val r = editRight.trim()
        if (!isValidVoiceCorrectionKey(w) || r.isEmpty() || w == r) return
        val idx = entries.indexOfFirst { it.wrong == key }
        if (idx < 0) {
            editingKey = null
            return
        }
        val next = entries.toMutableList()
        val replacement = VoiceCorrectionEntry(w, r)
        next[idx] = replacement
        if (w != key) {
            val dup = next.indexOfFirst { it.wrong == w && it !== replacement }
            if (dup >= 0) next.removeAt(dup)
        }
        persist(next)
        editingKey = null
        focusManager.clearFocus()
    }

    fun submitDraft() {
        val w = draftWrong.trim()
        val r = draftRight.trim()
        if (!isValidVoiceCorrectionKey(w) || r.isEmpty() || w == r) return
        val updated = entries.toMutableList()
        val existing = updated.indexOfFirst { it.wrong == w }
        if (existing >= 0) {
            updated[existing] = VoiceCorrectionEntry(w, r)
        } else {
            updated.add(0, VoiceCorrectionEntry(w, r))
        }
        draftWrong = ""
        draftRight = ""
        editingKey = null
        focusManager.clearFocus()
        if (!enabled) {
            enabled = true
            SettingsPreferences.setSttCorrections(context, true)
        }
        persist(updated)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        SpeechCardGroup {
            SpeechSwitchRow(
                title = "启用自定义纠错",
                subtitle = "识别结果上屏前，按下方条目自动替换常认错的词",
                checked = enabled,
                tag = "speech-corrections",
                onCheckedChange = {
                    enabled = it
                    SettingsPreferences.setSttCorrections(context, it)
                    onStateChanged()
                },
            )
        }

        SpeechGroupCaption(title = "添加纠错条目")
        SpeechCardGroup {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CompactCorrectionInput(
                        value = draftWrong,
                        onValueChange = { draftWrong = it },
                        placeholder = "错词：熊本大雪",
                        imeAction = ImeAction.Next,
                        tag = "speech-correction-input-wrong",
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "→",
                        fontSize = 15.sp,
                        color = palette.muted,
                    )
                    CompactCorrectionInput(
                        value = draftRight,
                        onValueChange = { draftRight = it },
                        placeholder = "正词：熊本大学",
                        imeAction = ImeAction.Done,
                        onDone = ::submitDraft,
                        tag = "speech-correction-input-right",
                        modifier = Modifier.weight(1f),
                    )
                }
                val canAdd = isValidVoiceCorrectionKey(draftWrong) &&
                    draftRight.trim().isNotEmpty() &&
                    draftWrong.trim() != draftRight.trim()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = { batchDialogOpen = true },
                        modifier = Modifier.testTag("speech-correction-batch"),
                    ) {
                        Text("批量导入", fontSize = 13.sp, color = palette.dim)
                    }
                    Box(
                        modifier = Modifier
                            .testTag("speech-correction-add")
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (canAdd) palette.accent else palette.switchOffBg.copy(alpha = 0.35f))
                            .clickable(enabled = canAdd, onClick = ::submitDraft)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = if (canAdd) palette.onAccent else palette.muted,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "添加条目",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (canAdd) palette.onAccent else palette.muted,
                            )
                        }
                    }
                }
            }
        }

        SpeechGroupCaption(
            title = "纠错词表",
            trailing = if (entries.isEmpty()) "0 条" else "共 ${entries.size} 条",
        )
        SpeechCardGroup(modifier = Modifier.testTag("speech-corrections-table")) {
            if (entries.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "暂无纠错条目",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.dim,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "在上方分别填入识别错词与正确写法，添加后逐条显示在此表格中",
                        fontSize = 12.5.sp,
                        color = palette.muted,
                    )
                }
            } else {
                // 表头行
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.fieldBg.copy(alpha = 0.45f))
                        .padding(start = 16.dp, end = 12.dp, top = 9.dp, bottom = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "识别错词",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.dim,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(22.dp))
                    Text(
                        text = "正确写法",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.dim,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(68.dp))
                }
                entries.forEachIndexed { index, item ->
                    SpeechCardDivider()
                    if (editingKey == item.wrong) {
                        val validEdit = isValidVoiceCorrectionKey(editWrong) &&
                            editRight.trim().isNotEmpty() &&
                            editWrong.trim() != editRight.trim()
                        Row(
                            modifier = Modifier
                                .testTag("speech-correction-row:$index")
                                .fillMaxWidth()
                                .background(palette.selectedBg)
                                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CompactCorrectionInput(
                                value = editWrong,
                                onValueChange = { editWrong = it },
                                placeholder = "识别错词",
                                imeAction = ImeAction.Next,
                                tag = "speech-correction-edit-wrong",
                                modifier = Modifier.weight(1f),
                            )
                            Text(text = "→", fontSize = 13.5.sp, color = palette.muted)
                            CompactCorrectionInput(
                                value = editRight,
                                onValueChange = { editRight = it },
                                placeholder = "正确写法",
                                imeAction = ImeAction.Done,
                                onDone = ::saveInlineEdit,
                                tag = "speech-correction-edit-right",
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                enabled = validEdit,
                                onClick = ::saveInlineEdit,
                                modifier = Modifier.size(34.dp).testTag("speech-correction-inline-save"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "保存",
                                    tint = if (validEdit) palette.accent else palette.muted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingKey = null
                                    focusManager.clearFocus()
                                },
                                modifier = Modifier.size(34.dp).testTag("speech-correction-inline-cancel"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "取消",
                                    tint = palette.muted,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .testTag("speech-correction-row:$index")
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable { startInlineEdit(item.wrong) }
                                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RawText(
                                text = item.wrong,
                                fontSize = 14.5.sp,
                                color = palette.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "→",
                                fontSize = 13.5.sp,
                                color = palette.muted,
                                modifier = Modifier.width(22.dp),
                            )
                            RawText(
                                text = item.right,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.accent,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { startInlineEdit(item.wrong) },
                                modifier = Modifier.size(34.dp).testTag("speech-correction-edit:$index"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "编辑",
                                    tint = palette.dim,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (editingKey == item.wrong) editingKey = null
                                    val next = entries.filterNot { it.wrong == item.wrong }
                                    persist(next)
                                },
                                modifier = Modifier.size(34.dp).testTag("speech-correction-delete:$index"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "删除",
                                    tint = palette.muted,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        SpeechFootnote("英文错词按整词匹配且不区分大小写；中文按字面替换，不会对已替换的文字连环套用。")
    }

    if (batchDialogOpen) {
        var batchText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { batchDialogOpen = false },
            title = { Text("批量导入纠错条目") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "每行一条，用空格或 -> 分隔错词与正确写法，导入后会合并到现有表格中。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = batchText,
                        onValueChange = { batchText = it },
                        placeholder = { Text("熊本大雪 熊本大学\n塞伯朋克 赛博朋克") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth().testTag("speech-correction-batch-input"),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { batchDialogOpen = false }) { Text("取消") }
            },
            confirmButton = {
                val parsed = parseVoiceCorrectionEntries(batchText)
                TextButton(
                    enabled = parsed.isNotEmpty(),
                    onClick = {
                        if (!enabled) {
                            enabled = true
                            SettingsPreferences.setSttCorrections(context, true)
                        }
                        persist(entries + parsed)
                        batchDialogOpen = false
                    },
                    modifier = Modifier.testTag("speech-correction-batch-confirm"),
                ) {
                    Text("导入")
                }
            },
        )
    }
}

@Composable
private fun CompactCorrectionInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    imeAction: ImeAction,
    tag: String,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
) {
    val palette = rememberSpeechUiPalette()
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.fieldBg)
            .border(1.dp, palette.fieldBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 11.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                fontSize = 13.sp,
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = { onValueChange(it.replace("\n", "").replace("\r", "")) },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                color = palette.ink,
            ),
            cursorBrush = SolidColor(palette.accent),
            keyboardOptions = KeyboardOptions(imeAction = imeAction),
            keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
            modifier = Modifier.fillMaxWidth().testTag(tag),
        )
    }
}
