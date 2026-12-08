package com.kingzcheung.xime.ui.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.service.ForkT9ToneFilter

/**
 * 只留在 fork：九键依序标调的小键盘（按「辅」后盖在键区上，见 [ForkT9ToneFilter]）。
 * 每点一个声调标下一个字，候选马上跟着筛；⌫ 退一个，清除全退，完成收起（声调留着，候选照样筛着）。
 *
 *   ˉ 1声  ˊ 2声  ⌫
 *   ˇ 3声  ˋ 4声  清除
 *   · 轻声  完成（两格）
 */
@Composable
internal fun ForkT9TonePad(
    onKeyPress: (String) -> Unit,
    onKeyPressDown: ((String) -> Unit)?,
    keyBackgroundColor: Color,
    keyTextColor: Color,
    specialKeyBackgroundColor: Color,
    specialKeyTextColor: Color,
    panelColor: Color,
    modifier: Modifier = Modifier,
) {
    val gap = 4.dp
    @Composable
    fun RowScope.Key(label: String, key: String, special: Boolean = false, weight: Float = 1f, description: String = label) {
        KeyButton(
            text = label,
            fontSize = 20.sp,
            onClick = { onKeyPress(key) },
            onPress = { onKeyPressDown?.invoke(key) },
            backgroundColor = if (special) specialKeyBackgroundColor else keyBackgroundColor,
            textColor = if (special) specialKeyTextColor else keyTextColor,
            modifier = Modifier.weight(weight).testTag("fork-tone-pad:$key").semantics { contentDescription = description },
        )
    }
    val p = ForkT9ToneFilter.PREFIX
    Column(
        modifier = modifier.fillMaxSize().background(panelColor).padding(gap).testTag("fork-tone-pad"),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
            Key("ˉ 1声", "${p}1", description = "下一个字第一声")
            Key("ˊ 2声", "${p}2", description = "下一个字第二声")
            Key("⌫", ForkT9ToneFilter.BACK, special = true, description = "退一个声调")
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
            Key("ˇ 3声", "${p}3", description = "下一个字第三声")
            Key("ˋ 4声", "${p}4", description = "下一个字第四声")
            Key("清除", ForkT9ToneFilter.CLEAR, special = true, description = "清除全部声调")
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
            Key("· 轻声", "${p}5", description = "下一个字轻声")
            Key("完成", ForkT9ToneFilter.DONE, special = true, weight = 2f, description = "收起，声调留着继续筛")
        }
    }
}
