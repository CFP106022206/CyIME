package com.kingzcheung.xime.ui.keyboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.kingzcheung.xime.speech.VoiceModelResidency

/** 语音图标就绪时的样子：[iconTint] 图标颜色；[dot] 不为 null 时在右上角画这个颜色的小圆点（绿色主题，见 [VoiceReadyColors]）。 */
internal data class VoiceReadyMark(val iconTint: Color, val dot: Color?)

/** 离线模型已在内存时语音图标怎么画；[accent] 是这块键盘的强调色（「开着」用的颜色），不知道时传 null。 */
@Composable // fork（ios-look）：要读主题的动作回车色
internal fun voiceReadyMark(tint: Color, accent: Color?): VoiceReadyMark {
    // fork（ios-look）：图标颜色一律不变（绿色留给「正在听写」），右上角加小点，用动作回车色，没有时用强调色（用户 12-11）。
    return VoiceReadyMark(tint, forkActiveGlyphTint(accent ?: com.kingzcheung.xime.ui.theme.LocalKeyboardPalette.current?.accent ?: tint))
}

/** 上游原来的画法（一般主题图标变绿、绿色主题加同色小点）；fork 不用，留着方便和上游对照、以后同步。 */
@Suppress("unused")
private fun upstreamVoiceReadyMark(tint: Color, accent: Color?): VoiceReadyMark {
    val look = VoiceReadyColors.look(tint.toArgb(), accent?.toArgb())
    return if (look.dot) VoiceReadyMark(tint, tint) else VoiceReadyMark(Color(look.iconTint), null)
}

/** 现在按麦克风是否不用等模型加载（见 [VoiceModelResidency]）。 */
@Composable
internal fun voiceModelReady(): Boolean =
    // fork（ios-look）：「离线模型已在内存」只画右上角小点（见 voiceReadyMark），FORK_VOICE_READY_MARK 关掉就整个不画。
    FORK_VOICE_READY_MARK && VoiceModelResidency.ready.collectAsState().value

/** 读屏念的状态。 */
internal const val VOICE_READY_DESCRIPTION = "离线语音已就绪"

/** 图标右上角的小圆点：麦克风图形右上角本来是空的，点不压图形。[color] 为 null 时什么都不画。 */
internal fun Modifier.voiceReadyDot(color: Color?): Modifier = if (color == null) this else drawWithContent {
    drawContent()
    // fork（ios-look）：和候选「学过的词」小点差不多大（用户 12-11）：22dp 图标上直径约 3.4dp（上游 0.13，约 5.7dp）。
    val radius = size.minDimension * 0.077f
    drawCircle(color, radius, Offset(size.width - radius, radius))
}
