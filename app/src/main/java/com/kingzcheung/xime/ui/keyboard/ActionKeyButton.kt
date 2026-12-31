package com.kingzcheung.xime.ui.keyboard

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NavigateNext
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

data class KeyboardKeyColors(val background: Color, val foreground: Color)
val LocalEnterKeyColors = androidx.compose.runtime.staticCompositionLocalOf<KeyboardKeyColors?> { null }
val LocalDeleteKeyColors = androidx.compose.runtime.staticCompositionLocalOf<KeyboardKeyColors?> { null }
val LocalFunctionKeyColors = androidx.compose.runtime.staticCompositionLocalOf<KeyboardKeyColors?> { null }
/** 当前输入框的回车键动作名（发送、搜索、换行等），供手写等未显式传参的布局对齐图标与长按换行。 */
internal val LocalEnterKeyText = androidx.compose.runtime.staticCompositionLocalOf { "回车" }
/** 「回车发送」开启时长按发送键执行的换行动作（Shift+Enter）。 */
internal val LocalEnterLongPressNewline = androidx.compose.runtime.staticCompositionLocalOf<(() -> Unit)?> { null }

/** 主键盘与编辑页使用同一组动作图标，文字保留为无障碍说明。 */
@Composable
fun ActionKeyButton(
    text: String,
    onClick: () -> Unit,
    backgroundColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    onPress: (() -> Unit)? = null,
    onRelease: (() -> Unit)? = null,
    fontSize: TextUnit = TextUnit.Unspecified,
    shadowEnabled: Boolean = true,
    shadowElevation: Dp = 1.dp,
    shadowShapeRadius: Dp = 8.dp,
    /** 长按做的事；为空时若键面为「发送」则走长按换行，其余照旧算点一下。 */
    onLongClick: (() -> Unit)? = null,
) {
    val themeIconStyle = com.kingzcheung.xime.ui.theme.currentThemeLook()?.iconStyle
    val icon = enterKeyIcon(text, themeIconStyle)
    // fork（ios-look）：发送、搜索等动作时回车用主题的动作回车色（iOS 纯色是蓝），见 enterActionColors。
    val action = if (text == "删除") null else enterActionColors(text)
    val enter = when {
        text == "删除" -> LocalDeleteKeyColors.current ?: LocalFunctionKeyColors.current
        action != null -> action
        else -> LocalEnterKeyColors.current
    }
    val resolvedLongClick = onLongClick ?: enterLongPressNewline(text, LocalEnterLongPressNewline.current)
    EnterActionGlass(action != null) {
    IconKeyButton(icon = rememberVectorPainter(icon), onClick = onClick,
        backgroundColor = enter?.background ?: backgroundColor, iconColor = enter?.foreground ?: textColor,
        modifier = modifier.penControlKeyTarget(),
        onPress = onPress, onRelease = onRelease, contentDescription = text,
        iconSize = enterActionIconSize(text),
        shadowEnabled = shadowEnabled, shadowElevation = shadowElevation,
        shadowShapeRadius = shadowShapeRadius,
        // 键缝动效：删除往里收；其余都是回车（发送、搜索、完成……），点一下整排往上扫。
        gapLight = if (text == "删除") GapLightKind.PULL else GapLightKind.SWEEP,
        onLongClick = resolvedLongClick)
    }
}

/** 回车键面上算「动作」的几个字（iOS 上这些时候回车是蓝的）；换行、下一项不算。 */
internal val ENTER_ACTION_LABELS = setOf("发送", "搜索", "前往", "完成")

/**
 * 正在打字（有拼音、有候选）时为 true：这时回车是把拼音、字母原样上屏，不是搜索、发送，回车不变蓝（同 iOS）。
 * 给的是 State，只有回车键自己读它重组，不牵动整个键盘。
 */
internal val LocalEnterComposing = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.runtime.State<Boolean>?> { null }

/**
 * 主题给了动作回车色（iOS 纯色）、键面是 [ENTER_ACTION_LABELS] 且没在打字时，回车用它；否则 null（照旧用回车色）。
 * 字和图标跟普通回车同色（浅色黑、深色白，用户 12-10；原来写死白字）。
 * 普通回车和九键「0 并入回车」的合并键共用。玻璃下比其他键实一些，见 [enterActionKeyOpacity]。
 */
@Composable
internal fun enterActionColors(text: String): KeyboardKeyColors? {
    if (text !in ENTER_ACTION_LABELS || LocalEnterComposing.current?.value == true) return null
    // 自定义色里的透明度（AARRGGBB）只用来定玻璃下的不透明度（见 EnterActionGlass），键底本身按不透明画。
    val palette = com.kingzcheung.xime.ui.theme.LocalKeyboardPalette.current ?: return null
    val foreground = LocalEnterKeyColors.current?.foreground ?: palette.functionText
    return palette.enterAction?.let { KeyboardKeyColors(it.copy(alpha = 1f), foreground) }
}

/**
 * 蓝色动作回车在玻璃下的不透明度：只保留按键「透明部分」的 [ENTER_ACTION_CLEARNESS]，
 * 即 1 - (1 - 按键不透明度) × 0.25。按键 20% → 80%，50% → 87.5%，80% → 95%，100% → 100%：仍随滑条变，比灰键实，
 * 蓝色不被后面的灰冲淡（0.4 时 20% → 68%，蓝发灰，用户嫌不够鲜艳）。
 * 只有变蓝时才这样；打字时变灰的回车和其他键一样透。
 */
internal const val ENTER_ACTION_CLEARNESS = 0.25f

internal fun enterActionKeyOpacity(keyOpacity: Float): Float {
    val opacity = keyOpacity.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0.2f
    return 1f - (1f - opacity) * ENTER_ACTION_CLEARNESS
}

/**
 * [action] 时把里面的键的玻璃不透明度换成 [enterActionKeyOpacity]（蓝色本身在玻璃下不变色，只是更透或更实）。
 * xime.custom.yaml 里的回车色写成 8 位 AARRGGBB（AA 不是 FF）时，改用 AA 当不透明度，不跟按键滑条（见 IosEnterActionColors）。
 */
@Composable
internal fun EnterActionGlass(action: Boolean, content: @Composable () -> Unit) {
    val preferences = LocalKeyboardInputPreferences.current
    val glass = preferences.frostedGlass
    val customAlpha = com.kingzcheung.xime.ui.theme.LocalKeyboardPalette.current?.enterAction?.alpha?.takeIf { it < 1f }
    CompositionLocalProvider(LocalKeyboardInputPreferences provides
        if (action && glass.enabled)
            preferences.copy(frostedGlass = glass.copy(keyOpacity = customAlpha ?: enterActionKeyOpacity(glass.keyOpacity))) else preferences,
        content = content)
}

/**
 * 有动作回车色的主题（iOS 纯色）里，回车图标一律比其他功能键图标大一些（基准 20dp → 24dp，再按键大小缩放；12-09 从 26dp 调小）：
 * 放大镜、勾、纸飞机、回车箭头同样大，蓝不蓝、打不打字都不跳。删除键不算。
 */
@Composable
internal fun enterActionIconSize(text: String): Dp =
    if (text != "删除" && com.kingzcheung.xime.ui.theme.LocalKeyboardPalette.current?.enterAction != null) 24.dp
    else KeyboardKeyMetrics.FunctionIconSize

/**
 * 回车键的图标：有动作回车色的主题里，键面是 [ENTER_ACTION_LABELS] 但正在打字时，回车是把拼音、字母原样上屏，
 * 画回车图标而不是放大镜、纸飞机（同 iOS）。无障碍说明仍是输入框的动作名。
 */
@Composable
internal fun enterKeyIcon(
    text: String,
    iconStyle: com.kingzcheung.xime.ui.theme.ThemeIconStyle? = com.kingzcheung.xime.ui.theme.ThemeLooks.current?.iconStyle,
) =
    if (text in ENTER_ACTION_LABELS && LocalEnterComposing.current?.value == true &&
        com.kingzcheung.xime.ui.theme.LocalKeyboardPalette.current?.enterAction != null) actionKeyIcon("回车", iconStyle)
    else actionKeyIcon(text, iconStyle)

/**
 * 「回车发送」开着、键面写着发送时，长按回车换行（#169：短按发送，长按换行）。
 * 只看键面：键面写发送就是 [com.kingzcheung.xime.service.EnterKeyAction.label] 判定了回车会发送；
 * 其他时候返回 null，长按回车和以前一样算点一下。
 */
internal fun enterLongPressNewline(enterKeyText: String, newline: (() -> Unit)?): (() -> Unit)? =
    newline?.takeIf { enterKeyText == "发送" }

/**
 * 回车键现在按下去实际做什么，就写什么（用户 11-14：按住 Ctrl 回车一直没提示）。
 * Ctrl 键面亮着（按住 !@# 满时限或拖出）时是 Ctrl+回车，发送；手指按着 Shift 时是 Shift+回车，换行；
 * 其余照输入框的动作名。自动大写、单次大写、大写锁定不算按着 Shift，回车不变。
 */
internal fun heldEnterText(base: String, ctrl: Boolean, shiftHeld: Boolean = false): String = when {
    ctrl -> "发送"
    shiftHeld -> "换行"
    else -> base
}

/** 回车键（和删除键）按输入框动作名取图标；主键盘、数字、符号和编辑面板共用。 */
internal fun actionKeyIcon(
    text: String,
    iconStyle: com.kingzcheung.xime.ui.theme.ThemeIconStyle? = com.kingzcheung.xime.ui.theme.ThemeLooks.current?.iconStyle,
) = com.kingzcheung.xime.ui.theme.ThemeIcons.action(text, iconStyle) ?: when (text) {
    "删除" -> Icons.AutoMirrored.Filled.Backspace
    "搜索" -> Icons.Default.Search
    "发送" -> Icons.AutoMirrored.Filled.Send
    "下一步", "下一个" -> Icons.Default.NavigateNext
    "确定", "完成", "前往" -> Icons.Default.Check
    else -> Icons.AutoMirrored.Filled.KeyboardReturn
}
