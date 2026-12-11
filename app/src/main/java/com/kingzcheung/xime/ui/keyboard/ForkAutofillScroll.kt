package com.kingzcheung.xime.ui.keyboard

import android.os.Build
import android.view.SurfaceView
import android.view.ViewGroup
import android.widget.inline.InlineContentView
import androidx.annotation.RequiresApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.floor

/**
 * 只留在 fork：自动填充建议横滑（用户 12-11：上游 1.16.8 起改成「›」分页，以前是滑的）。
 *
 * 建议胶囊是系统贴在单独图层（SurfaceView）上的，Compose 的裁剪管不到它，上游因此改成分页（滑出去会压住「<」和收起键）。
 * 这里照旧横滑，每次位置变了就按露在建议条里的那一段给胶囊里的 SurfaceView 设 clipBounds：
 * 系统支持时（SurfaceView 按 clipBounds 裁图层）滑到边上的那条只露一截；不支持时和以前的滑动版一样会压到两边按钮，功能不受影响。
 * 不藏不放（上游 12-07：藏起再放出来图层接不回去，整条变黑），完全滑出去时裁成空的。
 * 关掉 [FORK_AUTOFILL_SCROLL] 就回到上游的分页。
 */
internal const val FORK_AUTOFILL_SCROLL = true

/** 建议条可见那一段（根坐标，像素）；胶囊位置变了按它裁。public：上游 [InlineSuggestionView] 是 public，参数类型不能是 internal。 */
class ForkSurfaceClip {
    var strip: Rect? = null
}

@Composable
internal fun ForkAutofillScrollRow(suggestions: List<*>, maxChipWidthPx: Int) {
    val clip = remember { ForkSurfaceClip() }
    Row(
        Modifier.fillMaxSize()
            .onGloballyPositioned { clip.strip = it.boundsInRoot() }
            .horizontalScroll(rememberScrollState())
            .testTag("autofill-row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp), // 和上游 CLIPBOARD_CAPSULE_GAP 一样
    ) {
        suggestions.forEachIndexed { index, suggestion ->
            key(index) {
                InlineSuggestionView(
                    suggestion = suggestion,
                    modifier = Modifier.fillMaxHeight().testTag("autofill-chip:$index"),
                    maxWidthPx = maxChipWidthPx,
                    forkClip = clip,
                )
            }
        }
    }
}

/** 胶囊（[coordinates] 是它的 AndroidView）只露出和建议条重叠的那段。整条露着时清掉裁剪。 */
@RequiresApi(Build.VERSION_CODES.R)
internal fun InlineContentView.forkClipToStrip(coordinates: LayoutCoordinates, clip: ForkSurfaceClip) {
    val strip = clip.strip ?: return
    val origin = coordinates.positionInRoot()
    val width = coordinates.size.width
    val height = coordinates.size.height
    val left = floor(strip.left - origin.x).toInt().coerceIn(0, width)
    val right = ceil(strip.right - origin.x).toInt().coerceIn(0, width)
    val target = when {
        left == 0 && right == width -> null
        right <= left -> android.graphics.Rect(0, 0, 0, 0)
        else -> android.graphics.Rect(left, 0, right, height)
    }
    fun walk(group: ViewGroup) {
        for (i in 0 until group.childCount) {
            when (val child = group.getChildAt(i)) {
                is SurfaceView -> if (child.clipBounds != target) child.clipBounds = target
                is ViewGroup -> walk(child)
            }
        }
    }
    walk(this)
}
