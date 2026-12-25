package io.github.hzr12.luma.core.filter

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream

/**
 * Bakes a filter matrix into JPEG bytes. Runs off the main thread (see CameraSession).
 * Keeps original EXIF in the re-encoded stream minimal; EXIF is re-written afterwards
 * by [io.github.hzr12.luma.core.exif.ExifMetadata].
 */
object FilterApplier {

    fun apply(jpegBytes: ByteArray, matrix: FloatArray): ByteArray {
        val src = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
            ?: return jpegBytes
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        canvas.drawBitmap(src, 0f, 0f, paint)
        src.recycle()
        val bos = ByteArrayOutputStream()
        out.compress(Bitmap.CompressFormat.JPEG, 95, bos)
        out.recycle()
        return bos.toByteArray()
    }
}
