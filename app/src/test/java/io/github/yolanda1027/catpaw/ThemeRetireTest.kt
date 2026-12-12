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

/** 「貓爪肉球」不再是內建主題：沒用過的直接消失；正在用、改過的變成「我的主題」留著 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-420dpi")
class ThemeRetireTest {
    private val ctx = RuntimeEnvironment.getApplication()

    @Test fun notInBuiltInList() {
        assertFalse(ThemeStore.isBuiltIn("catpaw"))
        assertFalse(ThemeStore.list(ctx, Prefs(ctx)).any { it.name == "貓爪肉球" })
        assertEquals(14, ThemeStore.BUILT_IN.size) // 拿掉貓爪肉球、加了經典淺色
    }

    @Test fun unusedJustDisappears() {
        val p = Prefs(ctx)
        val before = ThemeStore.list(ctx, p).size
        ThemeStore.retireBuiltIn(ctx, p, "catpaw", "貓爪肉球")
        assertEquals(before, ThemeStore.list(ctx, p).size)
    }

    @Test fun activeOneIsKeptAsMyTheme() {
        val p = Prefs(ctx)
        // 以前正在用「貓爪肉球」，還調過按鍵高度
        p.theme = "catpaw"
        p.keyHeightDp = 50
        p.sp.edit().putString("active_theme", "catpaw").commit()
        ThemeStore.retireBuiltIn(ctx, p, "catpaw", "貓爪肉球")
        val id = ThemeStore.activeId(p)
        assertTrue("變成我的主題：$id", id.startsWith("u_"))
        assertEquals("貓爪肉球", ThemeStore.nameOf(ctx, id))
        assertTrue(ThemeStore.list(ctx, p).any { it.id == id })
        // 樣子沒變：還是貓爪肉球的畫法、按鍵高度一樣
        assertEquals("catpaw", p.theme)
        assertEquals(50, p.keyHeightDp)
        assertTrue(Themes.byName("catpaw", 2.625f, p) is CatPawTheme)
    }

    @Test fun modifiedOneIsKeptAsMyTheme() {
        val p = Prefs(ctx)
        // 改過、存起來了，但現在沒在用
        ThemeStore.write(ctx, "catpaw", JSONObject().put("theme", "catpaw").put("key_height_dp", 55))
        ThemeStore.retireBuiltIn(ctx, p, "catpaw", "貓爪肉球")
        val mine = ThemeStore.list(ctx, p).filter { it.name == "貓爪肉球" }
        assertEquals(1, mine.size)
        assertEquals(55, ThemeStore.load(ctx, p, mine[0].id).optInt("key_height_dp"))
    }
}
