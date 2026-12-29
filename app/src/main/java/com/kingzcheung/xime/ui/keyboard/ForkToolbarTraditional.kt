package com.kingzcheung.xime.ui.keyboard

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kingzcheung.xime.keyboard.SimplifiedGlyphIcon
import com.kingzcheung.xime.keyboard.ToolbarButton
import com.kingzcheung.xime.keyboard.ToolbarButtonItem
import com.kingzcheung.xime.keyboard.TraditionalGlyphIcon
import com.kingzcheung.xime.ui.theme.LocalKeyboardPalette

/*
 * fork（ios-look）：工具栏「简/繁」和语音按钮（用户 12-10）。
 * - 简繁不画圆底（开着、按下都不画），开着（繁体）时「繁」字直接用动作回车色（主题没有动作回车色时用强调色）。
 * - 简、繁两个字切换时交叉淡入淡出，字色跟着渐变。
 * - 语音同样不画按下和开着的圆底，只留听写时跟着音量变大的光圈；真正开始听写（光圈出来）时麦克风图标才渐变成
 *   动作回车色，按下到开始听写之间、转写中照原来的颜色；
 *   不画转写中的转圈（按下开始听写那一下会闪一道弧，用户 12-10：很快，直接不显示）。
 * - 两个按钮都不画液态玻璃细亮边（没有圆底就没有边）。
 */

private const val FORK_GLYPH_FADE_MS = 250

/**
 * 上游 1.16.9 的「离线语音模型已在内存」标记画不画。fork 改成只在麦克风右上角加一个动作回车色（没有时强调色）的小点，
 * 图标颜色不变：麦克风整个变绿留给「正在听写」（用户 12-11；12-10 先整个拿掉过）。见 [voiceModelReady]、[voiceReadyMark]。
 */
internal const val FORK_VOICE_READY_MARK = true

/** 听写时随音量放大的光圈画成圆角矩形，不画正圆（用户 12-21）。工具栏和收起后的悬浮条共用。 */
internal const val FORK_VOICE_HALO_ROUNDED = true

/**
 * 光圈的圆角。12-21 第一版跟候选选中框（字母键圆角，约 8dp），12-29 用户嫌小，改成固定 12dp：
 * 光圈 30～42dp，静音时接近圆、声音大时方一些。
 */
internal val FORK_VOICE_HALO_CORNER = 12.dp

/** 语音转写中画不画转圈。 */
internal const val FORK_VOICE_PROCESSING_RING = false

/** 不画圆底（开着、按下都不画）、开着时只换图标颜色的按钮：简繁、语音。 */
internal fun ToolbarButtonItem.forkBareWhenActive(): Boolean =
    (this is ToolbarButtonItem.Builtin && button == ToolbarButton.TRADITIONAL) || id == "voice"

/** 开着时的字色：动作回车色（不透明），主题没有时用 [fallback]（原来的强调色）。 */
@Composable
internal fun forkActiveGlyphTint(fallback: Color): Color =
    LocalKeyboardPalette.current?.enterAction?.copy(alpha = 1f) ?: fallback

/** 「简」「繁」两个字交叉淡入淡出，字色同时渐变。 */
@Composable
internal fun ForkTraditionalGlyph(active: Boolean, tint: Color, contentDescription: String, modifier: Modifier) {
    val animatedTint by animateColorAsState(tint, tween(FORK_GLYPH_FADE_MS), label = "fork-trad-tint")
    Crossfade(active, modifier, animationSpec = tween(FORK_GLYPH_FADE_MS), label = "fork-trad-glyph") { on ->
        Icon(if (on) TraditionalGlyphIcon else SimplifiedGlyphIcon, contentDescription,
            tint = animatedTint, modifier = Modifier.fillMaxSize())
    }
}

/** [enabled] 时字色渐变（和简繁同样的时长），否则直接换。 */
@Composable
internal fun forkFadedTint(target: Color, enabled: Boolean): Color {
    val faded by animateColorAsState(target, tween(FORK_GLYPH_FADE_MS), label = "fork-toolbar-tint")
    return if (enabled) faded else target
}
