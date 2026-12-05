package com.kingzcheung.xime.ui.settings

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.kingzcheung.xime.ui.i18n.Text
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * fork（ios-look）临时诊断，第二轮：小米 17 上 Gboard 的按键触感比我们的干脆。
 * 应用自己震的几种和交给系统触感的几种各一行，可以点一下，也可以「连打」模拟打字节奏，和 Gboard 对比。查完就删。
 */
@Composable
internal fun HapticProbeSection() {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val vibrator = remember { probeVibrator(context) }
    val info = remember { probeInfo(vibrator) }
    var last by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("振动测试（fork 临时，第二轮）", style = MaterialTheme.typography.bodyLarge)
        Text(info, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("键盘现在：「启用」的按键 = 4，「跟随系统」的按键 = 7，长按 = 1。「连打」= 每 110 ms 一下连震 6 下，像打字。",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (last.isNotEmpty()) {
            Text(last, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
        var group = ""
        probeMethods.forEachIndexed { index, method ->
            if (method.group != group) {
                group = method.group
                Text(group, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${index + 1}. ${method.label}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = { last = "${index + 1}：" + method.play(vibrator, view) }) { Text("一下") }
                OutlinedButton(onClick = {
                    scope.launch {
                        var result = ""
                        repeat(BURST_COUNT) {
                            result = method.play(vibrator, view)
                            delay(BURST_GAP_MS)
                        }
                        last = "${index + 1}（连打）：$result"
                    }
                }) { Text("连打") }
            }
        }
    }
}

private const val BURST_COUNT = 6
private const val BURST_GAP_MS = 110L

/** [play] 返回这一下的结果说明，显示在测试区顶上。 */
private class ProbeMethod(val group: String, val label: String, val play: (Vibrator, View) -> String)

private const val APP = "应用自己震（标成触摸反馈）"
private const val SYSTEM = "交给系统触感（Gboard 很可能走这里）"

private fun Vibrator.touch(effect: VibrationEffect?): String {
    if (effect == null) return "这台系统版本不支持"
    if (Build.VERSION.SDK_INT >= 33) vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
    else vibrate(effect)
    return "已发出"
}

private fun primitive(id: Int, minSdk: Int = 30): VibrationEffect? =
    if (Build.VERSION.SDK_INT >= minSdk) VibrationEffect.startComposition().addPrimitive(id, 1f).compose() else null

private fun predefined(id: Int): VibrationEffect? =
    if (Build.VERSION.SDK_INT >= 29) VibrationEffect.createPredefined(id) else null

/** 只忽略视图自己的开关，系统触感总开关照常起作用，和普通应用一样。 */
private fun View.system(constant: Int, minSdk: Int): String {
    if (Build.VERSION.SDK_INT < minSdk) return "这台系统版本没有这种触感"
    return if (performHapticFeedback(constant, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)) "系统接了"
    else "系统没接（返回 false，可能没映射或触感关着）"
}

private val probeMethods = listOf(
    ProbeMethod(APP, "点击原语 click（原 1、2 号，现在的长按）") { v, _ -> v.touch(primitive(VibrationEffect.Composition.PRIMITIVE_CLICK)) },
    ProbeMethod(APP, "轻点原语 tick") { v, _ -> v.touch(primitive(VibrationEffect.Composition.PRIMITIVE_TICK)) },
    ProbeMethod(APP, "更轻原语 low tick") { v, _ -> v.touch(primitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 31)) },
    ProbeMethod(APP, "预设轻点 EFFECT_TICK（原 6 号）") { v, _ -> v.touch(predefined(VibrationEffect.EFFECT_TICK)) },
    ProbeMethod(APP, "预设点击 EFFECT_CLICK") { v, _ -> v.touch(predefined(VibrationEffect.EFFECT_CLICK)) },
    ProbeMethod(APP, "预设重点 EFFECT_HEAVY_CLICK") { v, _ -> v.touch(predefined(VibrationEffect.EFFECT_HEAVY_CLICK)) },
    ProbeMethod(SYSTEM, "KEYBOARD_TAP（「跟随系统」用的）") { _, view -> view.system(HapticFeedbackConstants.KEYBOARD_TAP, 8) },
    ProbeMethod(SYSTEM, "VIRTUAL_KEY（官方文档给键盘的建议）") { _, view -> view.system(HapticFeedbackConstants.VIRTUAL_KEY, 5) },
    ProbeMethod(SYSTEM, "KEYBOARD_RELEASE（松手）") { _, view -> view.system(HapticFeedbackConstants.KEYBOARD_RELEASE, 27) },
    ProbeMethod(SYSTEM, "CLOCK_TICK") { _, view -> view.system(HapticFeedbackConstants.CLOCK_TICK, 21) },
    ProbeMethod(SYSTEM, "TEXT_HANDLE_MOVE") { _, view -> view.system(HapticFeedbackConstants.TEXT_HANDLE_MOVE, 27) },
    ProbeMethod(SYSTEM, "SEGMENT_TICK") { _, view -> view.system(HapticFeedbackConstants.SEGMENT_TICK, 34) },
    ProbeMethod(SYSTEM, "SEGMENT_FREQUENT_TICK") { _, view -> view.system(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK, 34) },
    ProbeMethod(SYSTEM, "CONFIRM") { _, view -> view.system(HapticFeedbackConstants.CONFIRM, 30) },
    ProbeMethod(SYSTEM, "CONTEXT_CLICK") { _, view -> view.system(HapticFeedbackConstants.CONTEXT_CLICK, 23) },
)

@Suppress("DEPRECATION")
private fun probeVibrator(context: Context): Vibrator =
    if (Build.VERSION.SDK_INT >= 31) (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    else context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator

private fun probeInfo(v: Vibrator): String {
    fun yes(b: Boolean) = if (b) "有" else "无"
    val parts = mutableListOf("Android ${Build.VERSION.RELEASE}", "可调振幅 ${yes(v.hasAmplitudeControl())}")
    if (Build.VERSION.SDK_INT >= 30) {
        parts += "原语 click ${yes(v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK))}"
        parts += "tick ${yes(v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK))}"
        if (Build.VERSION.SDK_INT >= 31) {
            parts += "low tick ${yes(v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK))}"
        }
        fun effect(id: Int) = when (v.areAllEffectsSupported(id)) {
            Vibrator.VIBRATION_EFFECT_SUPPORT_YES -> "有"
            Vibrator.VIBRATION_EFFECT_SUPPORT_NO -> "无"
            else -> "未知"
        }
        parts += "预设 tick ${effect(VibrationEffect.EFFECT_TICK)}"
        parts += "click ${effect(VibrationEffect.EFFECT_CLICK)}"
        parts += "heavy ${effect(VibrationEffect.EFFECT_HEAVY_CLICK)}"
    }
    if (Build.VERSION.SDK_INT >= 31) {
        parts += "共振 ${v.resonantFrequency.takeIf { it.isFinite() }?.let { "%.0f Hz".format(it) } ?: "未知"}"
    }
    return parts.joinToString("，")
}
