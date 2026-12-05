package com.kingzcheung.xime.ui.keyboard

import android.os.SystemClock

/**
 * fork（ios-look）临时诊断：键盘按键从手指按下（触摸事件的时间）到按下回调跑完（振动已发出）用了多少毫秒。
 * 用户 12-06：比 Gboard 慢一拍。[queue] = 事件在主线程排队多久才轮到按键手势（主线程忙就长），
 * [total] = 到按下回调（含振动）跑完。振动测试区显示最近几十下的平均和最长。查完就删。
 */
internal object KeyPressLatency {
    private const val KEEP = 40
    private val queue = ArrayDeque<Long>()
    private val total = ArrayDeque<Long>()

    /** 主线程调用：[downUptime] 是触摸事件时间，[startUptime] 是手势代码开始处理这一下的时间。 */
    fun record(downUptime: Long, startUptime: Long) {
        val end = SystemClock.uptimeMillis()
        push(queue, startUptime - downUptime)
        push(total, end - downUptime)
    }

    private fun push(list: ArrayDeque<Long>, value: Long) {
        list.addLast(value.coerceAtLeast(0))
        while (list.size > KEEP) list.removeFirst()
    }

    fun clear() { queue.clear(); total.clear() }

    fun summary(): String {
        if (total.isEmpty()) return "还没有记录：先切到别的应用用键盘打几十个字，再回来点「刷新」。"
        fun line(name: String, list: ArrayDeque<Long>) =
            "$name 平均 ${"%.0f".format(list.average())} ms，最长 ${list.max()} ms"
        return "最近 ${total.size} 下按键：" + line("排队", queue) + "；" + line("到振动发出", total)
    }
}
