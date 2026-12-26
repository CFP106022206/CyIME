package com.kingzcheung.xime.ui.keyboard

import android.graphics.Paint
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import com.kingzcheung.xime.settings.SettingsPreferences
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kingzcheung.xime.clipboard.ClipboardManager
import com.kingzcheung.xime.data.EmojiCategory
import com.kingzcheung.xime.data.EmojiData
import com.kingzcheung.xime.data.ExpressionPanelMemory
import com.kingzcheung.xime.data.RecentUsageStore
import com.kingzcheung.xime.keyboard.KeyboardDimensions
import com.kingzcheung.xime.plugin.ExtensionManager
import com.kingzcheung.xime.plugin.core.api.PluginResultItem
import com.kingzcheung.xime.ui.common.wheelPages
import com.kingzcheung.xime.ui.theme.CyMotion
import com.kingzcheung.xime.ui.theme.LocalKeyboardPalette
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun EmojiKeyboardLayout(
    onEmojiSelect: (String) -> Unit,
    onImageEmojiSelect: ((String) -> Unit)? = null,
    onBack: () -> Unit,
    backgroundColor: Color,
    textColor: Color,
    accentColor: Color,
    bottomPaddingDp: Int = 0,
    modifier: Modifier = Modifier,
    onHapticFeedback: (() -> Unit)? = null,
    onDeleteFace: ((String?) -> String?)? = null,
    pickedKaomoji: ArrayDeque<String> = remember { ArrayDeque() },
    onAction: (String) -> Unit = { if (it == "delete") onEmojiSelect(it) },
    onKeyPressDown: ((String) -> Unit)? = null,
    onKeyRelease: ((String) -> Unit)? = null,
    enterKeyText: String = "回车",
    keyBgColor: Color = textColor.copy(alpha = .08f),
    specialKeyBackgroundColor: Color = textColor.copy(alpha = .12f),
    specialKeyTextColor: Color = textColor,
    shadowEnabled: Boolean = true,
    shadowElevation: Dp = 1.dp,
    shadowShapeRadius: Dp = 8.dp,
    /** 打开表情搜索（键盘上方的搜索框，同剪贴板搜索）；null 时没有搜索按钮。 */
    onOpenSearch: (() -> Unit)? = null,
    /** 打开「添加颜文字」键盘输入框；null 时在面板内展开单行输入框（预览与测试用）。 */
    onAddPersonalKaomoji: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    // 上次在 Emoji 还是颜文字，打开回到那里。
    var faces by remember { mutableStateOf(ExpressionPanelMemory.kaomojiMode(context)) }
    val chooseFaces: (Boolean) -> Unit = { value ->
        faces = value
        ExpressionPanelMemory.setKaomojiMode(context, value)
    }
    BoxWithConstraints(modifier.fillMaxSize().keyboardPanelBackground(backgroundColor).padding(bottom = bottomPaddingDp.dp)) {
        val bottom = QwertyBottomRowWeights.Standard
        val actionWidth = (maxWidth * (bottom.enter / bottom.total)).coerceIn(48.dp, 88.dp)
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxHeight()) {
                if (faces) KaomojiKeyboard(onEmojiSelect, textColor = textColor, accentColor = accentColor,
                    onCategoryFeedback = onHapticFeedback, picked = pickedKaomoji,
                    onAddPersonalKaomoji = onAddPersonalKaomoji)
                else EmojiContent(onEmojiSelect, onImageEmojiSelect, backgroundColor, keyBgColor, textColor,
                    accentColor, onHapticFeedback, onOpenSearch, onBack)
            }
            Column(Modifier.width(actionWidth).fillMaxHeight().testTag("expression-actions")) {
                val cell = Modifier.fillMaxWidth().weight(1f)
                PanelDeleteKey(
                    onSelect = { action ->
                        if (faces) pickedKaomoji.clear()
                        onAction(action)
                    },
                    onDeleteWhole = if (!faces || onDeleteFace == null) null else ({
                        val last = pickedKaomoji.lastOrNull()
                        val removed = onDeleteFace(last)
                        if (last != null && removed == last) pickedKaomoji.removeLast() else pickedKaomoji.clear()
                    }),
                    onKeyPressDown = onKeyPressDown, onKeyRelease = onKeyRelease, onHapticFeedback = onHapticFeedback,
                    backgroundColor = specialKeyBackgroundColor, iconColor = specialKeyTextColor,
                    shadowEnabled = shadowEnabled, shadowElevation = shadowElevation, shadowShapeRadius = shadowShapeRadius,
                    modifier = cell, tag = "expression-delete",
                )
                val frostedGlass = LocalKeyboardInputPreferences.current.frostedGlass
                val panelColor = com.kingzcheung.xime.ui.theme.LocalKeyboardPalette.current?.surface ?: backgroundColor
                val activeModeColors = activeModeKeyColors(
                    functionBackground = specialKeyBackgroundColor,
                    functionForeground = specialKeyTextColor,
                    accent = accentColor,
                    panel = panelColor,
                    config = frostedGlass,
                )
                for (kaomoji in listOf(false, true)) {
                    val active = faces == kaomoji
                    val label = if (kaomoji) "颜文字" else "Emoji"
                    val tag = if (kaomoji) "expression-kaomoji" else "expression-emoji"
                    KeyButton(text = label, onClick = { chooseFaces(kaomoji) },
                        onPress = { if (onKeyPressDown != null) onKeyPressDown("mode_change") else onHapticFeedback?.invoke() },
                        onRelease = { onKeyRelease?.invoke("mode_change") },
                        backgroundColor = if (active) activeModeColors.background else specialKeyBackgroundColor,
                        textColor = if (active) activeModeColors.foreground else specialKeyTextColor,
                        fontSize = 14.sp,
                        shadowEnabled = shadowEnabled, shadowElevation = shadowElevation, shadowShapeRadius = shadowShapeRadius,
                        directFill = active,
                        modifier = cell.testTag(tag).semantics(mergeDescendants = true) {
                            selected = active
                            role = Role.Tab
                            onClick { chooseFaces(kaomoji); true }
                        })
                }
                ActionKeyButton(text = enterKeyText, onClick = { onAction("enter") },
                    onPress = { if (onKeyPressDown != null) onKeyPressDown("enter") else onHapticFeedback?.invoke() },
                    onRelease = { onKeyRelease?.invoke("enter") },
                    backgroundColor = specialKeyBackgroundColor, textColor = specialKeyTextColor,
                    shadowEnabled = shadowEnabled, shadowElevation = shadowElevation, shadowShapeRadius = shadowShapeRadius,
                    modifier = cell.testTag("expression-enter").semantics { onClick { onAction("enter"); true } })
            }
        }
    }
}

@Composable
private fun EmojiContent(
    onEmojiSelect: (String) -> Unit,
    onImageEmojiSelect: ((String) -> Unit)?,
    backgroundColor: Color,
    keyBgColor: Color,
    textColor: Color,
    accentColor: Color,
    onHapticFeedback: (() -> Unit)?,
    onOpenSearch: (() -> Unit)?,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var returnAfterPick by remember { mutableStateOf(SettingsPreferences.isEmojiReturnAfterPickEnabled(context)) }
    fun pick(value: String, commit: (String) -> Unit = onEmojiSelect) {
        commit(value)
        if (returnAfterPick) onBack()
    }
    val clipboardManager = remember { ClipboardManager.getInstance(context) }
    val allCategories by ExtensionManager.emojiCategoriesFlow.collectAsStateWithLifecycle()
    var recentEmojis by remember {
        mutableStateOf(RecentUsageStore.get(context, RecentUsageStore.KEY_RECENT_EMOJIS))
    }
    // One category strip for built-ins and plugins, in exactly the pager's order.
    // The mode buttons stay fixed while the categories scroll.
    val categories = remember(allCategories, recentEmojis) {
        listOf(EmojiCategory(name = "最近使用", icon = "🕘", emojis = recentEmojis)) +
            allCategories.filter { !it.isPlugin } + allCategories.filter { it.isPlugin }
    }
    // 打开时回到上次看的那一页（11-29）；没记过、或那一页的插件已经卸掉时：有最近使用就停在「最近使用」，
    // 还没有记录才去第一个内置分类（笑脸）。
    val savedPage = remember { ExpressionPanelMemory.emojiPage(context) }
    val savedIndex = remember { ExpressionPanelMemory.indexOf(categories.map(ExpressionPanelMemory::emojiPageKey), savedPage) }
    val startOnRecent = remember { recentEmojis.isNotEmpty() }
    val initialPage = savedIndex ?: if (!startOnRecent && categories.size > 1) 1 else 0
    val pager = rememberPagerState(initialPage = initialPage, pageCount = { categories.size })
    var initialCategoryChosen by remember { mutableStateOf(savedIndex != null || startOnRecent || categories.size > 1) }
    // 上次停在插件的分类、插件的分类还没读出来：读出来时再跳过去；这之前手动换过页就不跳了。
    var savedPagePending by remember { mutableStateOf(savedPage != null && savedIndex == null) }
    val tabs = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(categories.size) {
        if (!initialCategoryChosen && categories.size > 1) {
            pager.scrollToPage(1)
            initialCategoryChosen = true
        }
    }
    LaunchedEffect(categories) {
        if (!savedPagePending) return@LaunchedEffect
        ExpressionPanelMemory.indexOf(categories.map(ExpressionPanelMemory::emojiPageKey), savedPage)?.let {
            pager.scrollToPage(it)
            savedPagePending = false
        }
    }
    LaunchedEffect(pager.settledPage) {
        if (savedPagePending && pager.settledPage != initialPage) savedPagePending = false
        if (!savedPagePending) categories.getOrNull(pager.settledPage)?.let {
            ExpressionPanelMemory.setEmojiPage(context, ExpressionPanelMemory.emojiPageKey(it))
        }
    }
    LaunchedEffect(pager.currentPage, categories.size) {
        if (tabs.layoutInfo.visibleItemsInfo.isNotEmpty() &&
            tabs.layoutInfo.visibleItemsInfo.none { it.index == pager.currentPage })
            tabs.animateScrollToItem(pager.currentPage.coerceAtMost(categories.lastIndex))
    }
    // 长按可加肤色的表情：在格子上方弹出原色 + 5 种肤色；点按仍是原表情。
    var tonePicker by remember { mutableStateOf<SkinTonePicker?>(null) }
    val panelCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    LaunchedEffect(pager.currentPage) { tonePicker = null }
    // 正在「最近使用」页上点时只记下来，不立刻重排，免得表情在手指下面换位置；离开这一页再刷新。
    LaunchedEffect(pager.settledPage) {
        if (pager.settledPage != 0) recentEmojis = RecentUsageStore.get(context, RecentUsageStore.KEY_RECENT_EMOJIS)
    }
    val recordRecent: (String) -> Unit = { emoji ->
        val updated = RecentUsageStore.record(context, RecentUsageStore.KEY_RECENT_EMOJIS, emoji)
        if (pager.settledPage != 0) recentEmojis = updated
    }
    Column(Modifier.fillMaxSize().onPlaced { panelCoords[0] = it }) {
        // 分类栏在上面（他 12-13）：表情从上面工具栏打开，操作就放上面；从下面键打开的符号、数字面板栏在下面。
        // 12-05 合入时照符号面板挪到了底部，改回来。栏高占 1/4，和右列第一个键（删除）对齐。
        ExpressionPanelBar(textColor, Modifier.weight(1f)) {
            ExpressionIconAction(if (returnAfterPick) Icons.Filled.LockOpen else Icons.Filled.Lock,
                if (returnAfterPick) "选完 Emoji 回打字键盘" else "锁定在表情页",
                if (returnAfterPick) accentColor else textColor, Modifier.testTag("emoji-lock")) {
                onHapticFeedback?.invoke()
                returnAfterPick = !returnAfterPick
                SettingsPreferences.setEmojiReturnAfterPickEnabled(context, returnAfterPick)
            }
            // 搜索放在分类最前面（11-29「像 Gboard 那样」），点了换成键盘上方的搜索框。
            onOpenSearch?.let { open ->
                ExpressionIconAction(Icons.Default.Search, "搜索表情", textColor,
                    Modifier.testTag("emoji-search"), onClick = open)
            }
            LazyRow(Modifier.weight(1f).wheelPages(pager).testTag("emoji-categories"), state = tabs,
                horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                itemsIndexed(categories) { index, category ->
                    val samePlugin = category.isPlugin && categories.count { it.isPlugin && it.pluginId == category.pluginId } > 1
                    val label = if (index == 0) "最近" else if (category.isPlugin) {
                        if (samePlugin) category.name else category.pluginIcon?.text ?: category.icon
                    } else category.icon
                    // Asset-only plugin icons keep their image; the category name is
                    // always exposed for accessibility and multi-category plugins.
                    val asset = category.pluginIcon?.assetName.takeIf { category.isPlugin && !samePlugin }
                    if (asset != null) {
                        Box(Modifier.size(32.dp).testTag("emoji-category:$index").clip(RoundedCornerShape(8.dp))
                            .background(if (index == pager.currentPage) accentColor.copy(alpha = .22f) else Color.Transparent)
                            .tolerantClick { onHapticFeedback?.invoke(); scope.launch { pager.animateScrollToPage(index) } }
                            .padding(4.dp)) {
                            AsyncImage(asset, category.name, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                        }
                    } else ExpressionTab(label, index == pager.currentPage, textColor, accentColor,
                        Modifier.testTag("emoji-category:$index"), description = category.name) {
                        onHapticFeedback?.invoke()
                        scope.launch { pager.animateScrollToPage(index) }
                    }
                }
            }
        }
        HorizontalPager(pager, Modifier.weight(3f).fillMaxWidth().testTag("emoji-pages")) { page ->
            val category = categories[page]
            BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 4.dp)) {
                val grid = emojiGridGeometry(maxWidth.value, maxHeight.value)
                val pluginItems = category.emojiItems
                if (category.isPlugin && pluginItems != null) {
                    val hasImages = pluginItems.any { it.imageUrl != null }
                    val columns = if (category.layoutColumns > 0) category.layoutColumns
                        else if (hasImages) (maxWidth.value / 64f).toInt().coerceAtLeast(1) else grid.columns
                    val itemHeight = if (category.layoutItemHeightDp > 0) category.layoutItemHeightDp
                        else if (hasImages) 60 else 40
                    val rows = remember(pluginItems, columns) { pluginItems.chunked(columns) }
                    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(if (hasImages) 6.dp else 2.dp)) {
                        items(rows, key = { it.firstOrNull()?.id ?: it.hashCode() }) { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { item ->
                                    PluginEmojiButton(item, onClick = {
                                        val imageUrl = item.imageUrl
                                        when {
                                            imageUrl != null && onImageEmojiSelect != null -> pick(imageUrl, onImageEmojiSelect)
                                            imageUrl != null -> {
                                                val success = clipboardManager.copyImageToSystemClipboard(imageUrl, item.text)
                                                Toast.makeText(context, if (success) "已复制表情，可粘贴发送" else "复制失败", Toast.LENGTH_SHORT).show()
                                            }
                                            else -> pick(item.insertText ?: item.text)
                                        }
                                    }, defaultHeightDp = itemHeight, backgroundColor = backgroundColor,
                                        textColor = textColor, modifier = Modifier.weight(1f))
                                }
                                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                } else if (category.emojis.isEmpty()) {
                    PanelEmptyHint("暂无表情记录", textColor, Modifier.fillMaxSize())
                } else {
                    val rows = remember(category.emojis, grid.columns) { category.emojis.chunked(grid.columns) }
                    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        items(rows) { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                row.forEach { emoji ->
                                    val tones = remember(emoji) { EmojiData.drawableTones(emoji) }
                                    EmojiButton(emoji, {
                                        recordRecent(emoji)
                                        pick(emoji)
                                    }, Modifier.weight(1f).height(grid.rowHeightDp.dp), grid.rowHeightDp,
                                        onLongClick = tones.takeIf { it.isNotEmpty() }?.let { { cell: LayoutCoordinates ->
                                            val panel = panelCoords[0]
                                            if (panel != null && panel.isAttached && cell.isAttached) {
                                                onHapticFeedback?.invoke()
                                                val initialIndex = tones.indexOf(emoji).coerceAtLeast(0)
                                                tonePicker = SkinTonePicker(
                                                    variants = tones,
                                                    anchor = panel.localBoundingBoxOf(cell, false),
                                                    selectedIndex = initialIndex,
                                                )
                                            }
                                        } })
                                }
                                repeat(grid.columns - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
    SkinTonePickerOverlay(
        picker = tonePicker,
        backgroundColor = backgroundColor,
        keyBgColor = keyBgColor,
        textColor = textColor,
        accentColor = accentColor,
        onPick = { index, emoji ->
            recordRecent(emoji)
            // 锁定在表情页（returnAfterPick = false）时保持肤色气泡打开，便于连续点按同肤色或多肤色；
            // 解锁（选完回打字键盘）时随面板一并关闭。
            tonePicker = if (returnAfterPick) null else tonePicker?.copy(selectedIndex = index)
            pick(emoji)
        },
        onDismiss = { tonePicker = null },
    )
}

private data class SkinTonePicker(
    val variants: List<String>,
    val anchor: Rect,
    val selectedIndex: Int = 0,
)

private class SkinToneBubbleMotion(initialIndex: Int) {
    val highlight = Animatable(initialIndex.toFloat())
    val reveal = Animatable(0f)
    val appear = Animatable(0f)
    val exit = Animatable(1f)
}

/**
 * 肤色选择气泡：与键盘长按气泡共用三层圆胶囊视觉与动效（压暗遮罩 + 50dp 抬升全圆角胶囊 + 实心主题强调色圆盘）。
 * 锁定在表情页时点选肤色保持气泡打开以支持连点，点胶囊外任何地方只关闭，不会顺手打出下面的表情。
 */
@Composable
private fun SkinTonePickerOverlay(
    picker: SkinTonePicker?,
    backgroundColor: Color,
    keyBgColor: Color,
    textColor: Color,
    accentColor: Color,
    onPick: (Int, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val live = picker != null
    val sessionKey = picker?.let { it.variants to it.anchor }
    val motion = if (picker != null) remember(sessionKey) {
        SkinToneBubbleMotion(picker.selectedIndex)
    } else null
    val retained = remember { arrayOfNulls<Any>(2) }
    var exitDone by remember { mutableStateOf(true) }
    if (picker != null) {
        retained[0] = picker
        retained[1] = motion
    }
    if (motion != null) {
        LaunchedEffect(motion) {
            launch { motion.appear.animateTo(1f, CyMotion.enter()) }
            motion.reveal.animateTo(1f, CyMotion.pop())
        }
        val targetIndex by rememberUpdatedState(picker?.selectedIndex)
        LaunchedEffect(motion) {
            snapshotFlow { targetIndex }.collect { index ->
                if (index != null) launch { motion.highlight.animateTo(index.toFloat(), CyMotion.move()) }
            }
        }
    }
    LaunchedEffect(live) {
        if (live) {
            exitDone = false
            return@LaunchedEffect
        }
        val last = retained[1] as? SkinToneBubbleMotion
        if (!exitDone && last != null) {
            last.exit.animateTo(0f, CyMotion.exit(CyMotion.EXIT_FAST))
        }
        retained[0] = null
        retained[1] = null
        exitDone = true
    }

    val shown = picker ?: (retained[0] as? SkinTonePicker)?.takeIf { !exitDone }
    val shownMotion = motion ?: (retained[1] as? SkinToneBubbleMotion)?.takeIf { !exitDone }
    if (shown == null || shownMotion == null) return

    val palette = LocalKeyboardPalette.current
    val isDark = textColor.luminance() > 0.5f
    val rawSurface = if (keyBgColor.alpha < 0.85f && palette != null) palette.function else keyBgColor
    val capsuleSurface = resolveLongPressCapsuleSurface(rawSurface, palette?.surface ?: backgroundColor, isDark)
    val highlightAccent = resolveLongPressAccentColor(palette?.accent ?: accentColor, capsuleSurface, isDark)
    val surfaceArgb = capsuleSurface.toArgb()
    val accentArgb = highlightAccent.toArgb()
    val borderArgb = if (isDark) android.graphics.Color.argb(0x22, 0xFF, 0xFF, 0xFF)
        else android.graphics.Color.argb(0x16, 0x00, 0x00, 0x00)
    val shadowColorArgb = android.graphics.Color.argb(0x46, 0, 0, 0)
    val maxScrim = if (isDark) 0.30f else 0.14f

    val fillPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val strokePaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE } }
    val discPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }

    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val count = shown.variants.size.coerceAtLeast(1)
        val bodyHeight = KeyboardDimensions.BubbleHeightDown
        val edgeMargin = KeyboardKeyMetrics.LongPressMenuMargin
        val availableWidth = (maxWidth - edgeMargin * 2).coerceAtLeast(bodyHeight)
        val cellWidth = minOf(44.dp, ((availableWidth - 6.dp) / count).coerceAtLeast(24.dp))
        // 首尾格中心与胶囊两端半圆圆心（bodyHeight / 2）精确同心：pad + cellWidth / 2 == bodyHeight / 2
        val idealPad = maxOf(3.dp, (bodyHeight - cellWidth) / 2)
        val maxPad = ((availableWidth - cellWidth * count) / 2).coerceAtLeast(2.dp)
        val capsulePad = minOf(idealPad, maxPad)
        val cardWidth = cellWidth * count + capsulePad * 2
        val emojiFontSp = (minOf(bodyHeight, cellWidth).value * 0.50f).coerceIn(17f, 23f).sp

        val anchor = shown.anchor
        val cardWidthPx = with(density) { cardWidth.toPx() }
        val cardHeightPx = with(density) { bodyHeight.toPx() }
        val gapPx = with(density) { 8.dp.toPx() }
        val edgePx = with(density) { edgeMargin.toPx() }
        val shadowRadiusPx = with(density) { 8.dp.toPx() }
        val strokeWidthPx = with(density) { 1.dp.toPx() }.coerceAtLeast(1f)
        val padPx = with(density) { capsulePad.toPx() }
        val cellWidthPx = with(density) { cellWidth.toPx() }

        val placedCardLeft = remember { mutableFloatStateOf(0f) }

        Layout(content = {
            // 第 1 层：压暗遮罩（同键盘长按气泡），仅在打开期间拦截外侧点击关闭，淡出中不阻挡网格。
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val a = maxScrim * (shownMotion.appear.value * shownMotion.exit.value).coerceIn(0f, 1f)
                        if (a > 0.002f) drawRect(Color.Black.copy(alpha = a))
                    }
                    .then(
                        if (live) Modifier
                            .testTag("emoji-skin-tone-dismiss")
                            .pointerInput(Unit) { detectTapGestures { onDismiss() } }
                        else Modifier
                    )
            )
            // 第 2 层（抬升全圆角胶囊）+ 第 3 层（实心主题强调色圆盘）
            Box(
                Modifier
                    .size(cardWidth, bodyHeight)
                    .then(if (live) Modifier.testTag("emoji-skin-tones") else Modifier)
                    .drawBehind {
                        val alpha = (shownMotion.appear.value * shownMotion.exit.value).coerceIn(0f, 1f)
                        if (alpha <= 0f) return@drawBehind
                        val reveal = shownMotion.reveal.value.coerceIn(0f, 1f)
                        val startWidth = minOf(size.height, size.width)
                        val anchorCenterInCard = (anchor.center.x - placedCardLeft.floatValue)
                            .coerceIn(0f, size.width)
                        val startCenter = bubbleRevealStartCenter(anchorCenterInCard, 0f, size.width, startWidth)
                        val bodyLeft = startCenter - startWidth / 2f + (0f - (startCenter - startWidth / 2f)) * reveal
                        val bodyRight = startCenter + startWidth / 2f + (size.width - (startCenter + startWidth / 2f)) * reveal
                        val radius = size.height / 2f

                        fun fadeArgb(argb: Int, factor: Float): Int =
                            if (factor >= 1f) argb
                            else (argb and 0x00FFFFFF) or ((((argb ushr 24) * factor).toInt().coerceIn(0, 255)) shl 24)

                        drawIntoCanvas { canvas ->
                            val nc = canvas.nativeCanvas
                            fillPaint.color = fadeArgb(surfaceArgb, alpha)
                            fillPaint.setShadowLayer(
                                shadowRadiusPx * 0.75f,
                                0f,
                                shadowRadiusPx * 0.22f,
                                fadeArgb(shadowColorArgb, alpha),
                            )
                            nc.drawRoundRect(bodyLeft, 0f, bodyRight, size.height, radius, radius, fillPaint)

                            val halfStroke = strokeWidthPx / 2f
                            strokePaint.strokeWidth = strokeWidthPx
                            strokePaint.color = fadeArgb(borderArgb, alpha)
                            val strokeR = (radius - halfStroke).coerceAtLeast(0f)
                            nc.drawRoundRect(
                                bodyLeft + halfStroke,
                                halfStroke,
                                bodyRight - halfStroke,
                                size.height - halfStroke,
                                strokeR,
                                strokeR,
                                strokePaint,
                            )

                            val itemsAlpha = alpha * ((reveal - 0.30f) / 0.70f).coerceIn(0f, 1f)
                            if (itemsAlpha > 0.002f) {
                                nc.save()
                                nc.clipRect(bodyLeft, 0f, bodyRight, size.height)
                                val pos = shownMotion.highlight.value.coerceIn(0f, (count - 1).toFloat())
                                val discRadius = minOf(size.height * 0.38f, cellWidthPx * 0.46f)
                                discPaint.color = fadeArgb(accentArgb, itemsAlpha)
                                nc.drawCircle(
                                    padPx + (pos + 0.5f) * cellWidthPx,
                                    size.height / 2f,
                                    discRadius,
                                    discPaint,
                                )
                                nc.restore()
                            }
                        }
                    }
                    .then(
                        if (live) Modifier.pointerInput(Unit) { detectTapGestures { } }
                        else Modifier
                    )
            ) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = capsulePad),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    shown.variants.forEachIndexed { index, variant ->
                        val presses = remember(sessionKey, index) { MutableInteractionSource() }
                        val pressed by presses.collectIsPressedAsState()
                        Box(
                            Modifier
                                .width(cellWidth)
                                .fillMaxHeight()
                                .then(
                                    if (live) Modifier
                                        .clickable(
                                            interactionSource = presses,
                                            indication = null,
                                            onClick = { onPick(index, variant) },
                                        )
                                        .testTag("emoji-skin-tone:$index")
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = variant,
                                fontSize = emojiFontSp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.graphicsLayer {
                                    val alpha = (shownMotion.appear.value * shownMotion.exit.value).coerceIn(0f, 1f)
                                    val reveal = shownMotion.reveal.value.coerceIn(0f, 1f)
                                    val itemsAlpha = alpha * ((reveal - 0.30f) / 0.70f).coerceIn(0f, 1f)
                                    val emphasis = (1f - abs(shownMotion.highlight.value - index)).coerceIn(0f, 1f)
                                    val scale = (1f + 0.12f * emphasis) * (if (pressed) 0.88f else 1f)
                                    this.alpha = itemsAlpha
                                    scaleX = scale
                                    scaleY = scale
                                },
                            )
                        }
                    }
                }
            }
        }, modifier = Modifier.fillMaxSize()) { measurables, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val scrim = measurables[0].measure(Constraints.fixed(width, height))
            val card = measurables[1].measure(
                Constraints.fixed(cardWidthPx.roundToInt().coerceAtMost(width), cardHeightPx.roundToInt().coerceAtMost(height))
            )
            val edge = edgePx.roundToInt()
            val maxX = (width - card.width - edge).coerceAtLeast(0)
            val minX = edge.coerceAtMost(maxX)
            val x = (anchor.center.x - card.width / 2f).roundToInt().coerceIn(minX, maxX)
            placedCardLeft.floatValue = x.toFloat()
            val above = anchor.top - gapPx - card.height
            val y = (if (above >= 0f) above else anchor.bottom + gapPx).roundToInt()
                .coerceIn(0, (height - card.height).coerceAtLeast(0))
            layout(width, height) {
                scrim.place(0, 0)
                card.place(x, y)
            }
        }
    }
}

@Composable
fun EmojiButton(
    emoji: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cellHeightDp: Float? = null,
    /** 非空时长按回调，带上格子坐标（肤色条据此定位）。 */
    onLongClick: ((LayoutCoordinates) -> Unit)? = null,
) {
    val cell = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val presses = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val held = presses.collectIsPressedAsState()
    Box(
        modifier = modifier
            .then(if (cellHeightDp == null) Modifier.aspectRatio(1f) else Modifier)
            .then(if (onLongClick != null) Modifier.onPlaced { cell[0] = it } else Modifier)
            .clip(RoundedCornerShape(4.dp))
            .tolerantClick(showRipple = false, interactionSource = presses,
                onLongClick = onLongClick?.let { callback -> { cell[0]?.let(callback) } },
                onClick = onClick)
            .keyGlow(Modifier.clip(RoundedCornerShape(4.dp)).keyHeldHighlight(
                LocalKeyboardInputPreferences.current.keyHighlightEnabled && held.value), liquid = false),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = emoji,
            fontSize = (cellHeightDp?.let { (it * 0.45f).coerceIn(22f, 36f) } ?: 22f).sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun PluginEmojiButton(
    emojiItem: PluginResultItem,
    onClick: () -> Unit,
    defaultHeightDp: Int = 40,
    backgroundColor: Color = Color.Unspecified,
    textColor: Color = Color.Unspecified,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isLightTheme =
        (backgroundColor.red + backgroundColor.green + backgroundColor.blue) / 3f > 0.5f
    val buttonBackgroundColor = if (isLightTheme) Color.White.copy(alpha = 0.8f)
    else Color.LightGray.copy(alpha = 0.15f)
    val contentColor = if (isLightTheme) Color.Black else textColor

    Box(
        modifier = modifier
            .height(defaultHeightDp.dp)
            .then(
                if (emojiItem.imageUrl != null) Modifier.aspectRatio(1f)
                else Modifier.fillMaxWidth()
            )
            .clip(RoundedCornerShape(4.dp))
            .background(buttonBackgroundColor)
            .tolerantClick(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        if (emojiItem.imageUrl != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(emojiItem.imageUrl)
                    // 高频网格滚动场景：关闭渐显动画，降低加载突发期的重绘压力
                    .crossfade(false)
                    .build(),
                contentDescription = emojiItem.text,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp),
                contentScale = ContentScale.Fit
            )
        } else {
            Text(
                text = emojiItem.text,
                fontSize = 12.sp,
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
