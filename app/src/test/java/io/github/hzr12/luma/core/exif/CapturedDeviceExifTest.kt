package io.github.hzr12.luma.core.exif

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Validates ExifReader against a real photo captured on the Android emulator
 * by the app (baked filter + HAL EXIF + Luma tags). Ensures the production
 * pipeline produces a file whose metadata the details screen can read.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CapturedDeviceExifTest {

    private val resource: File
        get() = File(javaClass.classLoader!!.getResource("captured-device.jpg")!!.toURI())

    @Test
    fun `device-captured file exposes software and lens tags`() {
        val rows = ExifReader.read(resource)
        assertTrue(rows.any { it.label == "软件" })
        assertTrue(rows.any { it.label == "设备" })
        assertTrue(rows.any { it.label == "文件大小" })
    }

    @Test
    fun `device-captured file round-trips through our writer`() {
        val tmp = java.nio.file.Files.createTempFile("luma-exif", ".jpg").toFile()
        tmp.writeBytes(resource.readBytes())
        val before = ExifReader.read(tmp)
        ExifMetadata.write(
            tmp,
            CaptureExif(
                make = "Emulator",
                model = "Android 15",
                lensModel = null,
                focalLengthMm = null,
                aperture = null,
                focal35 = null,
                software = "Luma 1.0.0",
                filterNameZh = "风景",
                lensLabel = "1.0×",
                digitalZoom = 1f,
                rotationDegrees = 0,
            ),
        )
        val after = ExifReader.read(tmp)
        assertTrue(after.any { it.label == "软件" && it.value.contains("Luma 1.0.0") })
        tmp.delete()
        // sanity: original still parseable
        assertTrue(before.isNotEmpty())
    }
}
