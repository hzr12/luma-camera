package io.github.hzr12.luma.core.model

import kotlin.math.roundToInt

/**
 * One bindable physical lens. [id] is the camera2 camera id of the physical camera.
 *
 * All labels shown in the UI come from real measured values (focal lengths / intrinsic
 * zoom ratio read from the device), never from assumptions about the camera name.
 */
data class LensInfo(
    val id: String,
    val facing: Int,
    /** Zoom of this lens relative to the main camera (1.0 = main). Derived from focal lengths. */
    val intrinsicZoom: Float,
    /** Real focal lengths reported by the device, in mm. */
    val focalLengthsMm: List<Float>,
    /** Maximum digital zoom allowed by this sensor (SCALER_AVAILABLE_MAX_DIGITAL_ZOOM). */
    val maxDigitalZoom: Float,
    val aperture: Float?,
    val lensModel: String?,
    val sensorMegapixels: Float?,
    val isDefault: Boolean,
) {
    /** Max total zoom (intrinsic * digital crop) this locked lens can reach. */
    val totalMaxZoom: Float get() = intrinsicZoom * maxDigitalZoom

    /** Short numeric label, e.g. "1.0×" — no invented camera names. */
    val label: String get() = formatZoom(intrinsicZoom)

    companion object {
        fun formatZoom(v: Float): String {
            val r = (v * 10).roundToInt() / 10f
            val i = r.roundToInt()
            return if (r == i.toFloat()) "${i}×" else "$r×"
        }
    }
}
