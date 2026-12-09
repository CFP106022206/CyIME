package com.kingzcheung.xime.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** fork：九键依序标调，按候选读音筛（不改顺序）。 */
class ForkT9ToneFilterTest {
    private val table = mapOf(
        '是' to "shì", '事' to "shì", '时' to "shí", '時' to "shí", '实' to "shí", '世' to "shì", '使' to "shǐ",
        '好' to "hǎo/hāo/hào", '行' to "xíng/háng", '欢' to "huan/huān", '喜' to "xǐ", '们' to "men",
        '一' to "yī", '個' to "gè/gě", '不' to "bù",
    ).mapKeys { it.key.code }
    private val lookup: (Int) -> String? = { table[it] }

    private fun ok(text: String, comment: String, vararg tones: Int) =
        ForkT9ToneFilter.matches(text, comment, tones.toList(), lookup)

    @Test fun eachToneMarksTheNextCharacter() {
        assertTrue(ok("事实", "shi shi", 4, 2))
        assertFalse(ok("时事", "shi shi", 4, 2))
        assertFalse("第二个字不对", ok("事事", "shi shi", 4, 2))
    }

    @Test fun shorterCandidatesCompareOnlyTheirOwnCharacters() {
        assertTrue(ok("事", "shi", 4, 2))
        assertFalse(ok("时", "shi", 4, 2))
        assertTrue("没标调的字不管", ok("事实", "shi shi", 4))
    }

    @Test fun noTonesKeepsEverything() {
        assertTrue(ok("任何", "ren he"))
    }

    @Test fun readingFollowsTheSpelling() {
        assertTrue(ok("行", "hang", 2))
        assertTrue("同拼法几个调都算", ok("好", "hao", 4))
        assertTrue(ok("好", "hao", 3))
        assertFalse(ok("好", "hao", 2))
    }

    @Test fun neutralToneAndTraditionalCharacters() {
        assertTrue(ok("喜欢", "xi huan", 3, 5))
        assertTrue(ok("喜欢", "xi'huan", 3, 1))
        assertTrue(ok("们", "men", 5))
        assertFalse(ok("们", "men", 2))
        assertTrue("繁体字照样查", ok("時", "shi", 2))
    }

    @Test fun yiAndBuAcceptTheirSandhiTones() {
        assertTrue(ok("一個", "yi ge", 2, 4))
        assertTrue(ok("一", "yi", 4))
        assertTrue(ok("不", "bu", 2))
        assertFalse(ok("不", "bu", 3))
    }

    @Test fun unknownOrNonHanCharactersDoNotMatch() {
        assertFalse("表里没有的字", ok("龘", "da", 2))
        assertFalse("短语 OK", ok("OK", "", 1))
    }

    @Test fun commentWithMarksFallsBackToAllReadings() {
        assertTrue(ok("行", "〔纠〕hang", 2))
        assertTrue("对不上字数也按全部读音", ok("好", "hao ma", 4))
    }

    @Test fun syllablesParsing() {
        assertEquals(listOf("lv", "xing"), ForkT9ToneFilter.syllables("lü xing"))
        assertEquals(listOf("bei", "jing"), ForkT9ToneFilter.syllables("bei'jing"))
        assertNull(ForkT9ToneFilter.syllables("〔纠〕bei"))
        assertNull(ForkT9ToneFilter.syllables(""))
    }

    @Test fun labelShowsMarksAndOpenState() {
        assertEquals("", ForkT9ToneFilter.label(emptyList(), false))
        assertEquals("声 _", ForkT9ToneFilter.label(emptyList(), true))
        assertEquals("声 ˋˊ·_", ForkT9ToneFilter.label(listOf(4, 2, 5), true))
        assertEquals("声 ˇ", ForkT9ToneFilter.label(listOf(3), false))
    }
}
