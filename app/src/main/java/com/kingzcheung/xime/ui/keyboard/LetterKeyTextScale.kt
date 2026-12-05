package com.kingzcheung.xime.ui.keyboard

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.i18n.Text

/**
 * 字母键盘（26 键、14 键等走 [KeyboardRowWithConfig] 的字母行）在「按键字号」之上再乘的倍数，默认 1 = 和以前一样。
 * 主要用九键的人把「按键字号」调到和 iOS 一样大以后，字母键显得太小，用它单独放大字母键，九键不受影响。
 */
internal object LetterKeyTextScale {
    const val KEY = "letter_key_text_scale"
    const val MIN = 0.8f
    const val MAX = 1.6f

    // Compose 状态：设置页拖动后，键盘和设置页的示意键盘立即重组。
    private val state = mutableFloatStateOf(Float.NaN)

    fun current(context: Context): Float {
        if (state.floatValue.isNaN()) state.floatValue = load(context)
        return state.floatValue
    }

    fun set(context: Context, value: Float, persist: Boolean) {
        val scale = value.coerceIn(MIN, MAX)
        state.floatValue = scale
        if (persist) SettingsPreferences.getPrefsPublic(context).edit().putFloat(KEY, scale).apply()
    }

    private fun load(context: Context): Float =
        SettingsPreferences.getPrefsPublic(context).getFloat(KEY, 1f).takeIf { it.isFinite() }?.coerceIn(MIN, MAX) ?: 1f
}

/** 字母行的字号：布局自己给了字号就照用；没给（默认）时按 [LetterKeyTextScale] 放大基准字号。 */
@Composable
internal fun letterKeyFontSize(configured: TextUnit): TextUnit {
    if (configured != TextUnit.Unspecified) return configured
    val scale = 1f + (LetterKeyTextScale.current(LocalContext.current) - 1f) * LocalLetterKeyScaleShare.current
    return if (scale == 1f) configured else (KeyboardKeyMetrics.LabelSize.value * scale).sp
}

/**
 * 字母键字号的放大（或缩小）用上几成：注音符号是方块字，同样放大比拉丁字母显得大，注音键盘只用 [ZHUYIN_LETTER_SCALE_SHARE]
 * （滑条 130% 时注音 115%）。滑条 100% 时都和原来一样。
 */
internal val LocalLetterKeyScaleShare = androidx.compose.runtime.staticCompositionLocalOf { 1f }
internal const val ZHUYIN_LETTER_SCALE_SHARE = 0.5f

/** 「主题与外观 › 按键字号」下面的「字母键字号」滑条。 */
@Composable
internal fun LetterKeyTextScaleSetting(keyTextScale: Float) {
    val context = LocalContext.current
    val scale = LetterKeyTextScale.current(context)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("字母键字号（26 键等字母键盘，在按键字号之上）：${(scale * 100).toInt()}%")
        Text("q w e r t y  A S D F", fontSize = (16f * keyTextScale * scale).sp)
        Slider(value = scale, onValueChange = { LetterKeyTextScale.set(context, it, persist = false) },
            onValueChangeFinished = { LetterKeyTextScale.set(context, LetterKeyTextScale.current(context), persist = true) },
            valueRange = LetterKeyTextScale.MIN..LetterKeyTextScale.MAX, steps = 15, modifier = Modifier)
    }
}
