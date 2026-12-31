package com.kingzcheung.xime.ui.keyboard

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints

/**
 * 只留在 fork：拼音气泡长句时被切掉、右边露一截暗色（用户 2027-01-01 截图，上游 1.16.12 起就这样）。
 *
 * 气泡所在的子窗口（[ImeChildWindow]）宽高都是 WRAP_CONTENT。安卓给宽度 WRAP_CONTENT 的窗口量尺寸时，先按
 * config_prefDialogWidth（320 dp，对话框默认宽）试一次，内容没报「太窄」（MEASURED_STATE_TOO_SMALL）就用这个宽度
 * （ViewRootImpl.measureHierarchy）。Compose 从来不报，所以窗口最宽只有 320 dp：手机上 1040 像素，长句的气泡
 * 1194 像素，右边一截被窗口切成直边，后面单独那层模糊（按气泡算的大小）露出来，就是那截暗色（adb dumpsys window 实测）。
 *
 * 这里让内容量宽度时不受窗口当前宽度限制（最宽到屏幕宽），量出来比窗口给的宽就把窗口宽度直接设成这个数
 * （[ImeChildWindowView.forkWantWidth]），不再走 320 dp 那一试；设过以后内容变宽变窄都跟着改。放得下的照旧 WRAP_CONTENT。
 */
internal fun Modifier.forkUnclampedWindowWidth(screenWidthPx: () -> Int, onWanted: (wanted: Int, offered: Int) -> Unit): Modifier =
    layout { measurable, constraints ->
        if (!constraints.hasBoundedWidth) {
            val placeable = measurable.measure(constraints)
            return@layout layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        }
        val maxWidth = maxOf(constraints.maxWidth, screenWidthPx())
        val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = maxWidth))
        onWanted(placeable.width, constraints.maxWidth)
        layout(placeable.width.coerceIn(constraints.minWidth, constraints.maxWidth),
            placeable.height.coerceIn(constraints.minHeight, if (constraints.hasBoundedHeight) constraints.maxHeight else Constraints.Infinity)) {
            placeable.place(0, 0)
        }
    }
