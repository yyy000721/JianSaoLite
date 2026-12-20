package com.jiansao.lite


import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * 洗衣页面。
 *
 * 接口流程：
 * 1. iot qrcode_washer/getWasherList（请求 {}）获取各楼层洗衣机区域
 * 2. 进入页面后自动调用 getWasherList(device_area_id) 查询每台洗衣机状态
 */
class LaundryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppThemedPage { config ->
                LaundryScreen(
                    onBack = { finish() },
                    uiConfig = config,
                )
            }
        }
    }

    companion object {
        fun intent(context: Context): Intent =
            Intent(context, LaundryActivity::class.java)
    }
}

@Composable
private fun LaundryScreen(
    onBack: () -> Unit,
    uiConfig: AppUiConfig,
) {
    val context = LocalContext.current
    val userApi = remember(context) { UserApi(context) }
    val uiMode = uiConfig.uiMode
    val colors = rememberAppColors(uiMode, uiConfig.cardAlpha)
    val scope = rememberCoroutineScope()

    var areas by remember { mutableStateOf<List<LaundryArea>>(emptyList()) }
    var statusMap by remember { mutableStateOf<Map<Int, LaundryDeviceStatus>>(emptyMap()) }
    var floors by remember { mutableStateOf<List<Int>>(emptyList()) }
    var selectedFloor by remember { mutableIntStateOf(0) }
    var statusText by remember { mutableStateOf("正在获取洗衣设备…") }
    var isLoading by remember { mutableStateOf(false) }

    suspend fun loadAllStatuses(areasToLoad: List<LaundryArea>) {
        if (areasToLoad.isEmpty()) return
        var errorMessage = ""
        var authError = false
        val results = withContext(Dispatchers.IO) {
            areasToLoad.map { area ->
                try {
                    area.id to loadLaundryDevices(userApi, area.id)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val message = e.message.orEmpty()
                    if (isAuthErrorMessage(message)) authError = true
                    if (message.isNotBlank()) errorMessage = message
                    area.id to emptyList()
                }
            }
        }
        if (authError) {
            userApi.clearSession()
            areas = emptyList()
            statusMap = emptyMap()
            floors = emptyList()
            statusText = "登录已失效，请返回重新登录"
            return
        }
        var updated = statusMap
        results.forEach { [areaId, devices] ->
            val device = devices.firstOrNull()
            if (device != null) {
                val withArea = if (device.areaId > 0) device else device.copy(areaId = areaId)
                updated = updated + (areaId to withArea)
            }
        }
        statusMap = updated
        statusText = if (errorMessage.isNotBlank()) {
            "部分洗衣机状态获取失败：$errorMessage"
        } else {
            "共 ${areasToLoad.size} 台洗衣机 · 状态已更新"
        }
    }

    suspend fun loadAll() {
        if (isLoading) return
        isLoading = true
        try {
            if (!userApi.hasToken()) {
                areas = emptyList()
                statusMap = emptyMap()
                floors = emptyList()
                statusText = "请先登录"
                return
            }

            statusText = "正在验证登录状态…"
            withContext(Dispatchers.IO) {
                userApi.fetchUserInfo()
            }

            statusText = "正在获取洗衣设备…"
            val payload = withContext(Dispatchers.IO) {
                loadLaundryPayload(userApi)
            }
            areas = payload.areas
            statusMap = payload.devices
                .filter { it.areaId > 0 }
                .associateBy { it.areaId }
            floors = payload.areas
                .map { it.floor }
                .filter { it > 0 }
                .distinct()
                .sorted()
            if (payload.areas.isEmpty()) {
                statusText = "暂无洗衣设备"
                return
            }

            val checkedArea = payload.areas.firstOrNull { it.checked } ?: payload.areas.first()
            if (selectedFloor <= 0 || selectedFloor !in floors) {
                selectedFloor = checkedArea.floor.takeIf { it > 0 } ?: floors.firstOrNull() ?: 0
            }
            statusText = "正在查询洗衣机状态…"
            loadAllStatuses(payload.areas)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val message = e.message ?: "获取洗衣设备失败"
            if (isAuthErrorMessage(message)) {
                userApi.clearSession()
                areas = emptyList()
                statusMap = emptyMap()
                floors = emptyList()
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

    val visibleAreas = if (selectedFloor > 0) {
        areas.filter { it.floor == selectedFloor }
    } else {
        areas
    }

    fun selectFloor(floor: Int) {
        if (!isLoading && floor != selectedFloor) {
            selectedFloor = floor
            val count = areas.count { it.floor == floor }
            statusText = "${floor}层 · 共 $count 台洗衣机"
        }
    }

AppPageScaffold(
        uiConfig = uiConfig,
        title = "洗衣",
        subtitle = statusText,
        onBack = onBack,
        onRefresh = { scope.launch { loadAll() } },
        refreshEnabled = !isLoading,
    ) {
        if (uiMode == 1) {
            // Material design: floor segmented control at the top, machine list below.
            Column(modifier = Modifier.fillMaxSize()) {
                if (floors.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 6.dp)
                    ) {
                        AppSegmentedControl(
                            uiMode = uiMode,
                            options = floors.map { "${it}层" },
                            selectedIndex = floors.indexOf(selectedFloor).coerceAtLeast(0),
                            onSelect = { index -> selectFloor(floors[index]) },
                            height = 44.dp,
                        )
                    }
                }
                // 洗衣剩余时间入口（Material：楼层选择下方）
                WasherRemainingEntry(
                    uiMode = uiMode,
                    colors = colors,
                )
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
                ) {
                    items(visibleAreas, key = { it.id }) { area ->
                        MaterialLaundryCard(
                            area = area,
                            status = statusMap[area.id]?.status,
                            loading = isLoading,
                        )
                    }
                }
            }
        } else {
        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp)
            ) {
                items(visibleAreas, key = { it.id }) { area ->
                    LaundryAreaCard(
                        area = area,
                        status = statusMap[area.id]?.status,
                        loading = isLoading,
                        uiMode = uiMode,
                        colors = colors,
                    )
                }
            }

            if (floors.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 6.dp)
                ) {
                    // 洗衣剩余时间入口（Miuix：紧贴选择楼层上方）
                    WasherRemainingEntry(
                        uiMode = uiMode,
                        colors = colors,
                    )
                    AppText(
                        text = "选择楼层",
                        uiMode = uiMode,
                        color = colors.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(floors) { floor ->
                            AppChoiceChip(
                                uiMode = uiMode,
                                colors = colors,
                                selected = floor == selectedFloor,
                                label = "${floor}层",
                                supporting = null,
                                onClick = { selectFloor(floor) },
                                enlarged = true,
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
}

@Composable
private fun MaterialLaundryCard(
    area: LaundryArea,
    status: String?,
    loading: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val label = when {
        !status.isNullOrBlank() -> laundryStatusLabel(status)
        loading -> "查询中…"
        else -> "未知"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 88.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(scheme.surfaceContainer.copy(alpha = customBackgroundSurfaceAlpha()))
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AppListIconBadge(uiMode = 1, icon = DesignLaundryIcon)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AppText(
                text = area.name,
                uiMode = 1,
                color = scheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (area.floor > 0) {
                AppText(
                    text = "${area.floor}层",
                    uiMode = 1,
                    color = scheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            }
        }
        AppStatusBadge(
            uiMode = 1,
            colors = rememberAppColors(1, 1f),
            label = label,
            status = status.orEmpty(),
            fallbackColor = scheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LaundryAreaCard(
    area: LaundryArea,
    status: String?,
    loading: Boolean,
    uiMode: Int,
    colors: AppColors,
) {
    val label = when {
        !status.isNullOrBlank() -> laundryStatusLabel(status)
        loading -> "查询中…"
        else -> "未知"
    }
    val color = if (status.isNullOrBlank()) {
        colors.onSurfaceVariant
    } else {
        laundryStatusColor(status, colors)
    }
    AppCard(
        uiMode = uiMode,
        colors = colors,
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = if (uiMode == 1) 24.dp else 20.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = area.name,
                    uiMode = uiMode,
                    color = colors.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (area.floor > 0) {
                    AppText(
                        text = "${area.floor}层",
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
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

private fun laundryStatusLabel(status: String): String = when (status) {
    "ready" -> "空闲"
    "running" -> "使用中"
    "reserved" -> "已预约"
    "offline" -> "离线"
    else -> status.ifBlank { "未知" }
}

@Composable
private fun laundryStatusColor(status: String, colors: AppColors): Color = when (status) {
    "running" -> colors.error
    "reserved" -> colors.tertiary
    "offline" -> colors.onSurfaceVariant
    else -> colors.primary
}

/** 洗衣剩余时间入口卡片：Miuix 在楼层选择上方，Material 在楼层分段控件下方。 */
@Composable
private fun WasherRemainingEntry(
    uiMode: Int,
    colors: AppColors,
) {
    val context = LocalContext.current
    AppCard(
        uiMode = uiMode,
        colors = colors,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        onClick = { context.startActivity(WasherActivity.intent(context)) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppText(
                text = "洗衣剩余时间",
                uiMode = uiMode,
                color = colors.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            AppText(
                text = "查看",
                uiMode = uiMode,
                color = colors.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
    }
}

private data class LaundryArea(
    val id: Int,
    val name: String,
    val floor: Int,
    val checked: Boolean
)

private data class LaundryDeviceStatus(
    val areaId: Int,
    val status: String
)

private data class LaundryPayload(
    val areas: List<LaundryArea>,
    val devices: List<LaundryDeviceStatus>
)

private fun loadLaundryPayload(userApi: UserApi): LaundryPayload {
    val response = userApi.getWasherList()
    val code = response.optInt("code", -1)
    if (code != 200) {
        throw UserApiException(
            response.optString("msg").ifBlank { "获取洗衣设备失败（$code）" }
        )
    }
    val decrypted = userApi.decryptResponseData(response.optString("data"))
    return parseLaundryPayload(decrypted)
}

private fun loadLaundryDevices(
    userApi: UserApi,
    deviceAreaId: Int
): List<LaundryDeviceStatus> {
    val response = userApi.getWasherList(deviceAreaId)
    val code = response.optInt("code", -1)
    if (code != 200) {
        throw UserApiException(
            response.optString("msg").ifBlank { "获取洗衣设备失败（$code）" }
        )
    }
    val decrypted = userApi.decryptResponseData(response.optString("data"))
    return parseLaundryPayload(decrypted).devices
}

private fun parseLaundryPayload(decrypted: String): LaundryPayload {
    val value = parseJsonValue(decrypted) as? JSONObject
        ?: return LaundryPayload(emptyList(), emptyList())
    val areas = mutableListOf<LaundryArea>()
    val areaArray = value.optJSONArray("deviceAreaInfo")
    if (areaArray != null) {
        for (i in 0 until areaArray.length()) {
            val obj = areaArray.optJSONObject(i) ?: continue
            val id = obj.optInt("device_area_id", 0)
            val name = obj.optString("device_area_name")
            if (id <= 0 && name.isBlank()) continue
            areas += LaundryArea(
                id = id,
                name = name.ifBlank { "洗衣机 $id" },
                floor = obj.optInt("floor", 0),
                checked = obj.optInt("checked", 0) == 1
            )
        }
    }
    val devices = mutableListOf<LaundryDeviceStatus>()
    val deviceArray = value.optJSONArray("deviceInfo")
    if (deviceArray != null) {
        for (i in 0 until deviceArray.length()) {
            val obj = deviceArray.optJSONObject(i) ?: continue
            devices += obj.toLaundryDeviceStatus()
        }
    }
    return LaundryPayload(
        areas = areas.sortedBy { if (it.floor > 0) it.floor else Int.MAX_VALUE },
        devices = devices
    )
}

private fun JSONObject.toLaundryDeviceStatus(): LaundryDeviceStatus = LaundryDeviceStatus(
    areaId = optInt("device_area_id", 0),
    status = optString("device_status").ifBlank { optString("deviceStatus") }
)



