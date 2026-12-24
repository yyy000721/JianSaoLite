/*
 * 更新页转场共用的缓动与背景压暗常量（照搬自 NexioUI OobeEasings/MorphTransition 中用到的部分）
 */
package com.jiansao.lite.motion

import androidx.compose.animation.core.Easing
import kotlin.math.pow

/** 三次方缓出。 */
val OobeCubicOutEasing = Easing { fraction ->
    1f - (1f - fraction) * (1f - fraction) * (1f - fraction)
}

/** 四次方（4.5 次）缓出，起步快、末段缓。 */
val OobeQuartOutEasing = Easing { fraction ->
    val inverse = 1f - fraction
    1f - inverse.pow(4.5f)
}

/** 背景快照的收缩比例，1 为不缩。 */
const val MORPH_BACKGROUND_SHRINK = 0.9f

/** 背景压暗峰值（深色模式）：黑幕 alpha = 展开进度 × 该值。 */
const val MORPH_BACKGROUND_DIM = 0.5f

/** 浅色模式的背景压暗峰值，比深色弱。 */
const val MORPH_BACKGROUND_DIM_LIGHT = 0.45f
