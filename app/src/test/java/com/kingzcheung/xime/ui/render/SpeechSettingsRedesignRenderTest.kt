package com.kingzcheung.xime.ui.render

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.service.VoiceCorrections
import com.kingzcheung.xime.settings.InputLanguage
import com.kingzcheung.xime.settings.LanguagePreferences
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.speech.AsrModelManager
import com.kingzcheung.xime.speech.VoiceTextCorrectionApi
import com.kingzcheung.xime.ui.settings.SpeechToTextSettingsContent
import com.kingzcheung.xime.ui.settings.VoiceCorrectionEntry
import com.kingzcheung.xime.ui.settings.parseVoiceCorrectionEntries
import com.kingzcheung.xime.ui.settings.serializeVoiceCorrectionEntries
import com.kingzcheung.xime.ui.theme.XimeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SpeechSettingsRedesignRenderTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun voiceCorrectionTableRoundTripsWithEngineAndSupportsSpaces() {
        val raw = """
            南崩 难绷
            熊本大雪 熊本大学
            open ai -> OpenAI
            甲 -> A=B
            南崩 难绷啊
        """.trimIndent()
        val parsed = parseVoiceCorrectionEntries(raw)
        assertEquals(
            listOf(
                VoiceCorrectionEntry("熊本大雪", "熊本大学"),
                VoiceCorrectionEntry("open ai", "OpenAI"),
                VoiceCorrectionEntry("甲", "A=B"),
                VoiceCorrectionEntry("南崩", "难绷啊"),
            ),
            parsed,
        )
        val serialized = serializeVoiceCorrectionEntries(parsed)
        assertEquals(parsed, parseVoiceCorrectionEntries(serialized))
        val matcher = VoiceCorrections.of(serialized)
        assertEquals(4, matcher.size)
        assertEquals(
            "我在熊本大学用 OpenAI（A=B），真是难绷啊",
            matcher.apply("我在熊本大雪用 open ai（甲），真是南崩"),
        )
    }

    @Test
    @Config(qualifiers = "zh-rCN-w360dp-h880dp-xhdpi")
    fun narrowScreenSubPagesTableCorrectionsAndPunctuationPreviewWorkAndRender() {
        val ctx = rule.activity
        SettingsPreferences.setSttEnabled(ctx, true)
        SettingsPreferences.setSttUseLocal(ctx, true)
        SettingsPreferences.setSttOnlineCorrection(ctx, false)
        VoiceTextCorrectionApi.save(ctx, VoiceTextCorrectionApi.Config("https://api.openai.com/v1", "", "gpt-4o-mini"))
        SettingsPreferences.setSttAutoPunctuation(ctx, true)
        SettingsPreferences.setSttPauseSpace(ctx, true)
        SettingsPreferences.setSttArabicNumbers(ctx, true)
        SettingsPreferences.setSttCorrections(ctx, true)
        SettingsPreferences.setSttCorrectionsText(ctx, "熊本大雪 熊本大学\n塞伯朋克 赛博朋克")
        SettingsPreferences.getPrefsPublic(ctx).edit()
            .putStringSet(
                LanguagePreferences.KEY,
                setOf(InputLanguage.CHINESE.id, InputLanguage.ENGLISH.id, InputLanguage.JAPANESE.id),
            )
            .commit()
        AsrModelManager(ctx).setManualDictation(InputLanguage.CHINESE, "paraformer:sensevoice,xasr")

        var dark by mutableStateOf(true)
        rule.setContent {
            XimeTheme(darkTheme = dark) {
                Box(Modifier.fillMaxSize()) {
                    SpeechToTextSettingsContent(onBack = {})
                }
            }
        }

        // 1. 一级总览（360dp 深色）
        rule.onNodeWithText("语音转文本").assertIsDisplayed()
        rule.onNodeWithTag("speech-privacy-status").assertTextContains("仅在本机处理")
        rule.onNodeWithText("中文手动 · 其余自动").assertIsDisplayed()
        rule.onNodeWithText("已开启 · 2 条").assertIsDisplayed()
        saveScreenshot("speech-360dp-dark-overview.png")

        // 切浅色核验对比度
        dark = false
        rule.waitForIdle()
        saveScreenshot("speech-360dp-light-overview.png")
        dark = true
        rule.waitForIdle()

        // 2. 语音输入（模型对齐表格）
        rule.onNodeWithTag("speech-nav:model").performClick()
        rule.onNodeWithText("识别方案").assertIsDisplayed()
        rule.onNodeWithText("错字率").assertIsDisplayed()
        rule.onNodeWithText("耗时 / 秒").assertIsDisplayed()
        saveScreenshot("speech-360dp-dark-model.png")
        rule.onNodeWithTag("speech-subpage-back").performClick()

        // 2b. 录音转写（复听选择与折叠数据表）
        rule.onNodeWithTag("speech-nav:rec").performClick()
        rule.onNodeWithText("自动复听").assertIsDisplayed()
        rule.onNodeWithTag("speech-replay-comparison:file").performClick()
        rule.onNodeWithText("每秒语音耗时").assertIsDisplayed()
        saveScreenshot("speech-360dp-dark-rec.png")
        rule.onNodeWithTag("speech-subpage-back").performClick()

        // 3. 标点与空格（实时句子预览）
        rule.onNodeWithTag("speech-nav:pun").performClick()
        rule.onNodeWithTag("speech-punctuation-preview")
            .assertTextContains("明天开会，带2份资料。你能来吗？")
        saveScreenshot("speech-360dp-dark-punctuation.png")
        rule.onNodeWithTag("speech-auto-punctuation").performClick()
        rule.onNodeWithTag("speech-punctuation-preview")
            .assertTextContains("明天开会 带2份资料 你能来吗")
        rule.onNodeWithTag("speech-auto-punctuation").performClick()
        rule.onNodeWithTag("speech-subpage-back").performClick()

        // 4. 自定义纠错（条目表格增删改）
        rule.onNodeWithTag("speech-nav:dict").performClick()
        rule.onNodeWithText("识别错词").assertIsDisplayed()
        rule.onNodeWithText("正确写法").assertIsDisplayed()
        rule.onNodeWithText("熊本大雪").assertIsDisplayed()
        rule.onNodeWithText("熊本大学").assertIsDisplayed()

        // 添加一条新纠错
        rule.onNodeWithTag("speech-correction-input-wrong").performTextReplacement("南崩")
        rule.onNodeWithTag("speech-correction-input-right").performTextReplacement("难绷")
        rule.onNodeWithTag("speech-correction-add").performClick()
        rule.onNodeWithText("共 3 条").assertIsDisplayed()
        saveScreenshot("speech-360dp-dark-corrections-table.png")

        // 行内编辑第一条（刚添加的 南崩 -> 难绷）
        rule.onNodeWithTag("speech-correction-edit:0").performClick()
        rule.onNodeWithTag("speech-correction-edit-right").performTextReplacement("难绷啊")
        rule.onNodeWithTag("speech-correction-inline-save").performClick()
        rule.onNodeWithText("难绷啊").assertIsDisplayed()

        // 删除一条并核对底层持久化文本
        rule.onNodeWithTag("speech-correction-delete:2").performClick()
        rule.onNodeWithText("共 2 条").assertIsDisplayed()
        assertTrue("难绷啊" in SettingsPreferences.getSttCorrectionsText(ctx))
        rule.onNodeWithTag("speech-subpage-back").performClick()

        // 5. 在线服务（未配置时不展示密钥输入框）
        rule.onNodeWithTag("speech-nav:cloud").performClick()
        rule.onNodeWithText("在线文本校正").assertIsDisplayed()
        rule.onNodeWithText("在线语音识别").assertIsDisplayed()
        saveScreenshot("speech-360dp-dark-cloud-hub.png")
        rule.onNodeWithTag("speech-cloud:txt").performClick()
        assertEquals(0, rule.onAllNodesWithTag("speech-correction-api-key").fetchSemanticsNodes().size)
        rule.onNodeWithTag("speech-correction-open-config").assertIsDisplayed()
        saveScreenshot("speech-360dp-dark-cloud-txt-closed.png")
        rule.onNodeWithTag("speech-correction-open-config").performClick()
        rule.onNodeWithTag("speech-correction-api-key").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "zh-rCN-w600dp-h920dp-xhdpi")
    fun mediumScreenRendersCleanSinglePane() {
        val ctx = rule.activity
        SettingsPreferences.setSttEnabled(ctx, true)
        rule.setContent {
            XimeTheme(darkTheme = true) {
                Box(Modifier.fillMaxSize()) {
                    SpeechToTextSettingsContent(onBack = {})
                }
            }
        }
        rule.onNodeWithText("语音转文本").assertIsDisplayed()
        saveScreenshot("speech-600dp-dark-overview.png")
    }

    @Test
    @Config(qualifiers = "zh-rCN-w900dp-h860dp-xhdpi")
    fun wideTabletRendersTwoPaneMasterDetailSplit() {
        val ctx = rule.activity
        SettingsPreferences.setSttEnabled(ctx, true)
        SettingsPreferences.setSttCorrections(ctx, true)
        SettingsPreferences.setSttCorrectionsText(ctx, "熊本大雪 熊本大学\n塞伯朋克 赛博朋克")
        SettingsPreferences.getPrefsPublic(ctx).edit()
            .putStringSet(
                LanguagePreferences.KEY,
                setOf(InputLanguage.CHINESE.id, InputLanguage.ENGLISH.id, InputLanguage.JAPANESE.id),
            )
            .commit()

        rule.setContent {
            XimeTheme(darkTheme = true) {
                Box(Modifier.fillMaxSize()) {
                    SpeechToTextSettingsContent(onBack = {})
                }
            }
        }

        // 左栏总览与右栏「语音输入」模型表同时可见
        rule.onNodeWithText("语音转文本").assertIsDisplayed()
        rule.onNodeWithText("识别方案").assertIsDisplayed()
        saveScreenshot("speech-900dp-dark-twopane-model.png")

        // 点左栏「自定义纠错」，右栏切换为纠错表格且左栏仍可见
        rule.onNodeWithTag("speech-nav:dict").performClick()
        rule.onNodeWithText("语音转文本").assertIsDisplayed()
        rule.onNodeWithText("识别错词").assertIsDisplayed()
        rule.onNodeWithText("熊本大学").assertIsDisplayed()
        saveScreenshot("speech-900dp-dark-twopane-dict.png")

        // A/B/C 顺序回归：添加一条顶到首位（此时 A=南崩, B=熊本大雪, C=塞伯朋克），
        // 编辑 B 期间删除 A，随后保存 B -> 熊本大学城，验证 C（塞伯朋克 -> 赛博朋克）完整保留且左栏条数实时同步
        rule.onNodeWithTag("speech-correction-input-wrong").performTextReplacement("南崩")
        rule.onNodeWithTag("speech-correction-input-right").performTextReplacement("难绷")
        rule.onNodeWithTag("speech-correction-add").performClick()
        rule.onNodeWithText("已开启 · 3 条").assertIsDisplayed()

        rule.onNodeWithTag("speech-correction-edit:1").performClick()
        rule.onNodeWithTag("speech-correction-edit-right").performTextReplacement("熊本大学城")
        rule.onNodeWithTag("speech-correction-delete:0").performClick()
        rule.onNodeWithText("已开启 · 2 条").assertIsDisplayed()
        rule.onNodeWithTag("speech-correction-inline-save").performClick()

        val savedEntries = parseVoiceCorrectionEntries(SettingsPreferences.getSttCorrectionsText(ctx))
        assertEquals(
            listOf(
                VoiceCorrectionEntry("熊本大雪", "熊本大学城"),
                VoiceCorrectionEntry("塞伯朋克", "赛博朋克"),
            ),
            savedEntries,
        )
    }

    private fun saveScreenshot(fileName: String) {
        val outDir = System.getenv("CYIME_RENDER_OUT") ?: return
        File(outDir).mkdirs()
        rule.waitForIdle()
        rule.runOnIdle {
            val view = rule.activity.window.decorView
            if (view.width > 0 && view.height > 0) {
                val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(bitmap))
                File(outDir, fileName).outputStream().use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }
        }
    }
}
