package io.github.yolanda1027.catpaw

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

/** 注音鍵長按：預設停在注音本身（ㄉ、˙、ㄞ…）；ㄦ 也有長按選單 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-420dpi")
class ZhuyinLongPressTest {
    private val ctx = RuntimeEnvironment.getApplication()
    private val typed = ArrayList<String>()

    private fun board() = CatKeyboardView(ctx, Prefs(ctx), Haptics(ctx)).apply {
        listener = object : TestListener() { override fun onKey(key: Key, longPress: Boolean) { typed += key.text } }
        measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED)
        layout(0, 0, 1080, measuredHeight)
    }

    /** 長按那顆鍵，手指往左移 dx 再放開 */
    private fun longPress(kv: CatKeyboardView, label: String, dx: Float = 0f) {
        val r = kv.keyRectOf(Layouts.ZHUYIN.flatten().first { it.label == label })!!
        val x = r.centerX(); val y = r.centerY() + kv.floatH
        val t = SystemClock.uptimeMillis()
        kv.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0))
        ShadowLooper.idleMainLooper(800, TimeUnit.MILLISECONDS)
        if (dx != 0f) {
            for (i in 1..5) kv.dispatchTouchEvent(MotionEvent.obtain(t, t + 800 + i * 16L, MotionEvent.ACTION_MOVE, x - dx * i / 5, y, 0))
        }
        kv.dispatchTouchEvent(MotionEvent.obtain(t, t + 900, MotionEvent.ACTION_UP, x - dx, y, 0))
        ShadowLooper.idleMainLooper()
    }

    @Test fun defaultIsTheKeyItself() {
        val kv = board()
        for (label in listOf("ㄉ", "˙", "ㄞ", "ㄅ", "ㄝ")) {
            typed.clear()
            longPress(kv, label)
            assertEquals("長按 $label 放開", listOf(label), typed)
        }
    }

    @Test fun slideLeftForDigit() {
        val kv = board()
        typed.clear()
        longPress(kv, "ㄉ", dx = 130f)
        assertEquals(listOf("2"), typed)
    }

    @Test fun erHasPopupToo() {
        val kv = board()
        typed.clear()
        longPress(kv, "ㄦ")
        assertEquals(listOf("ㄦ"), typed)
    }
}
