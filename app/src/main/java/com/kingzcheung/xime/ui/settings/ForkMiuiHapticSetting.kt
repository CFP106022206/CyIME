package com.kingzcheung.xime.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kingzcheung.xime.service.FeedbackManager
import com.kingzcheung.xime.service.ForkMiuiHaptic
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.i18n.Text

/**
 * fork（ios-look）：「小米键盘振动」开关（ForkMiuiHaptic.kt）。只在小米系统（有 MIUI_KEYBOARD）上出现，默认开。
 * 切的时候按新的设置振一下，手上马上比得出来。
 */
@Composable
internal fun ForkMiuiHapticToggle() {
    val context = LocalContext.current
    val available = remember { ForkMiuiHaptic.available() }
    if (!available) return
    val prefs = remember { SettingsPreferences.getPrefsPublic(context) }
    var on by remember { mutableStateOf(prefs.getBoolean(ForkMiuiHaptic.KEY, true)) }
    val view = LocalView.current
    val feedback = remember { FeedbackManager(context.applicationContext).also { it.initialize() } }
    androidx.compose.runtime.DisposableEffect(feedback) { onDispose { feedback.release() } }
    HorizontalDivider(
        modifier = Modifier.padding(start = 16.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
    Row(
        modifier = Modifier.settingsSearchAnchor("小米键盘振动").fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = "小米键盘振动", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                text = "按键、长按用系统给键盘调好的振动，干脆不拖尾（同小米自家输入法）。调过振动强度时照强度设置。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = on, onCheckedChange = {
            on = it
            prefs.edit().putBoolean(ForkMiuiHaptic.KEY, it).apply()
            // 设置写进去、监听器更新后再振，振的就是新设置。
            view.postDelayed({ feedback.hapticFeedback(view) }, 50)
        })
    }
}
