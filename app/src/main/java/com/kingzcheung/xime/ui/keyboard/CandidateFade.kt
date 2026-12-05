package com.kingzcheung.xime.ui.keyboard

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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection

/**
 * fork（ios-look）：候选里新出现的字淡入（像 iOS 的候选和纠错）。
 *
 * 每个候选位置记着上一次的字。字变了，只有和上次不同的那一截淡入：hel → hell 只淡 l，
 * 你 → 你好 只淡 好，原来就在的字不动，连续打字不闪。整个换成别的词时整个淡入；删字变短时不动。
 * 选中框底色不淡。滑动候选栏时新露出来的词不淡（见 [LocalCandidateListChangedAt]）。
 * 九键的第一个候选不淡（见 [LocalCandidateFadeSkipsFirst]）。
 * 只在绘制时改透明度，不重组、不重排。关掉改 [FORK_CANDIDATE_FADE]。
 */
internal const val FORK_CANDIDATE_FADE = true
private const val CANDIDATE_FADE_FROM = 0.2f
private const val CANDIDATE_FADE_MS = 180
/** 候选换了以后这么久才第一次画出来的，算滑动露出来的，不淡。 */
private const val CANDIDATE_SCROLL_GRACE_MS = 300L

/** 九键时为 true：候选栏第一个候选不淡入（九键打字时首选几乎每键都变，淡入看着一直在闪）。由键盘按布局提供。 */
internal val LocalCandidateFadeSkipsFirst = staticCompositionLocalOf { false }

/** 候选栏的候选上次变的时间（[SystemClock.uptimeMillis]）；候选栏以外用到候选的地方是 null，照常淡入。 */
internal val LocalCandidateListChangedAt = staticCompositionLocalOf<Long?> { null }

internal class CandidateFade(
    /** 前面这么多个字不淡（和上一次相同的那一截）。 */
    val keep: Int,
    val alpha: Animatable<Float, AnimationVector1D>,
) {
    /** 画淡的那一截用的图层画笔，每帧只改透明度，不再每帧新建。 */
    val paint = Paint()
}

/** 一段候选文字（主字或注释）的淡入；[text] 是这一段要画的字，[skip] 为 true 时不淡。 */
@Composable
internal fun rememberCandidateFade(text: String, skip: Boolean = false): CandidateFade? {
    if (!FORK_CANDIDATE_FADE) return null
    val last = remember { arrayOfNulls<String>(1) }
    val changedAt = LocalCandidateListChangedAt.current
    val fade = remember(text) {
        val old = last[0]
        val keep = when {
            old != null -> text.commonPrefixWith(old).length
            changedAt != null && SystemClock.uptimeMillis() - changedAt > CANDIDATE_SCROLL_GRACE_MS -> text.length
            else -> 0
        }
        CandidateFade(keep, Animatable(if (keep >= text.length) 1f else CANDIDATE_FADE_FROM))
    }
    SideEffect { last[0] = text }
    LaunchedEffect(fade) { fade.alpha.animateTo(1f, tween(CANDIDATE_FADE_MS, easing = LinearOutSlowInEasing)) }
    // 不淡时照样记着上一次的字，换回要淡的位置时只淡新出现的部分。
    return fade.takeUnless { skip }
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
