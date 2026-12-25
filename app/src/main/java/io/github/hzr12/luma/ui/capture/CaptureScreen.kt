package io.github.hzr12.luma.ui.capture

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.camera.view.PreviewView
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import io.github.hzr12.luma.core.filter.FilterPresets
import io.github.hzr12.luma.core.model.LensInfo
import io.github.hzr12.luma.ui.theme.Coral
import io.github.hzr12.luma.ui.theme.Cream
import io.github.hzr12.luma.ui.theme.CreamDim
import io.github.hzr12.luma.ui.theme.Glass
import io.github.hzr12.luma.ui.theme.Ink

@Composable
fun CaptureScreen(
    controller: CameraController,
    previewView: PreviewView,
    onOpenGallery: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val state by controller.state.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        // Camera preview fills the screen; filter is applied on the preview stream itself.
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize(),
        )

        // Flat scrims for readability
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(Color(0x66000000), Color.Transparent),
                    ),
                )
                .statusBarsPadding(),
        )

        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left: latest photo thumbnail -> gallery
            val thumb = state.lastThumbUri
            if (thumb != null) {
                AsyncImage(
                    model = thumb,
                    contentDescription = "最近照片",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Glass)
                        .clickable(onClick = onOpenGallery),
                )
            } else {
                IconButton(Modifier.size(40.dp), onClick = onOpenGallery)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                TopIcon("◉") { controller.toggleTorch() }
                TopIcon("⚙") {
                    Log.d("Luma", "gear clicked")
                    onOpenSettings()
                }
            }
        }

        // White shutter flash overlay (brief)
        if (state.shutterFlash) {
            androidx.compose.runtime.LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(70)
                controller.clearShutterFlash()
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.35f)),
            )
        }

        // Rule-of-thirds grid (settings toggle)
        if (state.gridEnabled) {
            Canvas(
                modifier = Modifier.fillMaxSize(),
            ) {
                val strokeWidth = 1.dp.toPx()
                val lineColor = Color.White.copy(alpha = 0.35f)
                val thirdW = size.width / 3f
                val thirdH = size.height / 3f
                // vertical lines
                drawLine(lineColor, Offset(thirdW, 0f), Offset(thirdW, size.height), strokeWidth)
                drawLine(lineColor, Offset(thirdW * 2, 0f), Offset(thirdW * 2, size.height), strokeWidth)
                // horizontal lines
                drawLine(lineColor, Offset(0f, thirdH), Offset(size.width, thirdH), strokeWidth)
                drawLine(lineColor, Offset(0f, thirdH * 2), Offset(size.width, thirdH * 2), strokeWidth)
            }
        }

        // Bottom control deck (flat, no shadows)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xB3000000)),
                    ),
                )
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ModeChips(state.mode) { controller.selectMode(it) }
            Spacer(Modifier.height(12.dp))
            ZoomChips(state, controller)
            Spacer(Modifier.height(12.dp))
            FilterChips(state.filter.id) { controller.selectFilter(FilterPresets.byId(it)) }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // left: current zoom readout (real × value)
                val lens = state.selectedLens
                Text(
                    text = lens?.let { LensInfo.formatZoom(it.intrinsicZoom * state.digitalZoom) } ?: "—",
                    color = Cream,
                    fontSize = 13.sp,
                    modifier = Modifier.width(64.dp),
                    textAlign = TextAlign.Center,
                )
                ShutterButton(
                    capturing = state.capturing,
                    enabled = state.selectedLens != null,
                    onClick = { controller.capture() },
                )
                Text(
                    text = state.filter.nameZh,
                    color = Cream,
                    fontSize = 13.sp,
                    modifier = Modifier.width(64.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }

        state.error?.let { msg ->
            Text(
                text = msg,
                color = Color(0xFFFF6B5B),
                fontSize = 13.sp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color(0xCC000000), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun TopIcon(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Glass)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, color = Cream, fontSize = 18.sp)
    }
}

@Composable
private fun IconButton(modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Glass)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text("▤", color = Cream, fontSize = 18.sp)
    }
}

@Composable
private fun ModeChips(current: CaptureMode, onSelect: (CaptureMode) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState()),
    ) {
        CaptureMode.entries.forEach { mode ->
            Chip(
                label = mode.label,
                selected = mode == current,
                onClick = { onSelect(mode) },
            )
        }
    }
}

@Composable
private fun ZoomChips(state: CameraUiState, controller: CameraController) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState()),
    ) {
        state.zoomPresets.forEach { total ->
            val currentTotal = (state.selectedLens?.intrinsicZoom ?: 1f) * state.digitalZoom
            val selected = kotlin.math.abs(total - currentTotal) < 0.05f
            Chip(
                label = LensInfo.formatZoom(total),
                selected = selected,
                onClick = { controller.tapZoomPreset(total) },
            )
        }
    }
}

@Composable
private fun FilterChips(currentId: String, onSelect: (String) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState()),
    ) {
        FilterPresets.all.forEach { f ->
            Chip(
                label = f.nameZh,
                selected = f.id == currentId,
                onClick = { onSelect(f.id) },
            )
        }
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        color = if (selected) Ink else Cream,
        fontSize = 13.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Coral else Glass)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}

@Composable
private fun ShutterButton(capturing: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(74.dp)
            .clip(CircleShape)
            .background(if (enabled) Coral else CreamDim.copy(alpha = 0.4f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(if (capturing) 38.dp else 56.dp)
                .clip(RoundedCornerShape(if (capturing) 10.dp else 50.dp))
                .background(Ink),
        )
    }
}
