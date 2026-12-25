package io.github.hzr12.luma.core.exif

import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

/** Additional EXIF tags Luma writes on top of the HAL-provided ones. */
data class CaptureExif(
    val make: String?,
    val model: String?,
    val lensModel: String?,
    val focalLengthMm: Float?,
    val aperture: Float?,
    val focal35: Float?,
    val software: String,
    val filterNameZh: String,
    val lensLabel: String,
    val digitalZoom: Float,
    val rotationDegrees: Int,
)

object ExifMetadata {

    fun write(file: File, extra: CaptureExif) {
        val ex = ExifInterface(file)
        // Ensure a writable EXIF segment exists before setting attributes.
        try {
            ex.saveAttributes()
        } catch (e: Exception) {
            // ignore - setAttribute below will handle missing segment
        }
        extra.make?.takeIf { it.isNotBlank() }?.let { ex.setAttribute(ExifInterface.TAG_MAKE, it) }
        extra.model?.takeIf { it.isNotBlank() }?.let { ex.setAttribute(ExifInterface.TAG_MODEL, it) }
        extra.lensModel?.takeIf { it.isNotBlank() }?.let { ex.setAttribute(ExifInterface.TAG_LENS_MODEL, it) }
        extra.focalLengthMm?.let { focal ->
            // FOCAL_LENGTH is stored as a RATIONAL; write an explicit fraction.
            val num = (focal * 100).roundToInt()
            ex.setAttribute(ExifInterface.TAG_FOCAL_LENGTH, "$num/100")
        }
        extra.aperture?.let { ex.setAttribute(ExifInterface.TAG_F_NUMBER, it.toString()) }
        extra.focal35?.let { ex.setAttribute(ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM, it.roundToInt().toString()) }
        ex.setAttribute(ExifInterface.TAG_SOFTWARE, extra.software)
        ex.setAttribute(
            ExifInterface.TAG_USER_COMMENT,
            "ASCII\u0000\u0000\u0000Luma Filter=${extra.filterNameZh} Lens=${extra.lensLabel} DigitalZoom=${"%.2f".format(Locale.US, extra.digitalZoom)}x",
        )
        val orientation = when (extra.rotationDegrees) {
            90 -> ExifInterface.ORIENTATION_ROTATE_90
            180 -> ExifInterface.ORIENTATION_ROTATE_180
            270 -> ExifInterface.ORIENTATION_ROTATE_270
            else -> ExifInterface.ORIENTATION_NORMAL
        }
        ex.setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
        ex.saveAttributes()
    }
}
