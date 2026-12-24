package com.jiansao.lite


import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * 直饮水页面。
 *
 * 列表沿用通用设备接口：
 * 1. DeviceApi/selectDeviceAreaList（device_type_key = "drinking"）获取饮水区域
 * 2. DeviceApi/selectDeviceList（device_type_key = "drinking"）获取区域下的饮水机
 * 扫码取水支持天吉饮水机码（http://qr.tianji-inc.com/...）和微信设备码，
 * 走 ScanResultActivity 的 drinking 流程。
 */
class DrinkingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppThemedPage { config ->
                DrinkingScreen(
                    onBack = { finish() },
                    uiConfig = config,
                )
            }
        }
    }

    companion object {
        fun intent(context: Context): Intent =
            Intent(context, DrinkingActivity::class.java)
    }
}

@Composable
private fun DrinkingScreen(
    onBack: () -> Unit,
    uiConfig: AppUiConfig,
) {
    val context = LocalContext.current
    val userApi = remember(context) { UserApi(context) }
    val uiMode = uiConfig.uiMode
    val colors = rememberAppColors(uiMode, uiConfig.cardAlpha)
    val scope = rememberCoroutineScope()

    var areas by remember { mutableStateOf<List<DrinkingArea>>(emptyList()) }
    var devices by remember { mutableStateOf<List<DrinkingDevice>>(emptyList()) }
    var selectedAreaId by remember { mutableIntStateOf(0) }
    var statusText by remember { mutableStateOf("正在获取饮水机…") }
    var isLoading by remember { mutableStateOf(false) }
    var canScan by remember { mutableStateOf(false) }

    val prefs = remember(context) {
        context.getSharedPreferences("jiansao_preferences", Context.MODE_PRIVATE)
    }
    var waterfallLayout by remember {
        mutableStateOf(prefs.getBoolean("drinking_waterfall_layout", false))
    }
    var menuOpen by remember { mutableStateOf(false) }
    var devicesByArea by remember { mutableStateOf<Map<Int, List<DrinkingDevice>>>(emptyMap()) }
    var allDevicesLoading by remember { mutableStateOf(false) }

    val scannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val qrValue = result.data
                ?.getStringExtra(ScannerActivity.EXTRA_QR_VALUE)
                .orEmpty()
            if (qrValue.isNotBlank()) {
                context.startActivity(ScanResultActivity.intent(context, qrValue))
            }
        }
    }
    val launchScanner: () -> Unit = {
        if (!userApi.hasToken()) {
            statusText = "请先登录后再扫码取水"
        } else {
            scannerLauncher.launch(ScannerActivity.intent(context))
        }
    }

    suspend fun loadAreaDevices(areaId: Int) {
        statusText = "正在获取饮水机…"
        val list = withContext(Dispatchers.IO) {
            loadDrinkingDevices(userApi, areaId)
        }
        devices = list
        val areaName = areas.firstOrNull { it.id == areaId }?.name.orEmpty()
        if (list.isEmpty()) {
            statusText = if (areaName.isBlank()) "暂无饮水机" else "$areaName 暂无饮水机"
        } else {
            val readyCount = list.count { it.status == "ready" }
            val runningCount = list.count { it.status == "running" }
            val counts = mutableListOf("共 ${list.size} 台", "空闲 $readyCount", "使用中 $runningCount")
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

            statusText = "正在获取饮水区域…"
            val loadedAreas = withContext(Dispatchers.IO) {
                loadDrinkingAreas(userApi, currentOrgAreaId)
            }
            areas = loadedAreas
            if (loadedAreas.isEmpty()) {
                devices = emptyList()
                statusText = "暂无饮水区域，可直接扫码取水"
                return
            }

            val targetAreaId = selectedAreaId
                .takeIf { id -> loadedAreas.any { it.id == id } }
                ?: defaultDeviceAreaId.takeIf { id -> loadedAreas.any { it.id == id } }
                ?: loadedAreas.first().id
            selectedAreaId = targetAreaId
            if (waterfallLayout) {
                devices = emptyList()
                statusText = "正在获取全部楼层的饮水机…"
            } else {
                loadAreaDevices(targetAreaId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            devices = emptyList()
            val message = e.message ?: "获取饮水机失败"
            if (isAuthErrorMessage(message)) {
                userApi.clearSession()
                areas = emptyList()
                statusText = "登录已失效，请返回重新登录"
            } else {
                statusText = "$message · 可直接扫码取水"
            }
        } finally {
            isLoading = false
            canScan = userApi.hasToken()
        }
    }

    suspend fun loadAllAreaDevices() {
        if (allDevicesLoading) return
        val targets = areas
        if (targets.isEmpty()) return
        allDevicesLoading = true
        try {
            val map = withContext(Dispatchers.IO) {
                val result = mutableMapOf<Int, List<DrinkingDevice>>()
                targets.forEach { area ->
                    result[area.id] = try {
                        loadDrinkingDevices(userApi, area.id)
                    } catch (e: Exception) {
                        emptyList()
                    }
                }
                result
            }
            devicesByArea = map
            val total = map.values.sumOf { it.size }
            val ready = map.values.sumOf { list -> list.count { it.status == "ready" } }
            val running = map.values.sumOf { list -> list.count { it.status == "running" } }
            statusText = listOf(
                "全部 ${targets.size} 个楼层",
                "共 $total 台",
                "空闲 $ready",
                "使用中 $running"
            ).joinToString(" · ")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            statusText = "${e.message ?: "获取饮水机失败"} · 可直接扫码取水"
        } finally {
            allDevicesLoading = false
        }
    }

    LaunchedEffect(Unit) {
        canScan = userApi.hasToken()
        loadAll()
    }

    LaunchedEffect(waterfallLayout, areas) {
        if (waterfallLayout && areas.isNotEmpty() && devicesByArea.isEmpty()) {
            loadAllAreaDevices()
        }
    }

    AppPageScaffold(
        uiConfig = uiConfig,
        title = "饮水",
        subtitle = statusText,
        onBack = onBack,
        onRefresh = { scope.launch { loadAll() } },
        refreshEnabled = !isLoading,
        onMenu = { menuOpen = true },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (areas.isNotEmpty() && !waterfallLayout) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(areas, key = { it.id }) { area ->
                        AppChoiceChip(
                            uiMode = uiMode,
                            colors = colors,
                            selected = area.id == selectedAreaId,
                            label = area.name,
                            supporting = null,
                            onClick = {
                                if (!isLoading && area.id != selectedAreaId) {
                                    selectedAreaId = area.id
                                    scope.launch { loadAreaDevices(area.id) }
                                }
                            }
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    waterfallLayout && areas.isNotEmpty() -> {
                        DrinkingWaterfallContent(
                            areas = areas,
                            devicesByArea = devicesByArea,
                            loading = allDevicesLoading,
                            uiMode = uiMode,
                            colors = colors,
                        )
                    }
                    !waterfallLayout && devices.isNotEmpty() -> {
                        LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp)
                    ) {
                        gridItems(devices, key = { it.id }) { device ->
                            DrinkingDeviceCard(
                                device = device,
                                uiMode = uiMode,
                                colors = colors,
                            )
                        }
                    }
                    }
                    else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AppText(
                            text = "扫描饮水机上的二维码",
                            uiMode = uiMode,
                            color = colors.onSurface,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(8.dp))
                        AppText(
                            text = "扫码后会自动识别饮水机、创建订单并下发取水指令，再按饮水机面板按键出水。",
                            uiMode = uiMode,
                            color = colors.onSurfaceVariant,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                AppActionButton(
                    text = "扫码取水",
                    uiMode = uiMode,
                    colors = colors,
                    filled = true,
                    enabled = canScan,
                    onClick = launchScanner,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (menuOpen) {
        val density = LocalDensity.current
        val menuTopPx = WindowInsets.statusBars.getTop(density) + with(density) { 52.dp.roundToPx() }
        val menuOffset = IntOffset(with(density) { 14.dp.roundToPx() }, menuTopPx)
        Popup(
            alignment = Alignment.TopEnd,
            offset = menuOffset,
            onDismissRequest = { menuOpen = false },
            properties = PopupProperties(focusable = true)
        ) {
            AppCard(
                uiMode = uiMode,
                colors = colors,
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(4.dp),
                modifier = Modifier.width(250.dp)
            ) {
                DrinkingLayoutOption(
                    uiMode = uiMode,
                    colors = colors,
                    title = "按楼层筛选",
                    subtitle = "顶部切换楼层，只看该楼层的饮水机",
                    selected = !waterfallLayout,
                    onClick = {
                        menuOpen = false
                        if (waterfallLayout) {
                            waterfallLayout = false
                            prefs.edit().putBoolean("drinking_waterfall_layout", false).apply()
                        }
                    }
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 2.dp)
                        .height(0.5.dp)
                        .background(colors.outline.copy(alpha = 0.25f))
                )
                DrinkingLayoutOption(
                    uiMode = uiMode,
                    colors = colors,
                    title = "瀑布流",
                    subtitle = "楼层依次往下排，饮水机跟在楼层下面",
                    selected = waterfallLayout,
                    onClick = {
                        menuOpen = false
                        if (!waterfallLayout) {
                            waterfallLayout = true
                            prefs.edit().putBoolean("drinking_waterfall_layout", true).apply()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun DrinkingLayoutOption(
    uiMode: Int,
    colors: AppColors,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = title,
                uiMode = uiMode,
                color = if (selected) colors.primary else colors.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(2.dp))
            AppText(
                text = subtitle,
                uiMode = uiMode,
                color = colors.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
        if (selected) {
            Image(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                colorFilter = ColorFilter.tint(colors.primary)
            )
        }
    }
}

@Composable
private fun DrinkingWaterfallContent(
    areas: List<DrinkingArea>,
    devicesByArea: Map<Int, List<DrinkingDevice>>,
    loading: Boolean,
    uiMode: Int,
    colors: AppColors,
) {
    if (loading && devicesByArea.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            AppText(
                text = "正在获取全部楼层的饮水机…",
                uiMode = uiMode,
                color = colors.onSurfaceVariant,
                fontSize = 13.sp
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
    ) {
        areas.forEach { area ->
            val list = devicesByArea[area.id].orEmpty()
            val readyCount = list.count { it.status == "ready" }
            item(key = "header_${area.id}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppText(
                        text = area.name,
                        uiMode = uiMode,
                        color = colors.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    AppText(
                        text = if (list.isEmpty()) "暂无饮水机" else "空闲 $readyCount · 共 ${list.size} 台",
                        uiMode = uiMode,
                        color = colors.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }
            if (list.isEmpty()) {
                item(key = "empty_${area.id}") {
                    AppText(
                        text = "该楼层暂时没有可用的饮水机",
                        uiMode = uiMode,
                        color = colors.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)
                    )
                }
            } else {
                list.chunked(2).forEachIndexed { rowIndex, rowDevices ->
                    item(key = "row_${area.id}_$rowIndex") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowDevices.forEach { device ->
                                Box(modifier = Modifier.weight(1f)) {
                                    DrinkingDeviceCard(
                                        device = device,
                                        uiMode = uiMode,
                                        colors = colors,
                                    )
                                }
                            }
                            if (rowDevices.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrinkingDeviceCard(
    device: DrinkingDevice,
    uiMode: Int,
    colors: AppColors,
) {
    val label = drinkingStatusLabel(device.status)
    val color = drinkingStatusColor(device.status, colors)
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
                    text = device.name.ifBlank { "饮水机${device.number}" },
                    uiMode = uiMode,
                    color = colors.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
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
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

private fun drinkingStatusLabel(status: String): String = when (status) {
    "ready" -> "空闲"
    "running" -> "使用中"
    "reserved" -> "已预约"
    "offline" -> "离线"
    else -> status.ifBlank { "未知" }
}

private fun drinkingStatusColor(status: String, colors: AppColors): Color = when (status) {
    "running" -> colors.error
    "reserved" -> colors.tertiary
    "offline" -> colors.onSurfaceVariant
    else -> colors.primary
}

private data class DrinkingArea(
    val id: Int,
    val name: String,
    val useNumber: Int,
    val allNumber: Int
)

private data class DrinkingDevice(
    val id: Int,
    val uuid: String,
    val name: String,
    val number: String,
    val status: String
)

private fun loadDrinkingAreas(userApi: UserApi, orgAreaId: Int): List<DrinkingArea> {
    val response = userApi.selectDeviceAreaList(orgAreaId, "drinking")
    val code = response.optInt("code", -1)
    if (code != 200) {
        throw UserApiException(response.optString("msg").ifBlank { "获取饮水区域失败（$code）" })
    }
    val decrypted = userApi.decryptResponseData(response.optString("data"))
    return sortDrinkingAreas(parseDrinkingAreas(decrypted))
}

private fun loadDrinkingDevices(userApi: UserApi, areaId: Int): List<DrinkingDevice> {
    val response = userApi.selectDeviceList(areaId, "drinking")
    val code = response.optInt("code", -1)
    if (code != 200) {
        throw UserApiException(response.optString("msg").ifBlank { "获取饮水机失败（$code）" })
    }
    val decrypted = userApi.decryptResponseData(response.optString("data"))
    return sortDrinkingDevices(parseDrinkingDevices(decrypted))
}

private fun sortDrinkingAreas(areas: List<DrinkingArea>): List<DrinkingArea> {
    return areas.sortedWith(
        compareBy<DrinkingArea> { it.sortKey().first }
            .thenBy { it.sortKey().second }
            .thenBy { it.id }
    )
}

private fun DrinkingArea.sortKey(): Pair<Int, Int> {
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

private fun sortDrinkingDevices(devices: List<DrinkingDevice>): List<DrinkingDevice> {
    return devices.sortedWith(
        compareBy<DrinkingDevice> { it.number.toIntOrNull() ?: Int.MAX_VALUE }
            .thenBy { it.id }
    )
}

private fun parseDrinkingAreas(decrypted: String): List<DrinkingArea> {
    return when (val value = parseJsonValue(decrypted)) {
        is JSONArray -> parseDrinkingAreaArray(value)
        is JSONObject -> {
            if (value.has("device_area_id") || value.has("device_area_name")) {
                listOfNotNull(value.toDrinkingArea())
            } else {
                val array = value.optJSONArray("content")
                    ?: value.optJSONArray("list")
                    ?: value.optJSONArray("deviceAreaList")
                    ?: value.optJSONArray("device_area_list")
                if (array != null) parseDrinkingAreaArray(array) else emptyList()
            }
        }
        else -> emptyList()
    }
}

private fun parseDrinkingAreaArray(array: JSONArray): List<DrinkingArea> {
    val result = mutableListOf<DrinkingArea>()
    for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i) ?: continue
        obj.toDrinkingArea()?.let { result += it }
    }
    return result
}

private fun JSONObject.toDrinkingArea(): DrinkingArea? {
    val id = optInt("device_area_id", 0)
    val name = optString("device_area_name")
    if (id <= 0 && name.isBlank()) return null
    return DrinkingArea(
        id = id,
        name = name.ifBlank { "饮水区域 $id" },
        useNumber = optInt("useNumber", 0),
        allNumber = optInt("allNumber", 0)
    )
}

private fun parseDrinkingDevices(decrypted: String): List<DrinkingDevice> {
    return when (val value = parseJsonValue(decrypted)) {
        is JSONArray -> parseDrinkingArray(value)
        is JSONObject -> parseDrinkingObject(value)
        else -> emptyList()
    }
}

private fun parseDrinkingArray(array: JSONArray): List<DrinkingDevice> {
    val result = mutableListOf<DrinkingDevice>()
    for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i) ?: continue
        when (obj.optString("type")) {
            "deviceState" -> result += drinkingDevicesFromContent(obj.opt("content"))
            else -> if (obj.has("deviceName") || obj.has("device_name") || obj.has("device_key")) {
                result += obj.toDrinkingDevice()
            }
        }
    }
    return result
}

private fun parseDrinkingObject(obj: JSONObject): List<DrinkingDevice> {
    return when (obj.optString("type")) {
        "deviceState" -> drinkingDevicesFromContent(obj.opt("content"))
        else -> when {
            obj.has("deviceState") -> drinkingDevicesFromContent(obj.opt("deviceState"))
            obj.has("content") -> drinkingDevicesFromContent(obj.opt("content"))
            obj.has("deviceName") || obj.has("device_name") || obj.has("device_key") -> listOf(obj.toDrinkingDevice())
            else -> emptyList()
        }
    }
}

private fun drinkingDevicesFromContent(content: Any?): List<DrinkingDevice> {
    val result = mutableListOf<DrinkingDevice>()
    when (content) {
        is JSONArray -> {
            for (i in 0 until content.length()) {
                val obj = content.optJSONObject(i) ?: continue
                result += obj.toDrinkingDevice()
            }
        }
        is JSONObject -> result += content.toDrinkingDevice()
    }
    return result
}

private fun JSONObject.toDrinkingDevice(): DrinkingDevice = DrinkingDevice(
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

