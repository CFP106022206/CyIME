package com.kingzcheung.xime.ui.keyboard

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

/**
 * 只留在 fork：九键依序标调的小键盘（按「辅」后换掉主键区和右栏，见 [ForkT9ToneFilter]）。
 * 左栏（读音、左下「辅」）照旧留着（用户 12-09：整块盖住太宽、按钮太大）；开着时再按左下「辅」关掉声调筛选。
 * 右栏和九键一样宽、一样排：退格（同一个图标）、重输（清除全部声调）、完成（占两格，用动作回车色，同发送时的回车）。
 * 剩下的地方：1–4 声四个一样大，轻声像空格一样横放在最下一排。
 *
 *   ˉ 1声 | ˊ 2声 | ⌫
 *   ˇ 3声 | ˋ 4声 | 重输
 *   ─────────────  | 完成
 *      · 轻声      |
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
            fontSize = 20.sp,
            onClick = { onKeyPress(key) },
            onPress = { onKeyPressDown?.invoke(key) },
            backgroundColor = keyBackgroundColor,
            textColor = keyTextColor,
            shadowEnabled = shadowEnabled, shadowElevation = shadowElevation, shadowShapeRadius = shadowShapeRadius,
            modifier = Modifier.weight(weight).fillMaxHeight().testTag("fork-tone-pad:$key")
                .semantics { contentDescription = description },
        )
    }
    Column(Modifier.fillMaxHeight().weight(NineGridFrame.MAIN).testTag("fork-tone-pad")) {
        Row(Modifier.fillMaxWidth().weight(1.5f)) {
            Tone("ˉ 1声", "${p}1", "下一个字第一声")
            Tone("ˊ 2声", "${p}2", "下一个字第二声")
        }
        Row(Modifier.fillMaxWidth().weight(1.5f)) {
            Tone("ˇ 3声", "${p}3", "下一个字第三声")
            Tone("ˋ 4声", "${p}4", "下一个字第四声")
        }
        Row(Modifier.fillMaxWidth().weight(1f)) {
            Tone("· 轻声", "${p}5", "下一个字轻声")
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
