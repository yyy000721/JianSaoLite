package com.jiansao.lite

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun ScanResultScreen(
    value: String,
    userApi: UserApi,
    uiConfig: AppUiConfig,
    onScanAgain: () -> Unit,
    onOpenBlower: (String) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val uiMode = uiConfig.uiMode
    val colors = rememberAppColors(uiMode, uiConfig.cardAlpha)
    val backgroundColor = if (uiMode == 1) MaterialTheme.colorScheme.surface else savedAppBackground(context)
    val scope = rememberCoroutineScope()

    var statusText by remember { mutableStateOf("正在识别设备…") }
    var deviceType by remember { mutableStateOf("") }
    var orderSn by remember { mutableStateOf("") }
    var sendTime by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }
    var showWashModeDialog by remember { mutableStateOf(false) }
    var selectedWashMode by remember { mutableStateOf<WashMode?>(null) }
    var washModes by remember { mutableStateOf<List<WashMode>>(emptyList()) }
    var washerDeviceAreaId by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var washerStatus by remember { mutableStateOf("") }

    // 官方流程：
    // 1. getDeviceType
    // 2. send(device_key) 创建订单，响应 data 中返回 order_sn
    // 3. send(device_key, order_sn) 下发启动指令，返回 send_time
    // 4. getQrDrinkingStatu(device_key, order_sn) 查询订单状态
    suspend fun runFlow() {
        if (isBusy) return
        isBusy = true
        orderSn = ""
        sendTime = ""
        washerDeviceAreaId = 0
        washerStatus = ""
        try {
            statusText = "正在识别设备类型…"
            val typeResp = withContext(Dispatchers.IO) {
                userApi.getDeviceType(value)
            }
            val typeCode = typeResp.optInt("code", -1)
            if (typeCode != 200) {
                statusText = typeResp.optString("msg").ifBlank { "设备识别失败（$typeCode）" }
                return
            }
            deviceType = decryptData(userApi, typeResp).optString("device_type_key")

            if (deviceType == "qrcodeBlower") {
                statusText = "正在打开吹风机…"
                onOpenBlower(value)
                return
            }

            if (deviceType == "qrcodeWasher") {
                statusText = "正在获取洗衣模式…"
                val priceResp = withContext(Dispatchers.IO) {
                    userApi.getQrcodeWasherPrice(value)
                }
                val priceCode = priceResp.optInt("code", -1)
                if (priceCode != 200) {
                    statusText = priceResp.optString("msg").ifBlank { "获取洗衣模式失败（$priceCode）" }
                    return
                }
                val priceData = decryptData(userApi, priceResp)
                val array = priceData.optJSONArray("washModel")
                val modes = mutableListOf<WashMode>()
                if (array != null) {
                    for (i in 0 until array.length()) {
                        val item = array.optJSONObject(i) ?: continue
                        val name = item.optString("name")
                        val price = item.optString("price")
                        val code = item.optString("code")
                        if (name.isNotBlank() && code.isNotBlank()) {
                            modes += WashMode(name = name, price = price, code = code)
                        }
                    }
                }
                if (modes.isEmpty()) {
                    statusText = "暂无可用的洗衣模式"
                    return
                }
                washModes = modes
                statusText = "请选择洗衣模式"
                showWashModeDialog = true
                return
            }

            // 第一次 send：只带 device_key，创建订单，响应 data 里带 order_sn
            statusText = "正在创建订单…"
            val orderResp = withContext(Dispatchers.IO) {
                userApi.sendDrinkingCommand(value)
            }
            val orderCode = orderResp.optInt("code", -1)
            if (orderCode != 200) {
                statusText = orderResp.optString("msg").ifBlank { "创建订单失败（$orderCode）" }
                return
            }
            val orderData = decryptData(userApi, orderResp)
            orderSn = orderData.optString("order_sn")

            if (orderSn.isBlank()) {
                if (deviceType != "drinking") {
                    // 洗衣机等非饮水机设备，抓包里 send 只需要 device_key
                    sendTime = orderData.optString("send_time")
                    statusText = "指令已发送，请按设备面板上的按键开始使用"
                    return
                }
                val msg = orderResp.optString("msg").ifBlank { "服务端未返回订单号" }
                statusText = "未获取到订单号：$msg"
                return
            }

            // 第二次 send：带上 order_sn，下发启动指令
            statusText = "正在发送启动指令…"
            delay(500.milliseconds)
            val sendResp = withContext(Dispatchers.IO) {
                userApi.sendDrinkingCommand(value, orderSn)
            }
            val sendCode = sendResp.optInt("code", -1)
            if (sendCode != 200) {
                statusText = sendResp.optString("msg").ifBlank { "启动失败（$sendCode）" }
                return
            }
            sendTime = decryptData(userApi, sendResp).optString("send_time")

            // 第三步 getQrDrinkingStatu：请求里也必须带 order_sn
            withContext(Dispatchers.IO) {
                userApi.getQrDrinkingStatus(value, orderSn)
            }

            statusText = if (deviceType == "drinking") {
                "指令已发送，请在饮水机上按键出水"
            } else {
                "指令已发送，请按设备面板上的按键开始使用"
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            statusText = e.message ?: "操作失败"
        } finally {
            isBusy = false
        }
    }

    suspend fun startWasher(mode: WashMode) {
        if (isBusy) return
        isBusy = true
        showWashModeDialog = false
        selectedWashMode = mode
        try {
            statusText = "正在启动${mode.name}…"
            val sendResp = withContext(Dispatchers.IO) {
                userApi.sendWasherCommand(value, mode.code)
            }
            val sendCode = sendResp.optInt("code", -1)
            if (sendCode != 200) {
                statusText = sendResp.optString("msg").ifBlank { "启动失败（$sendCode）" }
                return
            }
            val data = decryptData(userApi, sendResp)
            orderSn = data.optString("order_sn")
            sendTime = data.optString("send_time")
            washerDeviceAreaId = data.optInt("device_area_id", 0)
            statusText = "已选择${mode.name}（${mode.priceText}），正在查询洗衣机状态…"
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            statusText = e.message ?: "操作失败"
        } finally {
            isBusy = false
        }
    }

    // 订单已存在时只重发 send，避免重复下单
    suspend fun resendCommand() {
        if (isBusy || orderSn.isBlank()) return
        isBusy = true
        try {
            statusText = "正在重新发送启动指令…"
            val sendResp = withContext(Dispatchers.IO) {
                userApi.sendDrinkingCommand(value, orderSn)
            }
            val sendCode = sendResp.optInt("code", -1)
            if (sendCode != 200) {
                statusText = sendResp.optString("msg").ifBlank { "启动失败（$sendCode）" }
                return
            }
            sendTime = decryptData(userApi, sendResp).optString("send_time")
            statusText = if (deviceType == "drinking") {
                "指令已发送，请在饮水机上按键出水"
            } else {
                "指令已发送，请按设备面板上的按键开始使用"
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            statusText = e.message ?: "操作失败"
        } finally {
            isBusy = false
        }
    }

    LaunchedEffect(value) {
        if (!isSupportedDeviceQr(value)) {
            statusText = "这不是有效的设备二维码"
            return@LaunchedEffect
        }
        if (!userApi.hasToken()) {
            statusText = "请先登录后再扫码控制"
            return@LaunchedEffect
        }
        runFlow()
    }

    // 洗衣机启动后自动刷新状态，无需手动点击查询
    LaunchedEffect(orderSn, washerDeviceAreaId) {
        if (deviceType != "qrcodeWasher" || washerDeviceAreaId <= 0) {
            return@LaunchedEffect
        }
        var sawRunning = false
        var polls = 0
        while (polls < 100) {
            delay(3000.milliseconds)
            polls++
            try {
                val response = withContext(Dispatchers.IO) {
                    userApi.getWasherList(washerDeviceAreaId)
                }
                if (response.optInt("code", -1) != 200) continue
                val data = decryptData(userApi, response)
                val info = data.optJSONArray("deviceInfo")?.optJSONObject(0) ?: continue
                val status = info.optString("device_status")
                if (status.isBlank()) continue
                washerStatus = status
                if (status == "running") sawRunning = true
                val mode = selectedWashMode
                statusText = buildString {
                    if (mode != null) {
                        append("已选择${mode.name}（${mode.priceText}）")
                    } else {
                        append("洗衣机")
                    }
                    append(" · ${washerStatusLabel(status)}")
                }
                if (sawRunning && status == "ready") break
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 状态轮询失败不打断当前页面，下一次继续尝试
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.Center
    ) {
        AppText(
            text = "扫码结果",
            uiMode = uiMode,
            color = colors.onSurface,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
        )

        Spacer(Modifier.height(20.dp))
        AppCard(
            uiMode = uiMode,
            colors = colors,
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppText(
                    text = statusText,
                    uiMode = uiMode,
                    color = colors.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                )
                if (deviceType.isNotBlank()) {
                    AppText(
                        text = "设备类型：${deviceTypeLabel(deviceType)}",
                        uiMode = uiMode,
                        color = colors.onSurfaceVariant,
                        fontSize = 14.sp,
                    )
                }
                if (orderSn.isNotBlank()) {
                    AppText(
                        text = "订单号：$orderSn",
                        uiMode = uiMode,
                        color = colors.onSurfaceVariant,
                        fontSize = 14.sp,
                    )
                }
                if (sendTime.isNotBlank()) {
                    AppText(
                        text = "下发时间：$sendTime",
                        uiMode = uiMode,
                        color = colors.onSurfaceVariant,
                        fontSize = 14.sp,
                    )
                }
                selectedWashMode?.let { mode ->
                    AppText(
                        text = "洗衣模式：${mode.name}（${mode.priceText}）",
                        uiMode = uiMode,
                        color = colors.onSurfaceVariant,
                        fontSize = 14.sp,
                    )
                }
                if (washerStatus.isNotBlank()) {
                    AppText(
                        text = "洗衣机状态：${washerStatusLabel(washerStatus)}",
                        uiMode = uiMode,
                        color = colors.onSurfaceVariant,
                        fontSize = 14.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        val canResend = orderSn.isNotBlank() && deviceType != "qrcodeWasher"
        AppActionButton(
            text = when {
                isBusy -> "处理中…"
                canResend -> "重新发送指令"
                else -> "重试"
            },
            uiMode = uiMode,
            colors = colors,
            filled = true,
            enabled = !isBusy,
            onClick = {
                if (isBusy) return@AppActionButton
                scope.launch {
                    if (canResend) resendCommand() else runFlow()
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))
        AppActionButton(
            text = "再扫一次",
            uiMode = uiMode,
            colors = colors,
            filled = false,
            enabled = true,
            onClick = onScanAgain,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))

    }

    if (showWashModeDialog) {
        Dialog(
            onDismissRequest = {
                showWashModeDialog = false
                statusText = "已取消选择洗衣模式"
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.BottomCenter
            ) {
                val sheetShape = if (uiMode == 1) {
                    RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                } else {
                    RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                }
                val sheetColor = if (uiMode == 1) {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                } else {
                    MiuixTheme.colorScheme.surfaceContainer
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(sheetShape)
                        .background(sheetColor)
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                ) {
                    AppText(
                        text = "请选择洗衣模式",
                        uiMode = uiMode,
                        color = colors.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    washModes.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(if (uiMode == 1) 16.dp else 12.dp))
                                .clickable(enabled = !isBusy) {
                                    scope.launch { startWasher(mode) }
                                }
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AppText(
                                text = mode.name,
                                uiMode = uiMode,
                                color = colors.onSurface,
                                fontSize = 16.sp,
                            )
                            AppText(
                                text = mode.priceText,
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
                            showWashModeDialog = false
                            statusText = "已取消选择洗衣模式"
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/**
 * 支持的设备二维码：
 * - 微信设备码：http://weixin.qq.com/q/...
 * - 天吉直饮水设备码：http://qr.tianji-inc.com/16299636142r4w（http/https 均可）
 */
private fun isSupportedDeviceQr(value: String): Boolean {
    val qr = value.trim().lowercase()
    return qr.contains("weixin.qq.com/q/") ||
        qr.startsWith("http://qr.tianji-inc.com/") ||
        qr.startsWith("https://qr.tianji-inc.com/")
}

private fun decryptData(userApi: UserApi, response: JSONObject): JSONObject {
    if (response.isNull("data")) return JSONObject()
    val encrypted = response.optString("data")
    if (encrypted.isBlank()) return JSONObject()
    val plaintext = userApi.decryptResponseData(encrypted)
    if (plaintext.isBlank()) return JSONObject()
    return JSONObject(plaintext)
}

private data class WashMode(
    val name: String,
    val price: String,
    val code: String
) {
    val priceText: String
        get() = if (price.endsWith("元")) price else "${price}元"
}

private fun washerStatusLabel(status: String): String = when (status) {
    "ready" -> "空闲"
    "running" -> "使用中"
    "reserved" -> "已预约"
    "offline" -> "离线"
    else -> status.ifBlank { "未知" }
}

private fun deviceTypeLabel(key: String): String = when (key) {
    "drinking" -> "饮水机"
    "qrcodeWasher" -> "洗衣机"
    "faucet" -> "淋浴"
    else -> key
}

