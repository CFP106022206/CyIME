package com.kingzcheung.xime.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.kingzcheung.xime.keyboard.ToolbarButton
import com.kingzcheung.xime.viewmodel.ShiftMode

/**
 * 设计主题独立矢量图标集（全量惰性单例缓存，渲染期零分配）：
 * - [ThemeIconStyle.ROUNDED_THICK]：柔光·鼠尾草的圆润粗线条轮廓图标（圆头圆角，柔和亲切）；
 * - [ThemeIconStyle.GEO_THIN]：几何·琥珀的等宽细线条几何图标（利落圆弧折角，科技精密感）。
 */
internal object ThemeIcons {
    private val ink = SolidColor(Color.Black)

    private fun vec(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()

    // ── 柔光·鼠尾草（ROUNDED_THICK，线宽 2.25f，圆端圆角） ──────────────────────

    private val sageBackspace by lazy {
        // 参考图极简圆润左折钩退格图标 ↼
        vec("SageBackspace") {
            path(stroke = ink, strokeLineWidth = 2.35f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(18.2f, 13.6f)
                lineTo(6.4f, 13.6f)
                lineTo(9.8f, 9.4f)
            }
        }
    }

    private val sageReturn by lazy {
        // 参考图右下角圆润折角回车符号
        vec("SageReturn") {
            path(stroke = ink, strokeLineWidth = 2.3f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(17.4f, 9.6f)
                lineTo(17.4f, 14.4f)
                lineTo(7.0f, 14.4f)
                lineTo(9.4f, 11.2f)
            }
        }
    }

    private val sageSearch by lazy {
        vec("SageSearch") {
            path(stroke = ink, strokeLineWidth = 2.25f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15.5f, 10.8f)
                arcTo(4.7f, 4.7f, 0f, true, true, 6.1f, 10.8f)
                arcTo(4.7f, 4.7f, 0f, true, true, 15.5f, 10.8f)
                moveTo(14.3f, 14.3f)
                lineTo(18.6f, 18.6f)
            }
        }
    }

    private val sageSend by lazy {
        vec("SageSend") {
            path(stroke = ink, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.8f, 11.6f)
                lineTo(18.8f, 5.6f)
                lineTo(13.8f, 19.0f)
                lineTo(10.8f, 13.4f)
                close()
            }
        }
    }

    private val sageCheck by lazy {
        vec("SageCheck") {
            path(stroke = ink, strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5.6f, 12.6f)
                lineTo(10.0f, 17.0f)
                lineTo(18.6f, 7.6f)
            }
        }
    }

    private val sageNext by lazy {
        vec("SageNext") {
            path(stroke = ink, strokeLineWidth = 2.35f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6.0f, 12.0f)
                lineTo(17.6f, 12.0f)
                moveTo(13.2f, 7.6f)
                lineTo(17.8f, 12.0f)
                lineTo(13.2f, 16.4f)
            }
        }
    }

    private val sageShiftOff by lazy {
        // 参考图圆润拱顶上箭头 + 分离式短竖杆
        vec("SageShiftOff") {
            path(stroke = ink, strokeLineWidth = 2.28f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5.8f, 11.5f)
                lineTo(10.45f, 6.85f)
                quadTo(12.0f, 5.3f, 13.55f, 6.85f)
                lineTo(18.2f, 11.5f)
            }
            path(stroke = ink, strokeLineWidth = 2.32f, strokeLineCap = StrokeCap.Round) {
                moveTo(12.0f, 13.35f)
                lineTo(12.0f, 17.85f)
            }
        }
    }

    private val sageShiftSingle by lazy {
        vec("SageShiftSingle") {
            path(fill = ink, stroke = ink, strokeLineWidth = 2.15f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6.2f, 11.0f)
                lineTo(10.55f, 6.65f)
                quadTo(12.0f, 5.2f, 13.45f, 6.65f)
                lineTo(17.8f, 11.0f)
                close()
            }
            path(stroke = ink, strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round) {
                moveTo(12.0f, 13.55f)
                lineTo(12.0f, 18.0f)
            }
        }
    }

    private val sageShiftLocked by lazy {
        vec("SageShiftLocked") {
            path(fill = ink, stroke = ink, strokeLineWidth = 2.05f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6.6f, 10.2f)
                lineTo(10.6f, 6.2f)
                quadTo(12.0f, 4.8f, 13.4f, 6.2f)
                lineTo(17.4f, 10.2f)
                close()
            }
            path(stroke = ink, strokeLineWidth = 2.35f, strokeLineCap = StrokeCap.Round) {
                moveTo(12.0f, 12.65f)
                lineTo(12.0f, 15.85f)
                moveTo(7.8f, 19.0f)
                lineTo(16.2f, 19.0f)
            }
        }
    }

    private val sageSymbolMode by lazy {
        // 参考图左下角符号键双色圆润双瓣图标（中心对称圆角水滴三角 + 非重叠柔和底影）
        vec("SageSymbolMode") {
            path(fill = ink, fillAlpha = 0.11f) {
                moveTo(5.25f, 10.75f); lineTo(5.13f, 11.31f); lineTo(5.17f, 11.71f); lineTo(5.42f, 12.27f)
                lineTo(7.90f, 15.03f); lineTo(8.27f, 15.27f); lineTo(8.90f, 15.42f); lineTo(9.33f, 15.37f)
                lineTo(9.73f, 15.22f); lineTo(10.08f, 14.96f); lineTo(10.35f, 14.62f); lineTo(14.75f, 7.07f)
                lineTo(14.96f, 6.47f); lineTo(14.96f, 6.04f); lineTo(14.85f, 5.65f); lineTo(10.35f, 13.42f)
                lineTo(10.08f, 13.76f); lineTo(9.73f, 14.02f); lineTo(9.33f, 14.17f); lineTo(8.90f, 14.22f)
                lineTo(8.47f, 14.15f); lineTo(8.08f, 13.96f); lineTo(7.74f, 13.68f); lineTo(5.54f, 11.23f)
                close()
            }
            path(fill = ink, fillAlpha = 0.10f) {
                moveTo(18.24f, 16.33f); lineTo(18.53f, 16.04f); lineTo(18.81f, 15.50f); lineTo(18.86f, 14.89f)
                lineTo(18.75f, 14.45f); lineTo(18.53f, 14.84f); lineTo(18.24f, 15.13f); lineTo(11.46f, 20.35f)
                lineTo(11.07f, 20.51f); lineTo(10.65f, 20.57f); lineTo(10.03f, 20.45f); lineTo(9.50f, 20.09f)
                lineTo(9.15f, 19.55f); lineTo(9.04f, 19.93f); lineTo(9.04f, 20.36f); lineTo(9.25f, 20.96f)
                lineTo(9.66f, 21.44f); lineTo(10.23f, 21.72f); lineTo(10.86f, 21.76f); lineTo(11.46f, 21.55f)
                close()
            }
            path(fill = ink, fillAlpha = 0.96f) {
                moveTo(12.36f, 3.77f)
                arcTo(1.62f, 1.62f, 0f, false, true, 14.75f, 5.87f)
                lineTo(10.35f, 13.42f)
                arcTo(1.62f, 1.62f, 0f, false, true, 7.74f, 13.68f)
                lineTo(5.54f, 11.23f)
                arcTo(1.62f, 1.62f, 0f, false, true, 5.76f, 8.87f)
                close()
            }
            path(fill = ink, fillAlpha = 0.40f) {
                moveTo(11.64f, 20.23f)
                arcTo(1.62f, 1.62f, 0f, false, true, 9.25f, 18.13f)
                lineTo(13.65f, 10.58f)
                arcTo(1.62f, 1.62f, 0f, false, true, 16.26f, 10.32f)
                lineTo(18.46f, 12.77f)
                arcTo(1.62f, 1.62f, 0f, false, true, 18.24f, 15.13f)
                close()
            }
        }
    }

    private val sageSpaceChevron by lazy {
        // 参考图空格胶囊内「空 格」右侧圆润粗箭头 ›
        vec("SageSpaceChevron") {
            path(stroke = ink, strokeLineWidth = 2.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9.6f, 7.3f)
                lineTo(14.3f, 12.0f)
                lineTo(9.6f, 16.7f)
            }
        }
    }

    private val sageGlobe by lazy {
        vec("SageGlobe") {
            path(stroke = ink, strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19.6f, 12f)
                arcTo(7.6f, 7.6f, 0f, true, true, 4.4f, 12f)
                arcTo(7.6f, 7.6f, 0f, true, true, 19.6f, 12f)
                moveTo(4.8f, 12f)
                lineTo(19.2f, 12f)
                moveTo(12f, 4.4f)
                curveTo(15.2f, 7.4f, 15.2f, 16.6f, 12f, 19.6f)
                moveTo(12f, 4.4f)
                curveTo(8.8f, 7.4f, 8.8f, 16.6f, 12f, 19.6f)
            }
        }
    }

    private val sageExpandChevron by lazy {
        // 参考图右上角柔和弧形展开箭头
        vec("SageExpand") {
            path(stroke = ink, strokeLineWidth = 2.35f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7.2f, 10.2f)
                quadTo(12f, 15.2f, 16.8f, 10.2f)
            }
        }
    }

    private val sageEmoji by lazy {
        // 参考图工具栏圆脸双竖眼表情图标
        vec("SageEmoji") {
            path(stroke = ink, strokeLineWidth = 2.25f, strokeLineCap = StrokeCap.Round) {
                moveTo(19.4f, 12f)
                arcTo(7.4f, 7.4f, 0f, true, true, 4.6f, 12f)
                arcTo(7.4f, 7.4f, 0f, true, true, 19.4f, 12f)
                moveTo(9.6f, 9.6f)
                lineTo(9.6f, 11.8f)
                moveTo(14.4f, 9.6f)
                lineTo(14.4f, 11.8f)
            }
        }
    }

    private val sageSchema by lazy {
        // 参考图工具栏拱门形圆润键盘图标
        vec("SageSchema") {
            path(stroke = ink, strokeLineWidth = 2.3f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5.2f, 16.6f)
                lineTo(5.2f, 10.4f)
                quadTo(5.2f, 7.6f, 8.0f, 7.6f)
                lineTo(16.0f, 7.6f)
                quadTo(18.8f, 7.6f, 18.8f, 10.4f)
                lineTo(18.8f, 16.6f)
                moveTo(9.8f, 15.6f)
                lineTo(14.2f, 15.6f)
            }
        }
    }

    private val sageClipboard by lazy {
        // 参考图斜置圆润标签/剪贴图标
        vec("SageClipboard") {
            path(stroke = ink, strokeLineWidth = 2.25f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(13.2f, 5.2f)
                lineTo(18.4f, 10.4f)
                lineTo(11.0f, 17.8f)
                lineTo(6.2f, 17.8f)
                lineTo(6.2f, 13.0f)
                close()
                moveTo(13.6f, 9.6f)
                lineTo(14.4f, 10.4f)
            }
        }
    }

    private val sageEdit by lazy {
        // 参考图圆润 C 形编辑框图标
        vec("SageEdit") {
            path(stroke = ink, strokeLineWidth = 2.3f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(16.2f, 6.2f)
                lineTo(10.0f, 6.2f)
                quadTo(7.4f, 6.2f, 7.4f, 8.8f)
                lineTo(7.4f, 15.2f)
                quadTo(7.4f, 17.8f, 10.0f, 17.8f)
                lineTo(16.2f, 17.8f)
                moveTo(10.8f, 13.6f)
                lineTo(15.2f, 13.6f)
            }
        }
    }

    private val sageHandwriting by lazy {
        vec("SageHandwriting") {
            path(stroke = ink, strokeLineWidth = 2.25f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6.2f, 17.6f)
                lineTo(9.8f, 16.8f)
                lineTo(17.6f, 9.0f)
                lineTo(15.0f, 6.4f)
                lineTo(7.2f, 14.2f)
                close()
            }
        }
    }

    private val sageVoice by lazy {
        // 参考图工具栏圆润托架麦克风图标
        vec("SageVoice") {
            path(stroke = ink, strokeLineWidth = 2.3f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9.4f, 11.4f)
                lineTo(9.4f, 8.4f)
                arcTo(2.6f, 2.6f, 0f, false, true, 14.6f, 8.4f)
                lineTo(14.6f, 11.4f)
                moveTo(6.4f, 12.2f)
                arcTo(5.6f, 5.6f, 0f, false, false, 17.6f, 12.2f)
            }
        }
    }

    private val sageVoiceReady by lazy {
        vec("SageVoiceReady") {
            path(fill = ink) {
                moveTo(9.2f, 8.4f)
                arcTo(2.8f, 2.8f, 0f, false, true, 14.8f, 8.4f)
                lineTo(14.8f, 11.4f)
                arcTo(2.8f, 2.8f, 0f, false, true, 9.2f, 11.4f)
                close()
            }
            path(stroke = ink, strokeLineWidth = 2.3f, strokeLineCap = StrokeCap.Round) {
                moveTo(6.4f, 12.2f)
                arcTo(5.6f, 5.6f, 0f, false, false, 17.6f, 12.2f)
            }
        }
    }

    private val sageSettings by lazy {
        vec("SageSettings") {
            path(stroke = ink, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(15.2f, 12f)
                arcTo(3.2f, 3.2f, 0f, true, true, 8.8f, 12f)
                arcTo(3.2f, 3.2f, 0f, true, true, 15.2f, 12f)
                moveTo(12f, 4.6f); lineTo(12f, 6.4f)
                moveTo(12f, 17.6f); lineTo(12f, 19.4f)
                moveTo(4.6f, 12f); lineTo(6.4f, 12f)
                moveTo(17.6f, 12f); lineTo(19.4f, 12f)
                moveTo(6.8f, 6.8f); lineTo(8.1f, 8.1f)
                moveTo(15.9f, 15.9f); lineTo(17.2f, 17.2f)
                moveTo(17.2f, 6.8f); lineTo(15.9f, 8.1f)
                moveTo(8.1f, 15.9f); lineTo(6.8f, 17.2f)
            }
        }
    }

    private val sageTune by lazy {
        vec("SageTune") {
            path(stroke = ink, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(5.5f, 8.5f); lineTo(18.5f, 8.5f)
                moveTo(5.5f, 15.5f); lineTo(18.5f, 15.5f)
                moveTo(9.5f, 6.3f); lineTo(9.5f, 10.7f)
                moveTo(14.5f, 13.3f); lineTo(14.5f, 17.7f)
            }
        }
    }

    // ── 几何·琥珀（GEO_THIN，线宽 1.75f–1.95f，几何单线） ────────────────────

    private val amberBackspace by lazy {
        // 参考图几何圆角五边形退格框 + 居中 ×
        vec("AmberBackspace") {
            path(stroke = ink, strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.6f, 12.0f)
                lineTo(8.6f, 7.2f)
                quadTo(9.2f, 6.6f, 10.2f, 6.6f)
                lineTo(18.0f, 6.6f)
                quadTo(19.6f, 6.6f, 19.6f, 8.2f)
                lineTo(19.6f, 15.8f)
                quadTo(19.6f, 17.4f, 18.0f, 17.4f)
                lineTo(10.2f, 17.4f)
                quadTo(9.2f, 17.4f, 8.6f, 16.8f)
                close()
                moveTo(11.6f, 9.8f); lineTo(16.0f, 14.2f)
                moveTo(16.0f, 9.8f); lineTo(11.6f, 14.2f)
            }
        }
    }

    private val amberReturn by lazy {
        // 参考图橙色胶囊内的白色圆角回车箭头 ↵
        vec("AmberReturn") {
            path(stroke = ink, strokeLineWidth = 2.05f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(17.6f, 8.2f)
                lineTo(17.6f, 11.4f)
                quadTo(17.6f, 14.0f, 15.0f, 14.0f)
                lineTo(6.8f, 14.0f)
                moveTo(10.2f, 10.6f)
                lineTo(6.6f, 14.0f)
                lineTo(10.2f, 17.4f)
            }
        }
    }

    private val amberSearch by lazy {
        vec("AmberSearch") {
            path(stroke = ink, strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round) {
                moveTo(15.4f, 10.6f)
                arcTo(4.8f, 4.8f, 0f, true, true, 5.8f, 10.6f)
                arcTo(4.8f, 4.8f, 0f, true, true, 15.4f, 10.6f)
                moveTo(14.2f, 14.2f)
                lineTo(18.8f, 18.8f)
            }
        }
    }

    private val amberSend by lazy {
        vec("AmberSend") {
            path(stroke = ink, strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.6f, 11.6f)
                lineTo(19.0f, 5.6f)
                lineTo(13.8f, 19.2f)
                lineTo(10.8f, 13.2f)
                close()
            }
        }
    }

    private val amberCheck by lazy {
        vec("AmberCheck") {
            path(stroke = ink, strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5.4f, 12.6f)
                lineTo(10.0f, 17.2f)
                lineTo(18.8f, 7.6f)
            }
        }
    }

    private val amberNext by lazy {
        vec("AmberNext") {
            path(stroke = ink, strokeLineWidth = 1.95f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5.8f, 12.0f)
                lineTo(17.8f, 12.0f)
                moveTo(13.4f, 7.6f)
                lineTo(18.0f, 12.0f)
                lineTo(13.4f, 16.4f)
            }
        }
    }

    private val amberShiftOff by lazy {
        // 参考图几何圆角空心 Shift 箭头
        vec("AmberShiftOff") {
            path(stroke = ink, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12.0f, 5.2f)
                lineTo(18.2f, 11.6f)
                lineTo(14.6f, 11.6f)
                lineTo(14.6f, 17.2f)
                quadTo(14.6f, 18.4f, 13.4f, 18.4f)
                lineTo(10.6f, 18.4f)
                quadTo(9.4f, 18.4f, 9.4f, 17.2f)
                lineTo(9.4f, 11.6f)
                lineTo(5.8f, 11.6f)
                close()
            }
        }
    }

    private val amberShiftSingle by lazy {
        vec("AmberShiftSingle") {
            path(fill = ink, stroke = ink, strokeLineWidth = 1.6f, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12.0f, 5.2f)
                lineTo(18.2f, 11.6f)
                lineTo(14.6f, 11.6f)
                lineTo(14.6f, 18.2f)
                lineTo(9.4f, 18.2f)
                lineTo(9.4f, 11.6f)
                lineTo(5.8f, 11.6f)
                close()
            }
        }
    }

    private val amberShiftLocked by lazy {
        vec("AmberShiftLocked") {
            path(fill = ink, stroke = ink, strokeLineWidth = 1.6f, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12.0f, 4.8f)
                lineTo(18.0f, 11.0f)
                lineTo(14.6f, 11.0f)
                lineTo(14.6f, 15.8f)
                lineTo(9.4f, 15.8f)
                lineTo(9.4f, 11.0f)
                lineTo(6.0f, 11.0f)
                close()
            }
            path(stroke = ink, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(8.2f, 19.0f)
                lineTo(15.8f, 19.0f)
            }
        }
    }

    private val amberGlobe by lazy {
        vec("AmberGlobe") {
            path(stroke = ink, strokeLineWidth = 1.65f, strokeLineCap = StrokeCap.Round) {
                moveTo(19.6f, 12f)
                arcTo(7.6f, 7.6f, 0f, true, true, 4.4f, 12f)
                arcTo(7.6f, 7.6f, 0f, true, true, 19.6f, 12f)
                moveTo(4.6f, 12f); lineTo(19.4f, 12f)
                moveTo(12f, 4.4f)
                curveTo(15.0f, 7.4f, 15.0f, 16.6f, 12f, 19.6f)
                moveTo(12f, 4.4f)
                curveTo(9.0f, 7.4f, 9.0f, 16.6f, 12f, 19.6f)
            }
        }
    }

    private val amberExpandChevron by lazy {
        // 参考图右上角利落几何 V 形展开箭头
        vec("AmberExpand") {
            path(stroke = ink, strokeLineWidth = 1.95f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Miter) {
                moveTo(7.4f, 9.8f)
                lineTo(12.0f, 14.4f)
                lineTo(16.6f, 9.8f)
            }
        }
    }

    private val amberEmoji by lazy {
        vec("AmberEmoji") {
            path(stroke = ink, strokeLineWidth = 1.65f, strokeLineCap = StrokeCap.Round) {
                moveTo(19.5f, 12f)
                arcTo(7.5f, 7.5f, 0f, true, true, 4.5f, 12f)
                arcTo(7.5f, 7.5f, 0f, true, true, 19.5f, 12f)
                moveTo(9.4f, 9.8f); lineTo(9.4f, 10.6f)
                moveTo(14.6f, 9.8f); lineTo(14.6f, 10.6f)
                moveTo(8.8f, 14.2f)
                quadTo(12f, 16.6f, 15.2f, 14.2f)
            }
        }
    }

    private val amberSchema by lazy {
        vec("AmberSchema") {
            path(stroke = ink, strokeLineWidth = 1.65f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.5f, 7.2f); lineTo(19.5f, 7.2f); lineTo(19.5f, 16.8f); lineTo(4.5f, 16.8f); close()
                moveTo(7.5f, 10.4f); lineTo(8.5f, 10.4f)
                moveTo(11.5f, 10.4f); lineTo(12.5f, 10.4f)
                moveTo(15.5f, 10.4f); lineTo(16.5f, 10.4f)
                moveTo(8.5f, 13.8f); lineTo(15.5f, 13.8f)
            }
        }
    }

    private val amberClipboard by lazy {
        vec("AmberClipboard") {
            path(stroke = ink, strokeLineWidth = 1.65f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9.0f, 6.2f); lineTo(6.4f, 6.2f); lineTo(6.4f, 18.8f); lineTo(17.6f, 18.8f); lineTo(17.6f, 6.2f); lineTo(15.0f, 6.2f)
                moveTo(9.2f, 4.8f); lineTo(14.8f, 4.8f); lineTo(14.8f, 7.4f); lineTo(9.2f, 7.4f); close()
            }
        }
    }

    private val amberEdit by lazy {
        vec("AmberEdit") {
            path(stroke = ink, strokeLineWidth = 1.65f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 4.8f); lineTo(12f, 19.2f)
                moveTo(4.8f, 12f); lineTo(19.2f, 12f)
                moveTo(9.6f, 7.2f); lineTo(12f, 4.8f); lineTo(14.4f, 7.2f)
                moveTo(9.6f, 16.8f); lineTo(12f, 19.2f); lineTo(14.4f, 16.8f)
            }
        }
    }

    private val amberHandwriting by lazy {
        vec("AmberHandwriting") {
            path(stroke = ink, strokeLineWidth = 1.65f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5.8f, 18.2f); lineTo(9.4f, 17.4f); lineTo(18.0f, 8.8f); lineTo(15.2f, 6.0f); lineTo(6.6f, 14.6f); close()
            }
        }
    }

    private val amberVoice by lazy {
        vec("AmberVoice") {
            path(stroke = ink, strokeLineWidth = 1.65f, strokeLineCap = StrokeCap.Round) {
                moveTo(9.6f, 11.4f); lineTo(9.6f, 7.6f)
                arcTo(2.4f, 2.4f, 0f, false, true, 14.4f, 7.6f)
                lineTo(14.4f, 11.4f)
                arcTo(2.4f, 2.4f, 0f, false, true, 9.6f, 11.4f)
                moveTo(6.6f, 11.6f)
                arcTo(5.4f, 5.4f, 0f, false, false, 17.4f, 11.6f)
                moveTo(12f, 17.0f); lineTo(12f, 19.4f)
            }
        }
    }

    private val amberVoiceReady by lazy {
        vec("AmberVoiceReady") {
            path(fill = ink) {
                moveTo(9.6f, 7.6f)
                arcTo(2.4f, 2.4f, 0f, false, true, 14.4f, 7.6f)
                lineTo(14.4f, 11.4f)
                arcTo(2.4f, 2.4f, 0f, false, true, 9.6f, 11.4f)
                close()
            }
            path(stroke = ink, strokeLineWidth = 1.65f, strokeLineCap = StrokeCap.Round) {
                moveTo(6.6f, 11.6f)
                arcTo(5.4f, 5.4f, 0f, false, false, 17.4f, 11.6f)
                moveTo(12f, 17.0f); lineTo(12f, 19.4f)
            }
        }
    }

    private val amberSettings by lazy {
        vec("AmberSettings") {
            path(stroke = ink, strokeLineWidth = 1.65f, strokeLineCap = StrokeCap.Round) {
                moveTo(15.2f, 12f)
                arcTo(3.2f, 3.2f, 0f, true, true, 8.8f, 12f)
                arcTo(3.2f, 3.2f, 0f, true, true, 15.2f, 12f)
                moveTo(12f, 4.4f); lineTo(12f, 6.4f)
                moveTo(12f, 17.6f); lineTo(12f, 19.6f)
                moveTo(4.4f, 12f); lineTo(6.4f, 12f)
                moveTo(17.6f, 12f); lineTo(19.6f, 12f)
                moveTo(6.6f, 6.6f); lineTo(8.0f, 8.0f)
                moveTo(16.0f, 16.0f); lineTo(17.4f, 17.4f)
                moveTo(17.4f, 6.6f); lineTo(16.0f, 8.0f)
                moveTo(8.0f, 16.0f); lineTo(6.6f, 17.4f)
            }
        }
    }

    private val amberTune by lazy {
        vec("AmberTune") {
            path(stroke = ink, strokeLineWidth = 1.65f, strokeLineCap = StrokeCap.Round) {
                moveTo(5.0f, 8.5f); lineTo(19.0f, 8.5f)
                moveTo(5.0f, 15.5f); lineTo(19.0f, 15.5f)
                moveTo(9.5f, 6.2f); lineTo(9.5f, 10.8f)
                moveTo(14.5f, 13.2f); lineTo(14.5f, 17.8f)
            }
        }
    }

    // ── 对外查询入口 ────────────────────────────────────────────────────────

    fun backspace(style: ThemeIconStyle?): ImageVector? = when (style) {
        ThemeIconStyle.ROUNDED_THICK -> sageBackspace
        ThemeIconStyle.GEO_THIN -> amberBackspace
        null -> null
    }

    fun shift(mode: ShiftMode, style: ThemeIconStyle?): ImageVector? = when (style) {
        ThemeIconStyle.ROUNDED_THICK -> when (mode) {
            ShiftMode.OFF -> sageShiftOff
            ShiftMode.CAPS -> sageShiftLocked
            else -> sageShiftSingle
        }
        ThemeIconStyle.GEO_THIN -> when (mode) {
            ShiftMode.OFF -> amberShiftOff
            ShiftMode.CAPS -> amberShiftLocked
            else -> amberShiftSingle
        }
        null -> null
    }

    fun action(text: String, style: ThemeIconStyle?): ImageVector? = when (style) {
        ThemeIconStyle.ROUNDED_THICK -> when (text) {
            "删除" -> sageBackspace
            "搜索" -> sageSearch
            "发送" -> sageSend
            "下一步", "下一个" -> sageNext
            "确定", "完成", "前往" -> sageCheck
            else -> sageReturn
        }
        ThemeIconStyle.GEO_THIN -> when (text) {
            "删除" -> amberBackspace
            "搜索" -> amberSearch
            "发送" -> amberSend
            "下一步", "下一个" -> amberNext
            "确定", "完成", "前往" -> amberCheck
            else -> amberReturn
        }
        null -> null
    }

    fun globe(style: ThemeIconStyle?): ImageVector? = when (style) {
        ThemeIconStyle.ROUNDED_THICK -> sageGlobe
        ThemeIconStyle.GEO_THIN -> amberGlobe
        null -> null
    }

    fun expandChevron(style: ThemeIconStyle?): ImageVector? = when (style) {
        ThemeIconStyle.ROUNDED_THICK -> sageExpandChevron
        ThemeIconStyle.GEO_THIN -> amberExpandChevron
        null -> null
    }

    fun symbolMode(style: ThemeIconStyle?): ImageVector? = when (style) {
        ThemeIconStyle.ROUNDED_THICK -> sageSymbolMode
        ThemeIconStyle.GEO_THIN, null -> null
    }

    fun spaceChevron(style: ThemeIconStyle?): ImageVector? = when (style) {
        ThemeIconStyle.ROUNDED_THICK -> sageSpaceChevron
        ThemeIconStyle.GEO_THIN, null -> null
    }

    fun toolbar(button: ToolbarButton, active: Boolean, voiceReady: Boolean, style: ThemeIconStyle?): ImageVector? =
        when (style) {
            ThemeIconStyle.ROUNDED_THICK -> when (button) {
                ToolbarButton.EMOJI -> sageEmoji
                ToolbarButton.SCHEMA -> sageSchema
                ToolbarButton.CLIPBOARD, ToolbarButton.PHRASES -> sageClipboard
                ToolbarButton.EDIT -> sageEdit
                ToolbarButton.HANDWRITING_LOOKUP -> sageHandwriting
                ToolbarButton.VOICE -> if (active || voiceReady) sageVoiceReady else sageVoice
                ToolbarButton.SETTINGS -> sageSettings
                ToolbarButton.FLOAT -> sageTune
                else -> null
            }
            ThemeIconStyle.GEO_THIN -> when (button) {
                ToolbarButton.EMOJI -> amberEmoji
                ToolbarButton.SCHEMA -> amberSchema
                ToolbarButton.CLIPBOARD, ToolbarButton.PHRASES -> amberClipboard
                ToolbarButton.EDIT -> amberEdit
                ToolbarButton.HANDWRITING_LOOKUP -> amberHandwriting
                ToolbarButton.VOICE -> if (active || voiceReady) amberVoiceReady else amberVoice
                ToolbarButton.SETTINGS -> amberSettings
                ToolbarButton.FLOAT -> amberTune
                else -> null
            }
            null -> null
        }
}
