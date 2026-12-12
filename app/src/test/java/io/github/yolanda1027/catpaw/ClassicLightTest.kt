package io.github.yolanda1027.catpaw

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 經典淺色：經典深色的淺色版；古書系列改名 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-420dpi")
class ClassicLightTest {
    private val ctx = RuntimeEnvironment.getApplication()

    @Test fun listedAndNamed() {
        assertEquals("經典淺色", ThemeStore.builtInTitle("classic_light"))
        // 排在經典深色後面
        val ids = ThemeStore.BUILT_IN.map { it.first }
        assertEquals(ids.indexOf("classic") + 1, ids.indexOf("classic_light"))
        // 古書系列
        assertEquals(listOf("古書・朱紅 📕", "古書・墨綠 📗", "古書・靛藍 📘", "古書・琥珀 📙"), MagicTheme.PALETTES.map { it.title })
    }

    @Test fun lightColors() {
        val light = Themes.byName("classic_light", 2.625f)
        val dark = Themes.byName("classic", 2.625f)
        assertTrue(light is ClassicTheme && dark is ClassicTheme)
        fun lum(c: Int) = 0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)
        assertTrue("淺色底", lum(light.bg) > 200)
        assertTrue("深色字", lum(light.text) < 80)
        assertTrue("經典深色不變", lum(dark.bg) < 60)
    }

    @Test fun renderBoth() {
        File("build/renders").mkdirs()
        for (t in listOf("classic_light", "classic")) {
            val p = Prefs(ctx)
            p.theme = t
            val kv = CatKeyboardView(ctx, p, Haptics(ctx))
            kv.candidates = listOf("貓爪", "毛", "貓", "帽子", "冒")
            kv.quickItems = listOf("，", "。", "？", "！")
            kv.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED)
            kv.layout(0, 0, 1080, kv.measuredHeight)
            val bmp = Bitmap.createBitmap(1080, kv.measuredHeight, Bitmap.Config.ARGB_8888)
            kv.draw(Canvas(bmp))
            File("build/renders/theme-$t.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
