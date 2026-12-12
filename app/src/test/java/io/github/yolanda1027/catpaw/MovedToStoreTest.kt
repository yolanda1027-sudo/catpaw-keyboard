package io.github.yolanda1027.catpaw

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** v0.69：內建只留經典深色、經典淺色（＋自訂配色），其他搬到主題下載區 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-420dpi")
class MovedToStoreTest {
    private val ctx = RuntimeEnvironment.getApplication()

    @Test fun freshInstallHasOnlyClassics() {
        val p = Prefs(ctx)
        ThemeStore.migrate(ctx, p)
        assertEquals(listOf("經典深色", "經典淺色", "自訂配色"), ThemeStore.list(ctx, p).map { it.name })
        for ((id, _) in ThemeStore.MOVED_TO_STORE) assertFalse(id, ThemeStore.isBuiltIn(id))
    }

    @Test fun upgradeKeepsActiveAndModified() {
        val p = Prefs(ctx)
        p.sp.edit().putInt("theme_store", 3).putString("active_theme", "magic_yellow").putString("theme", "magic_yellow").commit()
        p.keyHeightDp = 50
        // 改過、沒在用的馬卡龍・薄荷綠
        ThemeStore.write(ctx, "macaron_mint", JSONObject().put("theme", "macaron_mint").put("key_height_dp", 55))
        ThemeStore.migrate(ctx, p)
        assertEquals(4, p.sp.getInt("theme_store", 0))
        val active = ThemeStore.activeId(p)
        assertTrue(active.startsWith("u_"))
        assertEquals("古書・琥珀 📙", ThemeStore.nameOf(ctx, active))
        assertEquals("magic_yellow", p.theme)
        assertEquals(50, p.keyHeightDp)
        val names = ThemeStore.list(ctx, p).map { it.name }
        assertTrue(names.toString(), "馬卡龍・薄荷綠 🌿" in names)
        assertFalse(names.toString(), "粉紅縫線" in names) // 沒用過的直接消失
    }

    /** 下載區的主題檔：每個搬走的主題都有一份，匯入後畫法一樣 */
    @Test fun storeFilesImport() {
        val dir = listOf(File("../store/themes"), File("store/themes")).first { it.isDirectory }
        val files = dir.listFiles { f -> f.name.endsWith(".json") }!!.map { JSONObject(it.readText()) }
        assertEquals(ThemeStore.MOVED_TO_STORE.map { it.first }.toSet(), files.map { it.getString("theme") }.toSet())
        for (o in files) {
            assertEquals(ThemeIO.FORMAT, o.getString("format"))
            assertFalse("不要動到使用者的快捷列", o.has("quickBar"))
            assertEquals(ThemeStore.MOVED_TO_STORE.first { it.first == o.getString("theme") }.second, o.getString("name"))
        }
        val p = Prefs(ctx)
        ThemeIO.apply(ctx, p, files.first { it.getString("theme") == "stitch" })
        assertEquals("stitch", p.theme)
        assertTrue(Themes.byName(p.theme, 2.625f, p) is StitchTheme)
    }
}
