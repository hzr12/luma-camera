package io.github.hzr12.luma.camera

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.util.Size
import androidx.camera.core.CameraSelector
import io.github.hzr12.luma.core.model.LensInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * Enumerates the *physical* cameras behind the back camera so we can offer true
 * lens locks. Reads camera2 characteristics directly (public API).
 *
 * Intrinsic zoom of each lens is derived from real focal lengths relative to the
 * main lens (the one closest to ~26mm equiv). No camera names are invented:
 * UI shows only the measured "×" values.
 */
object LensScanner {

    suspend fun scan(context: Context): List<LensInfo> = withContext(Dispatchers.IO) {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val ids = try {
            manager.cameraIdList
        } catch (e: Exception) {
            return@withContext emptyList()
        }

        val lenses = mutableListOf<LensInfo>()
        ids.forEach { id ->
            val chars = try {
                manager.getCameraCharacteristics(id)
            } catch (e: Exception) {
                null
            } ?: return@forEach
            val facing = chars.get(CameraCharacteristics.LENS_FACING)
            if (facing == null || facing != CameraCharacteristics.LENS_FACING_BACK) return@forEach

            // Resolve this logical camera's physical members (default = itself).
            val physicalIds = try {
                chars.physicalCameraIds.takeIf { it.isNotEmpty() }?.toList() ?: listOf(id)
            } catch (e: Exception) {
                listOf(id)
            }

            physicalIds.forEach { physicalId ->
                val physicalChars = if (physicalId == id) {
                    chars
                } else {
                    try {
                        manager.getCameraCharacteristics(physicalId)
                    } catch (e: Exception) {
                        null
                    } ?: return@forEach
                }
                val focal = physicalChars
                    .get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                    ?.firstOrNull() ?: 0f
                val maxZoom = physicalChars
                    .get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM) ?: 1f
                val aperture = physicalChars
                    .get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)?.firstOrNull()
                lenses += LensInfo(
                    id = physicalId,
                    facing = CameraSelector.LENS_FACING_BACK,
                    intrinsicZoom = 1f,
                    focalLengthsMm = listOf(focal),
                    maxDigitalZoom = maxZoom,
                    aperture = aperture,
                    lensModel = null,
                    sensorMegapixels = sensorMp(physicalChars),
                    isDefault = physicalId == id,
                )
            }
        }

        if (lenses.isEmpty()) return@withContext emptyList()

        // Main lens: closest to ~26mm equivalent focal length (industry 1.0× reference).
        val main = lenses.minByOrNull { abs((it.focalLengthsMm.firstOrNull() ?: 26f) - 26f) }
        val baseFocal = main?.focalLengthsMm?.firstOrNull() ?: 1f
        if (baseFocal > 0f) {
            lenses.replaceAll { lens ->
                val f = lens.focalLengthsMm.firstOrNull() ?: baseFocal
                lens.copy(
                    intrinsicZoom = f / baseFocal,
                    isDefault = lens.id == main?.id,
                )
            }
        }
        lenses.sortedBy { it.intrinsicZoom }
    }

    private fun sensorMp(chars: CameraCharacteristics): Float? {
        val size: Size? = chars.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
        return size?.let { it.width * it.height / 1_000_000f }
    }
}
