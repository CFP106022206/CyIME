package com.kingzcheung.xime.settings

import androidx.compose.ui.graphics.Color
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IosEnterActionColorsTest {
    @After fun reset() = IosEnterActionColors.load(null)

    @Test fun `三种写法都认，写错的当没写`() {
        assertEquals(Color(0xFFFF0000), IosEnterActionColors.parseRgb("#FF0000"))
        assertEquals(Color(0xFF00FF00), IosEnterActionColors.parseRgb("0x00ff00"))
        assertEquals(Color(0xFF0000FF), IosEnterActionColors.parseRgb(" 0000FF "))
        assertEquals(Color(0x330066FF), IosEnterActionColors.parseRgb("#330066FF"))
        assertNull(IosEnterActionColors.parseRgb("#F00"))
        assertNull(IosEnterActionColors.parseRgb("#0066FF0"))
        assertNull(IosEnterActionColors.parseRgb("#GG0000"))
    }

    @Test fun `浅色深色分开读，没写的为空`() {
        IosEnterActionColors.load("keyboard:\n  colors:\n    ios_enter_action_color: \"#FF0000\"\n")
        assertEquals(Color(0xFFFF0000), IosEnterActionColors.color(dark = false))
        assertNull(IosEnterActionColors.color(dark = true))
        IosEnterActionColors.load("keyboard:\n  colors:\n    ios_enter_action_color_dark: 0x00FF00\n")
        assertNull(IosEnterActionColors.color(dark = false))
        assertEquals(Color(0xFF00FF00), IosEnterActionColors.color(dark = true))
    }

    @Test fun `模板读出来就是默认值`() {
        IosEnterActionColors.load(IosEnterActionColors.TEMPLATE)
        assertEquals(Color(0xFF0066FF), IosEnterActionColors.color(dark = false))
        assertEquals(Color(0xFF0088FF), IosEnterActionColors.color(dark = true))
    }

    @Test fun `不加引号的井号是注释、空值和坏文件都不出错`() {
        IosEnterActionColors.load("keyboard:\n  colors:\n    ios_enter_action_color: #FF0000\n")
        assertNull(IosEnterActionColors.color(dark = false))
        IosEnterActionColors.load("keyboard: [oops")
        assertNull(IosEnterActionColors.color(dark = false))
    }
}
