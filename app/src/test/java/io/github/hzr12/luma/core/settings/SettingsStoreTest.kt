package io.github.hzr12.luma.core.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Pure JVM test of the settings store (SharedPreferences via Robolectric). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsStoreTest {

    @Test
    fun `defaults are sensible`() {
        val store = SettingsStore(RuntimeEnvironment.getApplication())
        assertTrue(store.gridLines)
        assertTrue(store.shutterSound)
        assertEquals("none", store.defaultFilterId)
        assertEquals(PhotoQuality.HIGH, store.quality)
        assertEquals(AspectChoice.AUTO, store.aspect)
    }

    @Test
    fun `values persist across instances`() {
        val app = RuntimeEnvironment.getApplication()
        val store = SettingsStore(app)
        store.gridLines = false
        store.shutterSound = false
        store.defaultFilterId = "landscape"
        store.quality = PhotoQuality.COMPACT
        store.aspect = AspectChoice.RATIO_16_9

        // New instance reads the same prefs.
        val reloaded = SettingsStore(app)
        assertEquals(false, reloaded.gridLines)
        assertEquals(false, reloaded.shutterSound)
        assertEquals("landscape", reloaded.defaultFilterId)
        assertEquals(PhotoQuality.COMPACT, reloaded.quality)
        assertEquals(AspectChoice.RATIO_16_9, reloaded.aspect)

        // read() reflects all of it
        val all = reloaded.read()
        assertEquals(AspectChoice.RATIO_16_9, all.aspect)
    }
}
