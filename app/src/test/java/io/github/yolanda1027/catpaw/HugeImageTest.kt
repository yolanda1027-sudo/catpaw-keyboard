package io.github.yolanda1027.catpaw

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.util.Base64
import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

/** 別人做的主題檔裡有尺寸超大的圖（檔案很小、畫面超大）：不能把記憶體吃光，要縮小或只留第一格 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-420dpi")
class HugeImageTest {
    private val ctx = RuntimeEnvironment.getApplication()

    /** 一張 4000×4000、單一顏色的 PNG（檔案很小） */
    private fun bigPng(): ByteArray {
        val b = Bitmap.createBitmap(4000, 4000, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
        return ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    }

    /** 畫面 5000×5000 的 GIF，裡面只有 1×1 的一格（檔案只有幾十個位元組） */
    private fun bigGif(): ByteArray = byteArrayOf(
        0x47, 0x49, 0x46, 0x38, 0x39, 0x61, // GIF89a
        0x88.toByte(), 0x13, 0x88.toByte(), 0x13, // 畫面 5000×5000
        0x80.toByte(), 0, 0, // 有 2 色的色盤
        0, 0, 0, 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(),
        0x2C, 0, 0, 0, 0, 1, 0, 1, 0, 0, // 一格 1×1
        0x02, 0x02, 0x44, 0x01, 0x00, // 圖的資料
        0x3B, // 結束
    )

    @Test fun themeStickerIsScaledDown() {
        val p = Prefs(ctx)
        val o = JSONObject().put("stickers", JSONObject().put("enter", Base64.encodeToString(bigPng(), Base64.NO_WRAP)))
        ThemeIO.apply(ctx, p, o)
        val f = Stickers.file(ctx, p, StickerSlot.ENTER)
        assertNotNull(f)
        val o2 = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f!!.path, o2)
        assertTrue("存起來的是 ${o2.outWidth}×${o2.outHeight}", maxOf(o2.outWidth, o2.outHeight) <= 384)
    }

    @Test fun hugeGifIsNotKeptAsIs() {
        val bytes = bigGif()
        assertFalse(Decals.fitsIn(bytes, Decals.FILL_MAX_PX))
        val name = Decals.storeBytes(ctx, bytes, keepGif = true)
        assertNotNull(name)
        assertFalse("尺寸超大的 GIF 不照原檔存：$name", name!!.endsWith(".gif"))
        // 正常大小的 GIF 一樣照原檔存（會動）
        val small = bytes.copyOf().also { it[6] = 100; it[7] = 0; it[8] = 100; it[9] = 0 }
        assertTrue(Decals.fitsIn(small, Decals.FILL_MAX_PX))
        assertTrue(Decals.storeBytes(ctx, small, keepGif = true)!!.endsWith(".gif"))
    }
}
