package io.github.hzr12.luma.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class LensFormatTest {
    @Test
    fun `zoom labels are clean real values`() {
        assertEquals("1×", LensInfo.formatZoom(1f))
        assertEquals("1.2×", LensInfo.formatZoom(1.2f))
        assertEquals("0.6×", LensInfo.formatZoom(0.6f))
        assertEquals("3×", LensInfo.formatZoom(3.0f))
    }
}
