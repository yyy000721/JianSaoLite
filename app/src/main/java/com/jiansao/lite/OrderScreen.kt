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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text as MaterialText
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val ORDER_PAGE_SIZE = 20

private data class OrderItem(
    val itemId: Int,
    val orderSn: String,
    val deviceTypeKey: String,
    val deviceTypeName: String,
    val orderState: String,
    val stateText: String,
    val startTime: String,
    val startTimeText: String,
    val cashAmount: String,
    val shortLog: String
)

/** 列表 key：优先用 order_item_id，缺失时退回订单号+开始时间，避免翻页重复时 key 冲突。 */
private fun OrderItem.stableKey(): String =
    if (itemId > 0) "id_$itemId" else "sn_${orderSn}_${startTime}"

/**
 * 订单标签页：调用 Applet/getOrderList 获取当前账号的订单列表。
 */
@Composable
fun OrderScreen(
    userApi: UserApi,
    onAuthExpired: () -> Unit,
    uiMode: Int = 0
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var orders by remember { mutableStateOf<List<OrderItem>>(emptyList()) }
    var statusText by remember { mutableStateOf("正在获取订单…") }
    var isLoading by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var currentPage by remember { androidx.compose.runtime.mutableIntStateOf(1) }
    var hasMore by remember { mutableStateOf(false) }
    var autoLoadPaused by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val cardAlpha = context.appPreferences()
        .getFloat(AppThemePrefs.CARD_ALPHA, 0.78f)
        .coerceIn(0.3f, 1f)

    suspend fun loadOrders(page: Int = 1, append: Boolean = false) {
        if (isLoading) return
        isLoading = true
        if (!append) isRefreshing = true
        if (!append) autoLoadPaused = false
        try {
            if (!userApi.hasToken()) {
                statusText = "请先登录"
                return
            }
            var uid = userApi.savedUserId()
            var mobile = userApi.savedMobile()
            if (uid <= 0 || mobile.isBlank()) {
                val info = withContext(Dispatchers.IO) { userApi.fetchUserInfo() }
                if (uid <= 0) uid = info.optInt("id", 0)
                if (mobile.isBlank()) mobile = info.optString("mobile")
            }
            if (uid <= 0 || mobile.isBlank()) {
                statusText = "未获取到账号信息，请重新登录"
                return
            }
            statusText = if (append) "正在加载更多订单…" else "正在获取订单…"
            val response = withContext(Dispatchers.IO) {
                userApi.getOrderList(uid, mobile, page, ORDER_PAGE_SIZE)
            }
            val code = response.optInt("code", -1)
            if (code != 200) {
                val message = response.optString("msg").ifBlank { "获取订单失败（$code）" }
                if (isAuthErrorMessage(message)) {
                    userApi.clearSession()
                    onAuthExpired()
                    return
                }
                statusText = message
                autoLoadPaused = true
                return
            }
            val decrypted = userApi.decryptResponseData(response.optString("data"))
            val list = parseOrderList(decrypted)
            orders = (if (append) orders + list else list)
                .distinctBy { it.stableKey() }
            currentPage = page
            hasMore = list.size >= ORDER_PAGE_SIZE
            statusText = if (orders.isEmpty()) "暂无订单" else "共 ${orders.size} 条订单"
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            statusText = e.message ?: "获取订单失败"
            autoLoadPaused = true
        } finally {
            isLoading = false
            if (!append) isRefreshing = false
        }
    }

    LaunchedEffect(Unit) {
        loadOrders()
    }

    // 滑到接近底部时自动翻页，不再需要点“加载更多”。
    // 注意：这里用 snapshotFlow 在固定协程里收集，不能把 LaunchedEffect 的 key 绑在
    // “是否该加载”的派生状态上——否则加载一开始状态翻转，协程会被取消，请求永远发不出去。
    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            hasMore &&
                !autoLoadPaused &&
                info.totalItemsCount > 0 &&
                lastVisible >= info.totalItemsCount - 4
        }
            .distinctUntilChanged()
            .collect { nearEnd ->
                if (nearEnd) {
                    loadOrders(currentPage + 1, append = true)
                }
            }
    }

    val refreshAction: () -> Unit = {
        if (!isLoading) {
            scope.launch {
                loadOrders(1)
                try {
                    listState.scrollToItem(0)
                } catch (_: Exception) {
                    // 列表为空时忽略
                }
            }
        }
    }

    if (uiMode == 1) {
        MaterialOrderContent(
            orders = orders,
            statusText = statusText,
            isLoading = isLoading,
            isRefreshing = isRefreshing,
            autoLoadPaused = autoLoadPaused,
            hasMore = hasMore,
            listState = listState,
            onRefresh = refreshAction,
        )
        return
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = refreshAction,
        modifier = Modifier.fillMaxSize(),
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "订单",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "我的使用记录",
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceSecondary
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = statusText,
            fontSize = 13.sp,
            color = MiuixTheme.colorScheme.onSurfaceSecondary
        )
        Spacer(Modifier.height(6.dp))

        if (orders.isEmpty() && !isLoading) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "暂无订单",
                    fontSize = 15.sp,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 6.dp, bottom = 100.dp)
            ) {
                items(orders, key = { it.stableKey() }) { order ->
                    OrderCard(order, cardAlpha)
                }
                if (orders.isNotEmpty()) {
                    item(key = "load_more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    isLoading -> "正在加载更多…"
                                    autoLoadPaused -> "加载失败，下拉刷新重试"
                                    hasMore -> "继续上滑自动加载"
                                    else -> "没有更多订单了"
                                },
                                fontSize = 13.sp,
                                color = MiuixTheme.colorScheme.onSurfaceSecondary
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun OrderCard(order: OrderItem, cardAlpha: Float) {
    val stateColor = when (order.stateText) {
        "使用中" -> MiuixTheme.colorScheme.error
        "已完成" -> MiuixTheme.colorScheme.onSurfaceSecondary
        else -> MiuixTheme.colorScheme.primary
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MiuixTheme.colorScheme.secondaryContainer.copy(alpha = cardAlpha))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = order.deviceTypeName.ifBlank { order.deviceTypeKey.ifBlank { "设备" } },
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.padding(start = 8.dp))
            Text(
                text = order.stateText.ifBlank { order.orderState },
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = stateColor
            )
        }
        Text(
            text = order.startTimeText.ifBlank { order.startTime },
            fontSize = 13.sp,
            color = MiuixTheme.colorScheme.onSurfaceSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "订单号 ${order.orderSn}",
                fontSize = 11.sp,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (order.cashAmount.isNotBlank()) {
                Spacer(Modifier.padding(start = 8.dp))
                Text(
                    text = "¥${order.cashAmount}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.primary
                )
            }
        }
        if (order.shortLog.isNotBlank()) {
            Text(
                text = order.shortLog,
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun parseOrderList(decrypted: String): List<OrderItem> {
    val array: JSONArray = when (val value = parseJsonValue(decrypted)) {
        is JSONArray -> value
        is JSONObject -> value.optJSONArray("list")
            ?: value.optJSONArray("data")
            ?: value.optJSONArray("orders")
            ?: JSONArray()
        else -> JSONArray()
    }
    val result = mutableListOf<OrderItem>()
    for (i in 0 until array.length()) {
        val item = array.optJSONObject(i) ?: continue
        result += item.toOrderItem()
    }
    return result
}

private fun JSONObject.toOrderItem(): OrderItem = OrderItem(
    itemId = optInt("order_item_id", optInt("orderItemId", 0)),
    orderSn = optString("order_sn").ifBlank { optString("orderSn") },
    deviceTypeKey = optString("device_type_key").ifBlank { optString("deviceTypeKey") },
    deviceTypeName = optString("device_type_name").ifBlank { optString("deviceTypeName") },
    orderState = optString("order_state").ifBlank { optString("orderState") },
    stateText = optString("state_text").ifBlank { optString("stateText") },
    startTime = optString("start_time").ifBlank { optString("startTime") },
    startTimeText = optString("start_time_text").ifBlank { optString("startTimeText") },
    cashAmount = optString("cash_amount").ifBlank { optString("cashAmount") },
    shortLog = optString("short_log").ifBlank { optString("shortLog") }
)


@Composable
private fun MaterialOrderContent(
    orders: List<OrderItem>,
    statusText: String,
    isLoading: Boolean,
    isRefreshing: Boolean,
    autoLoadPaused: Boolean,
    hasMore: Boolean,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onRefresh: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Header: 24dp padding, 32sp title, count row.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MaterialText(
                text = "订单",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MaterialText(
                    text = "我的使用记录",
                    fontSize = 14.sp,
                    color = scheme.onSurface,
                )
                MaterialText(
                    text = statusText,
                    fontSize = 14.sp,
                    color = scheme.onSurfaceVariant,
                )
            }
        }

        if (orders.isEmpty() && !isLoading) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                MaterialText(
                    text = "暂无订单",
                    fontSize = 15.sp,
                    color = scheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 120.dp)
            ) {
                items(orders, key = { it.stableKey() }) { order ->
                    MaterialOrderCard(order)
                }
                if (orders.isNotEmpty()) {
                    item(key = "load_more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            MaterialText(
                                text = when {
                                    isLoading -> "正在加载更多…"
                                    autoLoadPaused -> "加载失败，下拉刷新重试"
                                    hasMore -> "继续上滑自动加载"
                                    else -> "没有更多订单了"
                                },
                                fontSize = 13.sp,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun MaterialOrderCard(order: OrderItem) {
    val scheme = MaterialTheme.colorScheme
    val stateColor = when (order.stateText) {
        "使用中" -> scheme.error
        "已完成" -> scheme.onSurfaceVariant
        else -> scheme.primary
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(scheme.surfaceContainer.copy(alpha = customBackgroundSurfaceAlpha()))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MaterialText(
                text = order.deviceTypeName.ifBlank { order.deviceTypeKey.ifBlank { "设备" } },
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.padding(start = 8.dp))
            MaterialText(
                text = order.stateText.ifBlank { order.orderState },
                fontSize = 14.sp,
                color = stateColor
            )
        }
        MaterialText(
            text = order.startTimeText.ifBlank { order.startTime },
            fontSize = 13.sp,
            color = scheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MaterialText(
                text = "订单号 ${order.orderSn}",
                fontSize = 13.sp,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (order.cashAmount.isNotBlank()) {
                Spacer(Modifier.padding(start = 8.dp))
                MaterialText(
                    text = "¥${order.cashAmount}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
            }
        }
        if (order.shortLog.isNotBlank()) {
            MaterialText(
                text = order.shortLog,
                fontSize = 13.sp,
                color = scheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
