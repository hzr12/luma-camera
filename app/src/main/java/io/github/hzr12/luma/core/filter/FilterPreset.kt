package io.github.hzr12.luma.core.filter

import android.graphics.ColorMatrix

/**
 * Curated flat filter presets (scene- and mood-oriented: 风景/人像/黑白/胶片…).
 * Each preset is a 4x5 RGBA color matrix applied both live on the preview
 * (Compose ColorFilter) and baked into the captured JPEG.
 */
data class FilterPreset(
    val id: String,
    val nameZh: String,
    val nameEn: String,
    val matrix: FloatArray,
) {
    val colorMatrix: ColorMatrix get() = ColorMatrix(matrix)
}

object FilterPresets {

    /**
     * Builds a saturation/contrast/tint matrix.
     * @param sat       saturation factor (1 = neutral, 0 = grayscale)
     * @param mul       per-channel RGB multiplier
     * @param offset    per-channel additive offset (0..255 space)
     * @param contrast  contrast multiplier around mid-gray
     * @param brightness additive brightness (-1..1 mapped to -255..255)
     */
    private fun matrix(
        sat: Float,
        mul: FloatArray = floatArrayOf(1f, 1f, 1f),
        offset: FloatArray = floatArrayOf(0f, 0f, 0f),
        contrast: Float = 1f,
        brightness: Float = 0f,
    ): FloatArray {
        val sr = (1f - sat) * 0.2126f
        val sg = (1f - sat) * 0.7152f
        val sb = (1f - sat) * 0.0722f
        val c = contrast
        val o = brightness * 255f
        return floatArrayOf(
            (sr + sat) * mul[0] * c, sg * mul[0] * c, sb * mul[0] * c, 0f, o + offset[0],
            sr * mul[1] * c, (sg + sat) * mul[1] * c, sb * mul[1] * c, 0f, o + offset[1],
            sr * mul[2] * c, sg * mul[2] * c, (sb + sat) * mul[2] * c, 0f, o + offset[2],
            0f, 0f, 0f, 1f, 0f,
        )
    }

    val all: List<FilterPreset> = listOf(
        FilterPreset("none", "原图", "Original", matrix(1f)),
        // Scene/mood presets - stronger, clearly visible color grading.
        FilterPreset("landscape", "风景", "Landscape", matrix(1.35f, mul = floatArrayOf(1.10f, 1.12f, 1.20f), contrast = 1.12f, brightness = 0.01f)),
        FilterPreset("portrait", "人像", "Portrait", matrix(0.88f, mul = floatArrayOf(1.10f, 1.02f, 0.95f), brightness = 0.02f)),
        FilterPreset("bw", "黑白", "Mono", matrix(0f, contrast = 1.25f)),
        FilterPreset("warm", "暖阳", "Warm", matrix(1.08f, mul = floatArrayOf(1.18f, 1.04f, 0.82f), brightness = 0.02f)),
        FilterPreset("cool", "冷调", "Cool", matrix(1.08f, mul = floatArrayOf(0.88f, 1.04f, 1.20f))),
        FilterPreset("vintage", "复古", "Retro", matrix(0.72f, mul = floatArrayOf(1.16f, 0.92f, 0.75f), offset = floatArrayOf(10f, 5f, 0f))),
        FilterPreset("film", "胶片", "Film", matrix(0.90f, mul = floatArrayOf(1.10f, 1.02f, 1.12f), contrast = 1.14f, offset = floatArrayOf(0f, 3f, 8f))),
        FilterPreset("neon", "霓虹", "Neon", matrix(1.50f, mul = floatArrayOf(1.10f, 0.90f, 1.20f), contrast = 1.16f)),
        FilterPreset("fresh", "清新", "Fresh", matrix(1.20f, mul = floatArrayOf(0.96f, 1.12f, 1.08f), brightness = 0.03f)),
        FilterPreset("dusk", "黄昏", "Dusk", matrix(0.85f, mul = floatArrayOf(1.28f, 0.92f, 0.68f), brightness = 0.01f)),
        FilterPreset("dramatic", "戏剧", "Dramatic", matrix(1.20f, contrast = 1.30f, brightness = -0.03f)),
        FilterPreset("vivid", "鲜艳", "Vivid", matrix(1.55f, contrast = 1.12f)),
    )

    fun byId(id: String): FilterPreset = all.first { it.id == id }
}
