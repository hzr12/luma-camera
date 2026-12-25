package io.github.hzr12.luma.ui.exif

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.github.hzr12.luma.core.exif.ExifReader
import io.github.hzr12.luma.ui.theme.Cream
import io.github.hzr12.luma.ui.theme.CreamDim
import io.github.hzr12.luma.ui.theme.Ink
import io.github.hzr12.luma.ui.theme.InkRaised

@Composable
fun ExifScreen(uri: Uri, onBack: () -> Unit) {
    val context = LocalContext.current
    var rows by remember { mutableStateOf(emptyList<io.github.hzr12.luma.core.exif.ExifRow>()) }

    LaunchedEffect(uri) {
        rows = ExifReader.read(context, uri)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .padding(horizontal = 18.dp),
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(InkRaised, androidx.compose.foundation.shape.RoundedCornerShape(14.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "←  返回",
                    color = Cream,
                    fontSize = 15.sp,
                    modifier = Modifier
                        .padding(16.dp)
                        .clickable { onBack() },
                )
                Text(
                    text = "EXIF 详情",
                    color = Cream,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        item {
            AsyncImage(
                model = uri,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
            )
        }
        if (rows.isEmpty()) {
            item {
                Text(
                    text = "未读取到 EXIF 信息",
                    color = CreamDim,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            }
        }
        items(rows, key = { it.label }) { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 9.dp),
            ) {
                Text(
                    text = row.label,
                    color = CreamDim,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(0.42f),
                )
                Text(
                    text = row.value,
                    color = Cream,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(0.58f),
                )
            }
        }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
