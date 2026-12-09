package io.github.yolanda1027.catpaw.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File

/** 長按選字 → 移除選字記憶：誤按學到的詞可以刪掉，排序回到原本的樣子 */
class ForgetMemoryTest {
    companion object {
        lateinit var dict: ZhuyinDict

        @BeforeClass
        @JvmStatic
        fun load() {
            val boosts = ZhuyinDict.parseBoosts(File("src/main/assets/boost.txt").readText())
            dict = File("src/main/assets/zhuyin.dict").inputStream().use { ZhuyinDict.load(it, boosts) }
        }
    }

    private fun ZhuyinEngine.type(keys: String): ZhuyinEngine {
        for (c in keys) {
            when {
                c == ' ' -> typeTone("")
                Bpmf.isTone(c) -> typeTone(c.toString())
                else -> typeSymbol(c)
            }
        }
        return this
    }

    @Test fun misPickedWordCanBeForgotten() {
        val file = File.createTempFile("user", ".txt").apply { delete() }
        val e = ZhuyinEngine(dict, UserScores(file))
        // 原本的樣子
        val before = e.type("ㄙㄞˋㄉㄜ˙").candidates().map { it.text }
        e.clear()
        val singlesBefore = e.type("ㄙㄞˋ").candidates().map { it.text }
        e.clear()
        // 誤按：先挑一個排在後面的字，再挑「的」 → 學成一個詞
        val odd = singlesBefore[3]
        e.type("ㄙㄞˋㄉㄜ˙")
        e.select(e.candidates().first { it.text == odd && it.length == 1 })
        e.select(e.candidates().first { it.text == "的" })
        val word = odd + "的"
        val learned = e.type("ㄙㄞˋㄉㄜ˙").candidates()
        assertEquals(word, learned[0].text)
        assertTrue(e.hasMemory(learned[0]))
        // 沒記憶的選項：不能刪
        assertFalse(e.hasMemory(learned.first { it.text == singlesBefore[1] }))
        // 刪掉
        assertTrue(e.forget(learned[0]))
        e.clear()
        val after = e.type("ㄙㄞˋㄉㄜ˙").candidates().map { it.text }
        assertNotEquals(word, after[0])
        assertEquals(before.take(5), after.take(5))
        e.clear()
        // 單字的排序也回到原本（那個字的加分一起拿掉）
        assertEquals(singlesBefore.take(5), e.type("ㄙㄞˋ").candidates().map { it.text }.take(5))
        e.clear()
        // 存檔也刪掉了：重新開也不會回來
        val e2 = ZhuyinEngine(dict, UserScores(file))
        assertEquals(before.take(5), e2.type("ㄙㄞˋㄉㄜ˙").candidates().map { it.text }.take(5))
        file.delete()
    }

    /**
     * 使用者回報的情況：學過「恖得」「賽德」，「淂」也被選過。
     * 刪掉「賽德」之後，第一個要是學過的「恖得」，不能是用有記憶的單字臨時拼出來的「恖淂」。
     */
    @Test fun learnedWordComesBackFirst() {
        val e = ZhuyinEngine(dict, UserScores(null))
        fun learn(first: String, second: String) {
            e.clear(); e.type("ㄙㄞㄉㄜ")
            e.select(e.candidates().first { it.text == first && it.length == 1 })
            e.select(e.candidates().first { it.text == second && it.length == 1 })
            e.clear()
        }
        fun cands(): List<String> { e.clear(); return e.type("ㄙㄞㄉㄜ").candidates().map { it.text }.also { e.clear() } }
        learn("恖", "得")
        // 「淂」也被選過一次
        e.clear(); e.type("ㄉㄜ"); e.select(e.candidates().first { it.text == "淂" }); e.clear()
        learn("賽", "德")
        // 最近學的「賽德」排第一，「恖得」緊接在後
        assertEquals(listOf("賽德", "恖得"), cands().take(2))
        e.clear(); e.type("ㄙㄞㄉㄜ")
        assertTrue(e.forget(e.candidates().first()))
        e.clear()
        // 刪掉之後：學過的「恖得」補上第一個；直接按空白送出也是它
        assertEquals("恖得", cands().first())
        assertEquals("恖得", e.type("ㄙㄞㄉㄜ").commitAll())
    }

    /**
     * 使用者回報：「比」「入」各自有記憶，打 ㄅㄧㄖ 第一個是臨時拼出來的「比入」；
     * 選了「比如」之後，再打一次「比如」要排第一（最後選的優先）。
     */
    @Test fun lastPickedComesFirst() {
        val us = UserScores(null)
        val e = ZhuyinEngine(dict, us)
        // 「比」「入」選過很多次（記憶很強）
        fun boost(keys: String, w: String) {
            e.clear(); e.type(keys)
            us.pick(e.candidates().first { it.text == w && it.length == 1 }.entries[0], 0f)
            e.clear()
        }
        fun cands(): List<String> { e.clear(); return e.type("ㄅㄧㄖ").candidates().map { it.text }.also { e.clear() } }
        boost("ㄅㄧˇ", "比")
        boost("ㄖㄨˋ", "入")
        assertEquals("比入", cands().first())
        assertEquals("比如", cands()[1])
        // 選「比如」
        e.clear(); e.type("ㄅㄧㄖ"); e.select(e.candidates().first { it.text == "比如" }); e.clear()
        assertEquals("比如", cands().first())
        assertEquals("比如", e.type("ㄅㄧㄖ").commitAll())
        // 再選回「比入」：換它第一
        e.clear(); e.type("ㄅㄧㄖ"); e.select(e.candidates().first { it.text == "比入" }); e.clear()
        assertEquals("比入", cands().first())
    }
}
