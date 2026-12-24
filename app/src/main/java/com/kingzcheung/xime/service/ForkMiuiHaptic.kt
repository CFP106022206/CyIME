package com.kingzcheung.xime.service

import android.content.Context
import java.lang.reflect.Method

/*
 * fork（ios-look）：小米系统的键盘振动（用户 12-24）。
 *
 * 超级小爱输入法（国行 HyperOS 4）默认的按键振动很干脆，「咔」一下就停；CyIME 和 Gboard 走 Android 通用的
 * KEYBOARD_TAP / CLICK 原语，在 HyperOS 上结尾有一点尾震。拆它的 APK（miuix.haptic 库，12-24）看到：
 * 按键不走通用触感，而是调系统私有的 miui.util.HapticFeedbackUtil，播「键盘」那种振动（miuix 里叫 MIUI_KEYBOARD），
 * 长按播 MIUI_MESH_HEAVY。默认（「系统」振动方式）就是这一行：
 *   HapticFeedbackUtil(context, true).performHapticFeedback(MiuiHapticFeedbackConstants.FLAG_MIUI_HAPTIC_KEYBOARD, false)
 * 系统里的常数名是 FLAG_MIUI_HAPTIC_ 开头（12-24 从手机 miui-framework.jar 读出：KEYBOARD = 0x10000016、
 * MESH_HEAVY = 0x10000004，都是 public static final；第一版照 miuix 的名字写成 MIUI_KEYBOARD，找不到，整个没生效）。
 * 波形在系统和驱动里，是小米给每台机器的线性马达调好的，APK 里没有。这里用反射照调；
 * 不是小米系统、没有线性马达、类或常数找不到、调用失败，都返回 false，走原来的振动。
 */
internal class ForkMiuiHaptic private constructor(
    private val util: Any,
    private val perform: Method,
    private val release: Method?,
    private val keyboard: Int,
    private val longPress: Int?,
) {
    /** 播一下：[longPress] 是长按（没有长按的常数时返回 false，交给原来的振动）。 */
    fun play(longPress: Boolean): Boolean {
        val id = if (longPress) this.longPress ?: return false else keyboard
        return try { perform.invoke(util, id, false) as? Boolean ?: false } catch (_: Throwable) { false }
    }

    fun release() {
        try { release?.invoke(util) } catch (_: Throwable) {}
    }

    companion object {
        /** 设置里的开关；默认开（不是小米系统时这个开关不出现，也不起作用）。 */
        const val KEY = "fork_miui_haptic"

        /** [name] 是 FLAG_MIUI_HAPTIC_ 后面那段，如 KEYBOARD。 */
        private fun constant(name: String): Int? = try {
            Class.forName("miui.view.MiuiHapticFeedbackConstants").getField("FLAG_MIUI_HAPTIC_$name").getInt(null)
        } catch (_: Throwable) { null }

        /** 这台机器有没有小米的键盘振动（设置页用来决定开关出不出）。 */
        fun available(): Boolean = try {
            val cls = Class.forName("miui.util.HapticFeedbackUtil")
            cls.getMethod("isSupportLinearMotorVibrate").invoke(null) == true && constant("KEYBOARD") != null
        } catch (_: Throwable) { false }

        fun create(context: Context): ForkMiuiHaptic? = try {
            if (!available()) null else {
                val cls = Class.forName("miui.util.HapticFeedbackUtil")
                val util = cls.getConstructor(Context::class.java, Boolean::class.javaPrimitiveType).newInstance(context, true)
                ForkMiuiHaptic(util,
                    cls.getMethod("performHapticFeedback", Int::class.javaPrimitiveType, Boolean::class.javaPrimitiveType),
                    try { cls.getMethod("release") } catch (_: Throwable) { null },
                    constant("KEYBOARD")!!, constant("MESH_HEAVY"))
            }
        } catch (e: Throwable) {
            android.util.Log.w("ForkMiuiHaptic", "小米键盘振动用不了，走原来的振动", e)
            null
        }
    }
}
