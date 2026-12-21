package com.kingzcheung.xime.ui.keyboard

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import com.kingzcheung.xime.ui.theme.CyMotion

/*
 * fork（ios-look）：键位不变的换页只让键上的字、图标淡入，键帽本身不淡（用户 12-21）。
 * - 九键 ↔ 数字页：两页一格对一格，原来整块从 70% 淡入，键帽也跟着一闪；现在键帽直接换，只有字淡入。
 *   别的换布局（26 键、符号页等，键的位置变了）照原来整块淡入。
 * - 九键「声」打开、收起声调小键盘：同样只有字淡入（原来直接换）。
 * 键帽是 [keyGlow] 画的，它最后接 [forkKeyLabelFade]：之后画的只有键上的内容。左栏的字另外接。
 */
internal const val FORK_KEY_LABEL_FADE = true

/** 字从多淡开始淡入。 */
private const val FORK_LABEL_FROM_ALPHA = 0.2f

/** 当前换页时键上内容的透明度（绘制时读，不触发重组）；null 是不在这种换页里。 */
internal val LocalForkKeyLabelAlpha = compositionLocalOf<(() -> Float)?> { null }

/** 接在键帽后面：这之后画的（键上的字、图标）跟着 [LocalForkKeyLabelAlpha] 淡入。 */
internal fun Modifier.forkKeyLabelFade(): Modifier = composed {
    val alpha = LocalForkKeyLabelAlpha.current
    if (alpha == null) Modifier else Modifier.graphicsLayer { this.alpha = alpha() }
}

/**
 * 换页时只淡字。[key] 是这一页的标识，变了算换页；[labelsOnly] 判断这次换页（上一页 → 这一页）键位是否不变。
 * 返回值：[ForkLabelSwap.alpha] 给 [LocalForkKeyLabelAlpha]；[ForkLabelSwap.token] 每次只淡字的换页加一，
 * 放进 cySwapFadeIn 的 instantKey，让整块那一层这次直接换、不淡。第一次组合不淡。
 */
@Composable
internal fun rememberForkLabelSwap(key: Any?, labelsOnly: (previous: Any?, current: Any?) -> Boolean): ForkLabelSwap {
    val last = remember { arrayOf(key) }
    val count = remember { intArrayOf(0) }
    val progress = remember(key) {
        val swap = FORK_KEY_LABEL_FADE && last[0] != key && labelsOnly(last[0], key)
        last[0] = key
        if (swap) { count[0]++; Animatable(FORK_LABEL_FROM_ALPHA) } else null
    }
    LaunchedEffect(progress) { progress?.animateTo(1f, CyMotion.enter()) }
    val outer = LocalForkKeyLabelAlpha.current
    val alpha: (() -> Float)? = when {
        progress == null -> outer
        outer == null -> { { progress.value } }
        else -> { { progress.value * outer() } }
    }
    return ForkLabelSwap(count[0], alpha)
}

internal class ForkLabelSwap(val token: Int, val alpha: (() -> Float)?)

/** 九键和数字页的页标识：两者之间互换键位不变。其他页 null。 */
internal enum class ForkNineGridPage { T9, NUMBER }

internal fun forkNineGridSwap(previous: Any?, current: Any?): Boolean =
    previous is ForkNineGridPage && current is ForkNineGridPage
