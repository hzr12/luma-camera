package io.github.hzr12.luma.ui.capture

import android.util.Log
import android.content.Context
import android.net.Uri
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.MediaStore
import androidx.camera.view.PreviewView
import androidx.lifecycle.LifecycleOwner
import io.github.hzr12.luma.camera.CameraSession
import io.github.hzr12.luma.camera.CaptureResult
import io.github.hzr12.luma.camera.LensScanner
import io.github.hzr12.luma.core.filter.FilterPreset
import io.github.hzr12.luma.core.filter.FilterPresets
import io.github.hzr12.luma.core.model.LensInfo
import io.github.hzr12.luma.core.model.ZoomPlanner
import io.github.hzr12.luma.core.settings.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class CaptureMode(val label: String) {
    AUTO("自动"),
    NIGHT("夜景"),
    LENS("镜头"),
}

data class CameraUiState(
    val lenses: List<LensInfo> = emptyList(),
    val selectedLens: LensInfo? = null,
    val filter: FilterPreset = FilterPresets.byId("none"),
    val digitalZoom: Float = 1f,
    val mode: CaptureMode = CaptureMode.AUTO,
    val torchOn: Boolean = false,
    val lowLightSupported: Boolean = false,
    val capturing: Boolean = false,
    val error: String? = null,
    val lastUri: Uri? = null,
    val lastThumbUri: Uri? = null,
    val shutterFlash: Boolean = false,
    val gridEnabled: Boolean = true,
    val shutterSound: Boolean = true,
) {
    val zoomPresets: List<Float>
        get() = selectedLens?.let { ZoomPlanner.presets(lenses, it) } ?: emptyList()
}

/**
 * Plain controller (not a ViewModel) — owns [CameraSession] and exposes UI state.
 * The activity is locked to portrait with configChanges, so `remember` is stable.
 */
class CameraController(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    val previewView: PreviewView,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val session = CameraSession(context, lifecycleOwner, previewView)
    private val settingsStore = SettingsStore(context)
    private val _state = MutableStateFlow(CameraUiState())
    val state: StateFlow<CameraUiState> = _state

    init {
        _state.update {
            it.copy(
                gridEnabled = settingsStore.gridLines,
                shutterSound = settingsStore.shutterSound,
            )
        }
        Log.d("Luma", "CameraController init, scanning lenses")
        refreshLatestThumb()
        scope.launch {
            try {
                val lenses = LensScanner.scan(context)
                Log.d("Luma", "lenses found: ${lenses.size} -> ${lenses.map { it.label }}")
                val default = lenses.firstOrNull { it.isDefault } ?: lenses.firstOrNull()
                _state.update { it.copy(lenses = lenses, selectedLens = default) }
                if (default != null) {
                    session.setFilter(FilterPresets.byId(settingsStore.defaultFilterId))
                    bindLens(default)
                } else {
                    _state.update { it.copy(error = "未找到可用的后置摄像头") }
                }
            } catch (e: Exception) {
                Log.e("Luma", "lens scan failed", e)
                _state.update { it.copy(error = "镜头扫描失败: ${e.message}") }
            }
        }
    }

    private suspend fun bindLens(lens: LensInfo) {
        val ok = session.bind(lens)
        _state.update {
            it.copy(
                selectedLens = lens,
                digitalZoom = 1f,
                lowLightSupported = session.isLowLightBoostSupported(),
                error = if (ok) null else "镜头 ${lens.label} 绑定失败",
            )
        }
        observeZoom()
    }

    private fun observeZoom() {
        session.zoomState?.observe(lifecycleOwner) { zs ->
            val lens = _state.value.selectedLens ?: return@observe
            val digital = if (lens.intrinsicZoom > 0f) zs.zoomRatio / lens.intrinsicZoom else 1f
            _state.update { it.copy(digitalZoom = digital) }
        }
    }

    /** Most recent photo in the Luma gallery (for the top-left thumbnail). */
    fun refreshLatestThumb() {
        scope.launch {
            val uri = withContext(Dispatchers.IO) { latestLumaPhoto(context) }
            _state.update { it.copy(lastThumbUri = uri ?: it.lastThumbUri) }
        }
    }

    fun clearShutterFlash() {
        _state.update { it.copy(shutterFlash = false) }
    }

    private fun latestLumaPhoto(context: Context): Uri? {
        val projection = arrayOf(MediaStore.Images.Media._ID)
        return context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?",
            arrayOf("%/Luma%"),
            "${MediaStore.Images.Media.DATE_ADDED} DESC",
        )?.use { c ->
            if (c.moveToFirst()) {
                Uri.withAppendedPath(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    c.getLong(0).toString(),
                )
            } else {
                null
            }
        }
    }

    fun selectLens(lens: LensInfo) {
        scope.launch { bindLens(lens) }
    }

    /** Tap a total-zoom preset: exact lens intrinsic -> lock that lens; else digital crop. */
    fun tapZoomPreset(total: Float) {
        val current = _state.value.selectedLens ?: return
        val lenses = _state.value.lenses
        if (lenses.isEmpty()) return
        val (lens, digital) = ZoomPlanner.resolve(total, lenses, current)
        if (lens.id != current.id) {
            scope.launch {
                bindLens(lens)
                session.setZoom(digital)
            }
        } else {
            session.setZoom(digital)
            _state.update { it.copy(digitalZoom = digital) }
        }
    }

    fun onPinchZoom(digital: Float) {
        val lens = _state.value.selectedLens ?: return
        session.setZoom(ZoomPlanner.clampDigital(lens, digital))
        _state.update { it.copy(digitalZoom = ZoomPlanner.clampDigital(lens, digital)) }
    }

    fun selectFilter(filter: FilterPreset) {
        session.setFilter(filter)
        _state.update { it.copy(filter = filter) }
    }

    fun selectMode(mode: CaptureMode) {
        _state.update { it.copy(mode = mode) }
        when (mode) {
            CaptureMode.NIGHT -> session.enableLowLightBoost(true)
            else -> session.enableLowLightBoost(false)
        }
    }

    fun toggleTorch() {
        val on = !_state.value.torchOn
        session.toggleTorch(on)
        _state.update { it.copy(torchOn = on) }
    }

    fun capture() {
        if (_state.value.capturing) return
        _state.update { it.copy(capturing = true) }
        scope.launch {
            val rotation = previewView.display?.rotation ?: 0
            val degrees = when (rotation) {
                android.view.Surface.ROTATION_90 -> 90
                android.view.Surface.ROTATION_180 -> 180
                android.view.Surface.ROTATION_270 -> 270
                else -> 0
            }
            val result = session.capture(degrees)
            if (_state.value.shutterSound) {
                try {
                    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                    if (vibrator?.hasVibrator() == true) {
                        vibrator.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
                    }
                } catch (e: Exception) {
                    Log.w("Luma", "vibrate failed", e)
                }
            }
            _state.update {
                when (result) {
                    is CaptureResult.Success -> it.copy(
                        capturing = false,
                        lastUri = result.uri,
                        lastThumbUri = result.uri,
                        shutterFlash = true,
                    )
                    is CaptureResult.Error -> it.copy(capturing = false, error = result.message)
                }
            }
            if (_state.value.shutterFlash) {
                // brief white flash overlay, cleared after a tick
                _state.update { it.copy(shutterFlash = false) }
            }
            refreshLatestThumb()
        }
    }

    fun release() {
        session.release()
    }
}
