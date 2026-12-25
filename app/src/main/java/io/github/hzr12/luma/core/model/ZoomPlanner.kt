package io.github.hzr12.luma.core.model

import kotlin.math.abs

/**
 * Pure zoom planning logic: lens locks + digital-crop fallback.
 *
 * The app is always in "locked lens" mode: tapping a lens preset binds that exact
 * physical camera; any further zoom is applied as digital crop on that sensor.
 */
object ZoomPlanner {

    /**
     * Zoom presets shown as chips, expressed as *total* zoom relative to the main camera.
     * Includes every lens intrinsic zoom (lens locks) plus digital steps of the current
     * lens, capped by the sensor's max digital zoom.
     */
    fun presets(lenses: List<LensInfo>, current: LensInfo): List<Float> {
        val set = linkedSetOf<Float>()
        lenses.forEach { set.add(it.intrinsicZoom) }
        val digitalSteps = floatArrayOf(2f, 5f, 10f, 20f)
        digitalSteps.forEach { d -> set.add(current.intrinsicZoom * d) }
        val max = current.totalMaxZoom
        return set.filter { it >= 1e-3f && it <= max + 0.01f }.sorted()
    }

    /**
     * Resolve a tapped total-zoom preset into (lens, digitalZoom):
     * - matches a lens intrinsic -> lock that lens at digital 1.0
     * - otherwise keep the current lens and crop digitally.
     */
    fun resolve(selectedTotal: Float, lenses: List<LensInfo>, current: LensInfo): Pair<LensInfo, Float> {
        val exact = lenses.firstOrNull { abs(it.intrinsicZoom - selectedTotal) < 0.05f }
        return if (exact != null) {
            exact to 1f
        } else {
            current to (selectedTotal / current.intrinsicZoom).coerceIn(1f, current.maxDigitalZoom)
        }
    }

    fun clampDigital(lens: LensInfo, digital: Float): Float =
        digital.coerceIn(1f, lens.maxDigitalZoom)
}
