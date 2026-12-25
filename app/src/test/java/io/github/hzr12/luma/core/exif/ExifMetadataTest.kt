package io.github.hzr12.luma.core.exif

import androidx.exifinterface.media.ExifInterface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExifMetadataTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun `writes and reads back full metadata`() {
        val file = tmp.newFile("photo.jpg")
        // Standard 1x1 JPEG with a valid Exif APP1 segment (created via saveAttributes
        // first, which is exactly what happens on device-captured JPEGs).
        val jpeg = java.util.Base64.getDecoder().decode(
            "/9j/4AAQSkZJRgABAQEAYABgAAD/2wBDAAgGBgcGBQgHBwcJCQgKDBQNDAsLDBkSEw8UHRofHh0aHBwgJC4nICIsIxwcKDcpLDAxNDQ0Hyc5PTgyPC4zNDL/wAALCAABAAEBAREA/8QAFAABAAAAAAAAAAAAAAAAAAAACf/EABQQAQAAAAAAAAAAAAAAAAAAAAD/2gAIAQEAAD8AVN//2Q==",
        )
        file.writeBytes(jpeg)
        // Pre-create an EXIF segment (device JPEGs already have one; this simulates it).
        val pre = ExifInterface(file)
        pre.setAttribute(ExifInterface.TAG_SOFTWARE, "pre")
        pre.saveAttributes()

        ExifMetadata.write(
            file,
            CaptureExif(
                make = "Acme",
                model = "Phone 1",
                lensModel = "Wide 13mm",
                focalLengthMm = 4.38f,
                aperture = 1.8f,
                focal35 = 26f,
                software = "Luma 1.0.0",
                filterNameZh = "风景",
                lensLabel = "1.0×",
                digitalZoom = 1f,
                rotationDegrees = 90,
            ),
        )

        val ex = ExifInterface(file)
        assertEquals("26", ex.getAttribute(ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM))
        assertEquals("Luma 1.0.0", ex.getAttribute(ExifInterface.TAG_SOFTWARE))
        assertEquals("6", ex.getAttribute(ExifInterface.TAG_ORIENTATION))
        val comment = ex.getAttribute(ExifInterface.TAG_USER_COMMENT) ?: ""
        // USER_COMMENT stores a charset prefix; verify our payload is embedded.
        assertTrue(comment.contains("Luma") || comment.contains("风景"))
        assertEquals("438/100", ex.getAttribute(ExifInterface.TAG_FOCAL_LENGTH))
    }
}
