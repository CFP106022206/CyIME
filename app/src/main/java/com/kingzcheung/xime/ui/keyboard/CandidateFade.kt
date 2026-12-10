package com.kingzcheung.xime.ui.keyboard

import android.animation.ValueAnimator
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import com.kingzcheung.xime.ui.theme.CyMotion
import com.kingzcheung.xime.ui.theme.cySwapFadeIn
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection

/**
 * fork（ios-look）：候选里新出现的字淡入（像 iOS 的候选和纠错）。
 *
 * 每个候选位置记着上一次的字，第一次出现（原来没有候选）时整个淡入。之后只看字数：变长了，多出来的
 * 那几个字（字母）淡入（你 → 你好 只淡 好，册 → 测试 也只淡 试，he → help 只淡 lp）；字数一样只是换了字，
 * 或者变短，直接换、不淡。打字时候选几乎每键都换字，这样不闪。
 * 选中框底色不淡。滑动候选栏时新露出来的词不淡（见 [LocalCandidateListChangedAt]）。
 * 只在绘制时改透明度，不重组、不重排。
 * 开关在「按键效果 › 其他动效 › 候选淡入」（[KeyboardInputPreferences.candidateFadeEnabled]）；系统关了动画
 * （开发者选项的动画时长缩放为 0、无障碍「移除动画」）时也不淡。
 */
private const val CANDIDATE_FADE_FROM = 0.2f
private const val CANDIDATE_FADE_MS = 250
/** 候选换了以后这么久才第一次画出来的，算滑动露出来的，不淡。 */
private const val CANDIDATE_SCROLL_GRACE_MS = 300L

/** 候选栏的候选上次变的时间（[SystemClock.uptimeMillis]）；候选栏以外用到候选的地方是 null，照常淡入。 */
internal val LocalCandidateListChangedAt = staticCompositionLocalOf<Long?> { null }

internal class CandidateFade(
    /** 前面这么多个字不淡（上一次就有的字数）。 */
    val keep: Int,
    val alpha: Animatable<Float, AnimationVector1D>,
) {
    /** 画淡的那一截用的图层画笔，每帧只改透明度，不再每帧新建。 */
    val paint = Paint()
}

/** 一段候选文字（主字或注释）的淡入；[text] 是这一段要画的字。 */
@Composable
internal fun rememberCandidateFade(text: String): CandidateFade? {
    if (!LocalKeyboardInputPreferences.current.candidateFadeEnabled || !ValueAnimator.areAnimatorsEnabled()) return null
    val last = remember { arrayOfNulls<String>(1) }
    val changedAt = LocalCandidateListChangedAt.current
    val fade = remember(text) {
        val old = last[0]
        val keep = when {
            old != null -> when {
                text.length <= old.length -> text.length
                // 不从一个生僻字（两个 UTF-16 单元）中间切开。
                old.isNotEmpty() && text[old.length - 1].isHighSurrogate() -> old.length - 1
                else -> old.length
            }
            changedAt != null && SystemClock.uptimeMillis() - changedAt > CANDIDATE_SCROLL_GRACE_MS -> text.length
            else -> 0
        }
        CandidateFade(keep, Animatable(if (keep >= text.length) 1f else CANDIDATE_FADE_FROM))
    }
    SideEffect { last[0] = text }
    LaunchedEffect(fade) { fade.alpha.animateTo(1f, tween(CANDIDATE_FADE_MS, easing = LinearOutSlowInEasing)) }
    return fade
}

/**
 * 画字时把 [CandidateFade.keep] 个字以后的部分按当前透明度画。[layout] 是这段字的排版结果；
 * 两行、从右往左的字或者还没排版时，整段一起淡。
 */
internal fun Modifier.candidateFade(fade: CandidateFade?, layout: () -> TextLayoutResult?): Modifier =
    if (fade == null) this else drawWithContent {
        val alpha = fade.alpha.value
        if (alpha >= 1f) {
            drawContent()
            return@drawWithContent
        }
        val text = layout()
        val split = if (text == null || fade.keep <= 0 || text.lineCount > 1 ||
            text.getParagraphDirection(0) == ResolvedTextDirection.Rtl) 0f
            else text.getHorizontalPosition(fade.keep.coerceAtMost(text.layoutInput.text.length), true)
        // 上下左右放宽，免得裁掉字的阴影。
        val far = size.width + size.height + 1000f
        if (split > 0f) clipRect(-far, -far, split, far) { this@drawWithContent.drawContent() }
        clipRect(split.takeIf { it > 0f } ?: -far, -far, far, far) {
            val canvas = drawContext.canvas
            fade.paint.alpha = alpha
            canvas.saveLayer(Rect(-far, -far, far, far), fade.paint)
            this@drawWithContent.drawContent()
            canvas.restore()
        }
    }

/**
 * fork（ios-look）：候选栏那一行在候选和工具栏之间互换时的淡入（用户 12-10）。原版（[cySwapFadeIn]）从 70% 淡到不透明、
 * 0.12 秒，回到工具栏时几乎看不出来。开着「候选淡入」时，回到工具栏（上屏、清空）那一下工具栏按钮和候选新字一样
 * 从 20% 淡入、0.25 秒；开始打字换成候选那一下照原版（候选的字自己会淡入）。第一次出现不淡。关着时整个照原版。
 */
@Composable
internal fun Modifier.forkBarSwapFadeIn(idle: Boolean): Modifier {
    if (!LocalKeyboardInputPreferences.current.candidateFadeEnabled || !ValueAnimator.areAnimatorsEnabled())
        return cySwapFadeIn(idle)
    val first = remember { booleanArrayOf(true) }
    val alpha = remember(idle) {
        val from = when {
            first[0] -> 1f
            idle -> CANDIDATE_FADE_FROM
            else -> CyMotion.SWAP_FROM_ALPHA
        }
        first[0] = false
        Animatable(from)
    }
    LaunchedEffect(alpha) {
        alpha.animateTo(1f, if (idle) tween(CANDIDATE_FADE_MS, easing = LinearOutSlowInEasing) else CyMotion.enter())
    }
    return graphicsLayer { this.alpha = alpha.value }
}
