package com.kingzcheung.xime.settings

import android.content.Context
import android.util.Log
import androidx.compose.ui.graphics.Color
import com.charleskorn.kaml.Yaml
import com.charleskorn.kaml.YamlConfiguration
import com.charleskorn.kaml.YamlMap
import com.charleskorn.kaml.YamlScalar

/**
 * fork（ios-look）：「iOS 纯色」主题蓝色动作回车（发送、搜索、前往、完成）的自定义颜色，写在 xime.custom.yaml：
 *
 * ```yaml
 * keyboard:
 *   colors:
 *     ios_enter_action_color: "#0066FF"       # 浅色（默认值）
 *     ios_enter_action_color_dark: "#0088FF"  # 深色（默认值）
 * ```
 *
 * `#` 开头要加引号（YAML 里不加引号的 `#` 是注释）；也可以写 0x0066FF 或 0066FF。
 *
 * 不透明度（只在玻璃下有用）：写 6 位 RGB 时，蓝色回车照旧比其他键实（见 enterActionKeyOpacity）。
 * 写 8 位 AARRGGBB 时，前两位就是回车在玻璃下的不透明度，不再跟「按键不透明度」滑条，比如 "#330066FF" 是 20%。
 * AA 写 FF 和写 6 位一样。没开玻璃时按键是实心的，AA 不起作用。
 * 没写或写错的那一项用主题默认色。单独一个文件、只在加载配置时调一次，跟上游同步不冲突。
 */
object IosEnterActionColors {
    @Volatile var light: Color? = null
        private set
    @Volatile var dark: Color? = null
        private set

    fun color(dark: Boolean): Color? = if (dark) this.dark else light

    /**
     * 应用里没有「新建文件」：rime/ 下还没有 xime.custom.yaml 时放一份只写这两项（值同默认）的模板，
     * 「Rime 配置文件(高级)」里就能直接打开改。已有就不动。只写 keyboard.colors 里上游不认的两项，别的配置不受影响。
     */
    fun ensureTemplate(context: Context) {
        runCatching {
            val file = java.io.File(SchemaManager.getRimeDir(context), KeysConfigHelper.XIME_CUSTOM_CONFIG_FILE)
            if (file.exists()) return
            file.parentFile?.mkdirs()
            file.writeText(TEMPLATE)
        }.onFailure { Log.w("IosEnterActionColors", "无法建立 xime.custom.yaml 模板", it) }
    }

    internal val TEMPLATE = """
        |# CyIME 自定义配置（内置配置见 xime.yaml；这里写的项目覆盖它）。
        |keyboard:
        |  colors:
        |    # 「iOS 纯色」主题蓝色回车：浅色、深色模式各一个，# 开头要加引号。
        |    # 6 位 RRGGBB：玻璃下比其他键实一些。8 位 AARRGGBB：AA 是玻璃下回车的不透明度，如 "#330066FF" = 20%。
        |    ios_enter_action_color: "#0066FF"
        |    ios_enter_action_color_dark: "#0088FF"
        |""".trimMargin()

    /** [customYaml] 是 xime.custom.yaml 全文；没有文件时两项都清空。 */
    fun load(customYaml: String?) {
        val colors = customYaml?.let { text ->
            runCatching {
                val root = Yaml(configuration = YamlConfiguration(strictMode = false)).parseToYamlNode(text) as? YamlMap
                (root?.get<YamlMap>("keyboard"))?.get<YamlMap>("colors")
            }.getOrNull()
        }
        // 类型不对（比如写成列表、空值）时 kaml 的 get 会抛异常：当没写。
        fun read(key: String) = runCatching { colors?.get<YamlScalar>(key)?.content }.getOrNull()?.let(::parseRgb)
        light = read("ios_enter_action_color")
        dark = read("ios_enter_action_color_dark")
    }

    /** 6 位 RRGGBB（不透明）或 8 位 AARRGGBB；其他写法当没写。 */
    internal fun parseRgb(value: String): Color? {
        val hex = value.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
        if (hex.length != 6 && hex.length != 8) return null
        val argb = hex.toLongOrNull(16) ?: return null
        return Color(if (hex.length == 6) 0xFF000000 or argb else argb)
    }
}
