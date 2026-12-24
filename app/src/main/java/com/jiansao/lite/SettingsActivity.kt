package com.jiansao.lite

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CallToAction
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import java.io.File
import androidx.core.content.edit

internal val BackArrowIcon: ImageVector = ImageVector.Builder(
    name = "Back",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    ) {
        moveTo(15f, 5.5f)
        lineTo(8.5f, 12f)
        lineTo(15f, 18.5f)
    }
}.build()

internal val tabSlots = listOf(
    Triple("home", "首页", HomeNavigationIcon),
    Triple("orders", "订单", OrderNavigationIcon),
    Triple("profile", "个人页", ProfileNavigationIcon),
)

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val preferences = remember { context.appPreferences() }

            var themeMode by remember { mutableIntStateOf(context.savedThemeMode()) }
            var uiMode by remember { mutableIntStateOf(context.savedUiMode()) }
            var monetEnabled by remember { mutableStateOf(context.savedMonetEnabled()) }
            var cardAlpha by remember {
                mutableFloatStateOf(preferences.getFloat(AppThemePrefs.CARD_ALPHA, 0.78f))
            }
            var overlay by remember {
                mutableFloatStateOf(preferences.getFloat(AppThemePrefs.OVERLAY, 0.12f))
            }
            var backdrop by remember { mutableIntStateOf(context.savedBackgroundIndex()) }
            var enableBlur by remember { mutableStateOf(context.savedEnableBlur()) }
            var floatingBar by remember { mutableStateOf(context.savedFloatingBottomBar()) }
            var bgPath by remember { mutableStateOf(context.savedCustomBackgroundPath() ?: "") }
            var bgBlur by remember {
                mutableFloatStateOf(context.savedBackgroundBlurPercent() / 100f)
            }
            var bgScrim by remember {
                mutableFloatStateOf(context.savedBackgroundScrimPercent() / 100f)
            }
            var iconPaths by remember {
                mutableStateOf(tabSlots.associate { it.first to (context.savedBottomBarIconPath(it.first) ?: "") })
            }

            var pendingSlot by rememberSaveable { mutableStateOf<String?>(null) }
            val iconPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri: Uri? ->
                val slot = pendingSlot
                if (uri != null && slot != null) {
                    val target = File(context.filesDir, "bottom_bar_icon_$slot")
                    val copied = runCatching {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            target.outputStream().use { output -> input.copyTo(output) }
                        } != null
                    }.getOrDefault(false)
                    if (copied) {
                        context.saveBottomBarIconPath(slot, target.absolutePath)
                        iconPaths = iconPaths + (slot to target.absolutePath)
                    }
                }
                pendingSlot = null
            }
            val pickIcon: (String) -> Unit = { slot ->
                pendingSlot = slot
                iconPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
            val clearIcon: (String) -> Unit = { slot ->
                context.saveBottomBarIconPath(slot, null)
                iconPaths = iconPaths + (slot to "")
            }

            val bgPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri: Uri? ->
                if (uri != null) {
                    val target = context.copyUriToCustomBackground(uri)
                    if (target != null) {
                        context.saveCustomBackgroundPath(target)
                        bgPath = target
                    }
                }
            }
            val pickBg: () -> Unit = {
                bgPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
            val clearBg: () -> Unit = {
                context.saveCustomBackgroundPath(null)
                bgPath = ""
            }
            val onBgBlurChange: (Float) -> Unit = { value ->
                bgBlur = value
                context.saveBackgroundBlurPercent((value * 100).roundToInt())
            }
            val onBgScrimChange: (Float) -> Unit = { value ->
                bgScrim = value
                context.saveBackgroundScrimPercent((value * 100).roundToInt())
            }

            val dark = when (themeMode) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }
            val appBackground = appBackgroundColor(backdrop, dark)
            val controller = remember(themeMode, monetEnabled) {
                themeControllerFor(themeMode, monetEnabled)
            }

            val onUiModeChange: (Int) -> Unit = { value ->
                uiMode = value.coerceIn(0, 1)
                context.saveUiMode(uiMode)
            }

            MiuixTheme(controller = controller) {
                AppMaterialTheme(dark = dark, monetEnabled = monetEnabled) {
                    if (uiMode == 1) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        CustomBackgroundLayer(
                            path = bgPath.takeIf { it.isNotBlank() },
                            blurPercent = (bgBlur * 100).roundToInt(),
                            scrimPercent = (bgScrim * 100).roundToInt(),
                        )
                        SettingsMaterialContent(
                            themeMode = themeMode,
                            onThemeMode = { value ->
                                themeMode = value
                                preferences.edit { putInt(AppThemePrefs.THEME_MODE, value) }
                            },
                            uiMode = uiMode,
                            onUiMode = onUiModeChange,
                            monetEnabled = monetEnabled,
                            onMonet = { enabled ->
                                monetEnabled = enabled
                                preferences.edit { putBoolean(AppThemePrefs.MONET, enabled)}
                            },
                            cardAlpha = cardAlpha,
                            onCardAlpha = { value ->
                                cardAlpha = value
                                preferences.edit { putFloat(AppThemePrefs.CARD_ALPHA, value)}
                            },
                            overlay = overlay,
                            onOverlay = { value ->
                                overlay = value
                                preferences.edit { putFloat(AppThemePrefs.OVERLAY, value)}
                            },
                            backdrop = backdrop,
                            onBackdrop = { value ->
                                backdrop = value
                                preferences.edit { putInt("app_backdrop", value)}
                            },
                            enableBlur = enableBlur,
                            onEnableBlur = { enabled ->
                                enableBlur = enabled
                                preferences.edit { putBoolean(AppThemePrefs.ENABLE_BLUR, enabled)}
                            },
                            floatingBar = floatingBar,
                            onFloatingBar = { enabled ->
                                floatingBar = enabled
                                preferences.edit {
                                    putBoolean(AppThemePrefs.FLOATING_BOTTOM_BAR, enabled)
                                }
                            },
                            iconPaths = iconPaths,
                            onPickIcon = pickIcon,
                            onClearIcon = clearIcon,
                            bgPath = bgPath,
                            onPickBg = pickBg,
                            onClearBg = clearBg,
                            bgBlur = bgBlur,
                            onBgBlur = onBgBlurChange,
                            bgScrim = bgScrim,
                            onBgScrim = onBgScrimChange,
                            onBack = { finish() }
                        )
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        CustomBackgroundLayer(
                            path = bgPath.takeIf { it.isNotBlank() },
                            blurPercent = (bgBlur * 100).roundToInt(),
                            scrimPercent = (bgScrim * 100).roundToInt(),
                        )
                        Box(modifier = Modifier.fillMaxSize().background(appBackground.copy(alpha = customBackgroundSurfaceAlpha()))) {
                            if (overlay > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = overlay.coerceIn(0f, 1f) * 0.3f))
                                )
                            }
                            SettingsContent(
                                themeMode = themeMode,
                                onThemeMode = { value ->
                                    themeMode = value
                                    preferences.edit {putInt(AppThemePrefs.THEME_MODE, value) }
                                },
                                uiMode = uiMode,
                                onUiMode = onUiModeChange,
                                monetEnabled = monetEnabled,
                                onMonet = { enabled ->
                                    monetEnabled = enabled
                                    preferences.edit {putBoolean(AppThemePrefs.MONET, enabled) }
                                },
                                cardAlpha = cardAlpha,
                                onCardAlpha = { value ->
                                    cardAlpha = value
                                    preferences.edit {putFloat(AppThemePrefs.CARD_ALPHA, value) }
                                },
                                overlay = overlay,
                                onOverlay = { value ->
                                    overlay = value
                                    preferences.edit {putFloat(AppThemePrefs.OVERLAY, value) }
                                },
                                backdrop = backdrop,
                                onBackdrop = { value ->
                                    backdrop = value
                                    preferences.edit {putInt("app_backdrop", value) }
                                },
                                enableBlur = enableBlur,
                                onEnableBlur = { enabled ->
                                    enableBlur = enabled
                                    preferences.edit {
                                        putBoolean(AppThemePrefs.ENABLE_BLUR, enabled)
                                    }
                                },
                                floatingBar = floatingBar,
                                onFloatingBar = { enabled ->
                                    floatingBar = enabled
                                    preferences.edit {
                                            putBoolean(AppThemePrefs.FLOATING_BOTTOM_BAR, enabled)
                                    }
                                },
                                iconPaths = iconPaths,
                                onPickIcon = pickIcon,
                                onClearIcon = clearIcon,
                                bgPath = bgPath,
                                onPickBg = pickBg,
                                onClearBg = clearBg,
                                bgBlur = bgBlur,
                                onBgBlur = onBgBlurChange,
                                bgScrim = bgScrim,
                                onBgScrim = onBgScrimChange,
                                onBack = { finish() }
                            )
                        }
                    }
                }
            }
        }
        }
    }

    companion object {
        fun intent(context: android.content.Context): android.content.Intent =
            android.content.Intent(context, SettingsActivity::class.java)
    }
}

@Composable
private fun SettingsContent(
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
    val context = LocalContext.current
    val scrollBehavior = MiuixScrollBehavior()
    val glassBackdrop = rememberLayerBackdrop(
        backgroundColor = colorScheme.surface
    )
    val topInsets = WindowInsets.systemBars
        .add(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            GlassTopAppBar(
                title = "设置",
                contentModifier = Modifier.windowInsetsPadding(topInsets),
                expandable = true,
                progressiveBlur = true,
                backdrop = glassBackdrop,
                largeTitle = "设置",
                subtitle = "",
                scrollBehavior = scrollBehavior,
                defaultWindowInsetsPadding = false,
                navigationIcon = {
                    GlassIconButton(onClick = onBack) {
                        Icon(
                            imageVector = BackArrowIcon,
                            contentDescription = "返回",
                            tint = colorScheme.onBackground,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                },
                actions = {}
            )
        },
        contentWindowInsets = WindowInsets.systemBars
            .add(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal)
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxHeight().layerBackdrop(glassBackdrop)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .scrollEndHaptic()
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .padding(horizontal = 12.dp),
                contentPadding = innerPadding,
                overscrollEffect = null,
            ) {
                item {
                    Card(
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .fillMaxWidth(),
                        colors = settingsCardColors(cardAlpha)
                    ) {
                        OverlayDropdownPreference(
                            title = "界面模式",
                            summary = "在 Miuix 与 Material 风格之间切换",
                            items = listOf("Miuix", "Material"),
                            startAction = {
                                Icon(
                                    Icons.Rounded.DisplaySettings,
                                    modifier = Modifier.padding(end = 6.dp),
                                    contentDescription = "界面模式",
                                    tint = colorScheme.onBackground
                                )
                            },
                            selectedIndex = uiMode.coerceIn(0, 1),
                            onSelectedIndexChange = onUiMode
                        )
                        OverlayDropdownPreference(
                            title = "主题模式",
                            summary = "跟随系统、浅色或深色外观",
                            items = listOf("跟随系统", "浅色", "深色"),
                            startAction = {
                                Icon(
                                    Icons.Rounded.DisplaySettings,
                                    modifier = Modifier.padding(end = 6.dp),
                                    contentDescription = "主题模式",
                                    tint = colorScheme.onBackground
                                )
                            },
                            selectedIndex = themeMode.coerceIn(0, 2),
                            onSelectedIndexChange = onThemeMode
                        )
                        SwitchPreference(
                            title = "Monet 动态取色",
                            summary = "使用系统壁纸提取的主题色",
                            startAction = {
                                Icon(
                                    Icons.Rounded.Wallpaper,
                                    modifier = Modifier.padding(end = 6.dp),
                                    contentDescription = "Monet 动态取色",
                                    tint = colorScheme.onBackground
                                )
                            },
                            checked = monetEnabled,
                            onCheckedChange = onMonet
                        )
                        OverlayDropdownPreference(
                            title = "背景颜色",
                            summary = "应用整体背景色调",
                            items = listOf("晨雾蓝", "暮光紫", "薄荷绿", "暖杏色"),
                            startAction = {
                                Icon(
                                    Icons.Rounded.Palette,
                                    modifier = Modifier.padding(end = 6.dp),
                                    contentDescription = "背景颜色",
                                    tint = colorScheme.onBackground
                                )
                            },
                            selectedIndex = backdrop.coerceIn(0, 3),
                            onSelectedIndexChange = onBackdrop
                        )
                        SliderSection(
                            title = "卡片不透明度",
                            summary = "${(cardAlpha * 100).toInt()}%",
                            value = cardAlpha,
                            valueRange = 0.3f..1f,
                            onValueChange = onCardAlpha,
                            onValueChangeFinished = {}
                        )
                        SliderSection(
                            title = "背景遮罩阴暗",
                            summary = "${(overlay * 100).toInt()}%",
                            value = overlay,
                            valueRange = 0f..1f,
                            onValueChange = onOverlay,
                            onValueChangeFinished = {}
                        )
                        HorizontalDivider()
                        val bgBitmap = rememberTabIconBitmap(bgPath)
                        BasicComponent(
                            title = "自定义背景图片",
                            summary = if (bgPath.isNotBlank()) "已设置背景图片" else "点击选取一张图片",
                            startAction = {
                                if (bgBitmap != null) {
                                    Image(
                                        bitmap = bgBitmap,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .padding(end = 6.dp)
                                            .size(24.dp)
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.Wallpaper,
                                        modifier = Modifier.padding(end = 6.dp),
                                        contentDescription = "自定义背景图片",
                                        tint = colorScheme.onBackground
                                    )
                                }
                            },
                            endActions = {
                                if (bgPath.isNotBlank()) {
                                    TextButton(text = "清除", onClick = onClearBg)
                                }
                            },
                            onClick = onPickBg
                        )
                        SliderSection(
                            title = "背景模糊",
                            summary = "${(bgBlur * 100).toInt()}%",
                            value = bgBlur,
                            valueRange = 0f..1f,
                            onValueChange = onBgBlur,
                            onValueChangeFinished = {}
                        )
                        SliderSection(
                            title = "背景压暗",
                            summary = "${(bgScrim * 100).toInt()}%",
                            value = bgScrim,
                            valueRange = 0f..1f,
                            onValueChange = onBgScrim,
                            onValueChangeFinished = {}
                        )
                    }
                }

                item {
                    Card(
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .fillMaxWidth(),
                        colors = settingsCardColors(cardAlpha)
                    ) {
                        tabSlots.forEachIndexed { index, [slot, label, fallbackIcon] ->
                            val path = iconPaths[slot].orEmpty()
                            val bitmap = rememberTabIconBitmap(path)
                            BasicComponent(
                                title = "$label 图标",
                                summary = if (path.isNotBlank()) "已自定义图标" else "默认图标",
                                startAction = {
                                    if (bitmap != null) {
                                        Image(
                                            bitmap = bitmap,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .padding(end = 6.dp)
                                                .size(24.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = fallbackIcon,
                                            modifier = Modifier.padding(end = 6.dp),
                                            contentDescription = null,
                                            tint = colorScheme.onBackground
                                        )
                                    }
                                },
                                endActions = {
                                    if (path.isNotBlank()) {
                                        TextButton(
                                            text = "清除",
                                            onClick = { onClearIcon(slot) }
                                        )
                                    }
                                },
                                onClick = { onPickIcon(slot) }
                            )
                            if (index != tabSlots.lastIndex) {
                                HorizontalDivider()
                            }
                        }
                        HorizontalDivider()
                        SwitchPreference(
                            title = "模糊效果",
                            summary = "为底部玻璃导航栏启用实时背景模糊",
                            startAction = {
                                Icon(
                                    Icons.Rounded.BlurOn,
                                    modifier = Modifier.padding(end = 6.dp),
                                    contentDescription = "模糊效果",
                                    tint = colorScheme.onBackground
                                )
                            },
                            checked = enableBlur,
                            onCheckedChange = onEnableBlur
                        )
                        SwitchPreference(
                            title = "悬浮底部导航栏",
                            summary = "使用悬浮胶囊导航栏，支持滑动切换",
                            startAction = {
                                Icon(
                                    Icons.Rounded.CallToAction,
                                    modifier = Modifier.padding(end = 6.dp),
                                    contentDescription = "悬浮底部导航栏",
                                    tint = colorScheme.onBackground
                                )
                            },
                            checked = floatingBar,
                            onCheckedChange = onFloatingBar
                        )
                    }
                }

                item {
                    Card(
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .padding(bottom = 24.dp)
                            .fillMaxWidth(),
                        colors = settingsCardColors(cardAlpha)
                    ) {
                        BasicComponent(
                            title = "简扫 Lite",
                            summary = "版本 0.1.2 · 点击检查更新",
                            startAction = {
                                Icon(
                                    Icons.Rounded.Description,
                                    modifier = Modifier.padding(end = 6.dp),
                                    contentDescription = "简扫 Lite",
                                    tint = colorScheme.onBackground
                                )
                            },
                            onClick = {
                                context.startActivity(UpdateActivity.intent(context))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun settingsCardColors(cardAlpha: Float) = CardDefaults.defaultColors(
    color = colorScheme.surfaceContainer.copy(alpha = cardAlpha.coerceIn(0.3f, 1f)),
    contentColor = colorScheme.onSurfaceContainer
)

@Composable
private fun SliderSection(
    title: String,
    summary: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = colorScheme.onSurface
        )
        Text(
            text = summary,
            fontSize = 13.sp,
            color = colorScheme.onSurfaceVariantSummary
        )
        Spacer(Modifier.height(8.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
        )
    }
}

@Composable
private fun rememberTabIconBitmap(path: String): ImageBitmap? {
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
