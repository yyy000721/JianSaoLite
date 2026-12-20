package com.jiansao.lite

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import kotlin.time.Duration.Companion.seconds

/**
 * 洗衣剩余时间独立页面。
 *
 * 官方流程（QrcodeWasherActivity）：
 * 1. iot qrcode_washer/getQrWasherStatu（请求 data 为 {}，仅靠 header.token 识别用户）；
 * 2. 进入后约 8 秒首查，之后每 30 秒轮询；
 * 3. 响应 code：200=data 为 QrcodeEntity 数组（order.idle_time 为剩余分钟，0 表示同步中）；
 *    0=无进行中订单；100=订单已结束；-1=稍后重试（官方 3 秒后重查）；
 *    -101=设备开启失败；-102=余额不足。
 */
class WasherActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ensureLaundryNotificationChannel(applicationContext)
        startLaundryFinishWatcher(applicationContext)
        setContent {
            AppThemedPage { config ->
                WasherScreen(
                    uiConfig = config,
                    onBack = { finish() },
                )
            }
        }
    }

    companion object {
        private const val CHANNEL_ID = "laundry_status"
        private const val NOTIFICATION_ID = 2001
        /** 没有进行中订单时，守护轮询最长保留时长（30 分钟）。 */
        private const val WATCHER_IDLE_TIMEOUT_MS = 30L * 60L * 1000L
        private const val WATCHER_POLL_INTERVAL_MS = 30_000L

        @Volatile
        private var watcherThread: Thread? = null

        fun intent(context: Context): Intent =
            Intent(context, WasherActivity::class.java)

        /** 创建洗衣状态通知渠道（API 26+）。 */
        fun ensureLaundryNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "洗衣状态提醒",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "洗衣结束等状态变化提醒"
            }
            manager.createNotificationChannel(channel)
        }

        /** 发送"洗衣已完成"系统通知。 */
        fun postLaundryFinishedNotification(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            ensureLaundryNotificationChannel(context)
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(context, CHANNEL_ID)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(context)
            }
            val contentIntent = PendingIntent.getActivity(
                context,
                1001,
                Intent(context, WasherActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = builder
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("洗衣已完成")
                .setContentText("本次洗衣已结束，请及时取回衣物")
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .setDefaults(Notification.DEFAULT_ALL)
                .build()
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.notify(NOTIFICATION_ID, notification)
        }

        /**
         * 进程级守护轮询：即使离开了剩余时间页，只要进程存活就持续检测，
         * 订单从进行中变为已结束后发送系统通知。
         */
        private fun startLaundryFinishWatcher(appContext: Context) {
            if (watcherThread?.isAlive == true) return
            val thread = Thread {
                var hadOrder = false
                var idleSince = 0L
                while (true) {
                    try {
                        val userApi = UserApi(appContext)
                        if (!userApi.hasToken()) return@Thread
                        val response = userApi.getQrWasherStatu()
                        when (val code = response.optInt("code", -1)) {
                            200 -> {
                                val orders = withContextParse(appContext, response)
                                if (orders.isNotEmpty()) {
                                    hadOrder = true
                                    idleSince = 0L
                                }
                            }
                            0, 100 -> {
                                if (hadOrder) {
                                    postLaundryFinishedNotification(appContext)
                                    hadOrder = false
                                }
                                if (idleSince == 0L) idleSince = System.currentTimeMillis()
                            }
                        }
                    } catch (e: Exception) {
                        // 网络异常时静默跳过本轮，下一轮继续
                    }
                    if (idleSince != 0L &&
                        System.currentTimeMillis() - idleSince > WATCHER_IDLE_TIMEOUT_MS
                    ) {
                        return@Thread
                    }
                    try {
                        Thread.sleep(WATCHER_POLL_INTERVAL_MS)
                    } catch (e: InterruptedException) {
                        return@Thread
                    }
                }
            }
            thread.name = "laundry-finish-watcher"
            thread.isDaemon = true
            thread.start()
            watcherThread = thread
        }

        private fun withContextParse(appContext: Context, response: org.json.JSONObject): List<WasherOrder> {
            return try {
                val userApi = UserApi(appContext)
                parseWasherOrders(userApi.decryptResponseData(response.optString("data")))
            } catch (e: Exception) {
                emptyList()
            }
        }
    }
}

@Composable
private fun WasherScreen(
    uiConfig: AppUiConfig,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val userApi = remember(context) { UserApi(context) }
    val uiMode = uiConfig.uiMode
    val colors = rememberAppColors(uiMode, uiConfig.cardAlpha)

    var statusText by remember { mutableStateOf("正在查询洗衣状态…") }
    var orders by remember { mutableStateOf<List<WasherOrder>>(emptyList()) }
    var notice by remember { mutableStateOf("") }
    var refreshTick by remember { mutableIntStateOf(0) }

    // Android 13+ 需要运行时申请通知权限，用于洗衣结束提醒
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(refreshTick) {
        var running = true
        var nextDelaySec = 0
        while (running) {
            if (nextDelaySec > 0) delay(nextDelaySec.seconds)
            nextDelaySec = 30
            try {
                val response = withContext(Dispatchers.IO) {
                    userApi.getQrWasherStatu()
                }
                when (val code = response.optInt("code", -1)) {
                    200 -> {
                        val list = withContext(Dispatchers.IO) {
                            parseWasherOrders(
                                userApi.decryptResponseData(response.optString("data"))
                            )
                        }
                        orders = list
                        notice = ""
                        statusText = if (list.isEmpty()) {
                            "正在同步洗衣状态…"
                        } else {
                            "共 ${list.size} 个进行中的洗衣订单"
                        }
                    }
                    0 -> {
                        orders = emptyList()
                        notice = response.optString("msg").ifBlank { "暂无进行中的洗衣订单" }
                        statusText = "暂无进行中的洗衣订单"
                    }
                    100 -> {
                        orders = emptyList()
                        notice = "本次洗衣已结束"
                        statusText = "本次洗衣已结束"
                        running = false
                    }
                    -1 -> {
                        nextDelaySec = 3
                        notice = response.optString("msg").ifBlank { "正在同步洗衣状态…" }
                    }
                    -101 -> {
                        orders = emptyList()
                        notice = response.optString("msg").ifBlank { "设备开启失败，请重试" }
                        statusText = notice
                        running = false
                    }
                    -102 -> {
                        orders = emptyList()
                        notice = "余额不足，请前往充值"
                        statusText = notice
                        running = false
                    }
                    else -> {
                        notice = response.optString("msg").ifBlank { "查询失败（$code）" }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notice = "网络异常，稍后自动重试"
            }
        }
    }

    AppPageScaffold(
        uiConfig = uiConfig,
        title = "洗衣剩余时间",
        subtitle = statusText,
        onBack = onBack,
        onRefresh = { refreshTick++ },
    ) {
        if (orders.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AppCard(
                    uiMode = uiMode,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp),
                ) {
                    AppText(
                        text = notice.ifBlank { "暂无进行中的洗衣订单" },
                        uiMode = uiMode,
                        color = colors.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.padding(top = 8.dp))
                    AppText(
                        text = "开启洗衣机后可在此查看剩余时间",
                        uiMode = uiMode,
                        color = colors.onSurfaceVariant,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
            ) {
                items(orders) { order ->
                    WasherOrderCard(
                        order = order,
                        uiMode = uiMode,
                        colors = colors,
                    )
                }
            }
        }
    }
}

@Composable
private fun WasherOrderCard(
    order: WasherOrder,
    uiMode: Int,
    colors: AppColors,
) {
    AppCard(
        uiMode = uiMode,
        colors = colors,
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = order.deviceName.ifBlank { "洗衣机" },
                    uiMode = uiMode,
                    color = colors.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (order.areaName.isNotBlank()) {
                    Spacer(Modifier.padding(top = 3.dp))
                    AppText(
                        text = order.areaName,
                        uiMode = uiMode,
                        color = colors.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
            }
            AppText(
                text = if (order.idleMinutes > 0) "剩余 ${order.idleMinutes} 分钟" else "同步中…",
                uiMode = uiMode,
                color = if (order.idleMinutes > 0) colors.primary else colors.onSurfaceVariant,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        if (order.faultMsg.isNotBlank()) {
            Spacer(Modifier.padding(top = 8.dp))
            AppText(
                text = order.faultMsg,
                uiMode = uiMode,
                color = colors.error,
                fontSize = 12.sp,
            )
        }
    }
}

private data class WasherOrder(
    val deviceName: String,
    val areaName: String,
    val deviceStatus: String,
    val faultMsg: String,
    val idleMinutes: Int,
    val orderState: String
)

/** 解析 getQrWasherStatu 解密后的 QrcodeEntity 数组。 */
private fun parseWasherOrders(plain: String): List<WasherOrder> {
    if (plain.isBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(plain)
        (0 until array.length()).mapNotNull { index ->
            val obj = array.optJSONObject(index) ?: return@mapNotNull null
            val order = obj.optJSONObject("order")
            WasherOrder(
                deviceName = obj.optString("device_name"),
                areaName = obj.optString("device_area_name"),
                deviceStatus = obj.optString("device_status"),
                faultMsg = listOf(obj.optString("fault_msgs"), obj.optString("fault_msg"))
                    .firstOrNull { it.isNotBlank() }
                    .orEmpty(),
                idleMinutes = order?.optInt("idle_time", 0) ?: 0,
                orderState = order?.optString("order_state").orEmpty()
            )
        }
    }.getOrDefault(emptyList())
}
