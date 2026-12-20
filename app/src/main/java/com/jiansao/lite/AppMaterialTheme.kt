package com.jiansao.lite

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp


/**
 * Material 3 color scheme following m3.material.io:
 * - Android 12+ with Monet enabled: wallpaper-derived dynamic tonal palette
 *   ([dynamicLightColorScheme] / [dynamicDarkColorScheme]).
 * - Otherwise: the official Material 3 baseline tonal palette.
 */
@Composable
fun rememberMaterialColorScheme(dark: Boolean, monetEnabled: Boolean): ColorScheme {
    val context = LocalContext.current
    val useDynamic = monetEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    return when {
        useDynamic && dark -> dynamicDarkColorScheme(context)
        useDynamic -> dynamicLightColorScheme(context)
        dark -> AppMaterialDarkScheme
        else -> AppMaterialLightScheme
    }
}

private val AppMaterialLightScheme: ColorScheme = lightColorScheme()
private val AppMaterialDarkScheme: ColorScheme = darkColorScheme()

/**
 * Material 3 type scale. Uses the platform default typeface so Chinese glyphs render with the
 * system CJK font while Latin/digits keep Roboto metrics.
 */
private val AppMaterialTypography: Typography = Typography().let { base ->
    fun TextStyle.cjk() = copy(fontFamily = FontFamily.Default)
    base.copy(
        displayLarge = base.displayLarge.cjk(),
        displayMedium = base.displayMedium.cjk(),
        displaySmall = base.displaySmall.cjk(),
        headlineLarge = base.headlineLarge.cjk(),
        headlineMedium = base.headlineMedium.cjk(),
        headlineSmall = base.headlineSmall.cjk(),
        titleLarge = base.titleLarge.cjk().copy(fontWeight = FontWeight.Medium),
        titleMedium = base.titleMedium.cjk().copy(fontWeight = FontWeight.Medium),
        titleSmall = base.titleSmall.cjk().copy(fontWeight = FontWeight.Medium),
        bodyLarge = base.bodyLarge.cjk(),
        bodyMedium = base.bodyMedium.cjk(),
        bodySmall = base.bodySmall.cjk(),
        labelLarge = base.labelLarge.cjk().copy(fontWeight = FontWeight.Medium),
        labelMedium = base.labelMedium.cjk().copy(fontWeight = FontWeight.Medium),
        labelSmall = base.labelSmall.cjk().copy(fontWeight = FontWeight.Medium),
    )
}

/** Material 3 shape scale (extra small 8 → extra large 28 in the expressive update). */
private val AppMaterialShapes: Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AppMaterialTheme(
    dark: Boolean,
    monetEnabled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val scheme = rememberMaterialColorScheme(dark = dark, monetEnabled = monetEnabled)
    MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = MotionScheme.expressive(),
        typography = AppMaterialTypography,
        shapes = AppMaterialShapes,
        content = content,
    )
}