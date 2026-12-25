package io.github.hzr12.luma.core.settings

import android.content.Context
import android.content.SharedPreferences

enum class PhotoQuality(val label: String, val jpeg: Int) {
    HIGH("高清", 95),
    BALANCED("均衡", 88),
    COMPACT("紧凑", 80),
}

enum class AspectChoice(val label: String) {
    AUTO("自动 4:3"),
    RATIO_16_9("16:9"),
    FULL("全屏"),
}

data class AppSettings(
    val gridLines: Boolean = true,
    val shutterSound: Boolean = true,
    val defaultFilterId: String = "none",
    val quality: PhotoQuality = PhotoQuality.HIGH,
    val aspect: AspectChoice = AspectChoice.AUTO,
)

/** Simple SharedPreferences-backed settings store (no extra deps). */
class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("luma_settings", Context.MODE_PRIVATE)

    var gridLines: Boolean
        get() = prefs.getBoolean(KEY_GRID, true)
        set(v) = prefs.edit().putBoolean(KEY_GRID, v).apply()

    var shutterSound: Boolean
        get() = prefs.getBoolean(KEY_SOUND, true)
        set(v) = prefs.edit().putBoolean(KEY_SOUND, v).apply()

    var defaultFilterId: String
        get() = prefs.getString(KEY_FILTER, "none") ?: "none"
        set(v) = prefs.edit().putString(KEY_FILTER, v).apply()

    var quality: PhotoQuality
        get() = PhotoQuality.valueOf(prefs.getString(KEY_QUALITY, PhotoQuality.HIGH.name) ?: PhotoQuality.HIGH.name)
        set(v) = prefs.edit().putString(KEY_QUALITY, v.name).apply()

    var aspect: AspectChoice
        get() = AspectChoice.valueOf(prefs.getString(KEY_ASPECT, AspectChoice.AUTO.name) ?: AspectChoice.AUTO.name)
        set(v) = prefs.edit().putString(KEY_ASPECT, v.name).apply()

    fun read(): AppSettings = AppSettings(gridLines, shutterSound, defaultFilterId, quality, aspect)

    private companion object {
        const val KEY_GRID = "grid_lines"
        const val KEY_SOUND = "shutter_sound"
        const val KEY_FILTER = "default_filter"
        const val KEY_QUALITY = "quality"
        const val KEY_ASPECT = "aspect"
    }
}
