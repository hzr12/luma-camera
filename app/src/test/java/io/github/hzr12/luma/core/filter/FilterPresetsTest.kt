package io.github.hzr12.luma.core.filter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterPresetsTest {

    @Test
    fun `has curated scene and mood filters`() {
        val ids = FilterPresets.all.map { it.id }
        assertTrue("landscape" in ids)
        assertTrue("portrait" in ids)
        assertTrue("bw" in ids)
        assertTrue(ids.size >= 10)
    }

    @Test
    fun `original matrix is identity-ish`() {
        val m = FilterPresets.byId("none").matrix
        assertEquals(20, m.size)
        assertEquals(1f, m[0], 1e-4f)
        assertEquals(1f, m[6], 1e-4f)
        assertEquals(1f, m[12], 1e-4f)
    }

    @Test
    fun `every preset has a color matrix`() {
        FilterPresets.all.forEach { assertNotNull(it.colorMatrix) }
    }
}
