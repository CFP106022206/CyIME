package com.kingzcheung.xime.ui.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.kingzcheung.xime.ui.theme.KeyShapes
import com.kingzcheung.xime.ui.theme.LiquidGlass
import com.kingzcheung.xime.ui.theme.VisualStyles
import com.kingzcheung.xime.ui.theme.liquidGlassCap
import com.kingzcheung.xime.ui.theme.visualMaterial
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.service.CandidateState
import com.kingzcheung.xime.service.ForkT9ToneFilter
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.luminance
import com.kingzcheung.xime.ui.theme.LocalKeyboardPalette

/**
 * 只留在 fork：九键依序标调的小键盘（按「辅」后换掉主键区和右栏，见 [ForkT9ToneFilter]）。
 * 左栏（读音、左下「辅」）照旧留着；开着时再按左下「辅」关掉声调筛选。
 * 主键区和九键一模一样的格子（用户 12-09 第三版：之前大按钮排法别扭）：声调放在同号的数字键上，1–4 声在 1–4、轻声在 5；
 * 6–9 和最下一排先空着（以后也许放笔画），空键照样画键帽，按了没反应、没有按下效果。
 * 右栏和九键一样：退格（同一个图标）、重输（清除全部声调）、完成（占两格，用动作回车色，同发送时的回车）。
 *
 *   ˉ 1声 | ˊ 2声 | ˇ 3声 | ⌫
 *   ˋ 4声 | · 轻声 |       | 重输
 *         |        |       | 完成
 *      |          |        |
 */
@Composable
internal fun RowScope.ForkT9TonePadOr(
    candidateState: State<CandidateState>,
    onKeyPress: (String) -> Unit,
    onKeyPressDown: ((String) -> Unit)?,
    keyBackgroundColor: Color,
    keyTextColor: Color,
    specialKeyBackgroundColor: Color,
    specialKeyTextColor: Color,
    shadowEnabled: Boolean,
    shadowElevation: Dp,
    shadowShapeRadius: Dp,
    compactMode: Boolean,
    /** 平常的主键区和右栏。 */
    keys: @Composable RowScope.() -> Unit,
) {
    val open by remember(candidateState) { derivedStateOf { candidateState.value.auxCodePad } }
    if (!open) {
        keys()
        return
    }
    val p = ForkT9ToneFilter.PREFIX
    @Composable
    fun RowScope.Tone(label: String, key: String, description: String, weight: Float = 1f) {
        KeyButton(
            text = label,
            fontSize = 18.sp,
            onClick = { onKeyPress(key) },
            onPress = { onKeyPressDown?.invoke(key) },
            backgroundColor = keyBackgroundColor,
            textColor = keyTextColor,
            shadowEnabled = shadowEnabled, shadowElevation = shadowElevation, shadowShapeRadius = shadowShapeRadius,
            modifier = Modifier.weight(weight).fillMaxHeight().testTag("fork-tone-pad:$key")
                .semantics { contentDescription = description },
        )
    }
    @Composable
    fun RowScope.Blank(weight: Float = 1f, function: Boolean = false) = ForkBlankKey(
        if (function) specialKeyBackgroundColor else keyBackgroundColor, if (function) specialKeyTextColor else keyTextColor,
        shadowEnabled, shadowElevation, shadowShapeRadius, Modifier.weight(weight).fillMaxHeight())
    Column(Modifier.fillMaxHeight().weight(NineGridFrame.MAIN).testTag("fork-tone-pad")) {
        Row(Modifier.fillMaxWidth().weight(1f)) {
            Tone("ˉ 1声", "${p}1", "下一个字第一声")
            Tone("ˊ 2声", "${p}2", "下一个字第二声")
            Tone("ˇ 3声", "${p}3", "下一个字第三声")
        }
        Row(Modifier.fillMaxWidth().weight(1f)) {
            Tone("ˋ 4声", "${p}4", "下一个字第四声")
            Tone("· 轻声", "${p}5", "下一个字轻声")
            Blank()
        }
        Row(Modifier.fillMaxWidth().weight(1f)) { Blank(); Blank(); Blank() }
        // 最下一排和九键同宽、同色：123、语言是功能键色，空格是字母键色。
        Row(Modifier.fillMaxWidth().weight(1f)) {
            Blank(NineGridFrame.BOTTOM_MODE, function = true); Blank(NineGridFrame.BOTTOM_SPACE)
            Blank(NineGridFrame.BOTTOM_LANGUAGE, function = true)
        }
    }
    Column(Modifier.fillMaxHeight().weight(NineGridFrame.ACTION)) {
        val back = { onKeyPress(ForkT9ToneFilter.BACK) }
        SwipeableIconKeyButton(
            icon = rememberVectorPainter(Icons.AutoMirrored.Filled.Backspace),
            onClick = back,
            onLongClick = back,
            deleteKey = true,
            backgroundColor = specialKeyBackgroundColor,
            iconColor = specialKeyTextColor,
            onPress = { onKeyPressDown?.invoke("delete") },
            shadowEnabled = shadowEnabled, shadowElevation = shadowElevation, shadowShapeRadius = shadowShapeRadius,
            modifier = Modifier.weight(1f).testTag("fork-tone-pad:back").semantics { contentDescription = "退一个声调" },
        )
        ResetKey(
            onClick = { onKeyPress(ForkT9ToneFilter.CLEAR) },
            onPress = { onKeyPressDown?.invoke("clear") },
            backgroundColor = specialKeyBackgroundColor,
            textColor = specialKeyTextColor,
            modifier = Modifier.weight(1f).testTag("fork-tone-pad:clear"),
            shadowEnabled = shadowEnabled, shadowElevation = shadowElevation, shadowShapeRadius = shadowShapeRadius,
            compactMode = compactMode,
        )
        // 「完成」在动作回车名单里：说成「没在打字」，主题有动作回车色（iOS 纯色，xime.custom.yaml 可改）时就用它。
        val notComposing = remember { mutableStateOf(false) }
        CompositionLocalProvider(LocalEnterComposing provides notComposing) {
            ActionKeyButton(
                text = "完成",
                onClick = { onKeyPress(ForkT9ToneFilter.DONE) },
                backgroundColor = specialKeyBackgroundColor,
                textColor = specialKeyTextColor,
                onPress = { onKeyPressDown?.invoke("enter") },
                shadowEnabled = shadowEnabled, shadowElevation = shadowElevation, shadowShapeRadius = shadowShapeRadius,
                modifier = Modifier.weight(2f).testTag("fork-tone-pad:done"),
            )
        }
    }
}

/**
 * 空着的键：和旁边的键同样的键帽（底色、阴影、玻璃质感），但不接触摸，按了没反应、不亮、不震、不出声，读屏也跳过。
 * 不用 keyGlow：它自己会看按下去画光效。
 */
@Composable
private fun ForkBlankKey(
    backgroundColor: Color,
    textColor: Color,
    shadowEnabled: Boolean,
    shadowElevation: Dp,
    shadowShapeRadius: Dp,
    modifier: Modifier,
) {
    val density = LocalDensity.current
    val shapes = KeyShapes.current
    val shape = RoundedCornerShape(shapes.radius(shadowShapeRadius))
    val preferences = LocalKeyboardInputPreferences.current
    val glass = preferences.frostedGlass
    val shadow = if (shadowEnabled && !glass.enabled) {
        val offsetPx = with(density) { shadowElevation.toPx() }
        val cornerPx = with(density) { shapes.radius(shadowShapeRadius).toPx() }
        val color = crispShadowColor(backgroundColor)
        Modifier.drawBehind { drawRoundRect(color, Offset(0f, offsetPx), size, CornerRadius(cornerPx)) }
    } else Modifier
    val cap = shadow.clip(shape).background(frostedKeyColor(backgroundColor, textColor, glass))
    val liquid = glass.enabled && !LocalHoneycombKeys.current && LiquidGlass.enabled(LocalContext.current)
    val painted = if (liquid) Modifier.liquidGlassCap(cap, LocalKeyCornerRadius.current, highlight = false)
        else cap.visualMaterial(VisualStyles.current, LocalKeyCornerRadius.current)
    Box(modifier.padding(scaledKeyVisualPadding()).then(painted).clearAndSetSemantics { })
}

/**
 * 九键「声」键开着时画得和动作回车（发送、搜索、完成时变色的回车）一模一样（用户 12-10）：键底是动作回车色，字和回车同色（浅色黑、深色白），
 * 玻璃下的不透明度也走回车那条（[EnterActionGlass]：1 − (1 − 按键不透明度) × 0.25，自定义色写 8 位时用 AA）。
 * 收起时照原来的功能键色。没有动作回车色的主题用主题强调色当键底，字按深浅取黑或白。
 * （12-10 先试过在键上叠 18%、50% 的回车色色块，再把字写在色块上面；改成这样后不用叠层。）
 */
@Composable
internal fun ForkToneKeyColors(open: Boolean, background: Color, text: Color,
    key: @Composable (background: Color, text: Color) -> Unit) {
    if (!open) { key(background, text); return }
    val palette = LocalKeyboardPalette.current
    val action = palette?.enterAction
    if (action != null) EnterActionGlass(true) { key(action.copy(alpha = 1f), LocalEnterKeyColors.current?.foreground ?: text) }
    else {
        val accent = palette?.accent ?: MaterialTheme.colorScheme.primary
        key(accent, if (accent.luminance() > 0.5f) Color.Black else Color.White)
    }
}
