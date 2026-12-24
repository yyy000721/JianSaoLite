package com.jiansao.lite

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card as MaterialCard
import androidx.compose.material3.CardDefaults as MaterialCardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold as MaterialScaffold
import androidx.compose.material3.Text as MaterialText
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import java.io.File
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme

data class AppUiConfig(
    val uiMode: Int,
    val dark: Boolean,
    val cardAlpha: Float,
    val overlay: Float,
    val appBackground: Color,
)

/** Shared page shell: applies saved theme mode, Monet, UI mode (Miuix / Material) and background. */
@Composable
fun AppThemedPage(content: @Composable (AppUiConfig) -> Unit) {
    val context = LocalContext.current
    val preferences = remember { context.appPreferences() }
    val themeMode = context.savedThemeMode()
    val uiMode = context.savedUiMode()
    val monetEnabled = context.savedMonetEnabled()
    val cardAlpha = preferences.getFloat(AppThemePrefs.CARD_ALPHA, 0.78f).coerceIn(0.3f, 1f)
    val overlay = preferences.getFloat(AppThemePrefs.OVERLAY, 0.12f)
    val backdrop = context.savedBackgroundIndex()
    val dark = when (themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val appBackground = appBackgroundColor(backdrop, dark)
    val controller = remember(themeMode, monetEnabled) {
        themeControllerFor(themeMode, monetEnabled)
    }

    MiuixTheme(controller = controller) {
        AppMaterialTheme(dark = dark, monetEnabled = monetEnabled) {
            val config = AppUiConfig(uiMode, dark, cardAlpha, overlay, appBackground)
            // 回到前台时刷新一次背景图设置，保证从设置页返回后立即生效。
            val lifecycleOwner = LocalLifecycleOwner.current
            var bgVersion by remember { mutableIntStateOf(0) }
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) bgVersion++
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            val bgPath = remember(bgVersion) { context.savedCustomBackgroundPath() }
            val bgBlur = remember(bgVersion) { context.savedBackgroundBlurPercent() }
            val bgScrim = remember(bgVersion) { context.savedBackgroundScrimPercent() }
            val bgActive = bgPath != null
            // Material 3 pages live on the `surface` role; Miuix keeps its custom backdrop.
            val basePageColor = if (uiMode == 1) {
                MaterialTheme.colorScheme.surface
            } else {
                appBackground
            }
            val pageColor = if (bgActive) {
                basePageColor.copy(alpha = cardAlpha)
            } else {
                basePageColor
            }
            Box(modifier = Modifier.fillMaxSize()) {
                CustomBackgroundLayer(path = bgPath, blurPercent = bgBlur, scrimPercent = bgScrim)
                Box(modifier = Modifier.fillMaxSize().background(pageColor)) {
                    if (uiMode == 0 && overlay > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = overlay.coerceIn(0f, 1f) * 0.3f))
                        )
                    }
                    content(config)
                }
            }
        }
    }
}

/** Resolved design tokens for the active UI mode. */
data class AppColors(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val surfaceHighest: Color,
    val surfaceContainer: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val error: Color,
    val onError: Color,
    val tertiary: Color,
)

@Composable
fun rememberAppColors(uiMode: Int, cardAlpha: Float): AppColors {
    val m = MiuixTheme.colorScheme
    val mat = MaterialTheme.colorScheme
    val alpha = cardAlpha.coerceIn(0.3f, 1f)
    return if (uiMode == 1) {
        // Material 3 tonal roles exactly as the design export:
        // list cards sit on surfaceContainer (#211F26), emphasized containers on
        // surfaceContainerHigh (#2B2930), dialogs/menus on surfaceContainer.
        // 自定义背景生效时卡片带透明度，让背景图透出来。
        val bgAlpha = customBackgroundSurfaceAlpha()
        AppColors(
            primary = mat.primary,
            onPrimary = mat.onPrimary,
            primaryContainer = mat.primaryContainer,
            onPrimaryContainer = mat.onPrimaryContainer,
            secondaryContainer = mat.secondaryContainer,
            onSecondaryContainer = mat.onSecondaryContainer,
            surface = mat.surfaceContainer.copy(alpha = bgAlpha),
            surfaceHigh = mat.surfaceContainerHigh.copy(alpha = bgAlpha),
            surfaceHighest = mat.surfaceContainerHighest.copy(alpha = bgAlpha),
            surfaceContainer = mat.surfaceContainer,
            onSurface = mat.onSurface,
            onSurfaceVariant = mat.onSurfaceVariant,
            outline = mat.outlineVariant,
            error = mat.error,
            onError = mat.onError,
            tertiary = mat.tertiary,
        )
    } else {
        AppColors(
            primary = m.primary,
            onPrimary = m.onPrimary,
            primaryContainer = m.primaryContainer,
            onPrimaryContainer = m.onPrimaryContainer,
            secondaryContainer = m.secondaryContainer,
            onSecondaryContainer = m.onSecondaryContainer,
            surface = m.surfaceContainer.copy(alpha = alpha),
            surfaceHigh = m.surfaceContainerHigh.copy(alpha = alpha),
            surfaceHighest = m.surfaceContainerHighest.copy(alpha = alpha),
            surfaceContainer = m.surfaceContainer,
            onSurface = m.onSurface,
            onSurfaceVariant = m.onSurfaceSecondary,
            outline = m.dividerLine,
            error = m.error,
            onError = m.onError,
            tertiary = m.secondary,
        )
    }
}

/** 顶部栏「更多」三点图标（material-icons-core 不含 MoreVert，自绘 24dp 版本）。 */
private val MoreVertIcon: ImageVector = ImageVector.Builder(
    name = "MoreVert",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    path(fill = SolidColor(Color.Black)) {
        // M12 8c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm0 2c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2zm0 6c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2z
        moveTo(12f, 8f)
        curveTo(13.1f, 8f, 14f, 7.1f, 14f, 6f)
        curveTo(14f, 4.9f, 13.1f, 4f, 12f, 4f)
        curveTo(10.9f, 4f, 10f, 4.9f, 10f, 6f)
        curveTo(10f, 7.1f, 10.9f, 8f, 12f, 8f)
        close()
        moveTo(12f, 10f)
        curveTo(10.9f, 10f, 10f, 10.9f, 10f, 12f)
        curveTo(10f, 13.1f, 10.9f, 14f, 12f, 14f)
        curveTo(13.1f, 14f, 14f, 13.1f, 14f, 12f)
        curveTo(14f, 10.9f, 13.1f, 10f, 12f, 10f)
        close()
        moveTo(12f, 16f)
        curveTo(10.9f, 16f, 10f, 16.9f, 10f, 18f)
        curveTo(10f, 19.1f, 10.9f, 20f, 12f, 20f)
        curveTo(13.1f, 20f, 14f, 19.1f, 14f, 18f)
        curveTo(14f, 16.9f, 13.1f, 16f, 12f, 16f)
        close()
    }
}.build()

private val PageLayoutIcon: ImageVector = ImageVector.Builder(
    name = "Layout",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ) {
        moveTo(4f, 6f)
        lineTo(20f, 6f)
        moveTo(4f, 12f)
        lineTo(20f, 12f)
        moveTo(4f, 18f)
        lineTo(20f, 18f)
    }
}.build()

@Composable
private fun AppBarCircleIconButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
fun AppPageScaffold(
    uiConfig: AppUiConfig,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    onRefresh: (() -> Unit)? = null,
    refreshEnabled: Boolean = true,
    onLayout: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val uiMode = uiConfig.uiMode
    if (uiMode == 1) {
        // Design shell: 64dp top bar with 40dp circular icon buttons, then a 32sp page
        // header with a 14sp subtitle, all on the plain surface background.
        val scheme = MaterialTheme.colorScheme
        MaterialScaffold(
            containerColor = scheme.surface.copy(alpha = customBackgroundSurfaceAlpha()),
            contentWindowInsets = WindowInsets.systemBars
                .add(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Horizontal),
        ) { _ ->
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp)
                        .height(64.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppBarCircleIconButton(onClick = onBack) {
                        Image(
                            imageVector = BackArrowIcon,
                            contentDescription = "返回",
                            modifier = Modifier.size(22.dp),
                            colorFilter = ColorFilter.tint(scheme.onSurface),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (onMenu != null) {
                        AppBarCircleIconButton(onClick = onMenu) {
                            Image(
                                imageVector = MoreVertIcon,
                                contentDescription = "更多",
                                modifier = Modifier.size(22.dp),
                                colorFilter = ColorFilter.tint(scheme.onSurface),
                            )
                        }
                    }
                    if (onLayout != null) {
                        AppBarCircleIconButton(onClick = onLayout) {
                            Image(
                                imageVector = PageLayoutIcon,
                                contentDescription = "排列",
                                modifier = Modifier.size(22.dp),
                                colorFilter = ColorFilter.tint(scheme.onSurface),
                            )
                        }
                    }
                    if (onRefresh != null) {
                        AppBarCircleIconButton(
                            onClick = { if (refreshEnabled) onRefresh() },
                        ) {
                            Image(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "刷新",
                                modifier = Modifier.size(22.dp),
                                colorFilter = ColorFilter.tint(
                                    scheme.onSurface.copy(alpha = if (refreshEnabled) 1f else 0.38f)
                                ),
                            )
                        }
                    }
                }
                if (title.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(top = 4.dp, bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AppText(
                            text = title,
                            uiMode = uiMode,
                            color = scheme.onSurface,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        if (subtitle.isNotBlank()) {
                            AppText(
                                text = subtitle,
                                uiMode = uiMode,
                                color = scheme.onSurfaceVariant,
                                fontSize = 14.sp,
                                maxLines = 2,
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    content()
                }
            }
        }
        return
    }

    val scrollBehavior = MiuixScrollBehavior()
    val glassBackdrop = rememberLayerBackdrop(backgroundColor = uiConfig.appBackground)
    val topInsets = WindowInsets.systemBars
        .add(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    val scheme = MiuixTheme.colorScheme

    MiuixScaffold(
        containerColor = Color.Transparent,
        topBar = {
            GlassTopAppBar(
                title = title,
                contentModifier = Modifier.windowInsetsPadding(topInsets),
                expandable = true,
                progressiveBlur = true,
                backdrop = glassBackdrop,
                largeTitle = title,
                subtitle = subtitle,
                scrollBehavior = scrollBehavior,
                defaultWindowInsetsPadding = false,
                navigationIcon = {
                    GlassIconButton(onClick = onBack) {
                        MiuixIcon(
                            imageVector = BackArrowIcon,
                            contentDescription = "返回",
                            tint = scheme.onBackground,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                },
                actions = {
                    if (onMenu != null) {
                        GlassIconButton(onClick = onMenu) {
                            MiuixIcon(
                                imageVector = MoreVertIcon,
                                contentDescription = "更多",
                                tint = scheme.onBackground,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    if (onLayout != null) {
                        GlassIconButton(onClick = onLayout) {
                            MiuixIcon(
                                imageVector = PageLayoutIcon,
                                contentDescription = "排列",
                                tint = scheme.onBackground,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    if (onRefresh != null) {
                        GlassIconButton(onClick = { if (refreshEnabled) onRefresh() }) {
                            MiuixIcon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "刷新",
                                tint = scheme.onBackground.copy(alpha = if (refreshEnabled) 1f else 0.4f),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                },
            )
        },
        contentWindowInsets = WindowInsets.systemBars
            .add(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .layerBackdrop(glassBackdrop)
                .padding(innerPadding)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
        ) {
            content()
        }
    }
}

/** Picks the nearest Material 3 type-scale role for a fontSize requested by shared layouts. */
private fun materialTypeStyle(fontSize: TextUnit, fontWeight: FontWeight, typography: Typography): TextStyle {
    val size = fontSize.value
    val base = when {
        size >= 30f -> typography.displaySmall
        size >= 24f -> typography.headlineMedium
        size >= 21f -> typography.headlineSmall
        size >= 18f -> typography.titleLarge
        size >= 16f -> typography.titleMedium
        size >= 14f -> if (fontWeight >= FontWeight.Medium) typography.labelLarge else typography.bodyMedium
        size >= 12f -> typography.bodySmall
        else -> typography.labelSmall
    }
    return base
}

@Composable
fun AppText(
    text: String,
    uiMode: Int,
    color: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight = FontWeight.Normal,
    textAlign: TextAlign = TextAlign.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    lineHeight: TextUnit = TextUnit.Unspecified,
) {
    if (uiMode == 1) {
        val typography = MaterialTheme.typography
        val typeStyle = materialTypeStyle(fontSize, fontWeight, typography)
        val resolvedLineHeight = if (lineHeight != TextUnit.Unspecified) {
            lineHeight
        } else if (typeStyle.lineHeight.isSp) {
            // Keep the larger of the M3 canonical line height and the requested size * 1.35.
            val wanted = fontSize.value * 1.35f
            if (typeStyle.lineHeight.value >= wanted) typeStyle.lineHeight else wanted.sp
        } else {
            fontSize * 1.35f
        }
        MaterialText(
            text = text,
            modifier = modifier,
            color = color,
            textAlign = textAlign,
            overflow = overflow,
            maxLines = maxLines,
            style = typeStyle.copy(
                fontSize = fontSize,
                fontWeight = fontWeight,
                lineHeight = resolvedLineHeight,
            ),
        )
    } else {
        MiuixText(
            text = text,
            modifier = modifier,
            color = color,
            fontSize = fontSize,
            fontWeight = fontWeight,
            textAlign = textAlign,
            lineHeight = lineHeight,
            overflow = overflow,
            maxLines = maxLines,
        )
    }
}

@Composable
fun AppCard(
    uiMode: Int,
    colors: AppColors,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (uiMode == 1) {
        val cardColors = MaterialCardDefaults.cardColors(
            containerColor = colors.surface,
            contentColor = colors.onSurface,
        )
        val shape = RoundedCornerShape(cornerRadius)
        val elevation = MaterialCardDefaults.cardElevation(defaultElevation = 0.dp)
        if (onClick != null) {
            MaterialCard(
                onClick = onClick,
                modifier = modifier,
                shape = shape,
                colors = cardColors,
                elevation = elevation,
            ) {
                Column(
                    modifier = Modifier.padding(contentPadding),
                    content = content,
                )
            }
        } else {
            MaterialCard(
                modifier = modifier,
                shape = shape,
                colors = cardColors,
                elevation = elevation,
            ) {
                Column(
                    modifier = Modifier.padding(contentPadding),
                    content = content,
                )
            }
        }
    } else {
        val cardModifier = if (onClick != null) {
            modifier
                .clip(RoundedCornerShape(cornerRadius))
                .clickable(onClick = onClick)
        } else {
            modifier
        }
        Card(
            modifier = cardModifier,
            cornerRadius = cornerRadius,
            insideMargin = contentPadding,
            colors = CardDefaults.defaultColors(
                color = colors.surface,
                contentColor = colors.onSurface,
            ),
            content = content,
        )
    }
}

@Composable
fun AppChoiceChip(
    uiMode: Int,
    colors: AppColors,
    selected: Boolean,
    label: String,
    supporting: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enlarged: Boolean = false,
) {
    if (uiMode == 1) {
        // Design chip: 52dp tall, r20. Selected = secondaryContainer fill with bold label;
        // unselected = transparent with a 1.5dp outline border. No leading check icon.
        val scheme = MaterialTheme.colorScheme
        val shape = RoundedCornerShape(20.dp)
        val background = if (selected) scheme.secondaryContainer else Color.Transparent
        val borderColor = if (selected) Color.Transparent else scheme.outline
        val labelColor = if (selected) scheme.onSecondaryContainer else scheme.onSurface
        val supportingColor = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant
        Row(
            modifier = modifier
                .clip(shape)
                .background(background)
                .border(BorderStroke(1.5.dp, borderColor), shape)
                .clickable(onClick = onClick)
                .heightIn(min = if (enlarged) 56.dp else 52.dp)
                .padding(
                    horizontal = when {
                        enlarged -> 14.dp
                        selected -> 12.dp
                        else -> 10.dp
                    },
                    vertical = if (enlarged) 12.dp else 10.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.Center) {
                AppText(
                    text = label,
                    uiMode = uiMode,
                    color = labelColor,
                    fontSize = if (enlarged) 13.sp else 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                )
                if (!supporting.isNullOrBlank()) {
                    AppText(
                        text = supporting,
                        uiMode = uiMode,
                        color = supportingColor,
                        fontSize = if (enlarged) 11.sp else 10.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    } else {
        val background = if (selected) colors.primary else colors.surfaceHigh
        val labelColor = if (selected) colors.onPrimary else colors.onSurface
        val supportingColor = if (selected) colors.onPrimary else colors.onSurfaceVariant
        Column(
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .background(background)
                .clickable(onClick = onClick)
                .padding(
                    horizontal = if (enlarged) 16.dp else 14.dp,
                    vertical = if (enlarged) 12.dp else 10.dp
                )
        ) {
            AppText(
                text = label,
                uiMode = uiMode,
                color = labelColor,
                fontSize = if (enlarged) 15.sp else 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
            if (!supporting.isNullOrBlank()) {
                AppText(
                    text = supporting,
                    uiMode = uiMode,
                    color = supportingColor,
                    fontSize = if (enlarged) 12.sp else 11.sp,
                )
            }
        }
    }
}

@Composable
fun AppActionButton(
    text: String,
    uiMode: Int,
    colors: AppColors,
    filled: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
) {
    if (uiMode == 1) {
        val contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
        val buttonColors = when {
            danger -> ButtonDefaults.buttonColors(
                containerColor = colors.error,
                contentColor = colors.onError,
            )
            filled -> ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
            )
            else -> ButtonDefaults.filledTonalButtonColors(
                containerColor = colors.secondaryContainer,
                contentColor = colors.onSecondaryContainer,
            )
        }
        val label: @Composable () -> Unit = {
            MaterialText(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                textAlign = TextAlign.Center,
            )
        }
        if (filled || danger) {
            Button(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                shape = CircleShape,
                colors = buttonColors,
                contentPadding = contentPadding,
            ) {
                label()
            }
        } else {
            FilledTonalButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                shape = CircleShape,
                colors = buttonColors,
                contentPadding = contentPadding,
            ) {
                label()
            }
        }
        return
    }

    val background = when {
        !enabled -> colors.secondaryContainer.copy(alpha = 0.5f)
        danger -> colors.error
        filled -> colors.primary
        else -> colors.secondaryContainer
    }
    val contentColor = when {
        !enabled -> colors.onSurfaceVariant
        danger -> colors.onError
        filled -> colors.onPrimary
        else -> colors.onSecondaryContainer
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        AppText(
            text = text,
            uiMode = uiMode,
            color = contentColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }
}

fun appDialogCorner(uiMode: Int): Dp = if (uiMode == 1) 28.dp else 26.dp

/**
 * Status badge for device list rows.
 * Material mode: 28dp pill — running on errorContainer, reserved on tertiaryContainer,
 * ready on a subtle raised container with primary content (matches the design export).
 * Miuix mode: plain colored label as before (fallbackColor from the caller's palette).
 */
@Composable
fun AppStatusBadge(
    uiMode: Int,
    colors: AppColors,
    label: String,
    status: String,
    fallbackColor: Color,
    modifier: Modifier = Modifier,
) {
    if (uiMode != 1) {
        AppText(
            text = label,
            uiMode = uiMode,
            color = fallbackColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = modifier,
        )
        return
    }
    val scheme = MaterialTheme.colorScheme
    val [container, content] = when (status) {
        "running" -> scheme.errorContainer to scheme.onErrorContainer
        "reserved" -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        "ready" -> colors.surfaceHigh to scheme.primary
        else -> colors.surfaceHigh to scheme.onSurfaceVariant
    }
    Row(
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(container)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(content)
        )
        MaterialText(
            text = label,
            color = content,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            maxLines = 1,
        )
    }
}

/** 48dp circular icon tile used by Material device list rows (secondaryContainer). */
@Composable
fun AppListIconBadge(
    uiMode: Int,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    if (uiMode != 1) return
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(scheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            colorFilter = ColorFilter.tint(scheme.onSecondaryContainer),
        )
    }
}

/**
 * Full-width segmented control (design: 44dp laundry floors / 40dp settings rows,
 * outlined container, selected segment filled with secondaryContainer).
 */
@Composable
fun AppSegmentedControl(
    uiMode: Int,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    labelSize: TextUnit = 13.sp,
) {
    if (uiMode != 1 || options.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(height / 2)
    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .border(BorderStroke(1.5.dp, scheme.outline), shape),
    ) {
        options.forEachIndexed { index, option ->
            val selected = index == safeIndex
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if (selected) scheme.secondaryContainer else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            ) {
                if (selected) {
                    Image(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        colorFilter = ColorFilter.tint(scheme.onSecondaryContainer),
                    )
                }
                MaterialText(
                    text = option,
                    color = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = labelSize),
                    maxLines = 1,
                )
            }
        }
    }
}




