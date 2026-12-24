package com.jiansao.lite

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text as M3Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.AnimationEndReason
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import com.haooz.softglass.GlassMaterialLevel
import com.haooz.softglass.GlassPreset
import com.haooz.softglass.chromeStyle
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.effects.blur
import com.haooz.softglass.backdrop.effects.runtimeShaderEffect
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.haooz.softglass.glass.BrightTone
import com.haooz.softglass.glass.CustomizeFill
import com.haooz.softglass.glass.SOFT_GLASS_LIVE_SHADER
import com.haooz.softglass.glass.applySoftGlass
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import com.jiansao.lite.motion.ArcBendAxis
import com.jiansao.lite.motion.ArcBendShape
import com.jiansao.lite.motion.MORPH_BACKGROUND_DIM
import com.jiansao.lite.motion.MORPH_BACKGROUND_DIM_LIGHT
import com.jiansao.lite.motion.MORPH_BACKGROUND_SHRINK
import com.jiansao.lite.motion.LocalMorphSourceExclusions
import com.jiansao.lite.motion.MirroredSnapshotBackdrop
import com.jiansao.lite.motion.OobeCubicOutEasing
import com.jiansao.lite.motion.OobeQuartOutEasing
import com.jiansao.lite.motion.TransitionLayerSnapshot
import com.jiansao.lite.motion.arcBend
import com.jiansao.lite.motion.freezeSource
import com.jiansao.lite.motion.morphSourceExclusion
import com.jiansao.lite.motion.rememberMorphSourceExclusions
import com.jiansao.lite.motion.resumeTween
import com.jiansao.lite.motion.resumeTweenBack
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.glass.GlassIconButton
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first

/**
 * 应用更新页（完整照搬 NexioSchedule 更新体系：检查 → 日志 → 下载 → 校验 → 安装）。
 *
 * 数据与行为：
 * - GitHub Releases API 列表检查（跳过 prerelease 与第 4 段版本号的 beta，stable 通道）；
 * - stable / beta 双通道，切换通道清掉缓存重新检查；
 * - release 元数据缓存到 update_settings 偏好（弹窗与设置页共用同一份）；
 * - APK 下载先写 .part，过六层完整性校验后原子 rename；
 * - 本地已有一份校验通过的包时直接进安装，不再走网络；
 * - 底部按钮五态：检查更新 → 检查中 → 立即更新 → 下载中 x% → 立即安装。
 */


class UpdateActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UpdateInstaller.attachContext(this)
        setContent {
            AppThemedPage { config ->
                UpdateScreen(
                    uiConfig = config,
                    onBack = { finish() },
                )
            }
        }
    }

    companion object {
        fun intent(context: Context): Intent =
            Intent(context, UpdateActivity::class.java)
    }
}

/** 底部悬浮按钮的五个阶段；只有 Check / UpdateAvailable / Install 可点。 */
private enum class UpdateActionStage { Check, Checking, UpdateAvailable, Downloading, Install }

@Composable
fun UpdateScreen(
    uiConfig: AppUiConfig,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val colors = rememberAppColors(uiConfig.uiMode, uiConfig.cardAlpha)
    val prefs = remember { UpdateChecker.updatePrefs(context) }

    var autoCheckUpdate by remember { mutableStateOf(prefs.getBoolean("auto_check_update", true)) }
    var updateChannel by remember { mutableStateOf(prefs.getString("update_channel", "stable") ?: "stable") }
    var downloadSource by remember { mutableStateOf(prefs.getString("download_source", "github") ?: "github") }
    // beta 通道 NexioSchedule 强制锁 Gitee；本项目无 Gitee 镜像，两源同构，跟随所选下载源。
    val effectiveDownloadSource = downloadSource

    // 版本号取自 PackageManager，取不到时显示「未知」。
    val currentVersion = remember { currentVersionName(context) }
    var isChecking by remember { mutableStateOf(false) }
    var hasUpdate by remember { mutableStateOf(prefs.getBoolean("has_update", false)) }
    var latestRelease by remember {
        val rememberedSha = UpdateChecker.rememberedApkSha256(context, prefs.getString("latest_tag", "") ?: "")
        val rememberedSize = UpdateChecker.rememberedApkSize(context, prefs.getString("latest_tag", "") ?: "")
        mutableStateOf(UpdateChecker.cachedRelease(context, rememberedSha, rememberedSize))
    }

    /** 已下载安装包的绝对路径。 */
    var downloadedFile by remember { mutableStateOf<String?>(null) }
    /** 安装器已拉起：挡住重复点击。 */
    var installing by remember { mutableStateOf(false) }

    // 底部按钮唯一状态源：灰白 → 蓝（有更新）→ 进度清零 → 下载进度长满 → 蓝。
    var actionStage by remember { mutableStateOf(if (hasUpdate) UpdateActionStage.UpdateAvailable else UpdateActionStage.Check) }
    /** 蓝层从左露出的比例：0 = 灰白，1 = 全蓝；下载时由进度回调推进。 */
    val actionCover = remember { Animatable(if (hasUpdate) 1f else 0f) }
    /** 褪色走完才换成「下载中 x%」，否则倒计时会从 100% 往回跳。 */
    var downloadFadeDone by remember { mutableStateOf(false) }
    var downloadPercent by remember { mutableIntStateOf(0) }

    var showPrefs by remember { mutableStateOf(false) }

    // ---- 更新日志页：由同一张版本卡在翻转中长成的整页，全程在本页内完成，不换 Activity ----
    var changelogOrigin by remember { mutableStateOf<UpdateChangelogOrigin?>(null) }
    var changelogOpen by remember { mutableStateOf(false) }
    var changelogMounted by remember { mutableStateOf(false) }
    // 展开是否真正播完：由 grow 动画的完成回调置位，不用 grow 进度阈值近似。
    var changelogSettled by remember { mutableStateOf(false) }
    val morphExclusions = rememberMorphSourceExclusions()
    // 整页内容等翻转开始后再挂载，点击当帧只画卡片与遮罩，避免停顿
    var changelogPageReady by remember { mutableStateOf(false) }
    // 整页完成首帧布局后才放行动画，避免动画跑在空白帧上
    var changelogPageLaidOut by remember { mutableStateOf(false) }
    // 翻与长各有自己的时长：翻转 600ms 先翻完，页面缩放裁切 720ms 后收尾
    val changelogFlip = remember { Animatable(0f) }
    val changelogGrow = remember { Animatable(0f) }
    // 整页按需录一层快照，缩放与模糊作用于快照而非实时页面，四周由 MirroredSnapshotBackdrop 镜像补齐。
    val changelogPageLayer = rememberGraphicsLayer()
    var changelogRecordRequest by remember { mutableIntStateOf(0) }
    val changelogLastRecorded = remember { intArrayOf(-1) }
    var changelogBackdrop by remember { mutableStateOf<TransitionLayerSnapshot?>(null) }
    val changelogBackdropScale = remember { Animatable(1f) }
    val changelogBackdropBlur = remember { Animatable(0f) }

    suspend fun capturePageSnapshot(exclude: Set<Any> = emptySet()): TransitionLayerSnapshot? {
        if (exclude.isNotEmpty()) morphExclusions.excludeSources(exclude)
        try {
            changelogRecordRequest++
            while (changelogLastRecorded[0] != changelogRecordRequest) withFrameNanos { }
            val snapshot = if (changelogPageLayer.size.width > 0 && changelogPageLayer.size.height > 0) {
                TransitionLayerSnapshot(changelogPageLayer)
            } else {
                null
            }
            snapshot?.freezeSource()
            return snapshot
        } finally {
            if (exclude.isNotEmpty()) morphExclusions.restoreSources()
        }
    }

    LaunchedEffect(changelogOpen) {
        if (changelogOpen) {
            // 先完成日志页布局再启动动画，避免空等与空帧
            changelogPageReady = true
            snapshotFlow { changelogPageLaidOut }.first { it }
            coroutineScope {
                launch {
                    changelogFlip.animateTo(
                        1f,
                        resumeTween(changelogFlip.value, 600, OobeQuartOutEasing),
                    )
                }
                launch {
                    val result = changelogGrow.animateTo(
                        1f,
                        resumeTween(changelogGrow.value, 720, OobeQuartOutEasing),
                    )
                    if (result.endReason == AnimationEndReason.Finished) changelogSettled = true
                }
                // 背景缩放/模糊与翻转同一条曲线：1 → 0.9、0 → 12px
                launch {
                    changelogBackdropScale.animateTo(
                        MORPH_BACKGROUND_SHRINK,
                        resumeTween(
                            backdropOpenProgress(changelogBackdropScale.value),
                            600,
                            OobeQuartOutEasing,
                        ),
                    )
                }
                launch {
                    changelogBackdropBlur.animateTo(
                        12f,
                        resumeTween(changelogBackdropBlur.value / 12f, 600, OobeQuartOutEasing),
                    )
                }
            }
        } else if (changelogMounted) {
            // 开始退场即撤销落定态：clip、采样与全量列表退回动画态，避免退场首帧结构突变
            changelogSettled = false
            coroutineScope {
                launch {
                    changelogFlip.animateTo(
                        0f,
                        resumeTweenBack(changelogFlip.value, 460, OobeCubicOutEasing),
                    )
                }
                launch {
                    changelogGrow.animateTo(
                        0f,
                        resumeTweenBack(changelogGrow.value, 540, OobeCubicOutEasing),
                    )
                }
                launch {
                    changelogBackdropScale.animateTo(
                        1f,
                        resumeTween(
                            backdropCloseProgress(changelogBackdropScale.value),
                            460,
                            OobeCubicOutEasing,
                        ),
                    )
                }
                launch {
                    changelogBackdropBlur.animateTo(
                        0f,
                        resumeTween(1f - changelogBackdropBlur.value / 12f, 460, OobeCubicOutEasing),
                    )
                }
            }
            changelogMounted = false
            changelogPageReady = false
            // 快照撤掉，实时页面重新开始画
            changelogBackdrop = null
            // 下次打开是新挂的整页，等它重新布局
            changelogPageLaidOut = false
        }
    }

    // 系统预测性返回 / 返回键：日志页打开时先收起日志页（手势跟手段退回退场动画）。
    BackHandler(enabled = changelogMounted && changelogOpen) { changelogOpen = false }

    /** 版本卡在窗口内的矩形，作为翻转的起点几何。 */
    var heroCardRect by remember { mutableStateOf<Rect?>(null) }

    /** 有新版本、已拿到 release 且不在检查中。 */
    val heroHasUpdate = hasUpdate && latestRelease != null && !isChecking

    /** 点击「更新日志」：冻结页面快照（排除版本卡本体）→ 开启动画。 */
    val onOpenChangelog: () -> Unit = {
        val rect = heroCardRect
        if (rect != null && !changelogMounted) {
            changelogOrigin = UpdateChangelogOrigin(
                rect = rect,
                version = currentVersion,
                release = latestRelease,
                hasUpdate = heroHasUpdate,
                checking = isChecking,
            )
            changelogPageReady = true
            changelogMounted = true
            coroutineScope.launch {
                changelogBackdropScale.snapTo(1f)
                changelogBackdropBlur.snapTo(0f)
                changelogBackdrop = capturePageSnapshot(setOf<Any>(UPDATE_CHANGELOG_SOURCE_ID))
                changelogOpen = true
            }
        }
    }

    LaunchedEffect(Unit) {
        if (autoCheckUpdate) {
            val lastCheckDate = prefs.getString("last_check_date", "") ?: ""
            val today = todayIsoDate()
            if (lastCheckDate != today) {
                isChecking = true
                // 失败不写当日日期与 has_update，保留旧缓存，留给下次进入/回到前台重试。
                var checkFailed = false
                val (update, release) = withContext(Dispatchers.IO) {
                    try {
                        UpdateChecker.checkForUpdate(context, effectiveDownloadSource, updateChannel)
                    } catch (e: Exception) {
                        android.util.Log.e("UpdateScreen", "检查更新失败", e)
                        checkFailed = true
                        Pair(false, null)
                    }
                }
                if (!checkFailed) {
                    hasUpdate = update
                    latestRelease = release
                    prefs.edit()
                        .putString("last_check_date", today)
                        .putBoolean("has_update", update)
                        .apply()
                    if (update && release != null) {
                        UpdateChecker.persistRelease(context, release)
                        UpdateChecker.rememberApkDigest(context, release.tagName, release.apkSha256, release.apkSize)
                    }
                    if (update && release != null && actionStage == UpdateActionStage.Check) {
                        actionStage = UpdateActionStage.UpdateAvailable
                    }
                }
                isChecking = false
            }
        }
    }

    // 切换通道时清缓存，下次自动检查重新拉取。
    var cachedChannel by remember { mutableStateOf(updateChannel) }
    LaunchedEffect(updateChannel) {
        if (updateChannel == cachedChannel) return@LaunchedEffect
        cachedChannel = updateChannel
        hasUpdate = false
        latestRelease = null
        prefs.edit()
            .remove("has_update")
            .remove("latest_url")
            .remove("latest_apk_url")
            .remove("latest_tag")
            .remove("latest_name")
            .remove("latest_body")
            .remove("latest_date")
            .remove("last_check_date")
            .apply()
        actionStage = UpdateActionStage.Check
    }

    LaunchedEffect(actionStage) {
        when (actionStage) {
            UpdateActionStage.Check, UpdateActionStage.Checking -> {
                actionCover.animateTo(0f, tween(320, easing = FastOutSlowInEasing))
            }
            UpdateActionStage.UpdateAvailable -> {
                actionCover.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
                // 下载失败退回这里时填充要补满，否则按钮停在灰白段。
                downloadFadeDone = false
            }
            UpdateActionStage.Install -> {
                actionCover.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
            }
            UpdateActionStage.Downloading -> {
                // 手快时变蓝可能还没走完，先补齐，避免褪色途中浓度还在爬。
                actionCover.snapTo(1f)
                actionCover.animateTo(0f, tween(460, easing = FastOutSlowInEasing))
                // 进度由下载回调推进；这里只负责把填充清零。
                downloadFadeDone = true
            }
        }
    }

    /** 检查更新：底部按钮的主操作，成功后按钮变蓝并换成「立即更新」。 */
    fun checkUpdateNow() {
        if (actionStage == UpdateActionStage.Checking) return
        hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
        isChecking = true
        coroutineScope.launch {
            // 失败（网络/解析）不写当日日期与 has_update，保留旧缓存，提示重试。
            var checkFailed = false
            val (update, release) = withContext(Dispatchers.IO) {
                try {
                    UpdateChecker.checkForUpdate(context, effectiveDownloadSource, updateChannel)
                } catch (e: Exception) {
                    android.util.Log.e("UpdateScreen", "检查更新失败", e)
                    checkFailed = true
                    Pair(false, null)
                }
            }
            if (checkFailed) {
                isChecking = false
                Toast.makeText(context, "检查更新失败，请检查网络后重试", Toast.LENGTH_SHORT).show()
                return@launch
            }
            hasUpdate = update
            latestRelease = release
            isChecking = false
            actionStage = if (update && release != null) {
                UpdateActionStage.UpdateAvailable
            } else {
                UpdateActionStage.Check
            }
            prefs.edit()
                .putBoolean("has_update", update)
                .putString("last_check_date", todayIsoDate())
                .apply()
            if (update && release != null) {
                UpdateChecker.persistRelease(context, release)
                UpdateChecker.rememberApkDigest(context, release.tagName, release.apkSha256, release.apkSize)
            } else {
                Toast.makeText(context, "已是最新版本", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * 「立即更新」：进度直接长在按钮填充上，下完转「立即安装」。
     *
     * 本地已有一份校验通过的包时直接进安装，不再走网络。
     */
    fun startDownloadFromButton() {
        hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
        val tag = latestRelease?.tagName
        if (tag.isNullOrBlank()) {
            Toast.makeText(context, "未找到版本信息", Toast.LENGTH_SHORT).show()
            return
        }
        downloadFadeDone = false
        downloadPercent = 0
        actionStage = UpdateActionStage.Downloading
        coroutineScope.launch {
            val cached = withContext(Dispatchers.IO) { UpdateInstaller.hasValidApk(context, tag) }
            if (cached) {
                downloadedFile = UpdateInstaller.apkFile(context, tag).absolutePath
                actionCover.animateTo(1f, tween(240, easing = LinearEasing))
                actionStage = UpdateActionStage.Install
                return@launch
            }
            // 缓存里可能没有下载地址（release 先建、APK 后传），resolveApkUrl 会回源补齐。
            val apkUrl = withContext(Dispatchers.IO) {
                UpdateChecker.resolveApkUrl(context, tag, effectiveDownloadSource, updateChannel)
            }
            if (apkUrl.isNullOrBlank()) {
                Toast.makeText(context, "获取下载地址失败，请稍后重试", Toast.LENGTH_LONG).show()
                actionStage = UpdateActionStage.UpdateAvailable
                return@launch
            }
            try {
                val file = UpdateInstaller.downloadApk(context, apkUrl, tag) { progress ->
                    // 回调节奏不匀，用短补间跟随；填充始终等于真实下载比例。
                    downloadPercent = (progress.coerceIn(0f, 1f) * 100).roundToInt()
                    coroutineScope.launch {
                        actionCover.animateTo(progress.coerceIn(0f, 1f), tween(200, easing = LinearEasing))
                    }
                }
                downloadedFile = file.absolutePath
                actionCover.animateTo(1f, tween(320, easing = LinearEasing))
                actionStage = UpdateActionStage.Install
            } catch (e: Exception) {
                Toast.makeText(context, "下载失败：${e.message}", Toast.LENGTH_LONG).show()
                actionStage = UpdateActionStage.UpdateAvailable
            }
        }
    }

    /** 「立即安装」：真实态交给系统安装器。 */
    fun installFromButton() {
        hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
        if (installing) return
        val file = downloadedFile
        if (file == null) {
            Toast.makeText(context, "未找到版本信息", Toast.LENGTH_SHORT).show()
            return
        }
        installing = true
        UpdateInstaller.installApk(
            context = context,
            file = java.io.File(file),
            onInstallingChanged = {},
            onFinished = {
                // 系统安装器已拉起：按钮回到初始态，避免连点重复拉安装器。
                installing = false
                downloadedFile = null
                actionStage = UpdateActionStage.Check
            },
        )
    }

    /** 版本卡正文数据：展开日志卡与版本卡共用。 */
    val releaseNotes = remember(latestRelease) { releaseNotes(latestRelease?.body.orEmpty()) }
    val releaseDate = remember(latestRelease) { isoLocalDateText(latestRelease?.createdAt.orEmpty()) }

    // 底部按钮玻璃采样用的页面内容层：按钮不在本层内，采样不会包住按钮自身。
    val pageBackdrop = rememberLayerBackdrop()
    val routeDensity = LocalDensity.current
    Box(modifier = Modifier.fillMaxSize()) {
        // 页面内容层：整页按需录制快照只录这一层（morph 浮层与背景快照是兄弟节点，不进快照）；
        // 快照覆盖期间不绘制实时页面，避免缩放重排
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    if (changelogLastRecorded[0] != changelogRecordRequest) {
                        changelogPageLayer.record { this@drawWithContent.drawContent() }
                        changelogLastRecorded[0] = changelogRecordRequest
                        drawLayer(changelogPageLayer)
                    } else if (changelogBackdrop == null) {
                        drawContent()
                    }
                },
        ) {
        CompositionLocalProvider(LocalMorphSourceExclusions provides morphExclusions) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .layerBackdrop(pageBackdrop)
                .padding(horizontal = 16.dp)
        ) {
            // ---- 顶栏：返回独占一行，下面是大标题（与其他页面同款） ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp)
                    .height(64.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(onClick = onBack) {
                    MiuixIcon(
                        imageVector = BackArrowIcon,
                        contentDescription = "返回",
                        tint = colors.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AppText(
                    text = "更新",
                    uiMode = uiConfig.uiMode,
                    color = colors.onSurface,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            // ---- 版本卡（HeroCardFace 玻璃卡面，翻转形变源） ----
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .widthIn(max = HeroCardMaxWidth)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    // 翻转形变源：拍整页快照时整块跳过，源背后的页面内容照常入画
                    .morphSourceExclusion(UPDATE_CHANGELOG_SOURCE_ID)
                    .onGloballyPositioned { heroCardRect = it.boundsInRoot() },
            ) {
                HeroCardFace(
                    uiMode = uiConfig.uiMode,
                    colors = colors,
                    isDark = uiConfig.dark,
                    highlighted = heroHasUpdate,
                    sheenOnEnter = true,
                    replayEnter = true,
                ) { glass ->
                    HeroCardFront(
                        uiConfig = uiConfig,
                        colors = colors,
                        version = currentVersion,
                        release = latestRelease,
                        hasUpdate = heroHasUpdate,
                        checking = isChecking,
                        glass = glass,
                        onOpenChangelog = onOpenChangelog,
                    )
                }
            }

            // 检查到新版本后，更新日志紧跟在版本卡下面展开。
            AnimatedVisibility(
                visible = heroHasUpdate && releaseNotes.isNotEmpty(),
                enter = expandVertically() + fadeIn(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    AppCard(
                        uiMode = uiConfig.uiMode,
                        colors = colors,
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues16,
                    ) {
                        latestRelease?.let { release ->
                            AppText(
                                text = "最新版本 ${displayVersion(release.tagName)}",
                                uiMode = uiConfig.uiMode,
                                color = colors.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            releaseDate?.let {
                                AppText(
                                    text = it,
                                    uiMode = uiConfig.uiMode,
                                    color = colors.onSurfaceVariant,
                                    fontSize = 12.sp,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            releaseNotes.forEachIndexed { index, note ->
                                Row(modifier = Modifier.padding(vertical = 4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 7.dp)
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(colors.primary)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    AppText(
                                        text = note,
                                        uiMode = uiConfig.uiMode,
                                        color = colors.onSurface.copy(alpha = 0.85f),
                                        fontSize = 13.5.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(120.dp))
        }

        // ---- 底部悬浮按钮：五态状态机，进度直接长在按钮填充上 ----
        UpdateActionButton(
            uiConfig = uiConfig,
            colors = colors,
            stage = actionStage,
            cover = { actionCover.value },
            fading = actionStage == UpdateActionStage.Downloading && !downloadFadeDone,
            downloadPercent = downloadPercent,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 32.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            onClick = {
                when (actionStage) {
                    UpdateActionStage.Check -> checkUpdateNow()
                    UpdateActionStage.UpdateAvailable -> startDownloadFromButton()
                    UpdateActionStage.Install -> installFromButton()
                    // 检查中 / 下载中不可打断。
                    UpdateActionStage.Checking, UpdateActionStage.Downloading -> Unit
                }
            },
            pageBackdrop = pageBackdrop,
        )
        }
        }

        // 背景快照：按 shrink 居中缩小，四周露出部分用镜像补齐，模糊跟着同一条进度
        changelogBackdrop?.let { snapshot ->
            MirroredSnapshotBackdrop(
                snapshot = snapshot,
                shrink = { changelogBackdropScale.value },
                backgroundColor = colors.surface,
                blurRadiusPx = { changelogBackdropBlur.value * routeDensity.density },
            )
        }

        // 同一张卡翻出来的日志页：盖在更新页之上，长满即页面本身
        val cardOrigin = changelogOrigin
        if (changelogMounted && cardOrigin != null) {
            UpdateChangelogMorphLayer(
                origin = cardOrigin,
                colors = colors,
                uiMode = uiConfig.uiMode,
                isDark = uiConfig.dark,
                flip = { changelogFlip.value },
                grow = { changelogGrow.value },
                settled = changelogSettled,
                pageReady = changelogPageReady,
                onPageLaidOut = { changelogPageLaidOut = true },
                onClose = { changelogOpen = false },
            )
        }
    }

    if (showPrefs) {
        UpdatePreferencesDialog(
            uiConfig = uiConfig,
            colors = colors,
            updateChannel = updateChannel,
            downloadSource = downloadSource,
            autoCheckUpdate = autoCheckUpdate,
            updateReminder = prefs.getBoolean("update_reminder", true),
            onDismiss = { showPrefs = false },
            onSetChannel = { channel ->
                if (updateChannel != channel) {
                    updateChannel = channel
                    prefs.edit().putString("update_channel", channel).apply()
                }
            },
            onSetSource = { source ->
                if (downloadSource != source) {
                    downloadSource = source
                    prefs.edit().putString("download_source", source).apply()
                }
            },
            onSetAutoCheck = { enabled ->
                autoCheckUpdate = enabled
                prefs.edit().putBoolean("auto_check_update", enabled).apply()
            },
            onSetReminder = { enabled ->
                prefs.edit().putBoolean("update_reminder", enabled).apply()
            },
        )
    }
}

private val PaddingValues16 = androidx.compose.foundation.layout.PaddingValues(16.dp)

// ---------------------------------------------------------------------------
// 更新日志翻转形变（照搬 NexioSchedule UpdateSettingsScreen / AppRoutes）
// ---------------------------------------------------------------------------

/** 版本卡形变源 id：从版本卡翻进日志页拍背景快照时整块排除（含其下展开的日志卡）。 */
internal const val UPDATE_CHANGELOG_SOURCE_ID = "update-changelog-entry"

/** 版本卡宽度上限。 */
private val HeroCardMaxWidth = 440.dp

/** 版本卡圆角（dp），也是翻成日志页时的起始圆角。 */
private const val HeroCardCornerDp = 20f

/** 翻转角：整张卡绕自身横轴旋转的角度。 */
private const val HeroFlipDegrees = 180f

/** 翻转时的下潜深度（相对卡片高度）。 */
private const val HeroFlipDipRatio = 0.5f

/** 展开缩放的起止比例，与翻转后半程重叠。 */
private const val HeroGrowStart = 0.4f
private const val HeroGrowEnd = 1f

/** 展开相位：起点前恒为 0，之后平滑增长到 1。 */
private fun heroGrowProgress(p: Float): Float {
    val t = ((p - HeroGrowStart) / (HeroGrowEnd - HeroGrowStart)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/** 相机距离（乘以 density 转成像素），越小透视越强。 */
private const val HeroFlipCamera = 40f

/** 正面卡的最大弯曲幅度（相对半轴）。 */
private const val HeroChangelogFrontBend = 0.35f

/** 背面日志页的收缩基准（dp），还需按屏幕宽高比补偿。 */
private const val HeroChangelogBackCurveDp = 110f

/** 弯曲强度：两端为 0、中段最大，与下潜共用同一条 sin(πp) 时间线。 */
private fun heroFlipCurve(p: Float): Float = sin(PI.toFloat() * p)

/** 背景快照进度换算：1 ↔ 0.9 双向映射，供 resumeTween 从任意进度续播。 */
private fun backdropOpenProgress(value: Float): Float =
    ((1f - value) / (1f - MORPH_BACKGROUND_SHRINK)).coerceIn(0f, 1f)

private fun backdropCloseProgress(value: Float): Float =
    ((value - MORPH_BACKGROUND_SHRINK) / (1f - MORPH_BACKGROUND_SHRINK)).coerceIn(0f, 1f)

/**
 * 被点开的版本卡：矩形与当时绘制的内容。
 *
 * 翻转需发生在遮罩之上，因此由路由层按同一矩形重画。
 */
internal class UpdateChangelogOrigin(
    val rect: Rect,
    val version: String,
    val release: UpdateChecker.GiteeRelease?,
    val hasUpdate: Boolean,
    val checking: Boolean,
)

/**
 * 展开中的日志页可见区域：从卡片尺寸长到整屏，圆角同步过渡到屏幕圆角。
 *
 * 页面按整屏布局并由外层整体缩放，因此可见高度与圆角都需先除以当前缩放。
 * 屏幕物理圆角不可读取时以卡片圆角兜底（NexioSchedule 中 coerceAtLeast(cardRadius) 的下界一致）。
 */
private class ChangelogRevealShape(
    private val grow: () -> Float,
    private val cardWidth: Float,
    private val cardHeight: Float,
    private val screenWidth: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val grown = heroGrowProgress(grow())
        val scale = (cardWidth + (screenWidth - cardWidth) * grown) / screenWidth
        val height = (cardHeight + (size.height - cardHeight) * grown) / scale
        val cardRadius = with(density) { HeroCardCornerDp.dp.toPx() }
        return Outline.Rounded(
            RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = height,
                cornerRadius = CornerRadius(cardRadius / scale),
            )
        )
    }
}

/**
 * 更新页 → 更新日志页的形变层：同一张卡翻转并扩展为整页。
 *
 * 正面按 [UpdateChangelogOrigin] 的矩形重画，背面为按整屏布局后再缩放的 [ChangelogScreen]；
 * 压暗、模糊与翻转共用同一进度。
 */
@Composable
internal fun UpdateChangelogMorphLayer(
    origin: UpdateChangelogOrigin,
    colors: AppColors,
    uiMode: Int,
    isDark: Boolean,
    flip: () -> Float,
    grow: () -> Float,
    /** 展开动画播完才置位，由驱动层 animateTo 的完成回调给出。 */
    settled: Boolean,
    pageReady: Boolean = true,
    onPageLaidOut: () -> Unit = {},
    onClose: () -> Unit,
) {
    val cardRect = origin.rect
    val densityScope = LocalDensity.current
    val maxCurvePx = with(densityScope) { HeroChangelogBackCurveDp.dp.toPx() }
    val frontCardGone by remember { derivedStateOf { flip() >= 0.5f } }
    // 与其它形变页一致：深色用 0xFF2C2C2C。
    val dimColor = if (isDark) Color(0xFF2C2C2C) else Color.Black
    val dimMax = if (isDark) MORPH_BACKGROUND_DIM else MORPH_BACKGROUND_DIM_LIGHT
    var originInRoot by remember { mutableStateOf<Offset?>(null) }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { originInRoot = it.positionInRoot() }
    ) {
        // 首帧尚未量到位置时按 (0,0) 绘制；更新页为整屏页面，二者重合。
        val layerOrigin = originInRoot ?: Offset.Zero
        val screenWidth = constraints.maxWidth.toFloat()
        val screenHeight = constraints.maxHeight.toFloat()
        val screenWidthDp = with(densityScope) { screenWidth.toDp() }
        val screenHeightDp = with(densityScope) { screenHeight.toDp() }
        val cardWidth = cardRect.width
        val cardHeight = cardRect.height
        val cardHeightDp = with(densityScope) { cardHeight.toDp() }
        val revealShape = remember(cardWidth, cardHeight, screenWidth) {
            ChangelogRevealShape(grow, cardWidth, cardHeight, screenWidth)
        }

        // 背景压暗随翻转加深，并拦截更新页的点击。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = (flip() * dimMax).coerceIn(0f, dimMax) }
                .background(dimColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                )
        ) {}
        val startLeft = cardRect.left - layerOrigin.x
        val startTop = cardRect.top - layerOrigin.y
        val cardCenterX = startLeft + cardWidth / 2f
        val cardCenterY = startTop + cardHeight / 2f

        // 页面按整屏布局且只量一次，每帧只改图层变换；pageReady 之前只画卡与遮罩。
        if (pageReady) {
            Box(
                modifier = Modifier
                    .requiredSize(screenWidthDp, screenHeightDp)
                    .onGloballyPositioned {
                        // 整页完成首帧布局后才放行动画。
                        onPageLaidOut()
                    }
                    .graphicsLayer {
                        val p = flip()
                        // 0.5~1 为侧立区间：arcBend 的 RuntimeShader 在倾斜画布上会使裁切框发散，
                        // 需先离屏绘制；p = 1 时已落定，无需离屏。
                        compositingStrategy = if (p > 0.5f && p < 1f) {
                            CompositingStrategy.Offscreen
                        } else {
                            CompositingStrategy.Auto
                        }
                        val grown = heroGrowProgress(grow())
                        val scale = (cardWidth + (screenWidth - cardWidth) * grown) / screenWidth
                        // 缩放先于裁切执行，可见高度需除以缩放。
                        val visibleHeight =
                            (cardHeight + (screenHeight - cardHeight) * grown) / scale
                        // 中心随展开从卡片中心滑向屏幕中心。
                        val centerX = cardCenterX + (screenWidth / 2f - cardCenterX) * grown
                        // 与正面同一条下潜轨迹。
                        val dip = cardHeight * HeroFlipDipRatio * heroFlipCurve(p)
                        val centerY =
                            cardCenterY + (screenHeight / 2f - cardCenterY) * grown + dip
                        cameraDistance = HeroFlipCamera * density
                        // 翻转轴心为可见区域中心，而非整屏中心。
                        transformOrigin = TransformOrigin(
                            0.5f,
                            visibleHeight / 2f / screenHeight,
                        )
                        scaleX = scale
                        scaleY = scale
                        translationX = centerX - screenWidth / 2f
                        translationY = centerY - visibleHeight / 2f
                        // 与正面同一时间线：背面从 180° 转到 360°。
                        rotationX = HeroFlipDegrees * (1f + p)
                        alpha = if (p > 0.5f) 1f else 0f
                    }
                    // 第二段弯曲：日志页末段收缩，曲线与引导页一致。
                    .arcBend(
                        shape = ArcBendShape.RightShrink,
                        amplitude = { maxCurvePx * heroFlipCurve(flip()) },
                        axis = ArcBendAxis.Vertical,
                        visible = { flip() > 0.5f },
                    )
                    // 圆角裁切仅用于翻转 / 展开过程，落定后撤掉。
                    .then(if (settled) Modifier else Modifier.clip(revealShape))
                    .pointerInput(Unit) { detectTapGestures { } }
            ) {
                ChangelogScreen(
                    uiMode = uiMode,
                    colors = colors,
                    release = origin.release,
                    grow = grow,
                    onBack = onClose,
                )
            }
        }
        val flipBleedPx = minOf(
            startLeft,
            screenWidth - (startLeft + cardWidth),
        ).coerceAtLeast(0f).coerceAtMost(with(densityScope) { 24.dp.toPx() })
        val flipBleedDp = with(densityScope) { flipBleedPx.toDp() }
        val flipLayerWidthDp = with(densityScope) { (cardWidth + flipBleedPx * 2).toDp() }

        // 正面：压在遮罩与日志页之上，避免下潜时被遮挡。
        if (!frontCardGone) {
            Box(
                modifier = Modifier
                    .offset { IntOffset((startLeft - flipBleedPx).roundToInt(), startTop.roundToInt()) }
                    .size(flipLayerWidthDp, cardHeightDp)
                    .graphicsLayer {
                        val p = flip()
                        // 同上：正面 0°→90° 同样经过侧立区间。
                        compositingStrategy = if (p > 0f && p < 0.5f) {
                            CompositingStrategy.Offscreen
                        } else {
                            CompositingStrategy.Auto
                        }
                        cameraDistance = HeroFlipCamera * density
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                        rotationX = HeroFlipDegrees * p
                        // 与背面同一条下潜轨迹。
                        translationY = cardHeight * HeroFlipDipRatio * heroFlipCurve(p)
                        alpha = if (p < 0.5f) 1f else 0f
                    }
                    .arcBend(
                        shape = ArcBendShape.InwardOutward,
                        amplitude = { HeroChangelogFrontBend * heroFlipCurve(flip()) },
                        axis = ArcBendAxis.Vertical,
                        visible = { flip() <= 0.5f },
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClose,
                    )
            ) {
                // 内层按原卡片宽度排版，外层多出来的横向余量只供弯曲绘制。
                Box(modifier = Modifier.padding(horizontal = flipBleedDp).fillMaxSize()) {
                    HeroCardFace(
                        uiMode = uiMode,
                        colors = colors,
                        isDark = isDark,
                        highlighted = origin.hasUpdate,
                        sheenOnEnter = false,
                        replayEnter = false,
                    ) { glass ->
                        HeroCardFront(
                            uiConfig = AppUiConfig(uiMode, isDark, 1f, 0f, Color.Transparent),
                            colors = colors,
                            version = origin.version,
                            release = origin.release,
                            hasUpdate = origin.hasUpdate,
                            checking = origin.checking,
                            glass = glass,
                            onOpenChangelog = onClose,
                        )
                    }
                }
            }
        }
    }
}

/** 更新日志整页（翻出的背面）：顶栏返回 + 标题 + release 正文逐条展示。 */
@Composable
private fun ChangelogScreen(
    uiMode: Int,
    colors: AppColors,
    release: UpdateChecker.GiteeRelease?,
    grow: () -> Float,
    onBack: () -> Unit,
) {
    val notes = remember(release) { releaseNotes(release?.body.orEmpty()) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(onClick = onBack) {
                MiuixIcon(
                    imageVector = BackArrowIcon,
                    contentDescription = "返回",
                    tint = colors.onSurface,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            AppText(
                text = "更新日志",
                uiMode = uiMode,
                color = colors.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
            release?.let {
                Spacer(modifier = Modifier.width(8.dp))
                AppText(
                    text = displayVersion(it.tagName),
                    uiMode = uiMode,
                    color = colors.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            }
        }
        if (notes.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                AppText(
                    text = "暂无更新日志",
                    uiMode = uiMode,
                    color = colors.onSurfaceVariant,
                    fontSize = 13.5.sp,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                notes.forEach { note ->
                    Row {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(colors.primary)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        AppText(
                            text = note,
                            uiMode = uiMode,
                            color = colors.onSurface.copy(alpha = 0.85f),
                            fontSize = 13.5.sp,
                        )
                    }
                }
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }
}

/** 版本卡正面（照搬 NexioSchedule HeroCardFront 布局）：图标 + 大字版本 + 状态胶囊 + 日志入口。 */
@Composable
private fun HeroCardFront(
    uiConfig: AppUiConfig,
    colors: AppColors,
    version: String,
    release: UpdateChecker.GiteeRelease?,
    hasUpdate: Boolean,
    checking: Boolean,
    glass: GlassBackdrop?,
    onOpenChangelog: () -> Unit,
) {
    val notes = remember(release) { releaseNotes(release?.body.orEmpty()) }
    val date = remember(release) { isoLocalDateText(release?.createdAt.orEmpty()) }
    val context = LocalContext.current
    val appIcon = remember(context) { appIconImageBitmap(context) }
    val heroNumber = majorMinorVersion(version)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 左上角应用图标，裁成与卡片一致的圆角并加细描边。
            val isDark = uiConfig.dark
            val iconOutline = if (isDark) Color.White.copy(alpha = 0.16f) else colors.onSurface.copy(alpha = 0.10f)
            val iconShape = RoundedCornerShape(11.dp)
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(iconShape)
                    .border(width = 0.8.dp, color = iconOutline, shape = iconShape),
            ) {
                if (appIcon != null) {
                    Image(
                        bitmap = appIcon,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = "简扫 Lite",
                    uiMode = uiConfig.uiMode,
                    color = colors.onSurface.copy(alpha = 0.90f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(2.dp))
                AppText(
                    text = displayVersion(version),
                    uiMode = uiConfig.uiMode,
                    color = colors.onSurfaceVariant,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        Column {
            if (heroNumber != null) {
                Row(verticalAlignment = Alignment.Bottom) {
                    AppText(
                        text = "V ",
                        uiMode = uiConfig.uiMode,
                        color = colors.onSurface.copy(alpha = 0.34f),
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    heroNumber.forEachIndexed { _, ch ->
                        AppText(
                            text = ch.toString(),
                            uiMode = uiConfig.uiMode,
                            color = colors.onSurface,
                            fontSize = 64.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clipToBounds(),
                        )
                    }
                }
            } else {
                AppText(
                    text = displayVersion(version),
                    uiMode = uiConfig.uiMode,
                    color = colors.onSurface,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (release != null && notes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(9.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppText(
                        text = date.orEmpty(),
                        uiMode = uiConfig.uiMode,
                        color = colors.onSurface.copy(alpha = 0.42f),
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(3.dp)
                            .clip(CircleShape)
                            .background(colors.onSurface.copy(alpha = 0.22f))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    AppText(
                        text = "共 ${notes.size} 项",
                        uiMode = uiConfig.uiMode,
                        color = colors.onSurface.copy(alpha = 0.42f),
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.weight(1f))

        // 底部：左侧状态胶囊（纯状态，不可点），右侧更新日志入口。
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UpdateStatusAction(
                uiConfig = uiConfig,
                colors = colors,
                hasUpdate = hasUpdate && !checking,
                checking = checking,
                glass = glass,
            )
            Spacer(modifier = Modifier.weight(1f))
            ChangelogLink(uiConfig, colors) { onOpenChangelog() }
        }
    }
}

/** 卡片表面：中性底色、顶部微光、掠过的高光与细描边，正反两面共用（照搬 NexioSchedule HeroCardFace）。 */
@Composable
private fun HeroCardFace(
    uiMode: Int,
    colors: AppColors,
    isDark: Boolean,
    sheenOnEnter: Boolean = false,
    highlighted: Boolean = false,
    /** 浮层替身卡不重播进场动效。 */
    replayEnter: Boolean = true,
    content: @Composable (glass: GlassBackdrop?) -> Unit,
) {
    // 与设置页普通卡片使用相同圆角。
    val shape = remember { ContinuousRoundedRectangle(20.dp) }
    // 卡底色与 AppCard 同源：M3 用 surface，Miuix 用 surfaceContainer；掺入主色使高光可见。
    val baseCardColor = if (uiMode == 1) colors.surface else colors.surfaceContainer
    val cardColor = remember(baseCardColor, colors.primary, isDark) {
        lerp(baseCardColor, colors.primary, if (isDark) 0.12f else 0.08f)
    }
    val onCard = colors.onSurface
    val cardBackdrop = rememberLayerBackdrop { drawContent() }
    val recordKey = remember(isDark, cardColor) { listOf(isDark, cardColor) }
    // 首次进场掠过一道高光，之后约每 8 秒重复一次。
    val sheen = remember { Animatable(0f) }
    LaunchedEffect(sheenOnEnter) {
        if (sheenOnEnter) {
            sheen.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
            while (true) {
                delay(8000)
                sheen.snapTo(0f)
                sheen.animateTo(1f, tween(1200, easing = LinearEasing))
            }
        } else {
            sheen.snapTo(1f)
        }
    }
    // 格线随首次高光逐条显影；浮层替身卡直接落到终态，避免翻转期间逐帧重绘。
    val gridReveal = remember { Animatable(if (replayEnter) 0f else 1f) }
    LaunchedEffect(replayEnter) {
        if (replayEnter) {
            gridReveal.animateTo(1f, tween(1000, delayMillis = 100, easing = LinearEasing))
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                // 内容同样裁切，避免方形 ripple 溢出圆角。
                .clip(shape)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .layerBackdrop(cardBackdrop, recordKey = recordKey)
                    .clip(shape)
                    .background(cardColor)
                    .drawBehind {
                        // 顶部叠加极淡白色，模拟玻璃受光。
                        drawRect(
                            Brush.verticalGradient(
                                0f to Color.White.copy(alpha = if (isDark) 0.045f else 0.06f),
                                0.55f to Color.Transparent,
                            )
                        )
                        // 课表格线从右上角向卡片内部渐隐。
                        val gridBrush = Brush.linearGradient(
                            colors = listOf(
                                onCard.copy(alpha = if (isDark) 0.05f else 0.035f),
                                Color.Transparent,
                            ),
                            start = Offset(size.width, 0f),
                            end = Offset(size.width * 0.34f, size.height * 0.92f),
                        )
                        val gridLeft = size.width * 0.46f
                        val gridBottom = size.height * 0.78f
                        val step = 20.dp.toPx()
                        // 格线随首次高光逐条显影：竖线从左到右，横线从上到下。
                        fun lineReveal(t: Float): Float =
                            ((gridReveal.value - t * 0.45f) / 0.55f).coerceIn(0f, 1f)
                        var gridX = gridLeft
                        while (gridX < size.width) {
                            val t = ((gridX - gridLeft) / (size.width - gridLeft)).coerceIn(0f, 1f)
                            drawLine(
                                brush = gridBrush,
                                start = Offset(gridX, 0f),
                                end = Offset(gridX, gridBottom),
                                strokeWidth = 0.6.dp.toPx(),
                                alpha = lineReveal(t),
                            )
                            gridX += step
                        }
                        var gridY = 0f
                        while (gridY < gridBottom) {
                            drawLine(
                                brush = gridBrush,
                                start = Offset(gridLeft, gridY),
                                end = Offset(size.width, gridY),
                                strokeWidth = 0.6.dp.toPx(),
                                alpha = lineReveal((gridY / gridBottom).coerceIn(0f, 1f)),
                            )
                            gridY += step
                        }
                        if (sheenOnEnter && sheen.value < 1f) {
                            val band = size.width * 0.55f
                            val startX = -band + (size.width + band * 2f) * sheen.value
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = if (isDark) 0.06f else 0.10f),
                                        Color.Transparent,
                                    ),
                                    startX = startX,
                                    endX = startX + band,
                                )
                            )
                        }
                        // 顶边高光，比四周描边更亮。
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = if (isDark) 0.16f else 0.40f),
                                    Color.Transparent,
                                )
                            ),
                            start = Offset(size.width * 0.06f, 0.5.dp.toPx()),
                            end = Offset(size.width * 0.94f, 0.5.dp.toPx()),
                            strokeWidth = 0.8.dp.toPx(),
                        )
                    }
                    .border(
                        width = 0.8.dp,
                        color = onCard.copy(alpha = if (isDark) 0.10f else 0.06f),
                        shape = shape,
                    )
            )
            content(cardBackdrop)
        }
        // 有新版本时外圈主色描边缓慢呼吸。
        if (highlighted) {
            val pulse = rememberInfiniteTransition(label = "updateBorderPulse")
            val borderPulse = pulse.animateFloat(
                initialValue = 0.12f,
                targetValue = 0.32f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1800, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "updateBorderAlpha",
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    // 无限呼吸只在绘制期读：alpha 作用在仅含描边的空盒上，与直接改描边色等价
                    .graphicsLayer { alpha = borderPulse.value / 0.32f }
                    .border(
                        width = 1.dp,
                        color = colors.primary.copy(alpha = 0.32f),
                        shape = shape,
                    )
            )
        }
    }
}

/** 底部五态按钮：灰白 → 蓝（有更新）→ 下载进度填充 → 蓝安装；柔光玻璃底，未覆盖段铺 track 色。 */
@Composable
private fun UpdateActionButton(
    uiConfig: AppUiConfig,
    colors: AppColors,
    stage: UpdateActionStage,
    cover: () -> Float,
    fading: Boolean,
    downloadPercent: Int,
    pageBackdrop: GlassBackdrop?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val clickable = stage == UpdateActionStage.Check ||
        stage == UpdateActionStage.UpdateAvailable ||
        stage == UpdateActionStage.Install
    val label = when (stage) {
        UpdateActionStage.Check -> "检查更新"
        UpdateActionStage.Checking -> "检查中"
        UpdateActionStage.UpdateAvailable -> "立即更新"
        UpdateActionStage.Downloading -> if (fading) "立即更新" else "下载中 $downloadPercent%"
        UpdateActionStage.Install -> "立即安装"
    }
    val isDark = uiConfig.dark
    val onBlue = stage == UpdateActionStage.UpdateAvailable ||
        stage == UpdateActionStage.Downloading ||
        stage == UpdateActionStage.Install
    val idleFill = colors.secondaryContainer
    val fillBlue = colors.primary
    val idleText = colors.onSecondaryContainer
    val onBlueText = colors.onPrimary
    // 柔光玻璃样式：fill 随覆盖比例在灰白与主色之间过渡（NexioSchedule 同款 chromeStyle）
    val glassBase = remember(idleFill, fillBlue, isDark) {
        GlassPreset.Default.chromeStyle(
            GlassMaterialLevel.SOFT,
            isDark,
            fill = CustomizeFill(idleFill),
            tone = BrightTone,
        )
    }
    val coverState = rememberUpdatedState(cover)
    val textMeasurer = rememberTextMeasurer()
    val glassShape = remember { RoundedCornerShape(28.dp) }
    val glassOn = pageBackdrop != null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .then(
                if (glassOn && pageBackdrop != null) {
                    Modifier.drawBackdrop(
                        backdrop = pageBackdrop,
                        shape = { glassShape },
                        effects = remember(glassBase, idleFill, fillBlue) {
                            {
                                blur(24.dp.toPx())
                                val w = size.width
                                val h = size.height
                                runtimeShaderEffect(
                                    "JianSaoUpdateButtonGlass",
                                    SOFT_GLASS_LIVE_SHADER,
                                    uniformShaderName = "content",
                                ) {
                                    val c = coverState.value().coerceIn(0f, 1f)
                                    val style = if (c <= 0f) glassBase else glassBase.copy(
                                        fill = CustomizeFill(lerp(idleFill, fillBlue, c)),
                                    )
                                    applySoftGlass(style = style, width = w, height = h)
                                }
                            }
                        },
                        onDrawSurface = {
                            // 未覆盖段画 track 色，覆盖段由玻璃主色填充（NexioSchedule 同款分工）
                            val c = coverState.value().coerceIn(0f, 1f)
                            if (c < 1f) {
                                clipRect(left = size.width * c) {
                                    drawRect(idleFill, alpha = 0.94f)
                                }
                            }
                            // 文字两遍：灰字整幅 + 白字按覆盖裁切
                            val layout = textMeasurer.measure(
                                text = AnnotatedString(label),
                                style = TextStyle(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                maxLines = 1,
                            )
                            val textOffset = Offset(
                                (size.width - layout.size.width) / 2f,
                                (size.height - layout.size.height) / 2f,
                            )
                            drawText(
                                layout,
                                color = idleText,
                                topLeft = textOffset,
                            )
                            if (c > 0f) {
                                clipRect(right = size.width * c) {
                                    drawText(
                                        layout,
                                        color = onBlueText,
                                        topLeft = textOffset,
                                    )
                                }
                            }
                        },
                    )
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(28.dp))
            .background(if (glassOn) Color.Transparent else colors.secondaryContainer)
            .clickable(
                enabled = clickable,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        if (!glassOn) {
            // 无玻璃能力（低版本系统）时退回平面填充
            Box(
                modifier = Modifier
                    .fillMaxWidth(cover().coerceIn(0f, 1f))
                    .height(56.dp)
                    .background(colors.primary)
            )
            M3Text(
                text = label,
                color = if (onBlue) colors.onPrimary else colors.onSecondaryContainer,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

/** 版本卡正面状态胶囊：发现新版本 / 检查中 / 暂无更新，三态同尺寸，避免版式跳动；卡面柔光玻璃底。 */
@Composable
private fun UpdateStatusAction(
    uiConfig: AppUiConfig,
    colors: AppColors,
    hasUpdate: Boolean,
    checking: Boolean,
    glass: GlassBackdrop? = null,
) {
    val actionable = hasUpdate && !checking
    val tint = if (actionable) colors.onPrimary else colors.onSurface.copy(alpha = 0.85f)
    val label = when {
        checking -> "检查中"
        hasUpdate -> "发现新版本"
        else -> "暂无更新"
    }
    val containerColor = if (actionable) {
        colors.primary
    } else {
        colors.surfaceHighest
    }
    val isDark = uiConfig.dark
    // 玻璃样式随状态换填充色（NexioSchedule 同款胶囊）
    val glassStyle = remember(containerColor, isDark) {
        GlassPreset.Default.chromeStyle(
            GlassMaterialLevel.SOFT,
            isDark,
            fill = CustomizeFill(containerColor),
            tone = BrightTone,
        )
    }
    val glassOn = glass != null
    Row(
        modifier = Modifier
            .then(
                if (glassOn && glass != null) {
                    Modifier.drawBackdrop(
                        backdrop = glass,
                        shape = { ContinuousCapsule() },
                        effects = remember(glassStyle) {
                            {
                                blur(16.dp.toPx())
                                val w = size.width
                                val h = size.height
                                runtimeShaderEffect(
                                    "JianSaoStatusPillGlass",
                                    SOFT_GLASS_LIVE_SHADER,
                                    uniformShaderName = "content",
                                ) {
                                    applySoftGlass(style = glassStyle, width = w, height = h)
                                }
                            }
                        },
                    )
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(50))
            .background(if (glassOn) Color.Transparent else containerColor)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusDot(
            pulsing = checking,
            tint = when {
                actionable -> colors.onPrimary
                checking -> colors.primary
                else -> colors.onSurface.copy(alpha = 0.30f)
            },
        )
        Spacer(modifier = Modifier.width(7.dp))
        AppText(
            text = label,
            uiMode = uiConfig.uiMode,
            color = tint,
            fontSize = 14.sp,
            fontWeight = if (actionable) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
        )
    }
}

/** 状态点：检查中扩散涟漪；三种状态宽度一致，避免胶囊宽度跳动。 */
@Composable
private fun StatusDot(
    pulsing: Boolean,
    tint: Color,
) {
    Box(
        modifier = Modifier.size(5.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (pulsing) {
            val transition = rememberInfiniteTransition(label = "heroStatusPulse")
            val pulse by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "heroStatusPulseRing",
            )
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .graphicsLayer {
                        val scale = 1f + pulse * 1.8f
                        scaleX = scale
                        scaleY = scale
                        alpha = (1f - pulse) * 0.42f
                    }
                    .clip(CircleShape)
                    .background(tint)
            )
        }
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(tint)
        )
    }
}

/** 底部「更新日志」入口，整块圆角区域可点击。 */
@Composable
private fun ChangelogLink(
    uiConfig: AppUiConfig,
    colors: AppColors,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppText(
            text = "更新日志",
            uiMode = uiConfig.uiMode,
            color = colors.onSurfaceVariant,
            fontSize = 13.5.sp,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Image(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(13.dp),
            colorFilter = ColorFilter.tint(colors.onSurfaceVariant),
        )
    }
}

/** 更新偏好：更新通道（稳定版 / Beta）+ 下载源（GitHub / Gitee）+ 自动检查 + 更新提醒。 */
@Composable
private fun UpdatePreferencesDialog(
    uiConfig: AppUiConfig,
    colors: AppColors,
    updateChannel: String,
    downloadSource: String,
    autoCheckUpdate: Boolean,
    updateReminder: Boolean,
    onDismiss: () -> Unit,
    onSetChannel: (String) -> Unit,
    onSetSource: (String) -> Unit,
    onSetAutoCheck: (Boolean) -> Unit,
    onSetReminder: (Boolean) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceContainer,
        titleContentColor = colors.onSurface,
        textContentColor = colors.onSurface,
        title = {
            AppText(
                text = "更新偏好",
                uiMode = uiConfig.uiMode,
                color = colors.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppText(
                    text = "更新通道",
                    uiMode = uiConfig.uiMode,
                    color = colors.onSurfaceVariant,
                    fontSize = 12.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppChoiceChip(
                        uiMode = uiConfig.uiMode,
                        colors = colors,
                        selected = updateChannel == "stable",
                        label = "稳定版",
                        supporting = null,
                        onClick = { onSetChannel("stable") },
                        modifier = Modifier.weight(1f),
                    )
                    AppChoiceChip(
                        uiMode = uiConfig.uiMode,
                        colors = colors,
                        selected = updateChannel == "beta",
                        label = "Beta",
                        supporting = null,
                        onClick = { onSetChannel("beta") },
                        modifier = Modifier.weight(1f),
                    )
                }
                AppText(
                    text = "下载源",
                    uiMode = uiConfig.uiMode,
                    color = colors.onSurfaceVariant,
                    fontSize = 12.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppChoiceChip(
                        uiMode = uiConfig.uiMode,
                        colors = colors,
                        selected = downloadSource == "github",
                        label = "GitHub",
                        supporting = null,
                        onClick = { onSetSource("github") },
                        modifier = Modifier.weight(1f),
                    )
                    AppChoiceChip(
                        uiMode = uiConfig.uiMode,
                        colors = colors,
                        selected = downloadSource == "gitee",
                        label = "Gitee",
                        supporting = null,
                        onClick = { onSetSource("gitee") },
                        modifier = Modifier.weight(1f),
                    )
                }
                PreferenceSwitchRow(
                    uiConfig = uiConfig,
                    colors = colors,
                    title = "自动检查更新",
                    summary = "进入更新页与应用启动时每日自动检查",
                    checked = autoCheckUpdate,
                    onCheckedChange = onSetAutoCheck,
                )
                PreferenceSwitchRow(
                    uiConfig = uiConfig,
                    colors = colors,
                    title = "更新提醒",
                    summary = "发现新版本时在启动后弹窗提醒",
                    checked = updateReminder,
                    onCheckedChange = onSetReminder,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                M3Text("完成", color = colors.primary, fontWeight = FontWeight.Medium)
            }
        },
    )
}

@Composable
private fun PreferenceSwitchRow(
    uiConfig: AppUiConfig,
    colors: AppColors,
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = title,
                uiMode = uiConfig.uiMode,
                color = colors.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
            AppText(
                text = summary,
                uiMode = uiConfig.uiMode,
                color = colors.onSurfaceVariant,
                fontSize = 11.5.sp,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

/**
 * 启动时的更新提示：每天检查一次，有新版本就弹一次窗（照搬 NexioSchedule UpdateDialog）。
 *
 * 弹窗只负责「要不要去更新」：左侧「忽略本次」记住该版本不再打扰，右侧「前往更新」跳到更新页，
 * 下载、进度与安装全部交给更新页底部的悬浮按钮，这里不再带货。
 *
 * @param resumeCount 宿主每次回到前台自增的计数；冷启动与每次恢复前台都跑一次每日检查。
 */
@Composable
fun UpdateDialog(
    resumeCount: Int = 0,
    onGoToUpdate: () -> Unit = {},
) {
    val context = LocalContext.current
    val colors = rememberAppColors(1, 0.9f)
    val prefs = remember { UpdateChecker.updatePrefs(context) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var updateTagName by remember { mutableStateOf("") }
    var updateBody by remember { mutableStateOf("") }

    LaunchedEffect(resumeCount) {
        val autoCheck = prefs.getBoolean("auto_check_update", true)
        val updateReminder = prefs.getBoolean("update_reminder", true)

        if (!autoCheck) return@LaunchedEffect

        val today = todayIsoDate()
        val lastCheckDate = prefs.getString("last_check_date", "") ?: ""

        if (lastCheckDate != today) {
            val channel = prefs.getString("update_channel", "stable") ?: "stable"
            val source = prefs.getString("download_source", "github") ?: "github"
            // 只有拿到确定结果才记录当日已检查；网络/解析失败不写日期，保留旧缓存值，
            // 留给下次启动或回到前台重试，避免一次冷启动抖动压住当天后续弹窗。
            var checkFailed = false
            val (hasUpdate, release) = withContext(Dispatchers.IO) {
                try {
                    UpdateChecker.checkForUpdate(context, source, channel)
                } catch (e: Exception) {
                    android.util.Log.e("UpdateDialog", "检查更新失败", e)
                    checkFailed = true
                    Pair(false, null)
                }
            }
            if (!checkFailed) {
                prefs.edit()
                    .putString("last_check_date", today)
                    .putBoolean("has_update", hasUpdate)
                    .apply()

                if (hasUpdate && release != null) {
                    UpdateChecker.persistRelease(context, release)
                    UpdateChecker.rememberApkDigest(context, release.tagName, release.apkSha256, release.apkSize)
                    UpdateChecker.cleanOldApks(context, release.tagName)
                }
            }
        }

        delay(1400)

        val hasUpdate = prefs.getBoolean("has_update", false)
        val tag = prefs.getString("latest_tag", "") ?: ""
        val body = prefs.getString("latest_body", "") ?: ""

        val currentVersion = currentVersionName(context)
        val localVersion = currentVersion.removePrefix("v")
        val remoteVersion = tag.removePrefix("v")

        val actuallyHasUpdate = hasUpdate && tag.isNotBlank() && isNewerVersion(remoteVersion, localVersion)
        if (hasUpdate && !actuallyHasUpdate) {
            prefs.edit().putBoolean("has_update", false).apply()
        }

        // 「忽略本次」记住的是这个版本的 tag：之后进入应用不再为它弹窗，出现更新的版本会重新提示。
        val ignoredTag = prefs.getString("ignored_version", "") ?: ""
        val ignored = ignoredTag.isNotBlank() && ignoredTag == tag

        // 忽略或关掉提醒只是「不再弹窗」：has_update 保持为真，更新页照样能更新这个版本。
        if (actuallyHasUpdate && updateReminder && !ignored) {
            updateTagName = tag
            updateBody = releaseNotes(body).joinToString("\n")
            delay(800)
            showUpdateDialog = true
        }
    }

    if (showUpdateDialog) {
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            containerColor = colors.surfaceContainer,
            titleContentColor = colors.onSurface,
            textContentColor = colors.onSurface,
            title = {
                AppText(
                    text = "发现新版本",
                    uiMode = 1,
                    color = colors.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AppText(
                        text = "最新版本 ${displayVersion(updateTagName)}",
                        uiMode = 1,
                        color = colors.onSurfaceVariant,
                        fontSize = 13.sp,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (updateBody.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .heightIn(max = 200.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            AppText(
                                text = updateBody,
                                uiMode = 1,
                                color = colors.onSurface.copy(alpha = 0.85f),
                                fontSize = 14.sp,
                            )
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    // 记住该版本：之后启动不再提示它，出现更新的版本会重新提示。
                    val tag = updateTagName
                    if (tag.isNotBlank()) {
                        prefs.edit().putString("ignored_version", tag).apply()
                    }
                    showUpdateDialog = false
                }) {
                    M3Text("忽略本次", color = colors.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUpdateDialog = false
                        onGoToUpdate()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary,
                    ),
                ) {
                    M3Text("前往更新", fontWeight = FontWeight.Medium)
                }
            },
        )
    }
}

// ---------------------------------------------------------------------------
// 版本号 / 日期 / 正文解析工具（照搬 NexioSchedule UpdateSettingsScreen 顶层私有函数）
// ---------------------------------------------------------------------------

/** 当前安装的版本号；取不到时为「未知」。 */
internal fun currentVersionName(context: Context): String = try {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "未知"
} catch (_: Exception) {
    "未知"
}

/** 今日日期，格式 `yyyy-MM-dd`。 */
internal fun todayIsoDate(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

/** created_at（ISO8601）换算成本地 `yyyy-MM-dd`；解析失败返回 null。 */
internal fun isoLocalDateText(raw: String): String? {
    if (raw.isBlank()) return null
    return try {
        // 2026-12-22T18:30:00+08:00 → 取主时间部分解析
        val core = raw.substringBefore('.').substringBefore('+').substringBefore('Z')
        val parsed = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()).parse(core) ?: return null
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(parsed)
    } catch (_: Exception) {
        null
    }
}

/** 取版本号的主.次两位；无法解析时返回 null，调用方改用完整版本号。 */
internal fun majorMinorVersion(version: String): String? {
    val parts = version.trim().removePrefix("v").split('.')
    if (parts.size < 2) return null
    val major = parts[0].toIntOrNull() ?: return null
    val minor = parts[1].toIntOrNull() ?: return null
    return "$major.$minor"
}

/**
 * 版本号去掉前缀与构建号：`1.6.7-1103` / `v1.6.7` → `1.6.7`。
 *
 * 必须保留 patch 位，否则 1.6.7 与 1.6.8 会共用同一份更新日志。
 */
internal fun versionCore(version: String): String? {
    val core = version.trim().removePrefix("v")
        .takeWhile { it != '-' && it != '+' }
    return core.takeIf { it.isNotEmpty() && it.all { c -> c.isDigit() || c == '.' } }
}

/** 带 `v` 前缀的版本号；非数字版本原样返回。 */
internal fun displayVersion(version: String): String {
    // 版本号为构建时间戳时只保留日期部分。
    val raw = version.trim().substringBefore('T').trim()
    val first = raw.firstOrNull() ?: return raw
    return if (first.isDigit()) "v$raw" else raw
}

/**
 * Release 正文拆行：Gitee 的 body 是纯文本、行间用 `\r\n` 分隔，GitHub 常见 Markdown 列表。
 *
 * 两种格式都收：先按任意换行拆，再逐行去掉列表符号 / 粗体 / 行内代码，丢掉空行与「更新日志」这类小标题。
 */
internal fun releaseNotes(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    val bullet = Regex("^([-*•·]|\\d+[.、)])\\s*")
    return raw
        .replace("\r\n", "\n")
        .replace("\r", "\n")
        .replace("<br>", "\n", ignoreCase = true)
        .lineSequence()
        .map { line ->
            line.trim()
                .trimStart('#')
                .trim()
                .replace(bullet, "")
                .replace("**", "")
                .replace("`", "")
                .trim()
        }
        .filter { it.isNotEmpty() }
        .filterNot { line ->
            // 小标题不是条目：更新日志 / 更新说明 / Changelog / Release Notes
            val bare = line.lowercase()
            bare == "更新日志" || bare == "更新说明" || bare == "更新内容" ||
                bare == "changelog" || bare == "release notes"
        }
        .toList()
}

/** 应用图标转 ImageBitmap（自适应图标先绘制到 bitmap），失败返回 null。 */
internal fun appIconImageBitmap(context: Context): androidx.compose.ui.graphics.ImageBitmap? = try {
    val drawable = context.packageManager.getApplicationIcon(context.packageName)
    val size = 128
    val bitmap: Bitmap = when (drawable) {
        is BitmapDrawable -> drawable.bitmap
        is AdaptiveIconDrawable -> {
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            bmp
        }
        else -> {
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            bmp
        }
    }
    bitmap.asImageBitmap()
} catch (_: Exception) {
    null
}
