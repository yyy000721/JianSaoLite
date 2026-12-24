/*
 * 连续弯曲形变（照搬自 NexioUI com.haooz.nexioui.motion.ArcBend，common+android 合并为单文件）：
 * 一次 shader 采样完成逐行/列缩放，不录位图。Horizontal 配 rotationY、Vertical 配 rotationX，轴错配会看着像扭了一下。
 * 源像素反查 `src = center + (p - center) / s`，连续求值无台阶；Android AGSL / Skia SkSL 同源。
 */
package com.jiansao.lite.motion

import android.annotation.SuppressLint
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer

/** 可选的弯曲曲线。 */
enum class ArcBendShape {
    /**
     * 一端内凹 → 另一端鼓起：`s = 1 + a·(2u²−1)`，二阶导恒正，整条单曲率无拐点。
     * [Modifier.arcBend] 的 amplitude 是**相对半轴的无量纲比例**（建议 0.2 ~ 0.5）。
     */
    InwardOutward,

    /**
     * 末段 u³ 收缩：`s = 1 − a·u³/radius`。
     * amplitude 是**绝对像素收缩量**（调用方自己乘 density），radius 是当前轴的半径。
     */
    RightShrink,
}

/** 弯曲沿哪个轴变化；必须与调用方的翻转轴一致。 */
enum class ArcBendAxis {
    /** 按 x 变化、纵向缩放；配 `rotationY`。 */
    Horizontal,

    /** 按 y 变化、横向缩放；配 `rotationX`。 */
    Vertical,
}

/**
 * `content` 由平台通过 RenderEffect 绑定为本层内容，不需要录制位图。
 * `resolution` 是图层像素尺寸（不是 dp）。
 */
internal const val ARC_BEND_SHADER = """
uniform shader content;
uniform float2 resolution;
uniform float amplitude;
uniform float bendShape;
uniform float bendAxis;

half4 main(float2 p) {
    float cx = resolution.x * 0.5;
    float cy = resolution.y * 0.5;
    float u;
    float radius;
    if (bendAxis > 0.5) {
        u = clamp(p.y / max(resolution.y, 1.0), 0.0, 1.0);
        radius = cx;
    } else {
        u = clamp(p.x / max(resolution.x, 1.0), 0.0, 1.0);
        radius = cy;
    }
    float s;
    if (bendShape > 0.5) {
        // 2u²−1：起点 -1（内凹）→ 终点 +1（鼓起）。起点导数为 0 起步平直，
        // 二阶导恒正、整条一个弯向；别换成带拐点的 S 曲线。
        s = 1.0 + amplitude * (2.0 * u * u - 1.0);
    } else {
        s = 1.0 - (amplitude * u * u * u) / max(radius, 1.0);
    }
    s = max(s, 0.2);
    if (bendAxis > 0.5) {
        float sx = cx + (p.x - cx) / s;
        if (sx < 0.0 || sx >= resolution.x) return half4(0.0, 0.0, 0.0, 0.0);
        return content.eval(float2(sx, p.y));
    }
    float sy = cy + (p.y - cy) / s;
    if (sy < 0.0 || sy >= resolution.y) return half4(0.0, 0.0, 0.0, 0.0);
    return content.eval(float2(p.x, sy));
}
"""

/** 平台 shader 句柄：每个使用点持有一份，避免同一帧两处的 uniform 互相覆盖。 */
internal interface ArcBendShader {
    fun update(width: Float, height: Float, amplitude: Float, shape: ArcBendShape, axis: ArcBendAxis)
    fun renderEffect(): RenderEffect?
}

/** null = 还没探测。探测会顺便编译一次 AGSL，编译失败也视为不支持。 */
private var arcBendCapable: Boolean? = null

/** 能力探测（含 shader 编译）。false 时调用方应自行降级。结果按进程缓存，只在组合期调用一次。 */
fun arcBendSupported(): Boolean {
    if (arcBendCapable == null) {
        arcBendCapable = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            false
        } else {
            runCatching { RuntimeShader(ARC_BEND_SHADER) }
                .onFailure { Log.w("ArcBend", "AGSL 编译失败：调用方应降级", it) }
                .isSuccess
        }
    }
    return arcBendCapable == true
}

/** 为本使用点创建一份 shader；不支持或编译失败返回 null。 */
internal fun createArcBendShader(): ArcBendShader? {
    if (!arcBendSupported()) return null
    val native = runCatching { RuntimeShader(ARC_BEND_SHADER) }.getOrElse {
        Log.w("ArcBend", "AGSL 实例创建失败", it)
        return null
    }
    return object : ArcBendShader {
        override fun update(
            width: Float,
            height: Float,
            amplitude: Float,
            shape: ArcBendShape,
            axis: ArcBendAxis,
        ) {
            native.setFloatUniform("resolution", width, height)
            native.setFloatUniform("amplitude", amplitude)
            native.setFloatUniform(
                "bendShape",
                if (shape == ArcBendShape.InwardOutward) 1f else 0f,
            )
            native.setFloatUniform(
                "bendAxis",
                if (axis == ArcBendAxis.Vertical) 1f else 0f,
            )
        }

        @SuppressLint("NewApi")
        override fun renderEffect(): RenderEffect? = runCatching {
            // 输入图像由系统绑到名为 "content" 的 child shader，不用自己录制位图。
            AndroidRenderEffect
                .createRuntimeShaderEffect(native, "content")
                .asComposeRenderEffect()
        }.getOrElse {
            Log.w("ArcBend", "RenderEffect 创建失败：本帧不做弯曲", it)
            null
        }
    }
}

/**
 * 给整层挂连续弯曲；进度/曲线/幅度/轴向由调用方给，本 Modifier 无状态机。
 *
 * ```
 * Modifier.arcBend(shape = ArcBendShape.InwardOutward, amplitude = { 0.35f * sin(PI * progress) },
 *     axis = ArcBendAxis.Vertical, visible = { progress > 0f })
 * ```
 *
 * amplitude 只在绘制期读、≤0.001 该帧不挂；[axis] 默认 Horizontal（配 rotationY），上下翻须传 Vertical；
 * [visible]=false 连内容一起跳过；无 shader 时原样绘制，由调用方用 [arcBendSupported] 决定降级。
 */
@Composable
fun Modifier.arcBend(
    shape: ArcBendShape,
    amplitude: () -> Float,
    axis: ArcBendAxis = ArcBendAxis.Horizontal,
    visible: () -> Boolean = { true },
): Modifier {
    val shader = remember { createArcBendShader() }
    if (shader == null) return this
    return this
        .graphicsLayer {
            renderEffect = if (visible()) {
                val a = amplitude()
                if (a > 0.001f && size.width > 0f && size.height > 0f) {
                    shader.update(size.width, size.height, a, shape, axis)
                    shader.renderEffect()
                } else {
                    null
                }
            } else {
                null
            }
        }
        .drawWithContent {
            // 不可见那一面连内容带效果一起不画，省掉半程开销
            if (visible()) drawContent()
        }
}
