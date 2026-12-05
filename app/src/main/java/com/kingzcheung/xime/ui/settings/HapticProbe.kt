package com.kingzcheung.xime.ui.settings

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kingzcheung.xime.ui.i18n.Text

/**
 * fork（ios-look）临时诊断：「启用」振动时调振幅在小米 17（HyperOS，Android 16）上感觉不出强弱。
 * 同一下点击用几种发法各震一弱一强，看哪种在这台机器上分得出强弱，再决定振幅滑条走哪条路。查完就删。
 */
@Composable
internal fun HapticProbeSection() {
    val context = LocalContext.current
    val vibrator = remember { probeVibrator(context) }
    val info = remember { probeInfo(vibrator) }
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("振动测试（fork 临时）", style = MaterialTheme.typography.bodyLarge)
        Text(info, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("每行先点「弱」再点「强」，记下哪几行分得出强弱。", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        probeMethods.forEachIndexed { index, method ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${index + 1}. ${method.label}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = { method.play(vibrator, false) }) { Text("弱") }
                OutlinedButton(onClick = { method.play(vibrator, true) }) { Text("强") }
            }
        }
    }
}

private class ProbeMethod(val label: String, val play: (Vibrator, Boolean) -> Unit)

/** 弱 = 20%（滑条约 51），强 = 100%（滑条 255）。 */
private const val WEAK_SCALE = 0.2f
private const val WEAK_AMPLITUDE = 51

private fun touch(): VibrationAttributes? =
    if (Build.VERSION.SDK_INT >= 33) VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH) else null

private fun Vibrator.play(effect: VibrationEffect, touchUsage: Boolean) {
    val attrs = if (touchUsage) touch() else null
    if (attrs != null && Build.VERSION.SDK_INT >= 33) vibrate(effect, attrs) else vibrate(effect)
}

private fun click(strong: Boolean): VibrationEffect? =
    if (Build.VERSION.SDK_INT >= 30) VibrationEffect.startComposition()
        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, if (strong) 1f else WEAK_SCALE).compose()
    else null

private fun pulse(ms: Long, strong: Boolean): VibrationEffect =
    VibrationEffect.createOneShot(ms, if (strong) 255 else WEAK_AMPLITUDE)

private val probeMethods = listOf(
    ProbeMethod("点击原语，标触摸（现在用的）") { v, strong -> click(strong)?.let { v.play(it, true) } },
    ProbeMethod("点击原语，不标用途") { v, strong -> click(strong)?.let { v.play(it, false) } },
    ProbeMethod("15ms 脉冲，标触摸") { v, strong -> v.play(pulse(15, strong), true) },
    ProbeMethod("15ms 脉冲，不标用途") { v, strong -> v.play(pulse(15, strong), false) },
    ProbeMethod("30ms 脉冲，不标用途") { v, strong -> v.play(pulse(30, strong), false) },
    ProbeMethod("预设：弱 tick／强 heavy click") { v, strong ->
        if (Build.VERSION.SDK_INT >= 29) v.play(VibrationEffect.createPredefined(
            if (strong) VibrationEffect.EFFECT_HEAVY_CLICK else VibrationEffect.EFFECT_TICK), true)
    },
)

@Suppress("DEPRECATION")
private fun probeVibrator(context: Context): Vibrator =
    if (Build.VERSION.SDK_INT >= 31) (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    else context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator

private fun probeInfo(v: Vibrator): String {
    fun yes(b: Boolean) = if (b) "有" else "无"
    val parts = mutableListOf("Android ${Build.VERSION.RELEASE}", "可调振幅 ${yes(v.hasAmplitudeControl())}")
    if (Build.VERSION.SDK_INT >= 30) {
        parts += "click 原语 ${yes(v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK))}"
        parts += "tick 原语 ${yes(v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK))}"
        val support = v.areAllEffectsSupported(VibrationEffect.EFFECT_CLICK)
        parts += "预设 click " + when (support) {
            Vibrator.VIBRATION_EFFECT_SUPPORT_YES -> "有"
            Vibrator.VIBRATION_EFFECT_SUPPORT_NO -> "无"
            else -> "未知"
        }
    }
    if (Build.VERSION.SDK_INT >= 31) {
        parts += "共振 ${v.resonantFrequency.takeIf { it.isFinite() }?.let { "%.0f Hz".format(it) } ?: "未知"}"
    }
    return parts.joinToString("，")
}
