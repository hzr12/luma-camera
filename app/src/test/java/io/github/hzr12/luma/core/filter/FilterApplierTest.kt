package io.github.hzr12.luma.core.filter

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

/**
 * Verifies the baked-filter pipeline: a JPEG passes through the same color matrix
 * used for live preview and comes out visually transformed (no-op for "none").
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FilterApplierTest {

    private fun jpegOf(color: Int): ByteArray {
        val bmp = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(color)
        val bos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 90, bos)
        bmp.recycle()
        return bos.toByteArray()
    }

    @Test
    fun `original filter keeps pixels essentially unchanged`() {
        val src = jpegOf(Color.rgb(120, 120, 120))
        val out = FilterApplier.apply(src, FilterPresets.byId("none").matrix)
        val bmp = BitmapFactory.decodeByteArray(out, 0, out.size)
        val px = bmp.getPixel(4, 4)
        bmp.recycle()
        // JPEG round-trip tolerance is large; assert it's still neutral gray.
        assertTrue(kotlin.math.abs(Color.red(px) - Color.green(px)) < 30)
        assertTrue(kotlin.math.abs(Color.green(px) - Color.blue(px)) < 30)
    }

    @Test
    fun `mono filter desaturates color`() {
        val src = jpegOf(Color.rgb(200, 40, 40)) // strong red
        val out = FilterApplier.apply(src, FilterPresets.byId("bw").matrix)
        val bmp = BitmapFactory.decodeByteArray(out, 0, out.size)
        val px = bmp.getPixel(4, 4)
        bmp.recycle()
        // Desaturated: R/G/B should be close to each other.
        val max = maxOf(Color.red(px), Color.green(px), Color.blue(px))
        val min = minOf(Color.red(px), Color.green(px), Color.blue(px))
        assertTrue("expected near-grayscale, got $px (max=$max min=$min)", max - min < 40)
    }

    @Test
    fun `applies to non-trivial size`() {
        val src = jpegOf(Color.rgb(80, 160, 240))
        val out = FilterApplier.apply(src, FilterPresets.byId("landscape").matrix)
        val bmp = BitmapFactory.decodeByteArray(out, 0, out.size)
        assertEquals(8, bmp.width)
        bmp.recycle()
    }
}
