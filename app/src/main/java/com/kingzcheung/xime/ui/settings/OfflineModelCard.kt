package com.kingzcheung.xime.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.twotone.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.model.ModelDownloadState
import com.kingzcheung.xime.model.ModelManager
import com.kingzcheung.xime.settings.InputLanguage
import com.kingzcheung.xime.settings.LanguagePreferences
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.speech.AsrModelManager
import com.kingzcheung.xime.speech.DeviceTier
import com.kingzcheung.xime.speech.SpeechModelCatalog
import com.kingzcheung.xime.speech.SpeechModelSelection
import com.kingzcheung.xime.speech.SpeechPlan
import com.kingzcheung.xime.speech.SpeechPlanner
import com.kingzcheung.xime.speech.SpeechPolicy
import com.kingzcheung.xime.speech.SpeechScenario
import com.kingzcheung.xime.ui.i18n.Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/** 听写手动列表的一行：组合编号、显示名、是否已下载、错字率与每秒语音计算耗时。 */
internal data class ChoiceTableItem(
    val id: String,
    val label: String,
    val downloaded: Boolean,
    val cerText: String,
    val rtfText: String,
    val requiredCatalogIds: List<String>,
)

/** 复听前后对比表的一行（从 speech-policy.json 实时求值）。 */
internal data class ReplayComparisonMetric(
    val languageLabel: String,
    val offCer: String,
    val onCer: String,
)

internal fun enabledSpeechChoiceLanguages(context: android.content.Context): List<InputLanguage> =
    InputLanguage.speech.filter {
        when (it) {
            InputLanguage.JAPANESE -> LanguagePreferences.japaneseOn(context)
            in InputLanguage.senseVoiceOnly -> it in LanguagePreferences.enabled(context)
            else -> true
        }
    }

internal fun formatDictationOverviewStatus(
    languages: List<InputLanguage>,
    manual: Map<InputLanguage, String?>,
): String {
    val configurable = languages.filter {
        it == InputLanguage.CHINESE || it == InputLanguage.ENGLISH || it == InputLanguage.JAPANESE
    }
    val hand = configurable.filter { manual[it] != null }
    return when {
        hand.isEmpty() -> "全部自动"
        configurable.size > 1 && hand.size == configurable.size -> "全部手动"
        hand.size == 1 && configurable.size > 1 -> "${hand[0].displayName}手动 · 其余自动"
        hand.size == 1 -> "手动指定"
        else -> "${hand.size} 种语言手动"
    }
}

internal fun formatReplayModeLabel(value: String?): String = when (value) {
    AsrModelManager.QWEN_OFF -> "不复听"
    AsrModelManager.QWEN_ON -> "始终复听"
    else -> "自动复听"
}

private fun catalogIdOfPolicyModel(policyId: String): String? = when (policyId) {
    "paraformer" -> SpeechModelCatalog.PARAFORMER
    "zipformer" -> SpeechModelCatalog.ZIPFORMER
    "sensevoice" -> SpeechModelCatalog.SENSEVOICE
    "xasr" -> SpeechModelCatalog.XASR
    "xstream" -> SpeechModelCatalog.XSTREAM
    "qwen3" -> SpeechModelCatalog.QWEN3_ASR_06B
    "zipformer-ja-fp32" -> SpeechModelCatalog.ZIPFORMER_JA
    "zipformer-ja-int8" -> SpeechModelCatalog.ZIPFORMER_JA_INT8
    else -> null
}

private fun choiceDisplayLabel(id: String, language: InputLanguage): String {
    val raw = SpeechPlanner.label(id)
    return if (language == InputLanguage.JAPANESE) raw.removePrefix("日语 ") else raw
}

private fun buildChoiceTableItems(
    context: android.content.Context,
    manager: AsrModelManager,
    language: InputLanguage,
): List<ChoiceTableItem> {
    val policy = runCatching { SpeechPolicy.load(context) }.getOrNull()
    val code = when (language) {
        InputLanguage.CHINESE -> "zh"
        InputLanguage.JAPANESE -> "ja"
        else -> "en"
    }
    return manager.dictationChoices(language)
        .filter { !it.startsWith("zipformer:") || manager.choiceDownloaded(it) }
        .map { id ->
            val (draft, steps) = SpeechPlanner.parseId(id)
            val catalogIds = (listOfNotNull(draft) + steps).mapNotNull(::catalogIdOfPolicyModel)
            val plan = policy?.let { SpeechPlanner.evaluate(it, code, id, true) }
            val cer = plan?.expectedCer ?: Double.NaN
            val speed = if (policy != null && plan != null) {
                SpeechPlanner.speed(policy, plan, DeviceTier.PHONE)
            } else {
                Double.NaN
            }
            ChoiceTableItem(
                id = id,
                label = choiceDisplayLabel(id, language),
                downloaded = manager.choiceDownloaded(id),
                cerText = if (cer.isNaN()) "—" else "%.1f%%".format(Locale.ROOT, cer),
                rtfText = if (speed.isNaN()) "—" else "%.2f".format(Locale.ROOT, speed),
                requiredCatalogIds = catalogIds,
            )
        }
}

private fun resolveAutoPlanLabel(
    manager: AsrModelManager,
    language: InputLanguage,
    autoPlan: SpeechPlan?,
    ready: Set<String>,
): String {
    if (autoPlan != null) {
        val id = SpeechPlanner.idOf(autoPlan.draft, autoPlan.steps.map { it.model })
        return choiceDisplayLabel(id, language)
    }
    if (speechPacks(language).none { it in ready }) {
        return "待下载语音包"
    }
    return when (language) {
        InputLanguage.ENGLISH -> when {
            SpeechModelCatalog.PARAFORMER in ready && SpeechModelCatalog.SENSEVOICE in ready -> "Paraformer → SenseVoice"
            SpeechModelCatalog.PARAFORMER in ready -> "Paraformer"
            SpeechModelCatalog.SENSEVOICE in ready -> "SenseVoice"
            else -> "默认方案"
        }
        InputLanguage.JAPANESE -> when {
            SpeechModelCatalog.ZIPFORMER_JA in ready -> "Zipformer 原版"
            SpeechModelCatalog.ZIPFORMER_JA_INT8 in ready -> "Zipformer 轻量"
            SpeechModelCatalog.SENSEVOICE in ready -> "SenseVoice"
            else -> "Zipformer 轻量"
        }
        else -> {
            val mode = runCatching { manager.getSelectedModelId(language) }.getOrNull()
            mode?.let { manager.planIdOfMode(it) }?.let { choiceDisplayLabel(it, language) } ?: "SenseVoice"
        }
    }
}

/**
 * 「语音输入」详情子页：顶部中/英/日分段切换，自动选择整行开关，以及错字率与耗时按列对齐的手动指定表。
 */
@Composable
internal fun SpeechDictationModelSubPage(
    onNavigateToSetupGuide: () -> Unit = {},
    onChoiceChanged: () -> Unit = {},
) {
    val context = LocalContext.current
    val palette = rememberSpeechUiPalette()
    val manager = remember { AsrModelManager(context) }
    val models by ModelManager.modelsFlow.collectAsState()
    val downloads by ModelManager.downloadStates.collectAsState()
    val languages = remember { enabledSpeechChoiceLanguages(context) }
    var selectedLangIndex by remember { mutableStateOf(0) }
    val currentLanguage = languages.getOrElse(selectedLangIndex) { InputLanguage.CHINESE }

    val previousManual = remember { mutableStateMapOf<InputLanguage, String>() }
    var ready by remember { mutableStateOf(emptySet<String>()) }
    var plans by remember {
        mutableStateOf(languages.associateWith { runCatching { manager.plannedDictation(it) }.getOrNull() })
    }
    var autoPlans by remember {
        mutableStateOf(languages.associateWith { runCatching { manager.autoDictation(it) }.getOrNull() })
    }
    var manual by remember {
        mutableStateOf(
            languages.associateWith { lang ->
                manager.manualDictation(lang)?.also { previousManual[lang] = it }
            },
        )
    }
    var tableRows by remember {
        mutableStateOf(languages.associateWith { lang -> buildChoiceTableItems(context, manager, lang) })
    }
    var choiceVersion by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { ModelManager.loadFromRemote(context) }
    }
    LaunchedEffect(models, downloads, choiceVersion) {
        withContext(Dispatchers.IO) {
            val packs = (SpeechModelSelection.primaryIds + listOf(SpeechModelCatalog.ZIPFORMER_JA))
                .distinct()
                .filter { runCatching { manager.selection(it).ready }.getOrDefault(false) }
                .toSet()
            ready = if (runCatching { manager.isXasrReady() }.getOrDefault(false)) packs + SpeechModelCatalog.XASR else packs
            plans = languages.associateWith { manager.plannedDictation(it) }
            autoPlans = languages.associateWith { manager.autoDictation(it) }
            manual = languages.associateWith { lang ->
                manager.manualDictation(lang)?.also { previousManual[lang] = it }
            }
            tableRows = languages.associateWith { lang -> buildChoiceTableItems(context, manager, lang) }
        }
    }

    fun triggerDownload(id: String) {
        ModelManager.getModel(id)?.let { ModelManager.downloadModelInBackground(context, it) }
    }

    // 保留各语言锚点供设置搜索定位兼容
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .settingsSearchAnchor("中文语音")
            .testTag("speech-language:${currentLanguage.id}"),
    ) {
        if (languages.size > 1) {
            SpeechSegmentBar(
                items = languages,
                selected = currentLanguage,
                label = { it.displayName },
                tagPrefix = "speech-lang-tab",
                onSelect = { selectedLangIndex = languages.indexOf(it).coerceAtLeast(0) },
                modifier = Modifier.padding(bottom = 14.dp),
            )
        }

        val rows = tableRows[currentLanguage].orEmpty()
        val picked = manual[currentLanguage]
        val isAuto = picked == null
        val autoLabel = resolveAutoPlanLabel(manager, currentLanguage, autoPlans[currentLanguage], ready)

        if (rows.isNotEmpty()) {
            SpeechCardGroup {
                SpeechSwitchRow(
                    title = "自动选择",
                    subtitle = when {
                        !isAuto -> "已手动指定 · ${choiceDisplayLabel(picked, currentLanguage)}"
                        autoLabel == "待下载语音包" -> "下载下方语音包后自动选用最优方案"
                        else -> "当前使用 $autoLabel"
                    },
                    checked = isAuto,
                    tag = "speech-choice:${currentLanguage.id}:auto",
                    onCheckedChange = { useAuto ->
                        if (useAuto) {
                            manager.setManualDictation(currentLanguage, null)
                        } else {
                            val fallback = previousManual[currentLanguage]
                                ?.takeIf { prev -> rows.any { it.id == prev } }
                                ?: rows.firstOrNull { it.downloaded }?.id
                                ?: rows.first().id
                            previousManual[currentLanguage] = fallback
                            manager.setManualDictation(currentLanguage, fallback)
                        }
                        choiceVersion++
                        onChoiceChanged()
                    },
                )
            }

            SpeechFootnote(speechPlanSummary(currentLanguage, plans[currentLanguage], ready))

            SpeechGroupCaption(title = "手动指定", trailing = "选择后，下次说话生效")

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val compact = maxWidth <= 340.dp
                val cerWidth = if (compact) 46.dp else 52.dp
                val rtfWidth = if (compact) 54.dp else 62.dp
                val iconWidth = 22.dp
                val colGap = if (compact) 4.dp else 8.dp
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(colGap),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "识别方案",
                            fontSize = 12.sp,
                            color = palette.dim,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "错字率",
                            fontSize = 12.sp,
                            color = palette.dim,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(cerWidth),
                        )
                        Text(
                            text = "耗时 / 秒",
                            fontSize = 12.sp,
                            color = palette.dim,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(rtfWidth),
                        )
                        Spacer(Modifier.width(iconWidth))
                    }

                    SpeechCardGroup(modifier = Modifier.settingsSearchAnchor("手动指定")) {
                        rows.forEachIndexed { index, row ->
                            if (index > 0) SpeechCardDivider()
                            val selected = picked == row.id
                            Row(
                                modifier = Modifier
                                    .testTag("speech-choice:${currentLanguage.id}:${row.id}")
                                    .fillMaxWidth()
                                    .heightIn(min = 58.dp)
                                    .background(if (selected) palette.selectedBg else androidx.compose.ui.graphics.Color.Transparent)
                                    .clickable {
                                        if (!row.downloaded) {
                                            row.requiredCatalogIds.filter { it !in ready }.forEach(::triggerDownload)
                                        }
                                        previousManual[currentLanguage] = row.id
                                        manager.setManualDictation(currentLanguage, row.id)
                                        choiceVersion++
                                        onChoiceChanged()
                                    }
                                    .padding(
                                        horizontal = if (compact) 10.dp else 14.dp,
                                        vertical = 11.dp,
                                    ),
                                horizontalArrangement = Arrangement.spacedBy(colGap),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                    Text(
                                        text = row.label,
                                        fontSize = if (compact) 13.sp else 14.sp,
                                        lineHeight = 19.sp,
                                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                        color = if (selected) palette.accent else palette.ink,
                                    )
                                    if (!row.downloaded) {
                                        Text(
                                            text = "未下载 · 点击下载并选用",
                                            fontSize = 12.sp,
                                            color = palette.muted,
                                            modifier = Modifier.padding(top = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = row.cerText,
                                    fontSize = if (compact) 12.5.sp else 13.5.sp,
                                    color = if (selected) palette.accent else palette.dim,
                                    textAlign = TextAlign.End,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.width(cerWidth),
                                )
                                Text(
                                    text = row.rtfText,
                                    fontSize = if (compact) 12.5.sp else 13.5.sp,
                                    color = if (selected) palette.accent else palette.dim,
                                    textAlign = TextAlign.End,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.width(rtfWidth),
                                )
                                Row(
                                    modifier = Modifier.width(iconWidth),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    when {
                                        selected -> Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        !row.downloaded -> Icon(
                                            imageVector = Icons.Outlined.FileDownload,
                                            contentDescription = "未下载",
                                            tint = palette.dim,
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SpeechFootnote("公开录音与人工稿对照。耗时为处理 1 秒语音所需的秒数，— 表示未测。")
        } else {
            SpeechCardGroup {
                SpeechMetricSplitRow(
                    label = "${currentLanguage.displayName}识别方案",
                    value = "SenseVoice",
                    subtitle = speechPlanSummary(currentLanguage, plans[currentLanguage], ready),
                )
            }
        }

        val missing = speechPacks(currentLanguage).filter { it !in ready }
        if (missing.isNotEmpty()) {
            SpeechGroupCaption(title = "可下载的语音包")
            SpeechCardGroup {
                missing.forEachIndexed { index, id ->
                    if (index > 0) SpeechCardDivider()
                    ModelPackDownloadRow(id = id, downloads = downloads, onDownload = { triggerDownload(id) })
                }
            }
        }

        SpeechCollapsibleDetails(
            summary = "自动选择的依据",
            tag = "speech-auto-rationale",
        ) {
            Text(
                text = "当前自动方案为 $autoLabel。",
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = palette.dim,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
            Text(
                text = "系统根据本机已下载的语音包与公开测试集的实测表现自动选择方案；手动指定后，该语言将固定使用所选方案。",
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = palette.muted,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
            SpeechCardGroup(modifier = Modifier.padding(top = 4.dp)) {
                SpeechNavRow(
                    title = "按设备推荐配置",
                    subtitle = "根据设备性能与日常用法引导下载语音模型",
                    icon = Icons.TwoTone.Tune,
                    onClick = onNavigateToSetupGuide,
                )
            }
        }
    }
}

/**
 * 「录音转写」与「实时字幕」复听策略详情子页。
 */
@Composable
internal fun SpeechReplaySubPage(
    scenario: SpeechScenario,
    onModeChanged: () -> Unit = {},
) {
    val context = LocalContext.current
    val palette = rememberSpeechUiPalette()
    val manager = remember { AsrModelManager(context) }
    val models by ModelManager.modelsFlow.collectAsState()
    val downloads by ModelManager.downloadStates.collectAsState()
    val isRec = scenario == SpeechScenario.FILE

    var currentMode by remember(scenario) { mutableStateOf(manager.manualQwen(scenario)) }
    var refineReady by remember { mutableStateOf(false) }
    var captionsRefined by remember { mutableStateOf(false) }

    val comparison = remember(scenario) {
        runCatching {
            val policy = SpeechPolicy.load(context)
            val langs = listOf("zh" to "中文", "en" to "英文", "ja" to "日语")
            val rows = langs.map { (code, name) ->
                val col = SpeechPlanner.column(policy, scenario, code)
                val off = SpeechPlanner.evaluate(policy, col, "paraformer:sensevoice", canFuse = !isRec).expectedCer
                val on = SpeechPlanner.evaluate(policy, col, "paraformer:sensevoice,qwen3", canFuse = false).expectedCer
                val displayName = if (isRec && code == "ja") "$name *" else name
                ReplayComparisonMetric(
                    languageLabel = displayName,
                    offCer = if (off.isNaN()) "—" else "%.1f%%".format(Locale.ROOT, off),
                    onCer = if (on.isNaN()) "—" else "%.1f%%".format(Locale.ROOT, on),
                )
            }
            val offSpeed = SpeechPlanner.speed(
                policy,
                SpeechPlanner.evaluate(policy, "zh", "paraformer:sensevoice", !isRec),
                DeviceTier.PHONE,
            )
            val onSpeed = SpeechPlanner.speed(
                policy,
                SpeechPlanner.evaluate(policy, "zh", "paraformer:sensevoice,qwen3", false),
                DeviceTier.PHONE,
            )
            val speedText = if (offSpeed.isNaN() || onSpeed.isNaN()) {
                "—"
            } else {
                "%.2f 秒 → %.2f 秒".format(Locale.ROOT, offSpeed, onSpeed)
            }
            rows to speedText
        }.getOrElse { emptyList<ReplayComparisonMetric>() to "—" }
    }

    LaunchedEffect(models, downloads, currentMode, scenario) {
        refineReady = withContext(Dispatchers.IO) { runCatching { manager.isQwen3Ready() }.getOrDefault(false) }
        captionsRefined = withContext(Dispatchers.IO) { manager.captionRefinerDir("zh") != null }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isRec) Modifier.settingsSearchAnchor("千问再听一遍") else Modifier),
    ) {
        SpeechSubPageHint(
            if (isRec) "复听会多识别一次，转写耗时相应增加。" else "复听可能增加实时字幕的定稿延迟。"
        )

        SpeechCardGroup {
            SpeechOptionSelectRow(
                label = "自动复听",
                subtitle = "仅在测试表现更优、设备算力足够且模型已下载时使用",
                selected = currentMode == null,
                tag = "speech-qwen:${scenario.id}:auto",
                onClick = {
                    manager.setManualQwen(scenario, null)
                    currentMode = null
                    onModeChanged()
                },
            )
            SpeechCardDivider()
            SpeechOptionSelectRow(
                label = "不复听",
                subtitle = "只做首轮识别，不调用精修模型复听",
                selected = currentMode == AsrModelManager.QWEN_OFF,
                tag = "speech-qwen:${scenario.id}:off",
                onClick = {
                    manager.setManualQwen(scenario, AsrModelManager.QWEN_OFF)
                    currentMode = AsrModelManager.QWEN_OFF
                    onModeChanged()
                },
            )
            SpeechCardDivider()
            SpeechOptionSelectRow(
                label = "始终复听",
                subtitle = if (refineReady) "每次均使用精修模型额外识别一遍" else "每次均额外识别一遍（需先下载精修模型）",
                selected = currentMode == AsrModelManager.QWEN_ON,
                tag = "speech-qwen:${scenario.id}:on",
                onClick = {
                    manager.setManualQwen(scenario, AsrModelManager.QWEN_ON)
                    currentMode = AsrModelManager.QWEN_ON
                    onModeChanged()
                },
            )
        }

        SpeechGroupCaption(title = "整段精修")
        SpeechCardGroup(
            modifier = Modifier
                .testTag("speech-refine-row")
                .then(if (isRec) Modifier.settingsSearchAnchor("精修语音包") else Modifier),
        ) {
            SpeechMetricSplitRow(
                label = when {
                    !refineReady -> "精修模型未下载"
                    isRec -> "精修模型已下载"
                    captionsRefined -> "实时字幕已启用精修"
                    else -> "实时字幕默认不使用精修"
                },
                value = if (refineReady) "已就绪" else "838 MB",
                subtitle = when {
                    !refineReady && isRec -> "下载后可在转写结束后整段复听并修正错字，不影响日常语音输入。"
                    !refineReady -> "精修模型体积较大，下载后方可在「始终复听」中使用。"
                    isRec -> "转写结束后，自动检查并修正整段录音中的同音错字。"
                    captionsRefined -> "后台复听完成后自动修正已显示的字幕。"
                    else -> "精修计算耗时高于实时语速，自动模式下字幕不启用整段精修。"
                },
            )
            if (!refineReady) {
                SpeechCardDivider()
                ModelPackDownloadRow(
                    id = SpeechModelCatalog.QWEN3_ASR_06B,
                    downloads = downloads,
                    onDownload = {
                        ModelManager.getModel(SpeechModelCatalog.QWEN3_ASR_06B)
                            ?.let { ModelManager.downloadModelInBackground(context, it) }
                    },
                )
            }
        }

        SpeechCollapsibleDetails(
            summary = "对比复听前后的错字率与耗时",
            tag = "speech-replay-comparison:${scenario.id}",
        ) {
            val (rows, speedText) = comparison
            SpeechCardGroup {
                rows.forEachIndexed { idx, metric ->
                    if (idx > 0) SpeechCardDivider()
                    SpeechMetricSplitRow(
                        label = metric.languageLabel,
                        value = "${metric.offCer} → ${metric.onCer}",
                    )
                }
                SpeechCardDivider()
                SpeechMetricSplitRow(
                    label = "每秒语音耗时",
                    value = speedText,
                )
            }
            Text(
                text = "左侧为不复听，右侧为复听。" + if (isRec) {
                    "中英文对照公开录音人工稿。* 日语对照一段会议的 Whisper large-v3 机器稿，可能低估 turbo 的错字率，不能与人工稿结果直接比较。"
                } else {
                    "三种语言均对照公开录音的人工稿。"
                },
                fontSize = 12.5.sp,
                lineHeight = 19.sp,
                color = palette.muted,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
        }

        if (isRec) {
            TranscribeSettingsEntry()
        }
    }
}

/**
 * 「标点与空格」详情子页：顶部一句话实时预览 + 自动排版与保留标点分项开关。
 */
@Composable
internal fun SpeechPunctuationSubPage(onPunctuationChanged: () -> Unit = {}) {
    val context = LocalContext.current
    val palette = rememberSpeechUiPalette()
    var autoPunctuation by remember { mutableStateOf(SettingsPreferences.isSttAutoPunctuation(context)) }
    var pauseSpace by remember { mutableStateOf(SettingsPreferences.isSttPauseSpace(context)) }
    var comma by remember { mutableStateOf(SettingsPreferences.isSttPunctuationComma(context)) }
    var period by remember { mutableStateOf(SettingsPreferences.isSttPunctuationPeriod(context)) }
    var question by remember { mutableStateOf(SettingsPreferences.isSttPunctuationQuestion(context)) }
    var trailing by remember { mutableStateOf(SettingsPreferences.isSttPunctuationTrailing(context)) }
    val arabicNumbers = remember { SettingsPreferences.isSttArabicNumbers(context) }

    val previewSentence = remember(autoPunctuation, pauseSpace, comma, period, question, trailing, arabicNumbers, palette.accent) {
        val gap = if (pauseSpace) " " else ""
        buildAnnotatedString {
            append("明天开会")
            if (autoPunctuation && comma) {
                withStyle(SpanStyle(color = palette.accent, fontWeight = FontWeight.SemiBold)) { append("，") }
            } else {
                append(gap)
            }
            append("带")
            if (arabicNumbers) {
                withStyle(SpanStyle(color = palette.accent, fontWeight = FontWeight.SemiBold)) { append("2") }
            } else {
                append("两")
            }
            append("份资料")
            if (autoPunctuation && period) {
                withStyle(SpanStyle(color = palette.accent, fontWeight = FontWeight.SemiBold)) { append("。") }
            } else {
                append(gap)
            }
            append("你能来吗")
            if (autoPunctuation && question && trailing) {
                withStyle(SpanStyle(color = palette.accent, fontWeight = FontWeight.SemiBold)) { append("？") }
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth().settingsSearchAnchor("语音标点")) {
        SpeechPreviewCard(
            headerIcon = Icons.Outlined.Visibility,
            headerLabel = "效果预览",
        ) {
            androidx.compose.material3.Text(
                text = previewSentence,
                fontSize = 19.sp,
                lineHeight = 29.sp,
                fontWeight = FontWeight.Medium,
                color = palette.sampleQuote,
                modifier = Modifier.testTag("speech-punctuation-preview"),
            )
        }

        SpeechGroupCaption(title = "自动排版")
        SpeechCardGroup {
            SpeechSwitchRow(
                title = "自动加标点",
                subtitle = "按语义自动补全标点符号",
                checked = autoPunctuation,
                tag = "speech-auto-punctuation",
                onCheckedChange = {
                    autoPunctuation = it
                    SettingsPreferences.setSttAutoPunctuation(context, it)
                    onPunctuationChanged()
                },
            )
            SpeechCardDivider()
            SpeechSwitchRow(
                title = "停顿处加空格",
                subtitle = "只在没有标点的停顿处加空格",
                checked = pauseSpace,
                tag = "speech-pause-space",
                onCheckedChange = {
                    pauseSpace = it
                    SettingsPreferences.setSttPauseSpace(context, it)
                    onPunctuationChanged()
                },
            )
        }

        if (autoPunctuation) {
            SpeechGroupCaption(title = "保留哪些标点")
            SpeechCardGroup {
                SpeechSwitchRow(
                    title = "逗号、顿号、分号",
                    checked = comma,
                    tag = "speech-auto-punctuation:逗号、顿号、分号",
                    onCheckedChange = {
                        comma = it
                        SettingsPreferences.setSttPunctuationComma(context, it)
                    },
                )
                SpeechCardDivider()
                SpeechSwitchRow(
                    title = "句号",
                    checked = period,
                    tag = "speech-auto-punctuation:句号",
                    onCheckedChange = {
                        period = it
                        SettingsPreferences.setSttPunctuationPeriod(context, it)
                    },
                )
                SpeechCardDivider()
                SpeechSwitchRow(
                    title = "问号、感叹号",
                    checked = question,
                    tag = "speech-auto-punctuation:问号、感叹号",
                    onCheckedChange = {
                        question = it
                        SettingsPreferences.setSttPunctuationQuestion(context, it)
                    },
                )
                SpeechCardDivider()
                SpeechSwitchRow(
                    title = "末尾的标点",
                    subtitle = "仅影响整段话的最后一个标点",
                    checked = trailing,
                    tag = "speech-auto-punctuation:末尾的标点",
                    onCheckedChange = {
                        trailing = it
                        SettingsPreferences.setSttPunctuationTrailing(context, it)
                    },
                )
            }
        } else {
            SpeechFootnote("已暂停自动添加标点。重新开启后会沿用之前的保留项设置。")
        }
    }
}

/** 这种语言可下载并接入调度的语音包。 */
internal fun speechPacks(language: InputLanguage): List<String> = when (language) {
    InputLanguage.CHINESE -> listOf(SpeechModelCatalog.XSTREAM, SpeechModelCatalog.PARAFORMER, SpeechModelCatalog.SENSEVOICE, SpeechModelCatalog.XASR)
    InputLanguage.ENGLISH -> listOf(SpeechModelCatalog.PARAFORMER, SpeechModelCatalog.SENSEVOICE)
    InputLanguage.JAPANESE -> listOf(SpeechModelCatalog.ZIPFORMER_JA_INT8, SpeechModelCatalog.ZIPFORMER_JA, SpeechModelCatalog.SENSEVOICE)
    else -> listOf(SpeechModelCatalog.SENSEVOICE)
}

/** 当前语言识别机制的简明自然语言说明。 */
internal fun speechPlanSummary(language: InputLanguage, plan: SpeechPlan?, ready: Set<String>): String {
    if (plan != null) {
        val live = when {
            plan.draft == null -> "停顿后整句出字"
            language == InputLanguage.JAPANESE -> "说话时显示预览，停顿后定稿"
            else -> "边说边出字"
        }
        val after = when {
            plan.steps.isEmpty() -> "。"
            plan.finalModel == "xasr" -> "，停顿后整句校正。"
            else -> "，停顿后再识别校正一次。"
        }
        return live + after
    }
    return when {
        speechPacks(language).none { it in ready } -> "尚未下载该语言的本地语音包。"
        language == InputLanguage.JAPANESE -> "说话时显示预览，停顿后定稿。"
        SpeechModelCatalog.PARAFORMER in ready && SpeechModelCatalog.SENSEVOICE in ready ->
            "边说边出字，停顿后再识别校正一次。"
        else -> "停顿后整句出字。"
    }
}

/** Factual file sizes and output timing; do not invent cross-device latency, RAM or accuracy scores. */
internal fun speechModelFacts(id: String): String = when (id) {
    SpeechModelCatalog.PARAFORMER -> "中英 · 边说边出字 · 226 MB"
    SpeechModelCatalog.XSTREAM -> "中英 · 流式初稿 · 134 MB"
    SpeechModelCatalog.SENSEVOICE -> "中英日粤韩 · 停顿校正 · 228 MB"
    SpeechModelCatalog.ZIPFORMER -> "中文 · 流式初稿 · 133 MB"
    SpeechModelCatalog.ZIPFORMER_JA_INT8 -> "日语 · 轻量预览 · 153 MB"
    SpeechModelCatalog.ZIPFORMER_JA -> "日语 · 原版预览 · 586 MB"
    SpeechModelCatalog.XASR -> "中英 · 整句定稿 · 136 MB"
    SpeechModelCatalog.QWEN3_ASR_06B -> "整段复听精修 · 838 MB"
    else -> ""
}

internal fun speechPackName(id: String): String = when (id) {
    SpeechModelCatalog.PARAFORMER -> "Paraformer 流式"
    SpeechModelCatalog.XSTREAM -> "X-ASR 流式"
    SpeechModelCatalog.SENSEVOICE -> "SenseVoice 多语校正"
    SpeechModelCatalog.XASR -> "X-ASR 整句定稿"
    SpeechModelCatalog.ZIPFORMER_JA_INT8 -> "日语 Zipformer 轻量"
    SpeechModelCatalog.ZIPFORMER_JA -> "日语 Zipformer 原版"
    SpeechModelCatalog.ZIPFORMER -> "Zipformer 中文"
    SpeechModelCatalog.QWEN3_ASR_06B -> "Qwen3-ASR 0.6B 精修"
    else -> "语音包"
}

@Composable
private fun ModelPackDownloadRow(
    id: String,
    downloads: Map<String, ModelDownloadState>,
    onDownload: () -> Unit,
) {
    val palette = rememberSpeechUiPalette()
    val name = speechPackName(id)
    val facts = speechModelFacts(id)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when (val state = downloads[id]) {
            is ModelDownloadState.Downloading -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = name, fontSize = 14.5.sp, color = palette.ink)
                    Text(
                        text = "${(state.progress * 100).toInt()}%",
                        fontSize = 13.sp,
                        color = palette.accent,
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    )
                }
                LinearProgressIndicator(
                    progress = { state.progress.coerceIn(0f, 1f) },
                    color = palette.accent,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(text = name, fontSize = 14.5.sp, color = palette.ink)
                        if (facts.isNotEmpty()) {
                            Text(text = facts, fontSize = 12.5.sp, color = palette.dim)
                        }
                        if (state is ModelDownloadState.Error) {
                            Text(
                                text = state.message,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    TextButton(
                        onClick = onDownload,
                        modifier = Modifier.testTag("speech-download:$id"),
                    ) {
                        Text(
                            text = if (state is ModelDownloadState.Error) "重试" else "下载",
                            color = palette.accent,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}
