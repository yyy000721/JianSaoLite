package com.jiansao.lite

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** 背景模糊 100% 对应的最大模糊半径（与 SukiSU 的 BACKGROUND_BLUR_MAX_RADIUS_DP 一致）。 */
const val CUSTOM_BG_MAX_BLUR_DP = 40f

/**
 * 解码自定义背景图片文件；大图按比例降采样，避免整屏 Bitmap 占用过多内存。
 * key 为路径 + 文件修改时间，替换图片后自动重新加载。
 */
@Composable
fun rememberCustomBackgroundBitmap(path: String?): ImageBitmap? {
    val file = remember(path) { path?.let(::File)?.takeIf { it.isFile } }
    val stamp = file?.lastModified() ?: 0L
    val bitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = file?.absolutePath,
        key2 = stamp,
    ) {
        value = if (file == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, bounds)
                    var sample = 1
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                    while (maxDim / (sample * 2) >= 1440) sample *= 2
                    val options = BitmapFactory.Options().apply { inSampleSize = sample }
                    BitmapFactory.decodeFile(file.absolutePath, options)?.asImageBitmap()
                }.getOrNull()
            }
        }
    }
    return bitmap
}

/**
 * 全屏自定义背景层：Crop 铺满 + 可调模糊 + 黑色压暗遮罩。
 * 未设置图片时不绘制任何内容。
 */
@Composable
fun CustomBackgroundLayer(
    path: String?,
    blurPercent: Int,
    scrimPercent: Int,
    modifier: Modifier = Modifier,
) {
    val bitmap = rememberCustomBackgroundBitmap(path)
    if (bitmap == null) return
    val radius = (CUSTOM_BG_MAX_BLUR_DP * blurPercent.coerceIn(0, 100) / 100f).dp
    Image(
        bitmap = bitmap,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .fillMaxSize()
            .then(if (radius > 0.dp) Modifier.blur(radius) else Modifier),
    )
    val scrim = scrimPercent.coerceIn(0, 100)
    if (scrim > 0) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrim / 100f))
        )
    }
}

/**
 * 自定义背景生效时页面/卡片用的半透明系数（取现有的“卡片不透明度”设置，
 * 与 SukiSU 的 surfaceColor.copy(alpha = cardAlpha) 行为一致）；未设置背景时返回 1f。
 */
@Composable
fun customBackgroundSurfaceAlpha(): Float {
    val context = LocalContext.current
    if (!context.customBackgroundActive()) return 1f
    return context.appPreferences()
        .getFloat(AppThemePrefs.CARD_ALPHA, 0.78f)
        .coerceIn(0.3f, 1f)
}
