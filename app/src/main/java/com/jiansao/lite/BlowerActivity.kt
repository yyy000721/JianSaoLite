package com.jiansao.lite

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

/**
 * 吹风机独立界面。
 *
 * 官方流程：
 * 1. 扫码后进入“清爽时刻”，调用 qrcode_blower/getQrBlowerList（uuid = 二维码链接）
 *    获取区域名称、吹风机列表和可选时长价格。
 * 2. 选择空闲吹风机 -> 选择使用时间 -> 确认开启。
 * 3. send_command/send（device_key + extend_option 秒数）开启并返回 order_sn。
 * 4. 进入“吹风机状态”，倒计时结束或设备恢复空闲后自动结束。
 */
class BlowerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val qrValue = intent.getStringExtra(EXTRA_QR_VALUE).orEmpty()
        setContent {
            AppThemedPage { config ->
                BlowerScreen(
                    qrValue = qrValue,
                    uiConfig = config,
                    onExit = { finish() },
                )
            }
        }
    }

    companion object {
        const val EXTRA_QR_VALUE = "qr_value"

        fun intent(context: Context, qrValue: String): Intent =
            Intent(context, BlowerActivity::class.java)
                .putExtra(EXTRA_QR_VALUE, qrValue)
    }
}

@Composable
private fun BlowerScreen(
    qrValue: String,
    uiConfig: AppUiConfig,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val userApi = remember(context) { UserApi(context) }
    val uiMode = uiConfig.uiMode
    val colors = rememberAppColors(uiMode, uiConfig.cardAlpha)
    val scope = rememberCoroutineScope()

    var deviceAreaName by remember { mutableStateOf("") }
    var devices by remember { mutableStateOf<List<BlowerDevice>>(emptyList()) }
    var fees by remember { mutableStateOf<List<BlowerFee>>(emptyList()) }
    var statusText by remember { mutableStateOf("正在获取吹风机…") }
    var isLoading by remember { mutableStateOf(true) }

    var selectedDeviceKey by remember { mutableStateOf("") }
    var pendingDevice by remember { mutableStateOf<BlowerDevice?>(null) }
    var pendingFee by remember { mutableStateOf<BlowerFee?>(null) }
    var showTimeSheet by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var isStarting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    // 状态页
    var showStatus by remember { mutableStateOf(false) }
    var activeDevice by remember { mutableStateOf<BlowerDevice?>(null) }
    var activeFee by remember { mutableStateOf<BlowerFee?>(null) }
    var orderSn by remember { mutableStateOf("") }
    var startedAt by remember { mutableLongStateOf(0L) }
    var deadline by remember { mutableLongStateOf(0L) }
    var nowEpoch by remember { mutableLongStateOf(System.currentTimeMillis() / 1000L) }
    var liveStatus by remember { mutableStateOf("") }
    var sawLiveRunning by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }

    suspend fun refreshList(silent: Boolean) {
        if (!silent) {
            isLoading = true
            statusText = "正在获取吹风机…"
        }
        try {
            if (!userApi.hasToken()) {
                devices = emptyList()
                fees = emptyList()
                statusText = "请先登录后再使用吹风机"
                return
            }
            val data = withContext(Dispatchers.IO) {
                loadBlowerData(userApi, qrValue)
            }
            deviceAreaName = data.areaName
            devices = data.devices
            if (data.fees.isNotEmpty()) fees = data.fees else if (fees.isEmpty()) fees = emptyList()
            if (!silent) {
                statusText = if (data.devices.isEmpty()) {
                    "暂无可用的吹风机"
                } else {
                    data.areaName.ifBlank { "吹风机" } + " · 共 ${data.devices.size} 台"
                }
            }
            activeDevice = activeDevice?.let { active ->
                data.devices.firstOrNull { it.deviceKey == active.deviceKey } ?: active
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!silent) {
                devices = emptyList()
                val message = e.message ?: "获取吹风机失败"
                if (isAuthErrorMessage(message)) {
                    userApi.clearSession()
                    statusText = "登录已失效，请返回重新登录"
                } else {
                    statusText = message
                }
            }
        } finally {
            if (!silent) isLoading = false
        }
    }

    suspend fun startBlower(device: BlowerDevice, fee: BlowerFee) {
        if (isStarting) return
        isStarting = true
        try {
            val response = withContext(Dispatchers.IO) {
                userApi.sendQrBlowerCommand(device.deviceKey, fee.second)
            }
            val code = response.optInt("code", -1)
            if (code != 200) {
                showConfirm = false
                errorMessage = response.optString("msg").ifBlank { "开启失败（$code）" }
                return
            }
            val data = decryptBlowerData(userApi, response)
            orderSn = data.optString("order_sn")
            val now = System.currentTimeMillis() / 1000L
            activeDevice = device
            activeFee = fee
            startedAt = now
            nowEpoch = now
            deadline = now + fee.second
            liveStatus = "running"
            sawLiveRunning = false
            finished = false
            showConfirm = false
            pendingFee = null
            selectedDeviceKey = ""
            pendingDevice = null
            showStatus = true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            showConfirm = false
            errorMessage = e.message ?: "开启失败"
        } finally {
            isStarting = false
        }
    }

    LaunchedEffect(qrValue) {
        refreshList(false)
    }

    // 列表页定时刷新设备状态
    LaunchedEffect(showStatus, qrValue) {
        if (showStatus) return@LaunchedEffect
        while (true) {
            delay(2500.milliseconds)
            if (!isLoading) refreshList(true)
        }
    }

    // 状态页倒计时 + 自动查询设备是否已恢复空闲
    LaunchedEffect(showStatus, activeDevice?.deviceKey) {
        if (!showStatus) return@LaunchedEffect
        var tick = 0
        while (!finished) {
            val now = System.currentTimeMillis() / 1000L
            nowEpoch = now
            if (now >= deadline) {
                finished = true
                liveStatus = "ready"
                break
            }
            if (tick % 4 == 0) {
                val current = activeDevice
                if (current != null) {
                    try {
                        val data = withContext(Dispatchers.IO) {
                            loadBlowerData(userApi, qrValue)
                        }
                        deviceAreaName = data.areaName
                        devices = data.devices
                        val live = data.devices.firstOrNull { it.deviceKey == current.deviceKey }
                        if (live != null) {
                            val elapsed = now - startedAt
                            if (live.status == "running") {
                                liveStatus = "running"
                                sawLiveRunning = true
                            } else if (live.status == "ready" && sawLiveRunning && elapsed >= 3) {
                                liveStatus = "ready"
                                finished = true
                                break
                            } else if (live.status == "offline") {
                                liveStatus = "offline"
                            }
                            activeDevice = live
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // 状态轮询失败不打断倒计时
                    }
                }
            }
            delay(250.milliseconds)
            tick++
        }
        nowEpoch = System.currentTimeMillis() / 1000L
    }

    if (!showStatus) {
        AppPageScaffold(
            uiConfig = uiConfig,
            title = "清爽时刻",
            subtitle = deviceAreaName.ifBlank { if (isLoading) statusText else "" },
            onBack = onExit,
            onRefresh = { scope.launch { refreshList(false) } },
            refreshEnabled = !isLoading,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    if (devices.isNotEmpty()) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                        ) {
                            gridItems(devices, key = { it.deviceKey }) { device ->
                                BlowerDeviceCard(
                                    device = device,
                                    selected = device.deviceKey == selectedDeviceKey,
                                    uiMode = uiMode,
                                    colors = colors,
                                    enabled = !isStarting && !showTimeSheet,
                                    onClick = {
                                        if (device.status == "ready" && !isStarting) {
                                            selectedDeviceKey = device.deviceKey
                                            pendingDevice = device
                                            showTimeSheet = true
                                        }
                                    },
                                )
                            }
                        }
                    } else if (isLoading) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 32.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AppText(
                                text = statusText,
                                uiMode = uiMode,
                                color = colors.onSurfaceVariant,
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 32.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AppText(
                                text = statusText,
                                uiMode = uiMode,
                                color = colors.onSurface,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                            )
                            if (userApi.hasToken()) {
                                Spacer(Modifier.height(16.dp))
                                AppActionButton(
                                    text = "重新加载",
                                    uiMode = uiMode,
                                    colors = colors,
                                    filled = true,
                                    enabled = !isLoading,
                                    onClick = { scope.launch { refreshList(false) } },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }

                BlowerLegend(
                    uiMode = uiMode,
                    colors = colors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
        }
    } else {
        BlowerStatusContent(
            uiConfig = uiConfig,
            device = activeDevice,
            fee = activeFee,
            areaName = deviceAreaName,
            orderSn = orderSn,
            statusLabel = when {
                finished -> "已结束"
                liveStatus == "offline" -> "离线"
                else -> "使用中"
            },
            finished = finished,
            remainingSeconds = if (finished) 0L else (deadline - nowEpoch).coerceAtLeast(0L),
            onExit = onExit,
        )
    }

    if (showTimeSheet && pendingDevice != null) {
        Dialog(
            onDismissRequest = {
                showTimeSheet = false
                pendingDevice = null
                pendingFee = null
                selectedDeviceKey = ""
            },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.BottomCenter,
            ) {
                val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(sheetShape)
                        .background(colors.surfaceHigh)
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                ) {
                    AppText(
                        text = "请选择使用时间",
                        uiMode = uiMode,
                        color = colors.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    if (fees.isEmpty()) {
                        AppText(
                            text = "暂无可选时长",
                            uiMode = uiMode,
                            color = colors.onSurfaceVariant,
                            fontSize = 14.sp,
                        )
                    }
                    fees.forEach { fee ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(if (uiMode == 1) 16.dp else 12.dp))
                                .clickable {
                                    pendingFee = fee
                                    showTimeSheet = false
                                    showConfirm = true
                                }
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            AppText(
                                text = fee.title,
                                uiMode = uiMode,
                                color = colors.onSurface,
                                fontSize = 16.sp,
                            )
                            AppText(
                                text = fee.priceText,
                                uiMode = uiMode,
                                color = colors.primary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    AppActionButton(
                        text = "取消",
                        uiMode = uiMode,
                        colors = colors,
                        filled = false,
                        enabled = true,
                        onClick = {
                            showTimeSheet = false
                            pendingDevice = null
                            pendingFee = null
                            selectedDeviceKey = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    if (showConfirm && pendingDevice != null && pendingFee != null) {
        BlowerConfirmDialog(
            uiMode = uiMode,
            colors = colors,
            isStarting = isStarting,
            onCancel = {
                if (!isStarting) {
                    showConfirm = false
                    pendingFee = null
                    pendingDevice = null
                    selectedDeviceKey = ""
                }
            },
            onConfirm = {
                val device = pendingDevice
                val fee = pendingFee
                if (device != null && fee != null) {
                    scope.launch { startBlower(device, fee) }
                }
            },
        )
    }

    if (errorMessage.isNotBlank()) {
        BlowerMessageDialog(
            title = "提示",
            message = errorMessage,
            uiMode = uiMode,
            colors = colors,
            buttonText = "确定",
            onDismiss = { errorMessage = "" },
        )
    }
}

@Composable
private fun BlowerDeviceCard(
    device: BlowerDevice,
    selected: Boolean,
    uiMode: Int,
    colors: AppColors,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val ready = device.status == "ready"
    val running = device.status == "running"
    val shape = RoundedCornerShape(24.dp)
    val background = when {
        selected -> colors.primaryContainer
        running -> colors.surfaceHigh
        else -> colors.primaryContainer.copy(alpha = 0.55f)
    }
    val contentColor = if (running) colors.onSurfaceVariant else colors.onPrimaryContainer
    val statusLabel = when (device.status) {
        "running" -> "使用中"
        "reserved" -> "已预约"
        "offline" -> "离线"
        else -> ""
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(shape)
            .background(background)
            .then(if (selected) Modifier.border(2.dp, colors.primary, shape) else Modifier)
            .clickable(enabled = enabled && ready, onClick = onClick)
            .padding(14.dp),
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                imageVector = BlowerIcon,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                colorFilter = ColorFilter.tint(contentColor),
            )
            Spacer(Modifier.height(10.dp))
            AppText(
                text = device.name.ifBlank { "吹风机${device.number}" },
                uiMode = uiMode,
                color = contentColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!ready && statusLabel.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                AppText(
                    text = statusLabel,
                    uiMode = uiMode,
                    color = colors.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "已选中",
                    tint = colors.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun BlowerLegend(
    uiMode: Int,
    colors: AppColors,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LegendSwatch(color = colors.primaryContainer.copy(alpha = 0.55f))
        Spacer(Modifier.size(6.dp))
        AppText("可选择", uiMode = uiMode, color = colors.onSurfaceVariant, fontSize = 12.sp)
        Spacer(Modifier.size(20.dp))
        LegendSwatch(color = colors.primary)
        Spacer(Modifier.size(6.dp))
        AppText("选中", uiMode = uiMode, color = colors.onSurfaceVariant, fontSize = 12.sp)
        Spacer(Modifier.size(20.dp))
        LegendSwatch(color = colors.onSurfaceVariant.copy(alpha = 0.45f))
        Spacer(Modifier.size(6.dp))
        AppText("使用中", uiMode = uiMode, color = colors.onSurfaceVariant, fontSize = 12.sp)
    }
}

@Composable
private fun LegendSwatch(color: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .size(12.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(color),
    )
}

@Composable
private fun BlowerStatusContent(
    uiConfig: AppUiConfig,
    device: BlowerDevice?,
    fee: BlowerFee?,
    areaName: String,
    orderSn: String,
    statusLabel: String,
    finished: Boolean,
    remainingSeconds: Long,
    onExit: () -> Unit,
) {
    val uiMode = uiConfig.uiMode
    val colors = rememberAppColors(uiMode, uiConfig.cardAlpha)
    val statusColor = when {
        finished -> colors.onSurfaceVariant
        statusLabel == "离线" -> colors.error
        else -> colors.primary
    }
    AppPageScaffold(
        uiConfig = uiConfig,
        title = "吹风机状态",
        subtitle = "",
        onBack = onExit,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            AppText(
                text = device?.name?.ifBlank { "吹风机${device.number}" } ?: "吹风机",
                uiMode = uiMode,
                color = colors.onSurface,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(18.dp))
            AppCard(
                uiMode = uiMode,
                colors = colors,
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = if (uiMode == 1) 24.dp else 22.dp,
                contentPadding = PaddingValues(20.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        AppText(
                            text = "当前状态",
                            uiMode = uiMode,
                            color = colors.onSurfaceVariant,
                            fontSize = 14.sp,
                        )
                        AppText(
                            text = statusLabel,
                            uiMode = uiMode,
                            color = statusColor,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.outline.copy(alpha = 0.5f)),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AppText(
                            text = "设备位置",
                            uiMode = uiMode,
                            color = colors.onSurfaceVariant,
                            fontSize = 12.sp,
                        )
                        AppText(
                            text = areaName.ifBlank { "—" },
                            uiMode = uiMode,
                            color = colors.onSurface,
                            fontSize = 15.sp,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AppText(
                            text = "剩余时间",
                            uiMode = uiMode,
                            color = colors.onSurfaceVariant,
                            fontSize = 12.sp,
                        )
                        AppText(
                            text = formatBlowerDuration(remainingSeconds),
                            uiMode = uiMode,
                            color = if (finished) colors.onSurfaceVariant else colors.primary,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    AppText(
                        text = if (finished) {
                            "倒计时已结束，吹风机已自动关闭"
                        } else {
                            "倒计时结束后，系统将自动关闭吹风机"
                        },
                        uiMode = uiMode,
                        color = colors.onSurfaceVariant,
                        fontSize = 13.sp,
                    )
                    if (fee != null) {
                        AppText(
                            text = "已选时长：${fee.title}（${fee.priceText}）",
                            uiMode = uiMode,
                            color = colors.onSurfaceVariant,
                            fontSize = 12.sp,
                        )
                    }
                    if (orderSn.isNotBlank()) {
                        AppText(
                            text = "订单号：$orderSn",
                            uiMode = uiMode,
                            color = colors.onSurfaceVariant,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            AppActionButton(
                text = "返回",
                uiMode = uiMode,
                colors = colors,
                filled = true,
                enabled = true,
                onClick = onExit,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun BlowerConfirmDialog(
    uiMode: Int,
    colors: AppColors,
    isStarting: Boolean,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    Dialog(
        onDismissRequest = { if (!isStarting) onCancel() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(appDialogCorner(uiMode)))
                    .background(colors.surfaceHigh)
                    .padding(horizontal = 22.dp, vertical = 22.dp),
            ) {
                AppText(
                    text = "提示",
                    uiMode = uiMode,
                    color = colors.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(14.dp))
                AppText(
                    text = "确定要开启吹风机吗？",
                    uiMode = uiMode,
                    color = colors.onSurface,
                    fontSize = 16.sp,
                )
                Spacer(Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppActionButton(
                        text = "取消",
                        uiMode = uiMode,
                        colors = colors,
                        filled = false,
                        enabled = !isStarting,
                        onClick = onCancel,
                        modifier = Modifier.weight(1f),
                    )
                    AppActionButton(
                        text = if (isStarting) "开启中…" else "确定",
                        uiMode = uiMode,
                        colors = colors,
                        filled = true,
                        enabled = !isStarting,
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun BlowerMessageDialog(
    title: String,
    message: String,
    uiMode: Int,
    colors: AppColors,
    buttonText: String,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(appDialogCorner(uiMode)))
                    .background(colors.surfaceHigh)
                    .padding(horizontal = 22.dp, vertical = 22.dp),
            ) {
                AppText(
                    text = title,
                    uiMode = uiMode,
                    color = colors.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(12.dp))
                AppText(
                    text = message,
                    uiMode = uiMode,
                    color = colors.onSurfaceVariant,
                    fontSize = 15.sp,
                )
                Spacer(Modifier.height(20.dp))
                AppActionButton(
                    text = buttonText,
                    uiMode = uiMode,
                    colors = colors,
                    filled = true,
                    enabled = true,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private data class BlowerFee(
    val title: String,
    val price: String,
    val second: Int,
) {
    val priceText: String
        get() = if (price.endsWith("元")) price else "${price}元"
}

private data class BlowerDevice(
    val deviceKey: String,
    val name: String,
    val number: String,
    val status: String,
    val areaId: Int,
    val userId: Int,
    val startTime: Long,
    val endTime: Long,
)

private data class BlowerData(
    val areaName: String,
    val devices: List<BlowerDevice>,
    val fees: List<BlowerFee>,
)

private  fun loadBlowerData(userApi: UserApi, qrValue: String): BlowerData {
    val response = userApi.getQrBlowerList(qrValue)
    val code = response.optInt("code", -1)
    if (code != 200) {
        throw UserApiException(response.optString("msg").ifBlank { "获取吹风机失败（$code）" })
    }
    val obj = decryptBlowerData(userApi, response)
    val areaName = obj.optJSONObject("deviceArea")?.optString("device_area_name").orEmpty()
    val devices = mutableListOf<BlowerDevice>()
    val deviceArray = obj.optJSONArray("device")
    if (deviceArray != null) {
        for (i in 0 until deviceArray.length()) {
            val item = deviceArray.optJSONObject(i) ?: continue
            val key = item.optString("device_key")
            if (key.isBlank()) continue
            devices += BlowerDevice(
                deviceKey = key,
                name = item.optString("device_name"),
                number = item.optString("device_number"),
                status = item.optString("device_status").ifBlank { "ready" },
                areaId = item.optInt("device_area_id", 0),
                userId = item.optInt("user_id", 0),
                startTime = item.optLong("start_time", 0L),
                endTime = item.optLong("end_time", 0L),
            )
        }
    }
    devices.sortWith(
        compareBy<BlowerDevice> { it.number.toIntOrNull() ?: Int.MAX_VALUE }
            .thenBy { it.deviceKey }
    )
    val fees = mutableListOf<BlowerFee>()
    val feeArray: JSONArray? = obj.optJSONArray("fee_type_list")
    if (feeArray != null) {
        for (i in 0 until feeArray.length()) {
            val item = feeArray.optJSONObject(i) ?: continue
            val second = item.optInt("second", 0)
            val title = item.optString("title")
            val price = item.optString("price")
            if (second > 0 && title.isNotBlank()) {
                fees += BlowerFee(title = title, price = price, second = second)
            }
        }
    }
    return BlowerData(areaName = areaName, devices = devices, fees = fees)
}

private fun decryptBlowerData(userApi: UserApi, response: JSONObject): JSONObject {
    if (response.isNull("data")) return JSONObject()
    val encrypted = response.optString("data")
    if (encrypted.isBlank()) return JSONObject()
    val plaintext = userApi.decryptResponseData(encrypted)
    if (plaintext.isBlank()) return JSONObject()
    return JSONObject(plaintext)
}

private fun formatBlowerDuration(totalSeconds: Long): String {
    val seconds = totalSeconds.coerceAtLeast(0L)
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, secs)
}