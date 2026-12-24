package com.jiansao.lite.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer

/**
 * 保留的绘制图层，可限定到其局部像素坐标中的一块区域，作为形变 / 转场的快照源
 * （照搬自 NexioUI TransitionLayerSnapshot，只保留本项目用到的类与绘制函数）。
 *
 * [frozen] 在 Android 上是硬件位图，只能上屏绘制，喂给软件 canvas 会抛
 * `Software rendering doesn't support hardware bitmaps`。
 */
class TransitionLayerSnapshot(
    val layer: GraphicsLayer,
    val bounds: Rect? = null,
) {
    /** 源区域：给了 [bounds] 用它，否则取整层尺寸。 */
    val sourceBounds: Rect
        get() = bounds ?: Rect(0f, 0f, layer.size.width.toFloat(), layer.size.height.toFloat())

    private val frozenState = mutableStateOf<ImageBitmap?>(null)

    /**
     * 源图层的光栅化副本（整层尺寸）。
     *
     * `drawLayer` 是活引用，每帧重放整页绘制列表；副本是单张纹理，适合源内容固定、
     * 需要反复绘制的转场背景，也避免源内容被隐藏后重放跟着消失。
     */
    var frozen: ImageBitmap?
        get() = frozenState.value
        set(value) {
            frozenState.value = value
        }
}

/** 光栅化为 [frozen]，失败则保留活引用重放。有一次性回读开销，须在形变开始前调用。 */
suspend fun TransitionLayerSnapshot.freezeSource() {
    if (frozen != null) return
    frozen = runCatching { layer.toImageBitmap() }.getOrNull()
}

/** 有光栅化副本就画它，否则重放源图层。 */
fun DrawScope.drawSnapshot(snapshot: TransitionLayerSnapshot) {
    val frozen = snapshot.frozen
    if (frozen != null) drawImage(frozen) else drawLayer(snapshot.layer)
}
