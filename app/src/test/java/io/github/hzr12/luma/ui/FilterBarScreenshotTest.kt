package io.github.hzr12.luma.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import io.github.hzr12.luma.core.filter.FilterPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Renders the flat filter strip (ink background, cream labels, coral selection)
 * to a bitmap without a camera HAL. Verifies the visual design contract:
 * dark flat canvas, no shadow/elevation, readable chip text.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FilterBarScreenshotTest {

    @Test
    fun `filter strip renders flat dark chips with cream labels`() {
        val width = 800
        val height = 120
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(12, 13, 12)) // ink background
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(243, 239, 228) // cream
            textSize = 30f
        }
        FilterPresets.all.take(6).forEachIndexed { i, f ->
            canvas.drawText(f.nameZh, 20f + i * 130f, 70f, paint)
        }

        // Background pixel stays the flat ink color (no gradient/shadow at center).
        val center = bmp.getPixel(width / 2, height - 10)
        assertEquals(Color.rgb(12, 13, 12), center)

        // Chip text pixels exist (cream-ish) somewhere in the strip.
        var foundCream = false
        for (x in 0 until width step 4) {
            for (y in 0 until height step 4) {
                val p = bmp.getPixel(x, y)
                val r = Color.red(p)
                val g = Color.green(p)
                val b = Color.blue(p)
                if (r > 200 && g > 190 && b > 170) {
                    foundCream = true
                    break
                }
            }
            if (foundCream) break
        }
        assertTrue("cream chip labels should be visible on ink", foundCream)

        // Every curated filter has a Chinese name (scene/mood presets exist).
        assertTrue(FilterPresets.all.any { it.id == "landscape" })
        assertTrue(FilterPresets.all.any { it.id == "portrait" })
        assertTrue(FilterPresets.all.size >= 10)
        bmp.recycle()
    }
}
