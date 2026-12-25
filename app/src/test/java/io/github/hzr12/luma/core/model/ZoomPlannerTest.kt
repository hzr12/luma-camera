package io.github.hzr12.luma.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoomPlannerTest {

    private val wide = LensInfo(
        id = "0",
        facing = 1,
        intrinsicZoom = 0.6f,
        focalLengthsMm = listOf(13f),
        maxDigitalZoom = 8f,
        aperture = 2.2f,
        lensModel = null,
        sensorMegapixels = null,
        isDefault = false,
    )
    private val main = LensInfo(
        id = "1",
        facing = 1,
        intrinsicZoom = 1.0f,
        focalLengthsMm = listOf(26f),
        maxDigitalZoom = 10f,
        aperture = 1.8f,
        lensModel = null,
        sensorMegapixels = null,
        isDefault = true,
    )
    private val tele = LensInfo(
        id = "2",
        facing = 1,
        intrinsicZoom = 3.0f,
        focalLengthsMm = listOf(78f),
        maxDigitalZoom = 8f,
        aperture = 2.8f,
        lensModel = null,
        sensorMegapixels = null,
        isDefault = false,
    )
    private val lenses = listOf(wide, main, tele)

    @Test
    fun `presets include lens intrinsics and digital steps within cap`() {
        val presets = ZoomPlanner.presets(lenses, main)
        assertTrue(0.6f in presets)
        assertTrue(1.0f in presets)
        assertTrue(3.0f in presets)
        assertTrue(2.0f in presets)
        assertTrue(5.0f in presets)
        assertTrue(presets.none { it > main.totalMaxZoom + 0.01f })
        assertEquals(presets.sorted(), presets)
    }

    @Test
    fun `tap lens intrinsic locks that lens at digital 1x`() {
        val (lens, digital) = ZoomPlanner.resolve(3.0f, lenses, main)
        assertEquals(tele.id, lens.id)
        assertEquals(1f, digital, 1e-4f)
    }

    @Test
    fun `tap beyond lens range falls back to digital crop on current lens`() {
        val (lens, digital) = ZoomPlanner.resolve(5.0f, lenses, main)
        assertEquals(main.id, lens.id)
        assertEquals(5f, digital, 1e-4f)
    }

    @Test
    fun `digital zoom clamps to sensor max`() {
        assertEquals(8f, ZoomPlanner.clampDigital(wide, 99f), 1e-4f)
        assertEquals(1f, ZoomPlanner.clampDigital(wide, 0.2f), 1e-4f)
    }
}
