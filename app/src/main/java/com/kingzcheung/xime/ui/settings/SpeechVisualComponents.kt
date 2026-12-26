package com.kingzcheung.xime.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.kingzcheung.xime.ui.i18n.Text
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

@Immutable
internal data class SpeechUiPalette(
    val isDark: Boolean,
    val bg: Color,
    val card: Color,
    val fieldBg: Color,
    val fieldBorder: Color,
    val ink: Color,
    val dim: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val selectedBg: Color,
    val segmentActiveBg: Color,
    val line: Color,
    val iconTint: Color,
    val sampleStart: Color,
    val sampleEnd: Color,
    val sampleQuote: Color,
    val switchOffBg: Color,
    val switchOffThumb: Color,
)

@Composable
internal fun rememberSpeechUiPalette(): SpeechUiPalette {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val hsl = FloatArray(3)
    ColorUtils. colorToHSL(scheme.primary.toArgb(), hsl)
    val chromatic = hsl[1] >= 0.10f
    val accent = when {
        chromatic -> scheme.primary
        isDark -> Color(0xFFAAF3C9)
        else -> Color(0xFF177A4E)
    }
    val onAccent = when {
        chromatic -> scheme.onPrimary
        isDark -> Color(0xFF123D2C)
        else -> Color(0xFFFFFFFF)
    }
    return if (isDark) {
        SpeechUiPalette(
            isDark = true,
            bg = scheme.surface,
            card = if (chromatic) scheme.surfaceContainerLow else Color(0xFF1D1F22),
            fieldBg = Color(0xFF101215),
            fieldBorder = Color(0xFF3A3E44),
            ink = Color(0xFFF3F4F6),
            dim = Color(0xFFAFB2BA),
            muted = Color(0xFF93989F),
            accent = accent,
            onAccent = onAccent,
            selectedBg = accent.copy(alpha = 0.16f),
            segmentActiveBg = accent.copy(alpha = 0.20f),
            line = Color.White.copy(alpha = 0.08f),
            iconTint = Color(0xFFC1CBC8),
            sampleStart = if (chromatic) accent.copy(alpha = 0.18f) else Color(0xFF1F3530),
            sampleEnd = if (chromatic) accent.copy(alpha = 0.10f) else Color(0xFF192725),
            sampleQuote = Color(0xFFEDFFF6),
            switchOffBg = Color(0xFF555960),
            switchOffThumb = Color(0xFFE6E8EA),
        )
    } else {
        SpeechUiPalette(
            isDark = false,
            bg = scheme.surface,
            card = if (chromatic) scheme.surfaceContainerLow else Color(0xFFFFFFFF),
            fieldBg = Color(0xFFF5F7F6),
            fieldBorder = Color(0xFFD3D9D6),
            ink = Color(0xFF15181B),
            dim = Color(0xFF586068),
            muted = Color(0xFF6E767E),
            accent = accent,
            onAccent = onAccent,
            selectedBg = accent.copy(alpha = 0.11f),
            segmentActiveBg = accent.copy(alpha = 0.14f),
            line = Color.Black.copy(alpha = 0.07f),
            iconTint = Color(0xFF4C5B56),
            sampleStart = accent.copy(alpha = 0.12f),
            sampleEnd = accent.copy(alpha = 0.06f),
            sampleQuote = Color(0xFF12261E),
            switchOffBg = Color(0xFFC6CCD0),
            switchOffThumb = Color(0xFFFFFFFF),
        )
    }
}

/** 分组小标题：取消粗竖线，用紧凑灰字保持视觉层次轻盈。 */
@Composable
internal fun SpeechGroupCaption(
    title: String,
    trailing: String? = null,
    modifier: Modifier = Modifier,
) {
    val palette = rememberSpeechUiPalette()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 6.dp, top = 18.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.4.sp,
            color = palette.dim,
            modifier = Modifier.semantics { heading() },
        )
        if (trailing != null) {
            Text(
                text = trailing,
                fontSize = 12.sp,
                color = palette.muted,
            )
        }
    }
}

/** 圆角卡片分组容器。 */
@Composable
internal fun SpeechCardGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = rememberSpeechUiPalette()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = palette.card,
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
internal fun SpeechCardDivider(withIconIndent: Boolean = false) {
    val palette = rememberSpeechUiPalette()
    HorizontalDivider(
        modifier = Modifier.padding(start = if (withIconIndent) 50.dp else 16.dp, end = 16.dp),
        thickness = 0.6.dp,
        color = palette.line,
    )
}

/** 子页面顶部返回栏。 */
@Composable
internal fun SpeechSubPageHeader(
    title: String,
    showBack: Boolean,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val palette = rememberSpeechUiPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showBack) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.offset(x = (-8).dp).testTag("speech-subpage-back"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = palette.ink,
                )
            }
        }
        Text(
            text = title,
            fontSize = 21.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

/** 一级与子页通用导航行（带搜索锚点，首参为固定标题供 SettingsRowScanner 扫描）。 */
@Composable
internal fun SpeechNavRow(
    title: String,
    value: String = "",
    subtitle: String? = null,
    icon: ImageVector? = null,
    active: Boolean = false,
    tag: String? = null,
    onClick: () -> Unit,
) {
    val palette = rememberSpeechUiPalette()
    val rowBg = if (active) palette.selectedBg else Color.Transparent
    val fg = if (active) palette.accent else palette.ink
    val subFg = if (active) palette.accent.copy(alpha = 0.85f) else palette.dim
    val iconColor = if (active) palette.accent else palette.iconTint
    Row(
        modifier = Modifier
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .settingsSearchAnchor(title)
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .background(rowBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(21.dp),
            )
            Spacer(Modifier.width(13.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                color = fg,
            )
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = subFg,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (value.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = value,
                fontSize = 13.5.sp,
                color = subFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(2.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = if (active) palette.accent else palette.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** 整行开关项：标题 + 一行说明 + 右侧紧凑胶囊 Switch。 */
@Composable
internal fun SpeechSwitchRow(
    title: String,
    checked: Boolean,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    lockMessage: String? = null,
    subtitleJumps: List<String> = emptyList(),
    tag: String? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = rememberSpeechUiPalette()
    val canToggle = enabled && lockMessage == null
    Row(
        modifier = Modifier
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .settingsSearchAnchor(title)
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .toggleable(
                value = checked,
                enabled = canToggle,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = 15.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (canToggle) palette.iconTint else palette.muted.copy(alpha = 0.5f),
                modifier = Modifier.size(21.dp),
            )
            Spacer(Modifier.width(13.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                fontSize = 16.sp,
                color = if (canToggle) palette.ink else palette.dim,
            )
            if (!subtitle.isNullOrEmpty()) {
                if (subtitleJumps.isEmpty()) {
                    Text(
                        text = subtitle,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = palette.dim,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                } else {
                    Text(
                        text = settingsJumpText(subtitle, subtitleJumps, palette.accent),
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = palette.dim,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            if (!lockMessage.isNullOrEmpty()) {
                Text(
                    text = lockMessage,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = palette.muted,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
        }
        SpeechPillSwitch(checked = checked, enabled = canToggle)
    }
}

@Composable
internal fun SpeechPillSwitch(checked: Boolean, enabled: Boolean = true) {
    val palette = rememberSpeechUiPalette()
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled && checked -> palette.accent.copy(alpha = 0.45f)
            !enabled -> palette.switchOffBg.copy(alpha = 0.45f)
            checked -> palette.accent
            else -> palette.switchOffBg
        },
        animationSpec = tween(150),
        label = "speechSwitchTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 19.dp else 0.dp,
        animationSpec = tween(160),
        label = "speechSwitchThumb",
    )
    val thumbColor = if (checked) palette.onAccent else palette.switchOffThumb
    Box(
        modifier = Modifier
            .size(width = 45.dp, height = 26.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(trackColor)
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(18.dp)
                .clip(CircleShape)
                .background(if (enabled) thumbColor else thumbColor.copy(alpha = 0.7f)),
        )
    }
}

/** 单选模式行（录音转写 / 实时字幕复听方式）。 */
@Composable
internal fun SpeechOptionSelectRow(
    label: String,
    subtitle: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val palette = rememberSpeechUiPalette()
    Row(
        modifier = Modifier
            .testTag(tag)
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .background(if (selected) palette.selectedBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = label,
                fontSize = 15.5.sp,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                color = if (selected) palette.accent else palette.ink,
            )
            Text(
                text = subtitle,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = palette.dim,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** 分段切换条（仅用于语言标签切换与超时档位选择，不用作布尔开关）。 */
@Composable
internal fun <T> SpeechSegmentBar(
    items: List<T>,
    selected: T,
    label: (T) -> String,
    tagPrefix: String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = rememberSpeechUiPalette()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = palette.card,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items.forEachIndexed { idx, item ->
                val active = item == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) palette.segmentActiveBg else Color.Transparent)
                        .clickable { onSelect(item) }
                        .testTag("$tagPrefix:$idx")
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label(item),
                        fontSize = 14.5.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (active) palette.accent else palette.dim,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** 静态数据展示行（不参与设置搜索扫描）。 */
@Composable
internal fun SpeechMetricSplitRow(
    label: String,
    value: String,
    subtitle: String? = null,
) {
    val palette = rememberSpeechUiPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = label, fontSize = 15.sp, color = palette.ink)
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = palette.dim,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (value.isNotEmpty()) {
            Text(
                text = value,
                fontSize = 13.5.sp,
                color = palette.dim,
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            )
        }
    }
}

@Composable
internal fun SpeechFootnote(text: String, modifier: Modifier = Modifier) {
    val palette = rememberSpeechUiPalette()
    Text(
        text = text,
        fontSize = 12.5.sp,
        lineHeight = 19.sp,
        color = palette.muted,
        modifier = modifier.padding(horizontal = 6.dp, vertical = 8.dp),
    )
}

@Composable
internal fun SpeechSubPageHint(text: String) {
    val palette = rememberSpeechUiPalette()
    Text(
        text = text,
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
        color = palette.dim,
        modifier = Modifier.padding(start = 5.dp, end = 5.dp, bottom = 12.dp),
    )
}

/** 可折叠说明区块（对应原型的 <details><summary>）。 */
@Composable
internal fun SpeechCollapsibleDetails(
    summary: String,
    initiallyExpanded: Boolean = false,
    tag: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = rememberSpeechUiPalette()
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(
            modifier = Modifier
                .then(if (tag != null) Modifier.testTag(tag) else Modifier)
                .clip(RoundedCornerShape(10.dp))
                .clickable { expanded = !expanded }
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = summary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = palette.accent,
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(18.dp),
            )
        }
        if (expanded) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content,
            )
        }
    }
}

/** 一级页面顶部波形装饰图（复刻原型的 39 根薄荷绿渐变柱）。 */
@Composable
internal fun SpeechHeroWaveform(
    width: Dp = 148.dp,
    height: Dp = 72.dp,
    modifier: Modifier = Modifier,
) {
    val palette = rememberSpeechUiPalette()
    val bars = remember(palette.isDark) {
        List(39) { i ->
            val envelope = 3.0 + abs(sin(i * 0.3 + 1.1)).pow(2.0) *
                (5.0 + 56.0 * exp(-((i - 18.0) / 10.0).pow(2.0))) + sin(i * 4.0) * 2.0
            val hue = (151f + i * 0.72f) % 360f
            val light = if (palette.isDark) {
                ((74.0 - 17.0 * cos(i * 0.3)) / 100.0).toFloat().coerceIn(0.35f, 0.88f)
            } else {
                ((42.0 - 10.0 * cos(i * 0.3)) / 100.0).toFloat().coerceIn(0.24f, 0.58f)
            }
            val fade = when {
                i < 11 -> (i / 11f).coerceIn(0.08f, 1f)
                i > 32 -> ((39 - i) / 7f).coerceIn(0.12f, 1f)
                else -> 1f
            }
            val rgb = ColorUtils.HSLToColor(floatArrayOf(hue, 0.64f, light))
            (envelope.toFloat() / 76f).coerceIn(0.06f, 0.96f) to Color(rgb).copy(alpha = fade * (if (palette.isDark) 0.92f else 0.72f))
        }
    }
    Canvas(modifier = modifier.size(width = width, height = height)) {
        val step = size.width / 40f
        val barW = (step * 0.62f).coerceAtLeast(2f)
        val radius = CornerRadius(barW / 2f, barW / 2f)
        bars.forEachIndexed { i, (ratio, color) ->
            val h = (size.height * ratio).coerceAtLeast(barW)
            val x = i * step + step * 0.2f
            val y = (size.height - h) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barW, h),
                cornerRadius = radius,
            )
        }
    }
}

/** 渐变胶囊主操作按钮。 */
@Composable
internal fun SpeechPrimaryPillButton(
    label: String,
    enabled: Boolean = true,
    tag: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = rememberSpeechUiPalette()
    val bg = if (enabled) palette.accent else palette.switchOffBg.copy(alpha = 0.45f)
    val fg = if (enabled) palette.onAccent else palette.dim
    Box(
        modifier = modifier
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .clip(RoundedCornerShape(24.dp))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
        )
    }
}

/** 标点预览渐变卡片容器。 */
@Composable
internal fun SpeechPreviewCard(
    headerIcon: ImageVector,
    headerLabel: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = rememberSpeechUiPalette()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(palette.sampleStart, palette.sampleEnd)))
            .border(0.6.dp, palette.accent.copy(alpha = 0.18f), RoundedCornerShape(20.dp))
            .padding(horizontal = 17.dp, vertical = 16.dp),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 10.dp),
            ) {
                Icon(
                    imageVector = headerIcon,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(17.dp),
                )
                Text(
                    text = headerLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.accent,
                )
            }
            content()
        }
    }
}
