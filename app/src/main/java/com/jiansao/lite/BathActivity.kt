package com.jiansao.lite


import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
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
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * 洗浴页面。
 *
 * 接口流程：
 * 1. DeviceApi/selectDeviceAreaList 获取洗浴区域列表
 * 2. DeviceApi/selectDeviceList 获取指定区域下的洗浴设备列表（faucet 设备）
 *
 * selectDeviceList 的 data 解密后形如：
 * [{"type":"userState",...},
 *  {"type":"deviceState","content":[{"id":4240,"uuid":"..._faucet_11",
 *   "deviceName":"洗浴11","deviceNumber":"11","deviceStatus":"ready",...}]}]
 */
class BathActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppThemedPage { config ->
                BathScreen(
                    onBack = { finish() },
                    uiConfig = config,
                )
            }
        }
    }

    companion object {
        fun intent(context: Context): Intent =
            Intent(context, BathActivity::class.java)
    }
}

@Composable
private fun BathScreen(
    onBack: () -> Unit,
    uiConfig: AppUiConfig,
) {
    val context = LocalContext.current
    val userApi = remember(context) { UserApi(context) }
    val uiMode = uiConfig.uiMode
    val colors = rememberAppColors(uiMode, uiConfig.cardAlpha)
    val scope = rememberCoroutineScope()

    var areas by remember { mutableStateOf<List<BathArea>>(emptyList()) }
    var devices by remember { mutableStateOf<List<BathDevice>>(emptyList()) }
    var selectedAreaId by remember { mutableStateOf(0) }
    var statusText by remember { mutableStateOf("正在获取洗浴设备…") }
    var isLoading by remember { mutableStateOf(false) }
    val preferences = remember {
        context.getSharedPreferences("jiansao_preferences", Context.MODE_PRIVATE)
    }
    var columns by remember {
        mutableStateOf(preferences.getInt("bath_columns", 1).coerceIn(1, 5))
    }
    var showLayoutDialog by remember { mutableStateOf(false) }
    val areaListState = rememberLazyListState()

    var session by remember { mutableStateOf(loadSavedBathSession(preferences)) }
    var sessionBusy by remember { mutableStateOf(false) }
    var sessionMessage by remember { mutableStateOf("") }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val sessionPhase = session?.phase
    LaunchedEffect(sessionPhase) {
        if (sessionPhase == BathPhase.RESERVED || sessionPhase == BathPhase.RUNNING) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                delay(250.milliseconds)
            }
        }
    }

    val remainingSec = if (session?.phase == BathPhase.RESERVED) {
        val s = session!!
        ((s.reserveTimeSec + s.maxWaitSec) * 1000L - nowMillis + 999L) / 1000L
    } else 0L
    val remainingSafe = remainingSec.coerceAtLeast(0L)
    val elapsedSec = if (session?.phase == BathPhase.RUNNING) {
        val s = session!!
        ((nowMillis / 1000L) - s.startTimeSec).coerceAtLeast(0L)
    } else 0L

    // 预约倒计时归零：自动标记超时并清除本地预约
    LaunchedEffect(remainingSafe, sessionPhase) {
        val current = session
        if (current != null && current.phase == BathPhase.RESERVED && remainingSafe <= 0L) {
            val expired = current.copy(phase = BathPhase.EXPIRED)
            session = expired
            saveBathSession(preferences, null)
            statusText = "预约已超时失效"
        }
    }

    LaunchedEffect(areas, selectedAreaId) {
        val selectedIndex = areas.indexOfFirst { it.id == selectedAreaId }
        if (selectedIndex >= 0) {
            areaListState.animateScrollToItem(selectedIndex)
        }
    }

    suspend fun loadAreaDevices(areaId: Int) {
        statusText = "正在获取洗浴设备…"
        val list = withContext(Dispatchers.IO) {
            loadBathDevices(userApi, areaId)
        }
        devices = list
        val areaName = areas.firstOrNull { it.id == areaId }?.name.orEmpty()
        if (list.isEmpty()) {
            statusText = if (areaName.isBlank()) "暂无洗浴设备" else "$areaName 暂无洗浴设备"
        } else {
            val readyCount = list.count { it.status == "ready" }
            val runningCount = list.count { it.status == "running" }
            val reservedCount = list.count { it.status == "reserved" }
            val counts = mutableListOf("共 ${list.size} 台", "空闲 $readyCount", "使用中 $runningCount")
            if (reservedCount > 0) counts += "预约 $reservedCount"
            statusText = listOf(areaName).filter { it.isNotBlank() }.plus(counts).joinToString(" · ")
        }
    }

    suspend fun loadAll() {
        if (isLoading) return
        isLoading = true
        try {
            if (!userApi.hasToken()) {
                areas = emptyList()
                devices = emptyList()
                statusText = "请先登录"
                return
            }

            statusText = "正在验证登录状态…"
            val userInfo = withContext(Dispatchers.IO) {
                userApi.fetchUserInfo()
            }
            val currentOrgAreaId = userInfo.optInt("default_org_area_id", 0)
                .takeIf { it > 0 } ?: userApi.savedOrgAreaId()
            val defaultDeviceAreaId = userInfo.optInt("default_device_area_id", 0)
                .takeIf { it > 0 } ?: userApi.savedDeviceAreaId()
            if (currentOrgAreaId <= 0) {
                areas = emptyList()
                devices = emptyList()
                statusText = "未获取到校区信息，请重新登录"
                return
            }
            statusText = "正在获取洗浴区域…"
            val loadedAreas = withContext(Dispatchers.IO) {
                loadBathAreas(userApi, currentOrgAreaId)
            }
            areas = loadedAreas
            if (loadedAreas.isEmpty()) {
                devices = emptyList()
                statusText = "暂无洗浴区域"
                return
            }

            val targetAreaId = selectedAreaId
                .takeIf { id -> loadedAreas.any { it.id == id } }
                ?: defaultDeviceAreaId.takeIf { id -> loadedAreas.any { it.id == id } }
                ?: loadedAreas.first().id
            selectedAreaId = targetAreaId
            loadAreaDevices(targetAreaId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            devices = emptyList()
            val message = e.message ?: "获取洗浴设备失败"
            if (isAuthErrorMessage(message)) {
                userApi.clearSession()
                areas = emptyList()
                statusText = "登录已失效，请返回重新登录"
            } else {
                statusText = message
            }
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadAll()
    }

    suspend fun refreshDevicesQuietly() {
        if (selectedAreaId <= 0) return
        try {
            loadAreaDevices(selectedAreaId)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    // 洗浴进行中状态轮询：设备满 1 小时会自动暂停，官方靠推送感知浴位回到 ready 后
    // 自动退出使用中页面；这里轮询 selectDeviceList 检测本机设备状态变化，
    // 自动结束本地会话，避免会话卡在使用中无法退出。
    LaunchedEffect(sessionPhase) {
        if (sessionPhase != BathPhase.RUNNING) return@LaunchedEffect
        delay(12.seconds)
        var missCount = 0
        while (true) {
            val current = session
            if (current == null || current.phase != BathPhase.RUNNING) break
            val elapsed = System.currentTimeMillis() / 1000L - current.startTimeSec
            val areaIds = buildList {
                if (selectedAreaId > 0) add(selectedAreaId)
                for (area in areas) if (area.id > 0 && area.id != selectedAreaId) add(area.id)
            }
            val status = withContext(Dispatchers.IO) {
                findBathDeviceStatus(userApi, areaIds, current.uuid)
            }
            if (status != null && status != "running" && elapsed >= 120L) {
                missCount += 1
                if (missCount >= 2) {
                    session = null
                    saveBathSession(preferences, null)
                    refreshDevicesQuietly()
                    statusText = "设备已自动暂停，本次洗浴已结束"
                    break
                }
            } else {
                missCount = 0
            }
            delay(20.seconds)
        }
    }

    fun onDeviceClick(device: BathDevice) {
        if (sessionBusy) return
        val current = session
        val displayName = device.name.ifBlank { "洗浴${device.number}" }
        when (device.status) {
            "ready" -> {
                if (current != null && (current.phase == BathPhase.RESERVED || current.phase == BathPhase.RUNNING)) return
                sessionMessage = ""
                session = BathSession(
                    deviceId = device.id,
                    uuid = device.uuid,
                    name = displayName,
                    number = device.number,
                    phase = BathPhase.CONFIRM,
                    reserveTimeSec = 0L,
                    maxWaitSec = DEFAULT_BATH_WAIT_SECONDS,
                    startTimeSec = 0L
                )
            }
            "reserved" -> {
                if (current == null || current.uuid != device.uuid || current.phase != BathPhase.RESERVED) {
                    statusText = "$displayName 已被预约，请稍后再试"
                }
            }
            "running" -> {
                if (current == null || current.uuid != device.uuid || current.phase != BathPhase.RUNNING) {
                    statusText = "$displayName 正在使用中"
                }
            }
            else -> statusText = "$displayName 当前不可用"
        }
    }

    fun dismissSession() {
        val current = session ?: return
        if (sessionBusy) return
        if (current.phase == BathPhase.CONFIRM || current.phase == BathPhase.EXPIRED) {
            session = null
            sessionMessage = ""
        }
    }

    fun doReserve() {
        val current = session ?: return
        if (sessionBusy) return
        sessionBusy = true
        sessionMessage = ""
        scope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    userApi.reserveBathDevice(current.uuid)
                }
                val code = response.optInt("code", -1)
                if (code != 200) {
                    sessionMessage = response.optString("msg").ifBlank { "预约失败（$code）" }
                    return@launch
                }
                val decrypted = withContext(Dispatchers.IO) {
                    userApi.decryptResponseData(response.optString("data"))
                }
                val info = parseJsonValue(decrypted) as? JSONObject ?: JSONObject()
                val nowSec = System.currentTimeMillis() / 1000L
                val reserveTime = info.optLong("reserveTime", 0L).takeIf { it > 0L } ?: nowSec
                val maxWait = info.optInt("maxWaitTime", 0).takeIf { it > 0 }
                    ?: DEFAULT_BATH_WAIT_SECONDS
                val reserved = current.copy(
                    phase = BathPhase.RESERVED,
                    reserveTimeSec = reserveTime,
                    maxWaitSec = maxWait
                )
                nowMillis = System.currentTimeMillis()
                session = reserved
                saveBathSession(preferences, reserved)
                refreshDevicesQuietly()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                sessionMessage = e.message ?: "预约失败"
            } finally {
                sessionBusy = false
            }
        }
    }

    fun doCancelReserve() {
        val current = session ?: return
        if (sessionBusy) return
        sessionBusy = true
        sessionMessage = ""
        scope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    userApi.cancelBathReserve(current.uuid)
                }
                val code = response.optInt("code", -1)
                if (code != 200) {
                    sessionMessage = response.optString("msg").ifBlank { "取消预约失败（$code）" }
                    return@launch
                }
                session = null
                saveBathSession(preferences, null)
                refreshDevicesQuietly()
                statusText = "已取消预约"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                sessionMessage = e.message ?: "取消预约失败"
            } finally {
                sessionBusy = false
            }
        }
    }

    fun doStart() {
        val current = session ?: return
        if (sessionBusy) return
        sessionBusy = true
        sessionMessage = ""
        scope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    userApi.startBathDevice(current.uuid)
                }
                val code = response.optInt("code", -1)
                if (code != 200) {
                    sessionMessage = response.optString("msg").ifBlank { "开启失败（$code）" }
                    return@launch
                }
                val startAt = System.currentTimeMillis() / 1000L
                val running = current.copy(
                    phase = BathPhase.RUNNING,
                    startTimeSec = startAt
                )
                nowMillis = System.currentTimeMillis()
                session = running
                saveBathSession(preferences, running)
                refreshDevicesQuietly()
                statusText = "${current.name} 正在使用中"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                sessionMessage = e.message ?: "开启失败"
            } finally {
                sessionBusy = false
            }
        }
    }

    fun doStop() {
        val current = session ?: return
        if (sessionBusy) return
        sessionBusy = true
        sessionMessage = ""
        scope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    userApi.stopBathDevice(current.uuid)
                }
                val code = response.optInt("code", -1)
                if (code != 200) {
                    // 设备满 1 小时自动暂停后，关闭指令会失败；此时若设备已回到空闲，
                    // 说明洗浴已自动结束，直接清掉本地会话让用户可以退出。
                    val deviceStatus = withContext(Dispatchers.IO) {
                        findBathDeviceStatus(
                            userApi,
                            listOf(selectedAreaId) + areas.map { it.id },
                            current.uuid
                        )
                    }
                    if (deviceStatus != null && deviceStatus != "running") {
                        session = null
                        saveBathSession(preferences, null)
                        refreshDevicesQuietly()
                        statusText = "设备已自动暂停，本次洗浴已结束"
                    } else {
                        sessionMessage = response.optString("msg").ifBlank { "结束洗浴失败（$code）" }
                    }
                    return@launch
                }
                session = null
                saveBathSession(preferences, null)
                refreshDevicesQuietly()
                statusText = "已结束洗浴，服务已关闭"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                sessionMessage = e.message ?: "结束洗浴失败"
            } finally {
                sessionBusy = false
            }
        }
    }

AppPageScaffold(
        uiConfig = uiConfig,
        title = "洗浴",
        subtitle = statusText,
        onBack = onBack,
        onRefresh = { scope.launch { loadAll() } },
        refreshEnabled = !isLoading,
        onLayout = { showLayoutDialog = true },
    ) {
        if (uiMode == 1) {
            // Material design: building chips above the list, 88dp device rows with
            // a circular icon tile and a status badge.
            Column(modifier = Modifier.fillMaxSize()) {
                if (areas.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        AppText(
                            text = "选择楼栋",
                            uiMode = uiMode,
                            color = colors.onSurfaceVariant,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            state = areaListState,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(areas, key = { it.id }) { area ->
                                val selected = area.id == selectedAreaId
                                AppChoiceChip(
                                    uiMode = uiMode,
                                    colors = colors,
                                    selected = selected,
                                    label = area.name,
                                    supporting = "${area.useNumber}/${area.allNumber}",
                                    onClick = {
                                        if (!isLoading && !selected) {
                                            selectedAreaId = area.id
                                            scope.launch {
                                                isLoading = true
                                                try {
                                                    loadAreaDevices(area.id)
                                                } catch (e: CancellationException) {
                                                    throw e
                                                } catch (e: Exception) {
                                                    devices = emptyList()
                                                    val message = e.message ?: "获取洗浴设备失败"
                                                    if (isAuthErrorMessage(message)) {
                                                        userApi.clearSession()
                                                        areas = emptyList()
                                                        statusText = "登录已失效，请返回重新登录"
                                                    } else {
                                                        statusText = message
                                                    }
                                                } finally {
                                                    isLoading = false
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (devices.isNotEmpty()) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(
                                if (columns == 1) 0.dp else 10.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
                        ) {
                            gridItems(devices, key = { it.id }) { device ->
                                if (columns == 1) {
                                    MaterialBathCard(
                                        device = device,
                                        colors = colors,
                                        onClick = { onDeviceClick(device) }
                                    )
                                } else {
                                    BathDeviceCard(
                                        device = device,
                                        columns = columns,
                                        uiMode = uiMode,
                                        colors = colors,
                                        onClick = { onDeviceClick(device) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (devices.isNotEmpty()) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(
                            if (columns == 1) 0.dp else 10.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp)
                    ) {
                        gridItems(devices, key = { it.id }) { device ->
                            BathDeviceCard(
                                device = device,
                                columns = columns,
                                uiMode = uiMode,
                                colors = colors,
                                onClick = { onDeviceClick(device) }
                            )
                        }
                    }
                }
            }

            if (areas.isNotEmpty()) {
               Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 6.dp)
                ) {
                    AppText(
                        text = "选择楼栋",
                        uiMode = uiMode,
                        color = colors.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        state = areaListState,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(areas, key = { it.id }) { area ->
                            val selected = area.id == selectedAreaId
                            AppChoiceChip(
                                uiMode = uiMode,
                                colors = colors,
                                selected = selected,
                                label = area.name,
                                supporting = "${area.useNumber}/${area.allNumber}",
                                onClick = {
                                    if (!isLoading && !selected) {
                                        selectedAreaId = area.id
                                        scope.launch {
                                            isLoading = true
                                            try {
                                                loadAreaDevices(area.id)
                                            } catch (e: CancellationException) {
                                                throw e
                                            } catch (e: Exception) {
                                                devices = emptyList()
                                                val message = e.message ?: "获取洗浴设备失败"
                                                if (isAuthErrorMessage(message)) {
                                                    userApi.clearSession()
                                                    areas = emptyList()
                                                    statusText = "登录已失效，请返回重新登录"
                                                } else {
                                                    statusText = message
                                                }
                                            } finally {
                                                isLoading = false
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            } else {
                Spacer(Modifier.navigationBarsPadding())
            }
        }
        }
    }

    if (showLayoutDialog) {
        Dialog(onDismissRequest = { showLayoutDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .clip(RoundedCornerShape(appDialogCorner(uiMode)))
                    .background(colors.surfaceContainer)
                    .padding(20.dp)
            ) {
                AppText(
                    text = "选择排列方式",
                    uiMode = uiMode,
                    color = colors.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                AppText(
                    text = "选择列表模式，或每排显示的设备数量",
                    uiMode = uiMode,
                    color = colors.onSurfaceVariant,
                    fontSize = 13.sp,
                )
                Spacer(Modifier.height(14.dp))
                for (option in 1..5) {
                    val selected = columns == option
                    val label = if (option == 1) "排成一列（列表）" else "每排 $option 个"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(if (uiMode == 1) 20.dp else 14.dp))
                            .background(if (selected) colors.primaryContainer else colors.surfaceHigh)
                            .clickable {
                                columns = option
                                preferences.edit().putInt("bath_columns", option).apply()
                                showLayoutDialog = false
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppText(
                            text = label,
                            uiMode = uiMode,
                            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                            fontSize = 15.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                        if (selected) {
                            AppText(
                                text = "✓",
                                uiMode = uiMode,
                                color = colors.primary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }

    session?.let { current ->
        BathSessionDialog(
            session = current,
            remainingSec = remainingSafe,
            elapsedSec = elapsedSec,
            busy = sessionBusy,
            message = sessionMessage,
            uiMode = uiMode,
            colors = colors,
            onDismiss = { dismissSession() },
            onReserve = { doReserve() },
            onCancelReserve = { doCancelReserve() },
            onStart = { doStart() },
            onStop = { doStop() }
        )
    }
}

@Composable
private fun BathSessionDialog(
    session: BathSession,
    remainingSec: Long,
    elapsedSec: Long,
    busy: Boolean,
    message: String,
    uiMode: Int,
    colors: AppColors,
    onDismiss: () -> Unit,
    onReserve: () -> Unit,
    onCancelReserve: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit
) {
    val locked = session.phase == BathPhase.RESERVED || session.phase == BathPhase.RUNNING
    Dialog(
        onDismissRequest = { if (!busy && !locked) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .clip(RoundedCornerShape(appDialogCorner(uiMode)))
                .background(colors.surfaceContainer)
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppText(
                text = session.name,
                uiMode = uiMode,
                color = colors.onSurface,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
            )
            if (session.number.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                AppText(
                    text = "编号 ${session.number}",
                    uiMode = uiMode,
                    color = colors.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            }
            Spacer(Modifier.height(18.dp))

            when (session.phase) {
                BathPhase.CONFIRM -> {
                    AppText(
                        text = "是否预约该浴室？",
                        uiMode = uiMode,
                        color = colors.onSurface,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    AppText(
                        text = "预约后需在 ${session.maxWaitSec / 60} 分钟内点击开启，超时预约会自动失效。",
                        uiMode = uiMode,
                        color = colors.onSurfaceVariant,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(22.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AppActionButton(
                            text = "取消",
                            uiMode = uiMode,
                            colors = colors,
                            filled = false,
                            enabled = !busy,
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        )
                        AppActionButton(
                            text = if (busy) "预约中…" else "预约",
                            uiMode = uiMode,
                            colors = colors,
                            filled = true,
                            enabled = !busy,
                            onClick = onReserve,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                BathPhase.RESERVED -> {
                    AppText(
                        text = "请在倒计时内点击开启",
                        uiMode = uiMode,
                        color = colors.onSurfaceVariant,
                        fontSize = 14.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    AppText(
                        text = formatBathDuration(remainingSec),
                        uiMode = uiMode,
                        color = if (remainingSec <= 60L) colors.error else colors.primary,
                        fontSize = 52.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(6.dp))
                    AppText(
                        text = "超时未开启预约将自动失效",
                        uiMode = uiMode,
                        color = colors.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(22.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AppActionButton(
                            text = if (busy) "处理中…" else "取消",
                            uiMode = uiMode,
                            colors = colors,
                            filled = false,
                            enabled = !busy,
                            onClick = onCancelReserve,
                            modifier = Modifier.weight(1f)
                        )
                        AppActionButton(
                            text = if (busy) "处理中…" else "开启",
                            uiMode = uiMode,
                            colors = colors,
                            filled = true,
                            enabled = !busy,
                            onClick = onStart,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                BathPhase.RUNNING -> {
                    AppText(
                        text = "正在洗浴",
                        uiMode = uiMode,
                        color = colors.onSurfaceVariant,
                        fontSize = 14.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    AppText(
                        text = formatBathDuration(elapsedSec),
                        uiMode = uiMode,
                        color = colors.primary,
                        fontSize = 52.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(6.dp))
                    AppText(
                        text = "洗浴结束后请点击下方按钮关闭服务",
                        uiMode = uiMode,
                        color = colors.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(22.dp))
                    AppActionButton(
                        text = if (busy) "正在结束…" else "结束洗浴",
                        uiMode = uiMode,
                        colors = colors,
                        filled = true,
                        danger = true,
                        enabled = !busy,
                        onClick = onStop,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                BathPhase.EXPIRED -> {
                    AppText(
                        text = "预约已超时失效",
                        uiMode = uiMode,
                        color = colors.error,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    AppText(
                        text = "未在 8 分钟内开启，本次预约已关闭，请重新预约。",
                        uiMode = uiMode,
                        color = colors.onSurfaceVariant,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(22.dp))
                    AppActionButton(
                        text = "关闭",
                        uiMode = uiMode,
                        colors = colors,
                        filled = true,
                        enabled = true,
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                BathPhase.NONE -> Unit
            }

            if (message.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                AppText(
                    text = message,
                    uiMode = uiMode,
                    color = colors.error,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun formatBathDuration(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val minutes = safe / 60L
    val seconds = safe % 60L
    return "%02d:%02d".format(minutes, seconds)
}

@Composable
private fun BathDeviceCard(
    device: BathDevice,
    columns: Int,
    uiMode: Int,
    colors: AppColors,
    onClick: () -> Unit
) {
    val label = bathStatusLabel(device.status)
    val color = bathStatusColor(device.status, uiMode, colors)
    if (columns == 1) {
        AppCard(
            uiMode = uiMode,
            colors = colors,
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            onClick = onClick,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    AppText(
                        text = device.name.ifBlank { "洗浴${device.number}" },
                        uiMode = uiMode,
                        color = colors.onSurface,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (device.number.isNotBlank()) {
                        AppText(
                            text = "编号 ${device.number}",
                            uiMode = uiMode,
                            color = colors.onSurfaceVariant,
                            fontSize = 12.sp,
                        )
                    }
                }
                AppText(
                    text = label,
                    uiMode = uiMode,
                    color = color,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    } else {
        val compact = columns >= 4
        AppCard(
            uiMode = uiMode,
            colors = colors,
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = if (compact) 14.dp else 18.dp,
            contentPadding = PaddingValues(
                horizontal = if (compact) 8.dp else 12.dp,
                vertical = if (compact) 10.dp else 12.dp
            ),
            onClick = onClick,
        ) {
            AppText(
                text = device.name.ifBlank { "洗浴${device.number}" },
                uiMode = uiMode,
                color = colors.onSurface,
                fontSize = when {
                    compact -> 12.sp
                    columns == 2 -> 15.sp
                    else -> 14.sp
                },
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            AppText(
                text = label,
                uiMode = uiMode,
                color = color,
                fontSize = if (compact) 11.sp else 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MaterialBathCard(
    device: BathDevice,
    colors: AppColors,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val label = bathStatusLabel(device.status)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 88.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(scheme.surfaceContainer.copy(alpha = customBackgroundSurfaceAlpha()))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AppListIconBadge(uiMode = 1, icon = DesignShowerIcon)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AppText(
                text = device.name.ifBlank { "洗浴${device.number}" },
                uiMode = 1,
                color = scheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (device.number.isNotBlank()) {
                AppText(
                    text = "编号 ${device.number}",
                    uiMode = 1,
                    color = scheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            }
        }
        AppStatusBadge(
            uiMode = 1,
            colors = colors,
            label = label,
            status = device.status,
            fallbackColor = scheme.onSurfaceVariant,
        )
    }
}

private fun bathStatusLabel(status: String): String = when (status) {
    "ready" -> "空闲"
    "running" -> "使用中"
    "reserved" -> "已预约"
    else -> status.ifBlank { "未知" }
}

@Composable
private fun bathStatusColor(
    status: String,
    @Suppress("UNUSED_PARAMETER") uiMode: Int,
    colors: AppColors
): Color = when (status) {
    "ready" -> colors.primary
    "running" -> colors.error
    "reserved" -> colors.tertiary
    else -> colors.onSurfaceVariant
}

private fun loadBathAreas(userApi: UserApi, orgAreaId: Int): List<BathArea> {
    val response = userApi.selectDeviceAreaList(orgAreaId)
    val code = response.optInt("code", -1)
    if (code != 200) {
        throw UserApiException(
            response.optString("msg").ifBlank { "获取洗浴区域失败（$code）" }
        )
    }
    val decrypted = userApi.decryptResponseData(response.optString("data"))
    return sortBathAreas(parseBathAreas(decrypted))
}

private fun loadBathDevices(
    userApi: UserApi,
    deviceAreaId: Int
): List<BathDevice> {
    val response = userApi.selectDeviceList(deviceAreaId)
    val code = response.optInt("code", -1)
    if (code != 200) {
        throw UserApiException(
            response.optString("msg").ifBlank { "获取洗浴设备失败（$code）" }
        )
    }
    val decrypted = userApi.decryptResponseData(response.optString("data"))
    return sortBathDevices(parseBathDevices(decrypted))
}

/**
 * 在给定的洗浴区域里查找指定设备的状态，找不到或查询失败返回 null。
 * 用于洗浴进行中检测设备自动暂停（状态由 running 变为 ready）。
 */
private fun findBathDeviceStatus(
    userApi: UserApi,
    areaIds: List<Int>,
    uuid: String
): String? {
    for (areaId in areaIds.distinct()) {
        if (areaId <= 0) continue
        val device = runCatching { loadBathDevices(userApi, areaId) }.getOrNull()
            ?.firstOrNull { it.uuid == uuid }
        if (device != null) return device.status
    }
    return null
}

private data class BathArea(
    val id: Int,
    val name: String,
    val useNumber: Int,
    val allNumber: Int
)

private data class BathDevice(
    val id: Int,
    val uuid: String,
    val name: String,
    val number: String,
    val status: String
)

/** 官方洗浴预约等待时长为 480 秒（8 分钟）。 */
private const val DEFAULT_BATH_WAIT_SECONDS = 480

private enum class BathPhase {
    NONE, CONFIRM, RESERVED, RUNNING, EXPIRED
}

private data class BathSession(
    val deviceId: Int,
    val uuid: String,
    val name: String,
    val number: String,
    val phase: BathPhase,
    val reserveTimeSec: Long,
    val maxWaitSec: Int,
    val startTimeSec: Long
)

private const val PREF_BATH_PHASE = "bath_session_phase"
private const val PREF_BATH_ID = "bath_session_id"
private const val PREF_BATH_UUID = "bath_session_uuid"
private const val PREF_BATH_NAME = "bath_session_name"
private const val PREF_BATH_NUMBER = "bath_session_number"
private const val PREF_BATH_RESERVE_TIME = "bath_session_reserve_time"
private const val PREF_BATH_MAX_WAIT = "bath_session_max_wait"
private const val PREF_BATH_START_TIME = "bath_session_start_time"

private fun loadSavedBathSession(preferences: SharedPreferences): BathSession? {
    val phaseName = preferences.getString(PREF_BATH_PHASE, null) ?: return null
    val phase = runCatching { BathPhase.valueOf(phaseName) }.getOrNull() ?: return null
    if (phase != BathPhase.RESERVED && phase != BathPhase.RUNNING) return null
    val uuid = preferences.getString(PREF_BATH_UUID, "").orEmpty()
    if (uuid.isBlank()) return null
    return BathSession(
        deviceId = preferences.getInt(PREF_BATH_ID, 0),
        uuid = uuid,
        name = preferences.getString(PREF_BATH_NAME, "").orEmpty().ifBlank { "洗浴设备" },
        number = preferences.getString(PREF_BATH_NUMBER, "").orEmpty(),
        phase = phase,
        reserveTimeSec = preferences.getLong(PREF_BATH_RESERVE_TIME, 0L),
        maxWaitSec = preferences.getInt(PREF_BATH_MAX_WAIT, DEFAULT_BATH_WAIT_SECONDS),
        startTimeSec = preferences.getLong(PREF_BATH_START_TIME, 0L)
    )
}

private fun saveBathSession(preferences: SharedPreferences, session: BathSession?) {
    val editor = preferences.edit()
    if (session == null || (session.phase != BathPhase.RESERVED && session.phase != BathPhase.RUNNING)) {
        editor.remove(PREF_BATH_PHASE)
            .remove(PREF_BATH_ID)
            .remove(PREF_BATH_UUID)
            .remove(PREF_BATH_NAME)
            .remove(PREF_BATH_NUMBER)
            .remove(PREF_BATH_RESERVE_TIME)
            .remove(PREF_BATH_MAX_WAIT)
            .remove(PREF_BATH_START_TIME)
    } else {
        editor.putString(PREF_BATH_PHASE, session.phase.name)
            .putInt(PREF_BATH_ID, session.deviceId)
            .putString(PREF_BATH_UUID, session.uuid)
            .putString(PREF_BATH_NAME, session.name)
            .putString(PREF_BATH_NUMBER, session.number)
            .putLong(PREF_BATH_RESERVE_TIME, session.reserveTimeSec)
            .putInt(PREF_BATH_MAX_WAIT, session.maxWaitSec)
            .putLong(PREF_BATH_START_TIME, session.startTimeSec)
    }
    editor.apply()
}

private fun sortBathAreas(areas: List<BathArea>): List<BathArea> {
    return areas.sortedWith(
        compareBy<BathArea> { it.sortKey().first }
            .thenBy { it.sortKey().second }
            .thenBy { it.id }
    )
}

private fun BathArea.sortKey(): Pair<Int, Int> {
    val building = Regex("""(\d+)\s*号""")
        .find(name)
        ?.groupValues
        ?.getOrNull(1)
        ?.toIntOrNull()
        ?: Int.MAX_VALUE
    val floorStart = Regex("""(\d+)\s*-\s*\d+\s*层""")
        .find(name)
        ?.groupValues
        ?.getOrNull(1)
        ?.toIntOrNull()
        ?: 0
    return building to floorStart
}

private fun sortBathDevices(devices: List<BathDevice>): List<BathDevice> {
    return devices.sortedWith(
        compareBy<BathDevice> { it.number.toIntOrNull() ?: Int.MAX_VALUE }
            .thenBy { it.id }
    )
}

private fun parseBathAreas(decrypted: String): List<BathArea> {
    return when (val value = parseJsonValue(decrypted)) {
        is JSONArray -> parseBathAreaArray(value)
        is JSONObject -> {
            if (value.has("device_area_id") || value.has("device_area_name")) {
                listOfNotNull(value.toBathArea())
            } else {
                val array = value.optJSONArray("content")
                    ?: value.optJSONArray("list")
                    ?: value.optJSONArray("deviceAreaList")
                    ?: value.optJSONArray("device_area_list")
                if (array != null) parseBathAreaArray(array) else emptyList()
            }
        }
        else -> emptyList()
    }
}

private fun parseBathAreaArray(array: JSONArray): List<BathArea> {
    val result = mutableListOf<BathArea>()
    for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i) ?: continue
        obj.toBathArea()?.let { result += it }
    }
    return result
}

private fun JSONObject.toBathArea(): BathArea? {
    val id = optInt("device_area_id", 0)
    val name = optString("device_area_name")
    if (id <= 0 && name.isBlank()) return null
    return BathArea(
        id = id,
        name = name.ifBlank { "洗浴区域 $id" },
        useNumber = optInt("useNumber", 0),
        allNumber = optInt("allNumber", 0)
    )
}

private fun parseBathDevices(decrypted: String): List<BathDevice> {
    return when (val value = parseJsonValue(decrypted)) {
        is JSONArray -> parseBathArray(value)
        is JSONObject -> parseBathObject(value)
        else -> emptyList()
    }
}


private fun parseBathArray(array: JSONArray): List<BathDevice> {
    val result = mutableListOf<BathDevice>()
    for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i) ?: continue
        when (obj.optString("type")) {
            "deviceState" -> result += devicesFromContent(obj.opt("content"))
            else -> if (obj.has("deviceName") || obj.has("device_name") || obj.has("device_key")) {
                result += obj.toBathDevice()
            }
        }
    }
    return result
}

private fun parseBathObject(obj: JSONObject): List<BathDevice> {
    return when (obj.optString("type")) {
        "deviceState" -> devicesFromContent(obj.opt("content"))
        else -> when {
            obj.has("deviceState") -> devicesFromContent(obj.opt("deviceState"))
            obj.has("content") -> devicesFromContent(obj.opt("content"))
            obj.has("deviceName") || obj.has("device_name") || obj.has("device_key") -> listOf(obj.toBathDevice())
            else -> emptyList()
        }
    }
}

private fun devicesFromContent(content: Any?): List<BathDevice> {
    val result = mutableListOf<BathDevice>()
    when (content) {
        is JSONArray -> {
            for (i in 0 until content.length()) {
                val obj = content.optJSONObject(i) ?: continue
                result += obj.toBathDevice()
            }
        }
        is JSONObject -> result += content.toBathDevice()
    }
    return result
}

private fun JSONObject.toBathDevice(): BathDevice = BathDevice(
    id = optInt("id"),
    uuid = optString("uuid").ifBlank { optString("device_key") },
    name = optString("deviceName")
        .ifBlank { optString("device_name") }
        .ifBlank { optString("name") },
    number = optString("deviceNumber").ifBlank { optString("device_number") },
    status = optString("deviceStatus")
        .ifBlank { optString("device_status") }
        .ifBlank { optString("status") }
)


