package com.kingzcheung.xime.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.twotone.VolumeOff
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.twotone.Computer
import androidx.compose.material.icons.twotone.GraphicEq
import androidx.compose.material.icons.twotone.RecordVoiceOver
import androidx.compose.material.icons.twotone.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kingzcheung.xime.BuildConfig
import com.kingzcheung.xime.clipboard.sync.WindowsDevices
import com.kingzcheung.xime.plugin.ExtensionManager
import com.kingzcheung.xime.settings.InputLanguage
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.speech.AsrModelManager
import com.kingzcheung.xime.speech.OnlineSpeechApi
import com.kingzcheung.xime.speech.SpeechScenario
import com.kingzcheung.xime.speech.VoiceOtherAudio
import com.kingzcheung.xime.speech.VoiceTextCorrectionApi
import com.kingzcheung.xime.speech.VolcengineSpeechApi
import com.kingzcheung.xime.ui.i18n.Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class SpeechSubPage(val title: String) {
    MODEL("语音输入"),
    REC("录音转写"),
    CC("实时字幕"),
    MIC("收音与输入"),
    PUN("标点与空格"),
    DICT("自定义纠错"),
    CLOUD("在线服务"),
    TXT("在线文本校正"),
    AUDIO("在线语音识别"),
}

private fun subPageForSearchKeys(keys: List<String>): SpeechSubPage? {
    for (key in keys) {
        when (key) {
            "自动选择", "手动指定", "按设备推荐配置", "语音包",
            "中文语音", "英文语音", "日语语音" -> return SpeechSubPage.MODEL
            "录音转文字", "精修语音包", "千问再听一遍", "录音和音视频" -> return SpeechSubPage.REC
            "实时字幕" -> return SpeechSubPage.CC
            "屏蔽外放音", "连续语音", "用蓝牙耳机的麦克风", "隔空输入", "收音与连续说话" -> return SpeechSubPage.MIC
            "自动加标点", "停顿处加空格", "逗号、顿号、分号", "句号", "问号、感叹号", "末尾的标点", "语音标点" ->
                return SpeechSubPage.PUN
            "启用自定义纠错", "纠错词表", "语音纠错", "纠错" -> return SpeechSubPage.DICT
            "在线文本校正", "本地识别后在线校正", "校正等待上限" -> return SpeechSubPage.TXT
            "在线语音", "在线语音识别", "优先使用在线语音" -> return SpeechSubPage.AUDIO
            "语音输入", "录音转写", "收音与输入", "标点与空格", "使用阿拉伯数字", "自定义纠错",
            "在线服务", "保存语音调优录音", "识别方式", "文字格式", "联网与隐私" -> return null
        }
    }
    return null
}

/** 「屏蔽外放音」一行：右边写当前选的，点开单选框。 */
@Composable
private fun VoiceOtherAudioItem(onChanged: (VoiceOtherAudio) -> Unit = {}) {
    val context = LocalContext.current
    var current by remember { mutableStateOf(SettingsPreferences.getSttOtherAudio(context)) }
    var picking by remember { mutableStateOf(false) }
    SpeechNavRow(
        title = "屏蔽外放音",
        value = current.label,
        subtitle = "说话时压低或暂停正在播放的音乐与视频",
        icon = Icons.AutoMirrored.TwoTone.VolumeOff,
        onClick = { picking = true },
    )
    if (picking) {
        AlertDialog(
            onDismissRequest = { picking = false },
            title = { Text("屏蔽外放音") },
            text = {
                Column {
                    VoiceOtherAudio.entries.forEach { mode ->
                        val choose = {
                            picking = false
                            if (mode != current) {
                                current = mode
                                SettingsPreferences.setSttOtherAudio(context, mode)
                                onChanged(mode)
                            }
                        }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable(onClick = choose)
                                .testTag("voice-other-audio:${mode.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = mode == current, onClick = choose)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                mode.label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (mode == current) FontWeight.Medium else FontWeight.Normal,
                            )
                        }
                    }
                    Text(
                        "暂停播放：部分应用说完后不会自动恢复播放，遇到时可选「压低音量」。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            },
            confirmButton = { TextButton(onClick = { picking = false }) { Text("关闭") } },
        )
    }
}

@Composable
fun SpeechToTextSettingsContent(
    onBack: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onNavigateToPluginSettings: (String) -> Unit = {},
    onNavigateToSetupGuide: () -> Unit = {},
) {
    val context = LocalContext.current
    val palette = rememberSpeechUiPalette()
    val manager = remember { AsrModelManager(context) }

    var refreshTick by remember { mutableStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refreshTick++ }

    var sttEnabled by remember(refreshTick) { mutableStateOf(SettingsPreferences.isSttEnabled(context)) }
    var useLocalSpeech by remember(refreshTick) { mutableStateOf(SettingsPreferences.isSttUseLocal(context)) }
    var onlineCorrection by remember(refreshTick) {
        mutableStateOf(
            SettingsPreferences.isSttOnlineCorrection(context) &&
                VoiceTextCorrectionApi.isConfigured(context),
        )
    }
    var autoPunctuation by remember(refreshTick) { mutableStateOf(SettingsPreferences.isSttAutoPunctuation(context)) }
    var pauseSpace by remember(refreshTick) { mutableStateOf(SettingsPreferences.isSttPauseSpace(context)) }
    var arabicNumbers by remember(refreshTick) { mutableStateOf(SettingsPreferences.isSttArabicNumbers(context)) }
    var correctionsEnabled by remember(refreshTick) { mutableStateOf(SettingsPreferences.isSttCorrections(context)) }
    val correctionCount = remember(refreshTick, correctionsEnabled) {
        parseVoiceCorrectionEntries(SettingsPreferences.getSttCorrectionsText(context)).size
    }
    var saveTuningAudio by remember(refreshTick) { mutableStateOf(SettingsPreferences.isSttDebugRecord(context)) }

    val choiceLanguages = remember(refreshTick) { enabledSpeechChoiceLanguages(context) }
    val manualMap = remember(refreshTick, choiceLanguages) {
        choiceLanguages.associateWith { manager.manualDictation(it) }
    }
    val recMode = remember(refreshTick) { manager.manualQwen(SpeechScenario.FILE) }
    val ccMode = remember(refreshTick) { manager.manualQwen(SpeechScenario.CAPTION) }

    val otherAudio = remember(refreshTick) { SettingsPreferences.getSttOtherAudio(context) }
    val pillResume = remember(refreshTick) { SettingsPreferences.isSttPillResume(context) }
    val bluetoothMic = remember(refreshTick) { SettingsPreferences.isSttBluetoothMic(context) }
    val remoteTyping = remember(refreshTick) { SettingsPreferences.isSttRemoteTyping(context) }

    var activeSubPage by remember { mutableStateOf<SpeechSubPage?>(null) }
    var subPageStack by remember { mutableStateOf(emptyList<SpeechSubPage>()) }
    val overviewScroll = rememberScrollState()

    fun openSubPage(target: SpeechSubPage, fromDetail: Boolean = false) {
        if (fromDetail) {
            val current = activeSubPage ?: SpeechSubPage.CLOUD
            subPageStack = subPageStack + current
        } else {
            subPageStack = emptyList()
        }
        activeSubPage = target
    }

    fun popSubPage() {
        if (subPageStack.isNotEmpty()) {
            val parent = subPageStack.last()
            subPageStack = subPageStack.dropLast(1)
            activeSubPage = parent
        } else {
            activeSubPage = null
        }
        refreshTick++
    }

    val searchRequest = SettingsSearchFocus.request
    LaunchedEffect(searchRequest) {
        val r = searchRequest ?: return@LaunchedEffect
        val dest = subPageForSearchKeys(r.keys)
        if (dest != null) {
            subPageStack = if (dest == SpeechSubPage.TXT || dest == SpeechSubPage.AUDIO) {
                listOf(SpeechSubPage.CLOUD)
            } else {
                emptyList()
            }
            activeSubPage = dest
        } else if (r.keys.isNotEmpty()) {
            subPageStack = emptyList()
            activeSubPage = null
        }
    }

    Scaffold(
        containerColor = palette.bg,
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bg)
                .padding(padding),
        ) {
            val isWide = maxWidth >= 720.dp
            val detailPage = activeSubPage ?: SpeechSubPage.MODEL
            val primaryHighlight = when (detailPage) {
                SpeechSubPage.TXT, SpeechSubPage.AUDIO -> SpeechSubPage.CLOUD
                else -> detailPage
            }

            BackHandler(enabled = if (isWide) subPageStack.isNotEmpty() else activeSubPage != null) {
                popSubPage()
            }

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                            .border(0.6.dp, palette.line, RoundedCornerShape(26.dp)),
                        shape = RoundedCornerShape(26.dp),
                        color = palette.bg,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(overviewScroll)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            SpeechOverviewPane(
                                onBack = onBack,
                                isWide = true,
                                highlightedSubPage = primaryHighlight,
                                sttEnabled = sttEnabled,
                                onSttEnabledChange = {
                                    sttEnabled = it
                                    SettingsPreferences.setSttEnabled(context, it)
                                    refreshTick++
                                },
                                useLocalSpeech = useLocalSpeech,
                                onlineCorrection = onlineCorrection,
                                dictationStatus = formatDictationOverviewStatus(choiceLanguages, manualMap),
                                recStatus = formatReplayModeLabel(recMode),
                                ccStatus = formatReplayModeLabel(ccMode),
                                micStatus = formatMicOverviewStatus(
                                    sttEnabled = sttEnabled,
                                    remoteTyping = remoteTyping,
                                    pillResume = pillResume,
                                    bluetoothMic = bluetoothMic,
                                    otherAudio = otherAudio,
                                ),
                                punctStatus = when {
                                    autoPunctuation -> "自动标点"
                                    pauseSpace -> "仅加空格"
                                    else -> "关闭"
                                },
                                arabicNumbers = arabicNumbers,
                                onArabicNumbersChange = {
                                    arabicNumbers = it
                                    SettingsPreferences.setSttArabicNumbers(context, it)
                                },
                                correctionsEnabled = correctionsEnabled,
                                correctionCount = correctionCount,
                                saveTuningAudio = saveTuningAudio,
                                onSaveTuningAudioChange = {
                                    saveTuningAudio = it
                                    SettingsPreferences.setSttDebugRecord(context, it)
                                },
                                onOpenSubPage = { openSubPage(it, fromDetail = false) },
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight()
                            .border(0.6.dp, palette.line, RoundedCornerShape(26.dp)),
                        shape = RoundedCornerShape(26.dp),
                        color = palette.bg,
                    ) {
                        val detailScroll = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .settingsGutterScroll(detailScroll)
                                .verticalScroll(detailScroll)
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                        ) {
                            SpeechDetailPane(
                                page = detailPage,
                                showBack = subPageStack.isNotEmpty(),
                                onBack = ::popSubPage,
                                sttEnabled = sttEnabled,
                                onSttEnabledChange = {
                                    sttEnabled = it
                                    SettingsPreferences.setSttEnabled(context, it)
                                    refreshTick++
                                },
                                useLocalSpeech = useLocalSpeech,
                                onUseLocalSpeechChange = {
                                    useLocalSpeech = it
                                    refreshTick++
                                },
                                onStateChanged = { refreshTick++ },
                                onOpenChildPage = { openSubPage(it, fromDetail = true) },
                                onNavigateToSetupGuide = onNavigateToSetupGuide,
                            )
                            Spacer(Modifier.height(20.dp))
                        }
                    }
                }
            } else {
                val page = activeSubPage
                if (page == null) {
                    val horizontalPad = if (maxWidth <= 360.dp) 12.dp else 16.dp
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .settingsVerticalScroll(overviewScroll)
                            .padding(horizontal = horizontalPad),
                    ) {
                        SpeechOverviewPane(
                            onBack = onBack,
                            isWide = false,
                            highlightedSubPage = null,
                            sttEnabled = sttEnabled,
                            onSttEnabledChange = {
                                sttEnabled = it
                                SettingsPreferences.setSttEnabled(context, it)
                                refreshTick++
                            },
                            useLocalSpeech = useLocalSpeech,
                            onlineCorrection = onlineCorrection,
                            dictationStatus = formatDictationOverviewStatus(choiceLanguages, manualMap),
                            recStatus = formatReplayModeLabel(recMode),
                            ccStatus = formatReplayModeLabel(ccMode),
                            micStatus = formatMicOverviewStatus(
                                sttEnabled = sttEnabled,
                                remoteTyping = remoteTyping,
                                pillResume = pillResume,
                                bluetoothMic = bluetoothMic,
                                otherAudio = otherAudio,
                            ),
                            punctStatus = when {
                                autoPunctuation -> "自动标点"
                                pauseSpace -> "仅加空格"
                                else -> "关闭"
                            },
                            arabicNumbers = arabicNumbers,
                            onArabicNumbersChange = {
                                arabicNumbers = it
                                SettingsPreferences.setSttArabicNumbers(context, it)
                            },
                            correctionsEnabled = correctionsEnabled,
                            correctionCount = correctionCount,
                            saveTuningAudio = saveTuningAudio,
                            onSaveTuningAudioChange = {
                                saveTuningAudio = it
                                SettingsPreferences.setSttDebugRecord(context, it)
                            },
                            onOpenSubPage = { openSubPage(it, fromDetail = false) },
                        )
                        Spacer(Modifier.height(24.dp))
                    }
                } else {
                    val detailScroll = rememberScrollState()
                    val horizontalPad = if (maxWidth <= 360.dp) 12.dp else 16.dp
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .settingsVerticalScroll(detailScroll)
                            .padding(horizontal = horizontalPad),
                    ) {
                        SpeechDetailPane(
                            page = page,
                            showBack = true,
                            onBack = ::popSubPage,
                            sttEnabled = sttEnabled,
                            onSttEnabledChange = {
                                sttEnabled = it
                                SettingsPreferences.setSttEnabled(context, it)
                                refreshTick++
                            },
                            useLocalSpeech = useLocalSpeech,
                            onUseLocalSpeechChange = {
                                useLocalSpeech = it
                                refreshTick++
                            },
                            onStateChanged = { refreshTick++ },
                            onOpenChildPage = { openSubPage(it, fromDetail = true) },
                            onNavigateToSetupGuide = onNavigateToSetupGuide,
                        )
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}

private fun formatMicOverviewStatus(
    sttEnabled: Boolean,
    remoteTyping: Boolean,
    pillResume: Boolean,
    bluetoothMic: Boolean,
    otherAudio: VoiceOtherAudio,
): String {
    if (!sttEnabled) return "已关闭"
    val tags = buildList {
        if (remoteTyping) add("隔空输入")
        if (pillResume) add("连续语音")
        if (bluetoothMic) add("蓝牙收音")
        if (otherAudio != VoiceOtherAudio.OFF) add(otherAudio.label)
    }
    return if (tags.isEmpty()) "默认收音" else tags.take(2).joinToString(" · ")
}

@Composable
private fun SpeechOverviewPane(
    onBack: () -> Unit,
    isWide: Boolean,
    highlightedSubPage: SpeechSubPage?,
    sttEnabled: Boolean,
    onSttEnabledChange: (Boolean) -> Unit,
    useLocalSpeech: Boolean,
    onlineCorrection: Boolean,
    dictationStatus: String,
    recStatus: String,
    ccStatus: String,
    micStatus: String,
    punctStatus: String,
    arabicNumbers: Boolean,
    onArabicNumbersChange: (Boolean) -> Unit,
    correctionsEnabled: Boolean,
    correctionCount: Int,
    saveTuningAudio: Boolean,
    onSaveTuningAudioChange: (Boolean) -> Unit,
    onOpenSubPage: (SpeechSubPage) -> Unit,
) {
    val palette = rememberSpeechUiPalette()
    val usesCloud = !useLocalSpeech || onlineCorrection
    val privacyStatusText = when {
        !sttEnabled -> "语音输入已关闭"
        !useLocalSpeech && onlineCorrection -> "在线识别与校正已开启"
        !useLocalSpeech -> "在线语音已开启"
        onlineCorrection -> "本机识别 · 在线校正"
        else -> "仅在本机处理"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.offset(x = (-10).dp).testTag("speech-root-back"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "返回",
                tint = palette.ink,
            )
        }
    }

    // 顶部标题与隐私状态 + 波形视觉区
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 2.dp, bottom = 6.dp),
    ) {
        SpeechHeroWaveform(
            width = if (isWide) 136.dp else 148.dp,
            height = 72.dp,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .padding(vertical = 6.dp),
        ) {
            Text(
                text = "语音转文本",
                fontSize = 27.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.5).sp,
                color = palette.ink,
            )
            Row(
                modifier = Modifier.padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = if (usesCloud) Icons.Outlined.CloudQueue else Icons.Outlined.VerifiedUser,
                    contentDescription = null,
                    tint = if (sttEnabled) palette.accent else palette.muted,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = privacyStatusText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (sttEnabled) palette.accent else palette.muted,
                    modifier = Modifier.testTag("speech-privacy-status"),
                )
            }
        }
    }

    if (!sttEnabled) {
        Spacer(Modifier.height(8.dp))
        SpeechCardGroup {
            SpeechSwitchRow(
                title = "语音转文本",
                subtitle = "关闭时不显示键盘麦克风，也不下载语音模型",
                checked = false,
                icon = Icons.Outlined.Mic,
                tag = "speech-quick-enable",
                onCheckedChange = onSttEnabledChange,
            )
        }
    }

    SpeechGroupCaption(title = "识别方式")
    SpeechCardGroup(modifier = Modifier.settingsSearchAnchor("识别方式")) {
        SpeechNavRow(
            title = "语音输入",
            value = dictationStatus,
            icon = Icons.Outlined.Mic,
            active = isWide && highlightedSubPage == SpeechSubPage.MODEL,
            tag = "speech-nav:model",
            onClick = { onOpenSubPage(SpeechSubPage.MODEL) },
        )
        SpeechCardDivider(withIconIndent = true)
        SpeechNavRow(
            title = "录音转写",
            value = recStatus,
            icon = Icons.Outlined.GraphicEq,
            active = isWide && highlightedSubPage == SpeechSubPage.REC,
            tag = "speech-nav:rec",
            onClick = { onOpenSubPage(SpeechSubPage.REC) },
        )
        SpeechCardDivider(withIconIndent = true)
        SpeechNavRow(
            title = "实时字幕",
            value = ccStatus,
            icon = Icons.Outlined.ClosedCaption,
            active = isWide && highlightedSubPage == SpeechSubPage.CC,
            tag = "speech-nav:cc",
            onClick = { onOpenSubPage(SpeechSubPage.CC) },
        )
        SpeechCardDivider(withIconIndent = true)
        SpeechNavRow(
            title = "收音与输入",
            value = micStatus,
            icon = Icons.Outlined.Tune,
            active = isWide && highlightedSubPage == SpeechSubPage.MIC,
            tag = "speech-nav:mic",
            onClick = { onOpenSubPage(SpeechSubPage.MIC) },
        )
    }

    SpeechGroupCaption(title = "文字格式")
    SpeechCardGroup(modifier = Modifier.settingsSearchAnchor("文字格式")) {
        SpeechNavRow(
            title = "标点与空格",
            value = punctStatus,
            icon = Icons.Outlined.FormatQuote,
            active = isWide && highlightedSubPage == SpeechSubPage.PUN,
            tag = "speech-nav:pun",
            onClick = { onOpenSubPage(SpeechSubPage.PUN) },
        )
        SpeechCardDivider(withIconIndent = true)
        SpeechSwitchRow(
            title = "使用阿拉伯数字",
            subtitle = if (arabicNumbers) "三百二十五 → 325" else "保留中文数字",
            checked = arabicNumbers,
            icon = Icons.Outlined.Tag,
            tag = "speech-arabic-numbers",
            onCheckedChange = onArabicNumbersChange,
        )
        SpeechCardDivider(withIconIndent = true)
        SpeechNavRow(
            title = "自定义纠错",
            value = when {
                !correctionsEnabled -> "关闭"
                correctionCount > 0 -> "已开启 · $correctionCount 条"
                else -> "已开启"
            },
            icon = Icons.Outlined.Spellcheck,
            active = isWide && highlightedSubPage == SpeechSubPage.DICT,
            tag = "speech-nav:dict",
            onClick = { onOpenSubPage(SpeechSubPage.DICT) },
        )
    }

    val onlineSupported = VoiceTextCorrectionApi.isSupported()
    val showDebugRecord = OfflineAsrSettings.isSupported() && (BuildConfig.DEV_TOOLS || BuildConfig.DEBUG)
    if (onlineSupported || showDebugRecord) {
        SpeechGroupCaption(title = "联网与隐私")
        SpeechCardGroup(modifier = Modifier.settingsSearchAnchor("联网与隐私")) {
            if (onlineSupported) {
                val cloudValue = when {
                    !useLocalSpeech && onlineCorrection -> "已开启"
                    onlineCorrection -> "仅文本校正"
                    !useLocalSpeech -> "仅语音识别"
                    else -> "全部关闭"
                }
                SpeechNavRow(
                    title = "在线服务",
                    value = cloudValue,
                    icon = Icons.Outlined.CloudQueue,
                    active = isWide && highlightedSubPage == SpeechSubPage.CLOUD,
                    tag = "speech-nav:cloud",
                    onClick = { onOpenSubPage(SpeechSubPage.CLOUD) },
                )
            }
            if (onlineSupported && showDebugRecord) {
                SpeechCardDivider(withIconIndent = true)
            }
            if (showDebugRecord) {
                SpeechSwitchRow(
                    title = "保存语音调优录音",
                    subtitle = if (saveTuningAudio) "仅存本机，最多 300 段或 500 MB" else "",
                    checked = saveTuningAudio,
                    icon = Icons.Outlined.Lock,
                    tag = "speech-debug-record",
                    onCheckedChange = onSaveTuningAudioChange,
                )
            }
        }
    }
}

@Composable
private fun SpeechDetailPane(
    page: SpeechSubPage,
    showBack: Boolean,
    onBack: () -> Unit,
    sttEnabled: Boolean,
    onSttEnabledChange: (Boolean) -> Unit,
    useLocalSpeech: Boolean,
    onUseLocalSpeechChange: (Boolean) -> Unit,
    onStateChanged: () -> Unit,
    onOpenChildPage: (SpeechSubPage) -> Unit,
    onNavigateToSetupGuide: () -> Unit,
) {
    SpeechSubPageHeader(
        title = page.title,
        showBack = showBack,
        onBack = onBack,
    )
    when (page) {
        SpeechSubPage.MODEL -> SpeechDictationModelSubPage(
            onNavigateToSetupGuide = onNavigateToSetupGuide,
            onChoiceChanged = onStateChanged,
        )
        SpeechSubPage.REC -> SpeechReplaySubPage(
            scenario = SpeechScenario.FILE,
            onModeChanged = onStateChanged,
        )
        SpeechSubPage.CC -> SpeechReplaySubPage(
            scenario = SpeechScenario.CAPTION,
            onModeChanged = onStateChanged,
        )
        SpeechSubPage.MIC -> SpeechMicInputSubPage(
            sttEnabled = sttEnabled,
            onSttEnabledChange = onSttEnabledChange,
            onStateChanged = onStateChanged,
            onNavigateToSetupGuide = onNavigateToSetupGuide,
        )
        SpeechSubPage.PUN -> SpeechPunctuationSubPage(onPunctuationChanged = onStateChanged)
        SpeechSubPage.DICT -> SpeechCorrectionSubPage(onStateChanged = onStateChanged)
        SpeechSubPage.CLOUD -> SpeechCloudHubSubPage(
            useLocalSpeech = useLocalSpeech,
            onOpenTextCorrection = { onOpenChildPage(SpeechSubPage.TXT) },
            onOpenOnlineSpeech = { onOpenChildPage(SpeechSubPage.AUDIO) },
        )
        SpeechSubPage.TXT -> OnlineTextCorrectionSection(
            useLocal = useLocalSpeech,
            showHeader = false,
            onStateChanged = onStateChanged,
        )
        SpeechSubPage.AUDIO -> OnlineSpeechApiSection(
            showHeader = false,
            onUseLocalChanged = {
                onUseLocalSpeechChange(it)
                onStateChanged()
            },
        )
    }
}

@Composable
private fun SpeechMicInputSubPage(
    sttEnabled: Boolean,
    onSttEnabledChange: (Boolean) -> Unit,
    onStateChanged: () -> Unit,
    onNavigateToSetupGuide: () -> Unit,
) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth().settingsSearchAnchor("收音与连续说话")) {
        SpeechCardGroup {
            SpeechSwitchRow(
                title = "语音转文本",
                subtitle = if (sttEnabled) "点工具栏麦克风说话，转成文字" else "关闭时不显示麦克风，也不下载语音模型",
                subtitleJumps = listOf("按键与手势 › 长按空格"),
                checked = sttEnabled,
                icon = Icons.TwoTone.GraphicEq,
                tag = "speech-master-switch",
                onCheckedChange = onSttEnabledChange,
            )
        }

        if (sttEnabled) {
            SpeechGroupCaption(title = "收音与连续说话")
            SpeechCardGroup {
                VoiceOtherAudioItem(onChanged = { onStateChanged() })
                SpeechCardDivider(withIconIndent = true)
                var pillResume by remember { mutableStateOf(SettingsPreferences.isSttPillResume(context)) }
                SpeechSwitchRow(
                    title = "连续语音",
                    subtitle = "发完消息后在同一个输入框里接着听",
                    checked = pillResume,
                    icon = Icons.TwoTone.RecordVoiceOver,
                    onCheckedChange = {
                        pillResume = it
                        SettingsPreferences.setSttPillResume(context, it)
                        onStateChanged()
                    },
                )
                SpeechCardDivider(withIconIndent = true)
                var bluetoothMic by remember { mutableStateOf(SettingsPreferences.isSttBluetoothMic(context)) }
                SpeechSwitchRow(
                    title = "用蓝牙耳机的麦克风",
                    subtitle = "连接蓝牙耳机时用耳机收音；说话期间耳机音质暂时切换为通话模式",
                    checked = bluetoothMic,
                    icon = Icons.TwoTone.RecordVoiceOver,
                    onCheckedChange = {
                        bluetoothMic = it
                        SettingsPreferences.setSttBluetoothMic(context, it)
                        onStateChanged()
                    },
                )
                SpeechCardDivider(withIconIndent = true)
                var remoteTyping by remember { mutableStateOf(SettingsPreferences.isSttRemoteTyping(context)) }
                val computers = WindowsDevices.saved.value
                SpeechSwitchRow(
                    title = "隔空输入",
                    subtitle = if (computers.isEmpty()) {
                        "说话内容发送到电脑，需先在「剪贴板同步」配对电脑"
                    } else {
                        "说话内容直接发送到已配对电脑，不在手机上屏"
                    },
                    checked = remoteTyping,
                    icon = Icons.TwoTone.Computer,
                    onCheckedChange = {
                        remoteTyping = it
                        SettingsPreferences.setSttRemoteTyping(context, it)
                        onStateChanged()
                    },
                )
            }
        }

        SpeechGroupCaption(title = "配置向导")
        SpeechCardGroup {
            SpeechNavRow(
                title = "按设备推荐配置",
                subtitle = "回答几个问题，自动配置适合本机的语音方案",
                icon = Icons.TwoTone.Tune,
                onClick = onNavigateToSetupGuide,
            )
        }
    }
}

@Composable
private fun SpeechCloudHubSubPage(
    useLocalSpeech: Boolean,
    onOpenTextCorrection: () -> Unit,
    onOpenOnlineSpeech: () -> Unit,
) {
    val context = LocalContext.current
    val txtActive = useLocalSpeech &&
        SettingsPreferences.isSttOnlineCorrection(context) &&
        VoiceTextCorrectionApi.isConfigured(context)
    val audioActive = !useLocalSpeech

    Column(modifier = Modifier.fillMaxWidth()) {
        SpeechSubPageHint("两个服务独立配置。开启前，请确认允许发送的内容。")
        SpeechCardGroup {
            SpeechNavRow(
                title = "在线文本校正",
                value = if (txtActive) "已开启" else "关闭",
                subtitle = "只发送识别文字和语种，不上传录音",
                tag = "speech-cloud:txt",
                onClick = onOpenTextCorrection,
            )
            SpeechCardDivider()
            SpeechNavRow(
                title = "在线语音识别",
                value = if (audioActive) "已开启" else "关闭",
                subtitle = "发送录音到所选在线语音服务",
                tag = "speech-cloud:audio",
                onClick = onOpenOnlineSpeech,
            )
        }
        SpeechFootnote("接口密钥仅保存在本机，不随备份导出。第三方服务对数据的保留方式取决于其隐私政策。")
    }
}

private fun formatCorrectionTimeout(ms: Int): String = when (ms) {
    1000 -> "1 秒"
    else -> "$ms 毫秒"
}

/**
 * 混合语音「本地识别 + 在线文本校正」（#919）：
 * 与 [OnlineSpeechApiSection] 的音频识别地址、密钥、模型完全独立，不上传任何原始录音；
 * 未配置且关闭时不直接暴露密钥输入框，点击配置按钮后再展开。
 */
@Composable
internal fun OnlineTextCorrectionSection(
    useLocal: Boolean = SettingsPreferences.isSttUseLocal(LocalContext.current),
    showHeader: Boolean = true,
    onStateChanged: () -> Unit = {},
) {
    val context = LocalContext.current
    val palette = rememberSpeechUiPalette()
    val scope = rememberCoroutineScope()
    val api = VoiceTextCorrectionApi
    val saved = remember { api.config(context) }
    var baseUrl by remember { mutableStateOf(saved.baseUrl) }
    var apiKey by remember { mutableStateOf(saved.apiKey) }
    var model by remember { mutableStateOf(saved.model) }
    var enabled by remember { mutableStateOf(SettingsPreferences.isSttOnlineCorrection(context)) }
    var timeoutMs by remember { mutableStateOf(SettingsPreferences.getSttOnlineCorrectionTimeoutMs(context)) }
    var expanded by remember {
        mutableStateOf(api.presets.none { it.url == saved.baseUrl && it.model == saved.model })
    }
    var menu by remember { mutableStateOf(false) }
    var custom by remember { mutableStateOf(api.presets.none { it.url == saved.baseUrl }) }
    var status by remember { mutableStateOf(api.status(context)) }
    var testing by remember { mutableStateOf(false) }
    var configured by remember { mutableStateOf(api.isConfigured(context)) }
    var providerLabel by remember { mutableStateOf(api.providerLabel(context)) }
    var editingKey by remember { mutableStateOf(configured) }

    fun save() {
        api.save(context, VoiceTextCorrectionApi.Config(baseUrl, apiKey, model))
        status = api.status(context)
        configured = api.isConfigured(context)
        providerLabel = api.providerLabel(context)
        if (!configured && enabled) {
            enabled = false
            SettingsPreferences.setSttOnlineCorrection(context, false)
        }
        onStateChanged()
    }

    val lockReason = when {
        !useLocal -> "已被「优先使用在线语音」锁定：仅在本地识别启用时生效"
        !configured -> "请先在下方配置服务与 API 密钥"
        else -> null
    }

    Column(modifier = Modifier.fillMaxWidth().settingsSearchAnchor("在线文本校正")) {
        if (showHeader) {
            SpeechGroupCaption(title = "在线文本校正")
        } else {
            SpeechSubPageHint("松手后，将本次识别文字和语种发送给所选服务校正同音字。不发送录音、输入框上下文或剪贴板内容。")
        }

        SpeechCardGroup {
            SpeechSwitchRow(
                title = "本地识别后在线校正",
                subtitle = "服务商：$providerLabel",
                checked = enabled && useLocal && configured,
                lockMessage = lockReason,
                onCheckedChange = { next ->
                    if (configured && useLocal) {
                        enabled = next
                        SettingsPreferences.setSttOnlineCorrection(context, next)
                        onStateChanged()
                    }
                },
            )
            SpeechCardDivider()
            SettingsChoiceRow(
                title = "校正等待上限",
                detail = "超过 ${formatCorrectionTimeout(timeoutMs)} 未返回时立即使用本地结果，无痕模式与密码框中自动跳过",
            ) {
                SettingsSegmented(
                    options = api.TIMEOUT_OPTIONS_MS,
                    selected = timeoutMs,
                    label = ::formatCorrectionTimeout,
                    tag = "speech-correction-timeout",
                    enabled = useLocal,
                    onSelect = { next ->
                        timeoutMs = next
                        SettingsPreferences.setSttOnlineCorrectionTimeoutMs(context, next)
                    },
                )
            }
        }

        SpeechGroupCaption(title = "接口配置")
        if (!configured && !editingKey) {
            SpeechCardGroup {
                SpeechMetricSplitRow(label = "服务商", value = providerLabel)
                SpeechCardDivider()
                SpeechMetricSplitRow(label = "API 密钥", value = "未配置")
            }
            SpeechFootnote("密钥仅保存在本机，不随备份导出。")
            SpeechPrimaryPillButton(
                label = "配置接口密钥",
                tag = "speech-correction-open-config",
                onClick = { editingKey = true },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
        } else {
            SpeechCardGroup {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box {
                            OutlinedButton(
                                onClick = { menu = true },
                                enabled = !testing,
                                modifier = Modifier.testTag("speech-correction-preset"),
                            ) {
                                Text(
                                    if (custom) "自定义接口"
                                    else api.presets.firstOrNull { it.url == baseUrl }?.name ?: "自定义接口"
                                )
                            }
                            DropdownMenu(
                                expanded = menu,
                                onDismissRequest = { menu = false },
                            ) {
                                api.presets.forEach { preset ->
                                    DropdownMenuItem(
                                        text = { Text(preset.name) },
                                        onClick = {
                                            if (baseUrl != preset.url) apiKey = ""
                                            baseUrl = preset.url
                                            model = preset.model
                                            custom = false
                                            expanded = false
                                            menu = false
                                            save()
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("自定义接口") },
                                    onClick = {
                                        custom = true
                                        expanded = true
                                        menu = false
                                    },
                                )
                            }
                        }
                        TextButton(onClick = { expanded = !expanded }) {
                            Text(
                                text = if (expanded) "收起校正接口配置" else "修改校正接口配置",
                                color = palette.accent,
                            )
                        }
                    }
                    if (expanded) {
                        OutlinedTextField(
                            value = baseUrl,
                            onValueChange = { baseUrl = it; save() },
                            label = { Text("接口地址") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("speech-correction-api-url"),
                        )
                    }
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it; save() },
                        label = { Text("API 密钥") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("speech-correction-api-key"),
                    )
                    if (expanded) {
                        OutlinedTextField(
                            value = model,
                            onValueChange = { model = it; save() },
                            label = { Text("校正模型") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("speech-correction-api-model"),
                        )
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "状态：$status",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (status.startsWith("可用")) palette.accent else palette.dim,
                            modifier = Modifier.weight(1f).testTag("speech-correction-api-status"),
                        )
                        OutlinedButton(
                            enabled = !testing && configured,
                            onClick = {
                                save()
                                testing = true
                                status = "测试中…"
                                scope.launch {
                                    status = withContext(Dispatchers.IO) { api.test(context) }
                                    testing = false
                                }
                            },
                            modifier = Modifier.testTag("speech-correction-api-test"),
                        ) {
                            Text("检测连接")
                        }
                    }
                }
            }
            SpeechFootnote("密钥仅保存在本机，不随备份导出。仅发送当次识别文本与语种，不上传原始音频、输入框上下文或剪贴板。")
        }
    }
}

/**
 * 内置在线语音识别子页：未配置且关闭时收起密钥输入框，支持服务商预设、自定义 POST 模板与已安装语音插件切换。
 */
@Composable
internal fun OnlineSpeechApiSection(
    showHeader: Boolean = true,
    onUseLocalChanged: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val palette = rememberSpeechUiPalette()
    val scope = rememberCoroutineScope()
    val api = OnlineSpeechApi
    val saved = remember { api.migrateFromPlugin(context); api.config(context) }
    var baseUrl by remember { mutableStateOf(saved.baseUrl) }
    var apiKey by remember { mutableStateOf(saved.apiKey) }
    var model by remember { mutableStateOf(saved.model) }
    var appId by remember { mutableStateOf(saved.appId) }
    var bodyTemplate by remember { mutableStateOf(saved.bodyTemplate) }
    var textPath by remember { mutableStateOf(saved.textPath) }
    var expanded by remember {
        mutableStateOf(
            saved.bodyTemplate.isNotBlank() ||
                api.presets.none { it.url == saved.baseUrl && it.model == saved.model },
        )
    }
    var menu by remember { mutableStateOf(false) }
    var custom by remember { mutableStateOf(api.presets.none { it.url == saved.baseUrl }) }
    var status by remember { mutableStateOf(api.status(context)) }
    var testing by remember { mutableStateOf(false) }
    var configured by remember { mutableStateOf(api.isConfigured(context)) }
    var editingKey by remember { mutableStateOf(configured) }

    var tick by remember { mutableStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val plugins = remember(tick) { ExtensionManager.getEnabledAsrPlugins(context) }
    val pluginNames = remember(tick) { ExtensionManager.getAllInstalledPlugins().associate { it.id to it.name } }
    var route by remember(tick) {
        mutableStateOf(
            SettingsPreferences.getSttOnlinePluginId(context).takeIf { id -> plugins.any { it.first == id } }
                ?: api.BUILTIN_ID,
        )
    }
    fun routeReady(id: String): Boolean = plugins.firstOrNull { it.first == id }?.second
        ?.let { plugin -> runCatching { plugin.isConfigured() }.getOrDefault(false) } ?: configured

    var preferOnline by remember(tick) {
        mutableStateOf(
            if (route == api.BUILTIN_ID) api.isActive(context)
            else !SettingsPreferences.isSttUseLocal(context) && routeReady(route),
        )
    }

    fun save() {
        api.save(context, OnlineSpeechApi.Config(baseUrl, apiKey, model, appId, bodyTemplate, textPath))
        status = api.status(context)
        configured = api.isConfigured(context)
        if (route == api.BUILTIN_ID && !configured && preferOnline) {
            preferOnline = false
            SettingsPreferences.setSttUseLocal(context, true)
            onUseLocalChanged(true)
        }
    }

    fun choose(id: String) {
        route = id
        SettingsPreferences.setSttOnlinePluginId(context, id)
        if (!routeReady(id) && preferOnline) {
            preferOnline = false
            SettingsPreferences.setSttUseLocal(context, true)
            onUseLocalChanged(true)
        }
    }

    val volcengine = VolcengineSpeechApi.isVolcengine(baseUrl)
    val providerName = if (custom) "自定义接口" else api.presets.firstOrNull { it.url == baseUrl }?.name ?: "自定义接口"
    val ready = routeReady(route)

    Column(modifier = Modifier.fillMaxWidth().settingsSearchAnchor("在线语音")) {
        if (showHeader) {
            SpeechGroupCaption(title = "在线语音")
        } else {
            SpeechSubPageHint("开启后说话优先发送到所选在线服务识别；网络异常或失败时自动回退本地模型。")
        }

        SpeechCardGroup {
            SpeechSwitchRow(
                title = "优先使用在线语音",
                subtitle = if (ready) "在线识别失败时自动改用本地模型" else "请先在下方完成服务接口配置",
                checked = preferOnline && ready,
                enabled = ready,
                tag = "speech-prefer-online",
                onCheckedChange = {
                    preferOnline = it
                    if (it) SettingsPreferences.setSttOnlinePluginId(context, route)
                    SettingsPreferences.setSttUseLocal(context, !it)
                    onUseLocalChanged(!it)
                },
            )
        }

        if (plugins.isNotEmpty()) {
            SpeechGroupCaption(title = "语音服务来源")
            SpeechCardGroup {
                SettingsItem(
                    icon = Icons.TwoTone.GraphicEq,
                    title = "上面填的接口",
                    subtitle = if (route == api.BUILTIN_ID) "当前使用内置在线语音接口" else "点击切换到内置接口",
                    status = if (route == api.BUILTIN_ID) "正在用" else null,
                    onClick = { choose(api.BUILTIN_ID) },
                )
                plugins.forEach { (id, _) ->
                    SpeechCardDivider()
                    val chosen = id == route
                    SettingsItem(
                        icon = Icons.TwoTone.GraphicEq,
                        title = pluginNames[id] ?: id,
                        subtitle = if (!chosen) "点击切换到此语音插件"
                        else if (routeReady(id)) "当前在线语音插件"
                        else "请先在「扩展 › 插件」中打开插件设置，配置服务接口",
                        status = if (chosen) "正在用" else null,
                        onClick = { choose(id) },
                    )
                }
            }
        }

        SpeechGroupCaption(title = "接口配置")
        if (!configured && !editingKey) {
            SpeechCardGroup {
                SpeechMetricSplitRow(label = "服务商", value = providerName)
                SpeechCardDivider()
                SpeechMetricSplitRow(label = "API 密钥", value = "未配置")
            }
            SpeechFootnote("密钥保存在本机，不随备份导出。检测连接时会发送一秒静音音频。")
            SpeechPrimaryPillButton(
                label = "配置接口密钥",
                tag = "speech-api-open-config",
                onClick = { editingKey = true },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
        } else {
            SpeechCardGroup {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box {
                            OutlinedButton(onClick = { menu = true }, enabled = !testing) {
                                Text(providerName)
                            }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                api.presets.forEach { preset ->
                                    DropdownMenuItem(
                                        text = { Text(preset.name) },
                                        onClick = {
                                            if (baseUrl != preset.url) {
                                                apiKey = ""
                                                appId = ""
                                            }
                                            baseUrl = preset.url
                                            model = preset.model
                                            bodyTemplate = ""
                                            textPath = ""
                                            custom = false
                                            expanded = false
                                            menu = false
                                            save()
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("自定义接口") },
                                    onClick = {
                                        custom = true
                                        expanded = true
                                        menu = false
                                    },
                                )
                            }
                        }
                        TextButton(onClick = { expanded = !expanded }) {
                            Text(
                                text = if (expanded) "收起接口配置" else "修改接口配置",
                                color = palette.accent,
                            )
                        }
                    }
                    if (expanded) {
                        OutlinedTextField(
                            value = baseUrl,
                            onValueChange = { baseUrl = it; save() },
                            label = { Text("接口地址") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("speech-api-url"),
                        )
                    }
                    if (volcengine && (expanded || appId.isNotBlank())) {
                        OutlinedTextField(
                            value = appId,
                            onValueChange = { appId = it; save() },
                            label = { Text("App ID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("speech-api-app-id"),
                        )
                    }
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it; save() },
                        label = {
                            Text(
                                if (!volcengine) "API 密钥"
                                else if (appId.isBlank()) "API Key"
                                else "Access Token",
                            )
                        },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("speech-api-key"),
                    )
                    if (expanded) {
                        OutlinedTextField(
                            value = model,
                            onValueChange = { model = it; save() },
                            label = { Text(if (volcengine) "资源 ID" else "模型") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("speech-api-model"),
                        )
                    }
                    if (expanded && !volcengine) {
                        OutlinedTextField(
                            value = bodyTemplate,
                            onValueChange = { bodyTemplate = it; save() },
                            label = { Text("自定义 POST 请求体（可选）") },
                            supportingText = {
                                Text("留空沿用服务商格式。自定义时填完整地址，JSON 可用 {{audio}}、{{model}} 和 {{language}} 作为字符串值。")
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (bodyTemplate.isNotBlank()) {
                            OutlinedTextField(
                                value = textPath,
                                onValueChange = { textPath = it; save() },
                                label = { Text("响应文字路径（可选）") },
                                placeholder = { Text("例如 data.text") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "状态：$status",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (status.startsWith("可用")) palette.accent else palette.dim,
                            modifier = Modifier.weight(1f).testTag("speech-api-status"),
                        )
                        OutlinedButton(
                            enabled = !testing && configured,
                            onClick = {
                                save()
                                testing = true
                                status = "测试中…"
                                scope.launch {
                                    status = withContext(Dispatchers.IO) { api.test(context) }
                                    testing = false
                                }
                            },
                            modifier = Modifier.testTag("speech-api-test"),
                        ) {
                            Text("检测连接")
                        }
                    }
                }
            }
            SpeechFootnote(
                if (volcengine) "新版填写 API Key；旧版鉴权在接口配置里填写 App ID 和 Access Token。"
                else "密钥仅保存在本机。检测连接会向所选服务发送一秒测试静音。",
            )
        }
    }
}
