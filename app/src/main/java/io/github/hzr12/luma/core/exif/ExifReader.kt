package io.github.hzr12.luma.core.exif

import android.content.Context
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.InputStream
import kotlin.math.roundToInt

data class ExifRow(val label: String, val value: String)

/** Reads EXIF from a captured file or content Uri and formats it for the details screen. */
object ExifReader {

    fun read(file: File): List<ExifRow> =
        try {
            read(ExifInterface(file), file.length())
        } catch (e: Exception) {
            emptyList()
        }

    fun read(context: Context, uri: Uri): List<ExifRow> {
        val stream = try {
            context.contentResolver.openInputStream(uri)
        } catch (e: Exception) {
            null
        } ?: return emptyList()
        return stream.use { input ->
            try {
                read(ExifInterface(input), querySize(context, uri))
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    private fun querySize(context: Context, uri: Uri): Long =
        try {
            context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.SIZE), null, null, null)
                ?.use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else 0L } ?: 0L
        } catch (e: Exception) {
            0L
        }

    private fun read(ex: ExifInterface, size: Long): List<ExifRow> {
        val rows = mutableListOf<ExifRow>()

        fun add(label: String, tag: String?, transform: (String) -> String = { it }) {
            val raw = tag?.let { ex.getAttribute(it) }?.takeIf { s -> s.isNotBlank() }
            if (raw != null) rows += ExifRow(label, transform(raw))
        }

        val make = ex.getAttribute(ExifInterface.TAG_MAKE)?.trim().orEmpty()
        val model = ex.getAttribute(ExifInterface.TAG_MODEL)?.trim().orEmpty()
        val device = listOf(make, model).filter { it.isNotBlank() }.joinToString(" ")
        if (device.isNotBlank()) rows += ExifRow("设备", device)

        add("拍摄时间", ExifInterface.TAG_DATETIME_ORIGINAL) { raw ->
            raw.replace(Regex("^(\\d{4}):(\\d{2}):(\\d{2})")) {
                "${it.groupValues[1]}-${it.groupValues[2]}-${it.groupValues[3]}"
            }
        }
        add("分辨率", ExifInterface.TAG_PIXEL_X_DIMENSION) { x ->
            val y = ex.getAttribute(ExifInterface.TAG_PIXEL_Y_DIMENSION) ?: "?"
            "${x} × $y"
        }
        add("光圈", ExifInterface.TAG_F_NUMBER) { "f/${it}" }
        add("曝光时间", ExifInterface.TAG_EXPOSURE_TIME) { raw ->
            val v = raw.toDoubleOrNull()
            if (v != null && v > 0 && v < 1) {
                val den = (1.0 / v).roundToInt().coerceAtLeast(1)
                "1/${den}s"
            } else "${raw}s"
        }
        add("ISO", ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)
        add("焦距", ExifInterface.TAG_FOCAL_LENGTH) { raw -> "$raw mm" }
        add("35mm 等效焦距", ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM) { raw -> "$raw mm" }
        add("镜头", ExifInterface.TAG_LENS_MODEL)
        add("白平衡", ExifInterface.TAG_WHITE_BALANCE) { if (it == "0") "自动" else "手动" }
        add("闪光灯", ExifInterface.TAG_FLASH) { if (it == "0") "未闪光" else "闪光" }
        add("方向", ExifInterface.TAG_ORIENTATION) { raw ->
            when (raw) {
                "1" -> "正常"
                "6" -> "顺时针 90°"
                "3" -> "180°"
                "8" -> "逆时针 90°"
                else -> raw
            }
        }
        add("软件", ExifInterface.TAG_SOFTWARE)
        add("备注", ExifInterface.TAG_USER_COMMENT)

        val gps = try {
            ex.latLong
        } catch (e: Exception) {
            null
        }
        if (gps != null) {
            rows += ExifRow("GPS", "%.6f, %.6f".format(gps[0], gps[1]))
        }
        if (size > 0) rows += ExifRow("文件大小", humanSize(size))
        return rows
    }

    private fun humanSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return "%.1f KB".format(kb)
        return "%.2f MB".format(kb / 1024.0)
    }
}
