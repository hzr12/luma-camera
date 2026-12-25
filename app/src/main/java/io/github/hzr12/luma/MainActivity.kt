package io.github.hzr12.luma

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.camera.view.PreviewView
import io.github.hzr12.luma.ui.capture.CameraController
import io.github.hzr12.luma.ui.capture.CaptureScreen
import io.github.hzr12.luma.ui.exif.ExifScreen
import io.github.hzr12.luma.ui.gallery.GalleryScreen
import io.github.hzr12.luma.ui.settings.SettingsScreen
import io.github.hzr12.luma.ui.theme.Coral
import io.github.hzr12.luma.ui.theme.Cream
import io.github.hzr12.luma.ui.theme.CreamDim
import io.github.hzr12.luma.ui.theme.Ink
import io.github.hzr12.luma.ui.theme.LumaTheme

class MainActivity : ComponentActivity() {

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) initCamera()
        }

    private var controller: CameraController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (hasCameraPermission()) initCamera()
        setContent {
            LumaTheme {
                if (hasCameraPermission()) {
                    controller?.let { AppRoot(it, it.previewView) }
                } else {
                    PermissionScreen(onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) })
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (controller == null && hasCameraPermission()) initCamera()
    }

    private fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    private fun initCamera() {
        val previewView = PreviewView(this).apply {
            // TextureView so Compose overlays (shutter, chips, grid) stay visible
            // and clickable above the camera preview.
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
        val controller = CameraController(this, this, previewView)
        this.controller = controller
    }

    override fun onDestroy() {
        controller?.release()
        super.onDestroy()
    }
}

@Composable
private fun AppRoot(controller: CameraController, previewView: PreviewView) {
    var screen by remember { mutableStateOf("capture") }
    var exifUri by remember { mutableStateOf<android.net.Uri?>(null) }

    when (screen) {
        "capture" -> CaptureScreen(
            controller = controller,
            previewView = previewView,
            onOpenGallery = { screen = "gallery" },
            onOpenSettings = { screen = "settings" },
        )
        "gallery" -> GalleryScreen(
            onBack = { screen = "capture" },
            onOpen = {
                exifUri = it
                screen = "exif"
            },
        )
        "exif" -> exifUri?.let {
            ExifScreen(it, onBack = { screen = "gallery" })
        }
        "settings" -> SettingsScreen(onBack = { screen = "capture" })
    }
}

@Composable
private fun PermissionScreen(onRequest: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text("Luma", color = Cream, fontSize = 28.sp)
            Text("需要相机权限才能拍照", color = CreamDim, fontSize = 14.sp)
            Text(
                text = "授予相机权限",
                color = Ink,
                fontSize = 15.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Coral)
                    .clickable { onRequest() }
                    .padding(horizontal = 26.dp, vertical = 11.dp),
            )
        }
    }
}
