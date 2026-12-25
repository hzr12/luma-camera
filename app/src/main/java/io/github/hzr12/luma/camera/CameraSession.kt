package io.github.hzr12.luma.camera

import android.content.Context
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.os.Build
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.ZoomState
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LiveData
import io.github.hzr12.luma.core.exif.CaptureExif
import io.github.hzr12.luma.core.exif.ExifMetadata
import io.github.hzr12.luma.core.filter.FilterApplier
import io.github.hzr12.luma.core.filter.FilterPreset
import io.github.hzr12.luma.core.filter.FilterPresets
import io.github.hzr12.luma.core.media.PhotoStore
import io.github.hzr12.luma.core.model.LensInfo
import io.github.hzr12.luma.core.settings.SettingsStore
import io.github.hzr12.luma.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed interface CaptureResult {
    data class Success(val uri: android.net.Uri, val file: File) : CaptureResult
    data class Error(val message: String) : CaptureResult
}

/**
 * Owns the CameraX bindings. One [Camera] per locked lens:
 * `CameraSelector.Builder().setPhysicalCameraId(lens.id)` binds that exact physical
 * camera; `setZoomRatio` afterwards is pure digital crop on that sensor.
 */
class CameraSession(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val previewView: PreviewView,
) {
    private val executor = Executors.newSingleThreadExecutor()
    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var preview: Preview? = null
    private var currentLens: LensInfo? = null
    private var activeFilter: FilterPreset = FilterPresets.byId("none")

    /** Observed by the UI: current zoom state of the bound camera. */
    val zoomState: LiveData<ZoomState>?
        get() = camera?.cameraInfo?.zoomState

    val currentLensId: String? get() = currentLens?.id

    fun setFilter(preset: FilterPreset) {
        activeFilter = preset
        if (Build.VERSION.SDK_INT >= 31) {
            previewView.setRenderEffect(
                if (preset.id == "none") {
                    null
                } else {
                    RenderEffect.createColorFilterEffect(
                        ColorMatrixColorFilter(preset.matrix),
                    )
                },
            )
        }
    }

    @OptIn(ExperimentalCamera2Interop::class)
    suspend fun bind(lens: LensInfo): Boolean {
        currentLens = lens
        previewView.implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        val provider = cameraProvider ?: run {
            val future = ProcessCameraProvider.getInstance(context)
            try {
                withContext(Dispatchers.IO) { future.get() }
            } catch (e: Exception) {
                null
            }
        } ?: return false
        cameraProvider = provider

        val selector = CameraSelector.Builder()
            .requireLensFacing(CameraSelector.LENS_FACING_BACK)
            .setPhysicalCameraId(lens.id)
            .build()

        val resolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
            .build()

        val newPreview = Preview.Builder()
            .setResolutionSelector(resolutionSelector)
            .build()
        val quality = SettingsStore(context).quality.jpeg
        val newCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setJpegQuality(quality)
            .setResolutionSelector(resolutionSelector)
            .build()

        return withContext(Dispatchers.Main.immediate) {
            try {
                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    newPreview,
                    newCapture,
                ).let { bound ->
                    camera = bound
                    preview = newPreview
                    imageCapture = newCapture
                    newPreview.setSurfaceProvider(previewView.surfaceProvider)
                    true
                }
            } catch (e: Exception) {
                false
            }
        }
    }

    /** Zoom is pure digital crop on the locked lens; clamps to its max. */
    fun setZoom(digitalZoom: Float) {
        val lens = currentLens ?: return
        val target = (lens.intrinsicZoom * digitalZoom).coerceAtMost(lens.totalMaxZoom)
        camera?.cameraControl?.setZoomRatio(target)
    }

    fun setZoomRatio(ratio: Float) {
        val lens = currentLens ?: return
        camera?.cameraControl?.setZoomRatio(ratio.coerceIn(lens.intrinsicZoom, lens.totalMaxZoom))
    }

    fun toggleTorch(on: Boolean) {
        camera?.cameraControl?.enableTorch(on)
    }

    fun setExposureCompensation(index: Int) {
        val state = camera?.cameraInfo?.exposureState ?: return
        val range = state.exposureCompensationRange
        val clamped = index.coerceIn(range.lower, range.upper)
        camera?.cameraControl?.setExposureCompensationIndex(clamped)
    }

    fun isLowLightBoostSupported(): Boolean = camera?.cameraInfo?.isLowLightBoostSupported == true

    fun enableLowLightBoost(enabled: Boolean) {
        if (isLowLightBoostSupported()) {
            camera?.cameraControl?.enableLowLightBoostAsync(enabled)
        }
    }

    suspend fun capture(rotationDegrees: Int): CaptureResult {
        val capture = imageCapture ?: return CaptureResult.Error("相机未就绪")
        val lens = currentLens ?: return CaptureResult.Error("未锁定镜头")
        val preset = activeFilter
        val dir = File(context.cacheDir, "captures").apply { mkdirs() }
        val file = File(dir, "tmp_${System.currentTimeMillis()}.jpg")

        val outcome = suspendCancellableCoroutine { cont ->
            val opts = ImageCapture.OutputFileOptions.Builder(file)
                .setMetadata(
                    ImageCapture.Metadata().apply {
                        isReversedHorizontal = false
                        isReversedVertical = false
                        location = null
                    },
                )
                .build()
            capture.takePicture(opts, executor, object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    cont.resume(Unit)
                }

                override fun onError(exception: ImageCaptureException) {
                    cont.resumeWithException(exception)
                }
            })
        }
        return withContext(Dispatchers.Default) {
            try {
                outcome
                var bytes = file.readBytes()
                if (preset.id != "none") {
                    bytes = FilterApplier.apply(bytes, preset.matrix)
                    file.writeBytes(bytes)
                }
                val lensModel = lens.lensModel
                val focal35 = lens.focalLengthsMm.firstOrNull()?.let { it * lens.intrinsicZoom }
                ExifMetadata.write(
                    file,
                    CaptureExif(
                        make = Build.MANUFACTURER,
                        model = Build.MODEL,
                        lensModel = lensModel,
                        focalLengthMm = lens.focalLengthsMm.firstOrNull(),
                        aperture = lens.aperture,
                        focal35 = focal35,
                        software = "Luma ${BuildConfig.VERSION_NAME}",
                        filterNameZh = preset.nameZh,
                        lensLabel = lens.label,
                        digitalZoom = (camera?.cameraInfo?.zoomState?.value?.zoomRatio
                            ?: lens.intrinsicZoom) / lens.intrinsicZoom,
                        rotationDegrees = rotationDegrees,
                    ),
                )
                val saved = PhotoStore.save(context, file, rotationDegrees)
                CaptureResult.Success(saved.uri, file)
            } catch (e: Exception) {
                CaptureResult.Error(e.message ?: "拍摄失败")
            }
        }
    }

    fun release() {
        cameraProvider?.unbindAll()
        executor.shutdown()
    }
}
