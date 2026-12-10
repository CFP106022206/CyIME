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
import com.kingzcheung.xime.keyboard.SimplifiedGlyphIcon
import com.kingzcheung.xime.keyboard.ToolbarButton
import com.kingzcheung.xime.keyboard.ToolbarButtonItem
import com.kingzcheung.xime.keyboard.TraditionalGlyphIcon
import com.kingzcheung.xime.ui.theme.LocalKeyboardPalette

/*
 * fork（ios-look）：工具栏「简/繁」按钮（用户 12-10）。
 * - 开着（繁体）时不画圆底，「繁」字直接用动作回车色（主题没有动作回车色时用强调色）；按下时的底照旧淡入淡出。
 * - 简、繁两个字切换时交叉淡入淡出，字色跟着渐变。
 */

private const val FORK_GLYPH_FADE_MS = 220

/** 开着时只换字色、不画圆底的按钮：目前只有简繁。 */
internal fun ToolbarButtonItem.forkBareWhenActive(): Boolean =
    this is ToolbarButtonItem.Builtin && button == ToolbarButton.TRADITIONAL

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
