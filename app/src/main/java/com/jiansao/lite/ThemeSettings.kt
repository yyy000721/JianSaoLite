package com.jiansao.lite

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.ThemeController
import java.io.File
import androidx.core.content.edit

object AppThemePrefs {
    const val NAME = "jiansao_preferences"
    const val MONET = "monet_enabled"
    const val CARD_ALPHA = "background_card_alpha"
    const val OVERLAY = "background_overlay"
    const val THEME_MODE = "theme_mode"
    const val ENABLE_BLUR = "enable_blur"
    const val FLOATING_BOTTOM_BAR = "enable_floating_bottom_bar"
    const val UI_MODE = "ui_mode"
    const val TAB_ICON_PREFIX = "bottom_bar_icon_"
    const val BG_PATH = "custom_background_path"
    const val BG_BLUR = "custom_background_blur"
    const val BG_SCRIM = "custom_background_scrim"
}

fun Context.appPreferences() = getSharedPreferences(AppThemePrefs.NAME, Context.MODE_PRIVATE)!!

fun Context.savedBackgroundIndex(): Int = appPreferences().getInt("app_backdrop", 0).coerceIn(0, 3)

/** 0 = 跟随系统，1 = 浅色，2 = 深色 */
fun Context.savedThemeMode(): Int =
    appPreferences().getInt(AppThemePrefs.THEME_MODE, 0).coerceIn(0, 2)

fun Context.savedMonetEnabled(): Boolean =
    appPreferences().getBoolean(AppThemePrefs.MONET, false)

fun Context.savedEnableBlur(): Boolean =
    appPreferences().getBoolean(AppThemePrefs.ENABLE_BLUR, true)

fun Context.savedFloatingBottomBar(): Boolean =
    appPreferences().getBoolean(AppThemePrefs.FLOATING_BOTTOM_BAR, false)

/** 0 = Miuix，1 = Material */
fun Context.savedUiMode(): Int =
    appPreferences().getInt(AppThemePrefs.UI_MODE, 0).coerceIn(0, 1)

fun Context.saveUiMode(value: Int) {
    appPreferences().edit { putInt(AppThemePrefs.UI_MODE, value.coerceIn(0, 1))}
}

fun Context.savedBottomBarIconPath(slot: String): String? =
    appPreferences().getString(AppThemePrefs.TAB_ICON_PREFIX + slot, null)
        ?.takeIf { File(it).isFile }

fun Context.saveBottomBarIconPath(slot: String, path: String?) {
    appPreferences().edit {
        if (path == null) remove(AppThemePrefs.TAB_ICON_PREFIX + slot)
        else putString(AppThemePrefs.TAB_ICON_PREFIX + slot, path)
    }
}

/** 自定义背景图片的本地文件路径；null = 未设置或文件已失效。 */
fun Context.savedCustomBackgroundPath(): String? =
    appPreferences().getString(AppThemePrefs.BG_PATH, null)?.takeIf { File(it).isFile }

fun Context.saveCustomBackgroundPath(path: String?) {
    appPreferences().edit {
        if (path == null) remove(AppThemePrefs.BG_PATH)
        else putString(AppThemePrefs.BG_PATH, path)
    }
}

/** 背景模糊强度 0..100（对应 0..40dp 模糊半径，与 SukiSU 一致）。 */
fun Context.savedBackgroundBlurPercent(): Int =
    appPreferences().getInt(AppThemePrefs.BG_BLUR, 50).coerceIn(0, 100)

fun Context.saveBackgroundBlurPercent(value: Int) {
    appPreferences().edit { putInt(AppThemePrefs.BG_BLUR, value.coerceIn(0, 100)) }
}

/** 背景压暗强度 0..100（黑色遮罩透明度百分比）。 */
fun Context.savedBackgroundScrimPercent(): Int =
    appPreferences().getInt(AppThemePrefs.BG_SCRIM, 35).coerceIn(0, 100)

fun Context.saveBackgroundScrimPercent(value: Int) {
    appPreferences().edit { putInt(AppThemePrefs.BG_SCRIM, value.coerceIn(0, 100)) }
}

fun Context.customBackgroundActive(): Boolean = savedCustomBackgroundPath() != null

/** 把相册选中的图片复制到应用私有目录，返回绝对路径；失败返回 null。 */
fun Context.copyUriToCustomBackground(uri: android.net.Uri): String? {
    val dir = File(filesDir, "custom_background")
    if (!dir.isDirectory) dir.mkdirs()
    val target = File(dir, "background_image")
    val copied = runCatching {
        contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } != null
    }.getOrDefault(false)
    return if (copied) target.absolutePath else null
}

fun themeControllerFor(themeMode: Int, monet: Boolean): ThemeController {
    val mode = when (themeMode) {
        1 -> if (monet) ColorSchemeMode.MonetLight else ColorSchemeMode.Light
        2 -> if (monet) ColorSchemeMode.MonetDark else ColorSchemeMode.Dark
        else -> if (monet) ColorSchemeMode.MonetSystem else ColorSchemeMode.System
    }
    return ThemeController(mode)
}

fun appBackgroundColor(index: Int, dark: Boolean): Color {
    val palette = if (dark) listOf(
        Color(0xFF101820), Color(0xFF171522), Color(0xFF101C1B), Color(0xFF201719)
    ) else listOf(
        Color(0xFFF5F7FA), Color(0xFFF1EEFA), Color(0xFFEAF5F3), Color(0xFFFAF0EB)
    )
    return palette[index.coerceIn(0, 3)]
}

@Composable
fun savedAppBackground(context: Context): Color =
    appBackgroundColor(context.savedBackgroundIndex(), isSystemInDarkTheme())

