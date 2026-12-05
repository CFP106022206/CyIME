package com.kingzcheung.xime.ui.settings

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.kingzcheung.xime.ui.i18n.Text
import com.kingzcheung.xime.ui.keyboard.KeyPressLatency

/**
 * fork（ios-look）临时诊断，第三轮：用户觉得 CyIME 按键振动比 Gboard 慢一拍。
 * 上一轮测试区用按钮的 onClick，要等手指抬起才震，比延迟不公平；这一轮每行一块「按」区，手指一按下就震，
 * 并显示从触摸事件到振动发出的毫秒数。下面再显示键盘本身最近几十下按键的同一个数（[KeyPressLatency]）。查完就删。
 */
@Composable
internal fun HapticProbeSection() {
    val context = LocalContext.current
    val view = LocalView.current
    val vibrator = remember { probeVibrator(context) }
    val lags = remember { mutableStateMapOf<Int, Long>() }
    var keyboard by remember { mutableStateOf(KeyPressLatency.summary()) }
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("振动延迟测试（fork 临时，第三轮）", style = MaterialTheme.typography.bodyLarge)
        Text("手指一按到右边的方块就震（不等抬起）。快速点几下，和 Gboard 打字比哪一行最跟手。右边数字是从按下到振动发出的毫秒数。",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        probeMethods.forEachIndexed { index, method ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${index + 1}. ${method.label}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(lags[index]?.let { "$it ms" } ?: "", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box(
                    Modifier.width(72.dp).height(44.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                        .pointerInput(index) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                method.play(vibrator, view)
                                lags[index] = SystemClock.uptimeMillis() - down.uptimeMillis
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) { Text("按") }
            }
        }
        Text("键盘本身", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
        Text("「排队」长 = 主线程忙，按键事件等着轮到；「到振动发出」比排队长很多 = 按下回调本身慢。",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(keyboard, style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { keyboard = KeyPressLatency.summary() }) { Text("刷新") }
            OutlinedButton(onClick = { KeyPressLatency.clear(); keyboard = KeyPressLatency.summary() }) { Text("清空") }
        }
    }
}

private class ProbeMethod(val label: String, val play: (Vibrator, View) -> Unit)

private fun Vibrator.touch(effect: VibrationEffect?) {
    if (effect == null) return
    if (Build.VERSION.SDK_INT >= 33) vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
    else vibrate(effect)
}

private fun View.system(constant: Int) {
    performHapticFeedback(constant, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
}

private val probeMethods = listOf(
    ProbeMethod("点击原语 click（现在「启用」的按键）") { v, _ ->
        if (Build.VERSION.SDK_INT >= 30) v.touch(VibrationEffect.startComposition()
            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1f).compose())
    },
    ProbeMethod("预设点击 EFFECT_CLICK") { v, _ ->
        if (Build.VERSION.SDK_INT >= 29) v.touch(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
    },
    ProbeMethod("预设轻点 EFFECT_TICK") { v, _ ->
        if (Build.VERSION.SDK_INT >= 29) v.touch(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
    },
    ProbeMethod("系统 KEYBOARD_TAP（「跟随系统」、Gboard）") { _, view -> view.system(HapticFeedbackConstants.KEYBOARD_TAP) },
    ProbeMethod("系统 VIRTUAL_KEY") { _, view -> view.system(HapticFeedbackConstants.VIRTUAL_KEY) },
)

@Suppress("DEPRECATION")
private fun probeVibrator(context: Context): Vibrator =
    if (Build.VERSION.SDK_INT >= 31) (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    else context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
