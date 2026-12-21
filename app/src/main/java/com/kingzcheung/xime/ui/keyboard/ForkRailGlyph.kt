package com.kingzcheung.xime.ui.keyboard

import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import kotlin.math.roundToInt

/**
 * 只留在 fork：九键左栏的标点按字形实际画出来的地方居中（用户 12-21：九键左栏标点没居中，数字页左栏 + − × ÷ 是居中的）。
 *
 * 格子和文字框本来就是居中的，偏的是字形：简体字体的全角「，。、」画在字框左下角，「？！：；」偏左；
 * 数字页的运算符号字形本来就在正中，所以看着居中。这里量出字形的墨迹范围，把它挪到文字框正中。
 * 只管单个非字母、非数字的字符（标点、符号）；字体按候选字体（AppFonts.candidateTypeface）量。关掉改 [FORK_RAIL_INK_CENTER]。
 */
internal const val FORK_RAIL_INK_CENTER = true

/**
 * 左栏选中的读音：不画缩小的强调色底框，只把字换成动作回车色（没有时强调色），和工具栏简繁开着时同一种处理（用户 12-21）。
 * 九键左栏和展开候选页的拼音栏都走 [T9CandidateItem]。
 */
internal const val FORK_RAIL_SELECTED_TINT = true

@Composable
internal fun Modifier.forkInkCentered(text: String, fontSize: TextUnit): Modifier {
    if (!FORK_RAIL_INK_CENTER || text.codePointCount(0, text.length) != 1 || Character.isLetterOrDigit(text.codePointAt(0))) return this
    val px = with(LocalDensity.current) { fontSize.toPx() }
    val shift = remember(text, px) {
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = px
            typeface = AppFonts.candidateTypeface
        }
        val ink = android.graphics.Rect()
        paint.getTextBounds(text, 0, text.length, ink)
        if (ink.isEmpty) IntOffset.Zero else {
            val metrics = paint.fontMetrics
            // 横向：字宽的中点对墨迹中点；纵向：行框（ascent～descent）的中点对墨迹中点，都以基线为原点。
            val dx = paint.measureText(text) / 2f - ink.exactCenterX()
            val dy = (metrics.ascent + metrics.descent) / 2f - ink.exactCenterY()
            IntOffset(dx.roundToInt(), dy.roundToInt())
        }
    }
    return if (shift == IntOffset.Zero) this else offset { shift }
}
