package com.jiansao.lite

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.CallToAction
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/**
 * Material 3 settings screen, pixel-matched to the design export:
 * - 64dp top bar with a back icon and a 20sp bold title.
 * - Grouped surfaceContainer cards (r24, 16dp padding) with 44dp icon tiles,
 *   16sp bold titles, 12sp summaries, 58dp-indented dividers.
 * - Outlined 40dp segmented controls, inline M3 switch, dropdown value, custom slider.
 */
@Composable
fun SettingsMaterialContent(
    themeMode: Int,
    onThemeMode: (Int) -> Unit,
    uiMode: Int,
    onUiMode: (Int) -> Unit,
    monetEnabled: Boolean,
    onMonet: (Boolean) -> Unit,
    cardAlpha: Float,
    onCardAlpha: (Float) -> Unit,
    overlay: Float,
    onOverlay: (Float) -> Unit,
    backdrop: Int,
    onBackdrop: (Int) -> Unit,
    enableBlur: Boolean,
    onEnableBlur: (Boolean) -> Unit,
    floatingBar: Boolean,
    onFloatingBar: (Boolean) -> Unit,
    iconPaths: Map<String, String>,
    onPickIcon: (String) -> Unit,
    onClearIcon: (String) -> Unit,
    bgPath: String,
    onPickBg: () -> Unit,
    onClearBg: () -> Unit,
    bgBlur: Float,
    onBgBlur: (Float) -> Unit,
    bgScrim: Float,
    onBgScrim: (Float) -> Unit,
    onBack: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.surface.copy(alpha = customBackgroundSurfaceAlpha()))
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    imageVector = BackArrowIcon,
                    contentDescription = "返回",
                    modifier = Modifier.size(24.dp),
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(scheme.onSurface),
                )
            }
            Text(
                text = "设置",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
            )
        }

        // Appearance card
        SettingsCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsRowHead(
                    icon = Icons.Filled.Style,
                    title = "界面模式",
                    summary = "在 Miux 与 Material 3 风格之间切换",
                )
                AppSegmentedControl(
                    uiMode = 1,
                    options = listOf("Miux", "Material"),
                    selectedIndex = uiMode,
                    onSelect = onUiMode,
                    height = 40.dp,
                )
            }
            SettingsDivider()
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsRowHead(
                    icon = Icons.Filled.Style,
                    title = "主题模式",
                    summary = "跟随系统、浅色或深色外观",
                )
                AppSegmentedControl(
                    uiMode = 1,
                    options = listOf("跟随系统", "浅色", "深色"),
                    selectedIndex = themeMode,
                    onSelect = onThemeMode,
                    height = 40.dp,
                )
            }
            SettingsDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Wallpaper,
                title = "Monet 动态取色",
                summary = "使用系统壁纸生成 Material 3 色调方案",
                checked = monetEnabled,
                onCheckedChange = onMonet,
            )
            SettingsDivider()
            SettingsDropdownRow(
                icon = Icons.Filled.Palette,
                title = "背景颜色",
                summary = "应用整体背景色调（仅 Miux 风格）",
                items = listOf("晨雾蓝", "暮光紫", "薄荷绿", "暖杏色"),
                selectedIndex = backdrop,
                onItemSelected = onBackdrop,
            )
            SettingsDivider()
            SettingsSliderRow(
                icon = Icons.Filled.Style,
                title = "卡片不透明度",
                summary = "${(cardAlpha * 100).toInt()}% · 仅 Miux 风格",
                value = cardAlpha,
                valueRange = 0.3f..1f,
                onValueChange = onCardAlpha,
            )
            SettingsDivider()
            SettingsSliderRow(
                icon = Icons.Filled.BlurOn,
                title = "背景遮罩阴暗",
                summary = "${(overlay * 100).toInt()}% · 仅 Miux 风格",
                value = overlay,
                valueRange = 0f..1f,
                onValueChange = onOverlay,
            )
            SettingsDivider()
            SettingsIconPickerRow(
                label = "自定义背景图片",
                path = bgPath,
                fallbackIcon = Icons.Filled.Wallpaper,
                onPick = onPickBg,
                onClear = onClearBg,
                titleLabel = "自定义背景图片",
                summaryOn = "已设置背景图片",
                summaryOff = "点击选取一张图片",
            )
            SettingsDivider()
            SettingsSliderRow(
                icon = Icons.Filled.BlurOn,
                title = "背景模糊",
                summary = "${(bgBlur * 100).toInt()}%",
                value = bgBlur,
                valueRange = 0f..1f,
                onValueChange = onBgBlur,
            )
            SettingsDivider()
            SettingsSliderRow(
                icon = Icons.Filled.Wallpaper,
                title = "背景压暗",
                summary = "${(bgScrim * 100).toInt()}%",
                value = bgScrim,
                valueRange = 0f..1f,
                onValueChange = onBgScrim,
            )
        }

        // Tab icon card
        SettingsCard {
            tabSlots.forEachIndexed { index, [slot, label, fallbackIcon] ->
                if (index > 0) SettingsDivider()
                SettingsIconPickerRow(
                    label = label,
                    path = iconPaths[slot].orEmpty(),
                    fallbackIcon = fallbackIcon,
                    onPick = { onPickIcon(slot) },
                    onClear = { onClearIcon(slot) },
                )
            }
        }

        // Bottom navigation card
        SettingsCard {
            SettingsSwitchRow(
                icon = Icons.Filled.BlurOn,
                title = "模糊效果",
                summary = "为悬浮导航栏启用实时背景模糊",
                checked = enableBlur,
                onCheckedChange = onEnableBlur,
            )
            SettingsDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.CallToAction,
                title = "悬浮底部导航栏",
                summary = "使用 M3 风格悬浮胶囊导航栏",
                checked = floatingBar,
                onCheckedChange = onFloatingBar,
            )
        }

        // About card
        SettingsCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { context.startActivity(UpdateActivity.intent(context)) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SettingsRowHead(
                    icon = Icons.Filled.Description,
                    title = "简扫 Lite",
                    summary = "版本 0.1.2 · 点击检查更新",
                )
                Spacer(modifier = Modifier.weight(1f))
                Image(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(scheme.onSurfaceVariant),
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(scheme.surfaceContainer.copy(alpha = customBackgroundSurfaceAlpha()))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = { content() },
    )
}

/** 44dp r12 leading tile + 16sp bold title / 12sp summary. */
@Composable
private fun SettingsRowHead(
    icon: ImageVector,
    title: String,
    summary: String,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(scheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(scheme.onSurface),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
            )
            Text(
                text = summary,
                fontSize = 12.sp,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 58.dp),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(modifier = Modifier.weight(1f)) {
            SettingsRowHead(icon = icon, title = title, summary = summary)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            thumbContent = if (checked) {
                {
                    Image(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                            MaterialTheme.colorScheme.primary
                        ),
                    )
                }
            } else {
                null
            },
        )
    }
}

@Composable
private fun SettingsDropdownRow(
    icon: ImageVector,
    title: String,
    summary: String,
    items: List<String>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val safeIndex = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val scheme = MaterialTheme.colorScheme

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                SettingsRowHead(icon = icon, title = title, summary = summary)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = items.getOrElse(safeIndex) { "" },
                    fontSize = 14.sp,
                    color = scheme.onSurfaceVariant,
                )
                Image(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(scheme.onSurfaceVariant),
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = scheme.surfaceContainerHigh,
        ) {
            items.forEachIndexed { index, text ->
                DropdownMenuItem(
                    text = { Text(text, fontSize = 15.sp, color = scheme.onSurface) },
                    trailingIcon = {
                        if (index == safeIndex) {
                            Image(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(scheme.primary),
                            )
                        }
                    },
                    onClick = {
                        onItemSelected(index)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun SettingsSliderRow(
    icon: ImageVector,
    title: String,
    summary: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SettingsRowHead(icon = icon, title = title, summary = summary)
        DesignSlider(
            value = value,
            valueRange = valueRange,
            onValueChange = onValueChange,
            modifier = Modifier.padding(start = 58.dp, end = 4.dp),
        )
    }
}

@Composable
private fun SettingsIconPickerRow(
    label: String,
    path: String,
    fallbackIcon: ImageVector,
    onPick: () -> Unit,
    onClear: () -> Unit,
    titleLabel: String? = null,
    summaryOn: String = "已自定义图标",
    summaryOff: String = "默认图标",
) {
    val bitmap = rememberTabIconBitmapMaterial(path)
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(scheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    imageVector = fallbackIcon,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(scheme.onSurface),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = titleLabel ?: "$label 图标",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
            )
            Text(
                text = if (path.isNotBlank()) summaryOn else summaryOff,
                fontSize = 12.sp,
                color = scheme.onSurfaceVariant,
            )
        }
        if (path.isNotBlank()) {
            Text(
                text = "清除",
                fontSize = 14.sp,
                color = scheme.primary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onClear)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

/**
 * Custom slider matching the design: 8dp rounded track, thumb as a 5x28dp bar,
 * 6dp end dot. Active track onSurfaceVariant, inactive track surfaceContainerHigh.
 */
@Composable
private fun DesignSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    var rowWidth by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    fun valueAt(x: Float): Float {
        if (rowWidth <= 0) return value
        val f = (x / rowWidth).coerceIn(0f, 1f)
        return valueRange.start + span * f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(30.dp)
            .onSizeChanged { rowWidth = it.width }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures(
                    onDragStart = { offset: Offset ->
                        onValueChange(valueAt(offset.x))
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        onValueChange(valueAt(change.position.x))
                    },
                )
            }
            .pointerInput(valueRange) {
                detectTapGestures { position ->
                    onValueChange(valueAt(position.x))
                }
            },
    ) {
        // Active track
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(fraction)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(scheme.onSurfaceVariant),
        )
        // Inactive track
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxWidth(1f - fraction)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(scheme.surfaceContainerHigh),
        )
        // End dot
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 1.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(scheme.onSurfaceVariant),
        )
        // Thumb bar
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbX(fraction, rowWidth).roundToInt(), 0) }
                .size(5.dp, 28.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(scheme.onSurface),
        )
    }
}

private fun thumbX(fraction: Float, widthPx: Int): Float {
    if (widthPx <= 0) return 0f
    return ((widthPx * fraction) - 2.5f).coerceIn(0f, (widthPx - 5f).coerceAtLeast(0f))
}

@Composable
private fun rememberTabIconBitmapMaterial(path: String): ImageBitmap? {
    val file = path.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.isFile }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = file?.absolutePath) {
        value = if (file != null) {
            withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
            }
        } else {
            null
        }
    }
    return bitmap
}
