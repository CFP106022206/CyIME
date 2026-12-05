package com.kingzcheung.xime.ui.keyboard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * fork（ios-look）：候选词换字时淡入（像 iOS 的候选和纠错）。
 *
 * 只淡文字、注释和「打过的词」小圆点，选中框底色不动，连续打字时不闪。
 * 每个候选按自己的文字记一个动画：文字一变就从 [CANDIDATE_FADE_FROM] 渐到不透明。
 * 动画只改图层透明度，不重组、不重排，耗电可以不计。关掉改 [FORK_CANDIDATE_FADE]。
 */
internal const val FORK_CANDIDATE_FADE = true
private const val CANDIDATE_FADE_FROM = 0.3f
private const val CANDIDATE_FADE_MS = 160

/** 返回当前透明度的读取函数，给 [candidateFade] 用；同一个候选里的几段字共用一个。 */
@Composable
internal fun rememberCandidateFade(text: String): () -> Float {
    if (!FORK_CANDIDATE_FADE) return { 1f }
    // 跟着文字新建：新文字第一帧就从淡色画起，不会先闪一下实色。
    val alpha = remember(text) { Animatable(CANDIDATE_FADE_FROM) }
    LaunchedEffect(alpha) { alpha.animateTo(1f, tween(CANDIDATE_FADE_MS, easing = LinearOutSlowInEasing)) }
    return { alpha.value }
}

internal fun Modifier.candidateFade(alpha: () -> Float): Modifier =
    if (!FORK_CANDIDATE_FADE) this else graphicsLayer { this.alpha = alpha() }
