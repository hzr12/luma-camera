package io.github.hzr12.luma.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.hzr12.luma.BuildConfig
import io.github.hzr12.luma.core.filter.FilterPresets
import io.github.hzr12.luma.core.settings.AspectChoice
import io.github.hzr12.luma.core.settings.PhotoQuality
import io.github.hzr12.luma.core.settings.SettingsStore
import io.github.hzr12.luma.ui.theme.Coral
import io.github.hzr12.luma.ui.theme.Cream
import io.github.hzr12.luma.ui.theme.CreamDim
import io.github.hzr12.luma.ui.theme.Ink
import io.github.hzr12.luma.ui.theme.InkRaised

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    var settings by remember { mutableStateOf(store.read()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .verticalScroll(rememberScrollState()),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(InkRaised)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "←  返回",
                color = Cream,
                fontSize = 15.sp,
                modifier = Modifier
                    .clickable { onBack() }
                    .padding(end = 18.dp),
            )
            Text(
                text = "设置",
                color = Cream,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Spacer(Modifier.height(8.dp))

        // 拍摄
        SectionTitle("拍摄")
        SettingSwitch(
            title = "辅助网格线",
            subtitle = "三分构图辅助线",
            checked = settings.gridLines,
            onChecked = {
                settings = settings.copy(gridLines = it)
                store.gridLines = it
            },
        )
        SettingSwitch(
            title = "快门声音",
            subtitle = "拍摄时播放系统快门音",
            checked = settings.shutterSound,
            onChecked = {
                settings = settings.copy(shutterSound = it)
                store.shutterSound = it
            },
        )

        // 质量与比例
        SettingSegmented(
            title = "照片质量",
            options = PhotoQuality.entries.map { it.label },
            selected = settings.quality.label,
            onSelect = { label ->
                val q = PhotoQuality.entries.first { it.label == label }
                settings = settings.copy(quality = q)
                store.quality = q
            },
        )
        SettingSegmented(
            title = "画面比例",
            options = AspectChoice.entries.map { it.label },
            selected = settings.aspect.label,
            onSelect = { label ->
                val a = AspectChoice.entries.first { it.label == label }
                settings = settings.copy(aspect = a)
                store.aspect = a
            },
        )

        // 滤镜
        SectionTitle("滤镜")
        SettingSegmented(
            title = "默认滤镜",
            options = FilterPresets.all.map { it.nameZh },
            selected = FilterPresets.byId(settings.defaultFilterId).nameZh,
            onSelect = { name ->
                val f = FilterPresets.all.first { it.nameZh == name }
                settings = settings.copy(defaultFilterId = f.id)
                store.defaultFilterId = f.id
            },
        )

        // 关于
        SectionTitle("关于")
        SettingRow("版本", "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        SettingRow("软件", "Luma Camera · 扁平化相机")
        SettingRow("开源", "MIT · github.com/hzr12/luma-camera")
        SettingRow("隐私", "照片仅保存在本机相册，无网络上传")

        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = Coral,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 18.dp, top = 18.dp, bottom = 6.dp),
    )
}

@Composable
private fun SettingSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChecked(!checked) }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Cream, fontSize = 15.sp)
            Text(subtitle, color = CreamDim, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChecked,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Ink,
                checkedTrackColor = Coral,
                uncheckedThumbColor = CreamDim,
                uncheckedTrackColor = InkRaised,
            ),
        )
    }
}

@Composable
private fun SettingRow(title: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, color = CreamDim, fontSize = 14.sp)
        Text(value, color = Cream, fontSize = 14.sp)
    }
}

@Composable
private fun SettingSegmented(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
        Text(title, color = CreamDim, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { opt ->
                val isSel = opt == selected
                Text(
                    text = opt,
                    color = if (isSel) Ink else Cream,
                    fontSize = 13.sp,
                    fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier
                        .background(if (isSel) Coral else Glass, RoundedCornerShape(8.dp))
                        .clickable { onSelect(opt) }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
        }
    }
}

private val Glass = Color(0x1AFFFFFF)
