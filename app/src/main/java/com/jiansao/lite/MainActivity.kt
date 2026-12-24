package com.jiansao.lite

import android.app.Activity
import android.widget.Toast
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button as MaterialButton
import androidx.compose.material3.ButtonDefaults as MaterialButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold as MaterialScaffold
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponentColors
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // 启动遮罩：Android 12+ 使用系统 SplashScreen，低版本由兼容库绘制；
        // 遮罩退出时整体淡出并轻微缩小，平滑过渡到主界面。
        val splashScreen = installSplashScreen()
        splashScreen.setOnExitAnimationListener { splashView ->
            splashView.view.animate()
                .alpha(0f)
                .scaleX(0.92f)
                .scaleY(0.92f)
                .setDuration(350L)
                .withEndAction { splashView.remove() }
                .start()
        }
        super.onCreate(savedInstanceState)
        setContent {
            JianSaoApp()
        }
    }


}

internal enum class AppTab {
    Home,
    Orders,
    Profile
}

private val AppTabs = AppTab.entries

private val AppTab.label: String
    get() = when (this) {
        AppTab.Home -> "首页"
        AppTab.Orders -> "订单"
        AppTab.Profile -> "个人页"
    }

private val AppTab.icon: ImageVector
    get() = when (this) {
        AppTab.Home -> HomeNavigationIcon
        AppTab.Orders -> OrderNavigationIcon
        AppTab.Profile -> ProfileNavigationIcon
    }

internal val AppTab.iconKey: String
    get() = when (this) {
        AppTab.Home -> "home"
        AppTab.Orders -> "orders"
        AppTab.Profile -> "profile"
    }

/** Bottom bar icons per the design export: home / receipt_long / person. */
internal val AppTab.materialIcon: ImageVector
    get() = when (this) {
        AppTab.Home -> DesignHomeNavIcon
        AppTab.Orders -> DesignReceiptNavIcon
        AppTab.Profile -> DesignPersonNavIcon
    }

/** 底栏默认图标：设计稿 home 填充版。 */
internal val HomeNavigationIcon: ImageVector get() = DesignHomeNavIcon

/** 底栏默认图标：设计稿 receipt_long 填充版。 */
internal val OrderNavigationIcon: ImageVector get() = DesignReceiptNavIcon

/** 底栏默认图标：设计稿 person 填充版。 */
internal val ProfileNavigationIcon: ImageVector get() = DesignPersonNavIcon

@Composable
private fun JianSaoApp() {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("jiansao_preferences", android.content.Context.MODE_PRIVATE)
    }
    val userApi = remember(context) { UserApi(context) }
    var themeMode by remember { mutableIntStateOf(context.savedThemeMode()) }
    var uiMode by remember { mutableIntStateOf(context.savedUiMode()) }
    var monetEnabled by remember {
        mutableStateOf(preferences.getBoolean(AppThemePrefs.MONET, false))
    }
    var cardAlpha by remember { androidx.compose.runtime.mutableFloatStateOf(preferences.getFloat(AppThemePrefs.CARD_ALPHA, 0.78f)) }
    var overlay by remember { androidx.compose.runtime.mutableFloatStateOf(preferences.getFloat(AppThemePrefs.OVERLAY, 0.12f)) }
    var backdrop by remember { mutableIntStateOf(preferences.getInt("app_backdrop", 0).coerceIn(0, 3)) }
    var enableBlur by remember { mutableStateOf(context.savedEnableBlur()) }
    var floatingBar by remember { mutableStateOf(context.savedFloatingBottomBar()) }
    var customBgPath by remember { mutableStateOf(context.savedCustomBackgroundPath()) }
    var customBgBlur by remember { mutableIntStateOf(context.savedBackgroundBlurPercent()) }
    var customBgScrim by remember { mutableIntStateOf(context.savedBackgroundScrimPercent()) }
    var tabIcons by remember {
        mutableStateOf(AppTab.entries.associateWith { (context.savedBottomBarIconPath(it.iconKey) ?: "") })
    }
    val darkMode = when (themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val appBackground = appBackgroundColor(backdrop, darkMode)
    val themeController = remember(themeMode, monetEnabled) {
        themeControllerFor(themeMode, monetEnabled)
    }

    var isLoggedIn by remember { mutableStateOf(userApi.hasToken()) }
    var isLoginVisible by rememberSaveable { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.Home) }
    var profileName by rememberSaveable { mutableStateOf(userApi.savedNickname()) }
    var walletBalance by rememberSaveable { mutableStateOf(userApi.savedWalletBalance()) }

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
        scannerLauncher.launch(ScannerActivity.intent(context))
    }

    val logout: () -> Unit = {
        userApi.clearSession()
        isLoggedIn = false
        isLoginVisible = false
        selectedTab = AppTab.Profile
        profileName = ""
        walletBalance = ""
    }

    // 返回两次退出：主界面第一次返回提示"再按一次退出"，2 秒内再按一次退出应用；
    // 登录浮层打开时第一次返回先关闭浮层。
    var lastBackAt by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    // 启动提醒弹窗的前台恢复计数：冷启动与每次回到前台各触发一次每日检查。
    var updateResumeCount by remember { mutableIntStateOf(0) }
    BackHandler(enabled = isLoginVisible) {
        isLoginVisible = false
    }
    BackHandler(enabled = !isLoginVisible) {
        val now = System.currentTimeMillis()
        if (now - lastBackAt < 2000L) {
            (context as? Activity)?.finishAffinity()
        } else {
            lastBackAt = now
            Toast.makeText(context, "再按一次退出", Toast.LENGTH_SHORT).show()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                updateResumeCount++
                val hasToken = userApi.hasToken()
                if (isLoggedIn != hasToken) {
                    isLoggedIn = hasToken
                    if (!hasToken) {
                        profileName = ""
                        walletBalance = ""
                        selectedTab = AppTab.Profile
                        isLoginVisible = true
                    }
                }
                monetEnabled = preferences.getBoolean(AppThemePrefs.MONET, false)
                themeMode = context.savedThemeMode()
                uiMode = context.savedUiMode()
                cardAlpha = preferences.getFloat(AppThemePrefs.CARD_ALPHA, 0.78f)
                overlay = preferences.getFloat(AppThemePrefs.OVERLAY, 0.12f)
                backdrop = preferences.getInt("app_backdrop", 0).coerceIn(0, 3)
                enableBlur = context.savedEnableBlur()
                floatingBar = context.savedFloatingBottomBar()
                customBgPath = context.savedCustomBackgroundPath()
                customBgBlur = context.savedBackgroundBlurPercent()
                customBgScrim = context.savedBackgroundScrimPercent()
                tabIcons =
                    AppTab.entries.associateWith { (context.savedBottomBarIconPath(it.iconKey) ?: "") }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // 启动提醒弹窗：每日自动检查一次，发现新版本弹窗提醒（照搬 NexioSchedule UpdateDialog）。
    UpdateDialog(
        resumeCount = updateResumeCount,
        onGoToUpdate = { context.startActivity(UpdateActivity.intent(context)) },
    )

    LaunchedEffect(Unit) {
        if (userApi.hasToken()) {
            try {
                val userInfo = withContext(Dispatchers.IO) {
                    userApi.fetchUserInfo()
                }
                profileName = userInfo.optString("user_nickname").ifBlank { profileName }
                walletBalance = userInfo.optJSONObject("wallet")?.optString("balance")
                    ?.takeIf { it.isNotBlank() } ?: walletBalance
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isAuthErrorMessage(e.message)) {
                    userApi.clearSession()
                    isLoggedIn = false
                    profileName = ""
                    walletBalance = ""
                    selectedTab = AppTab.Profile
                    isLoginVisible = true
                }
            }
        }
    }

    val backdropLayer = rememberLayerBackdrop()
    val isMaterial = uiMode == 1
    val applyLoginResult: (JSONObject, String) -> Unit = { userInfo, fallbackMobile ->
        profileName = userInfo.optString("user_nickname").ifBlank { fallbackMobile }
        walletBalance = userInfo.optJSONObject("wallet")
            ?.optString("balance")
            ?.takeIf { it.isNotBlank() }
            ?: walletBalance
        isLoggedIn = true
        isLoginVisible = false
    }
    val loginAction: suspend (String, String) -> Unit = { mobile, password ->
        val userInfo = withContext(Dispatchers.IO) {
            userApi.login(mobile, password)
        }
        applyLoginResult(userInfo, mobile)
    }
    val loginByCodeAction: suspend (String, String) -> Unit = { mobile, code ->
        val userInfo = withContext(Dispatchers.IO) {
            userApi.loginByCode(mobile, code)
        }
        applyLoginResult(userInfo, mobile)
    }
    val sendCodeAction: suspend (String, String) -> Unit = { mobile, type ->
        withContext(Dispatchers.IO) {
            userApi.sendSmsCode(mobile, type)
        }
    }
    val registerAction: suspend (String, String, String, String) -> Unit =
        { mobile, password, code, inviteCode ->
            val userInfo = withContext(Dispatchers.IO) {
                userApi.register(mobile, password, code, inviteCode)
            }
            applyLoginResult(userInfo, mobile)
        }
    val forgotPasswordAction: suspend (String, String, String) -> Unit =
        { mobile, password, code ->
            withContext(Dispatchers.IO) {
                userApi.forgetUserPassword(mobile, password, code)
            }
        }

    MiuixTheme(controller = themeController) {
        AppMaterialTheme(dark = darkMode, monetEnabled = monetEnabled) {
            val materialScheme = MaterialTheme.colorScheme
            // 自定义背景生效时页面底色带透明度，让背景图透出来（与 SukiSU 行为一致）。
            val customBgActive = customBgPath != null
            val bgPageAlpha = if (customBgActive) cardAlpha.coerceIn(0.3f, 1f) else 1f
            val rootPageColor = (if (isMaterial) materialScheme.surface else appBackground)
                .copy(alpha = bgPageAlpha)
            Box(modifier = Modifier.fillMaxSize()) {
                CustomBackgroundLayer(
                    path = customBgPath,
                    blurPercent = customBgBlur,
                    scrimPercent = customBgScrim,
                )
                // 页面内容录制到 backdrop 层，不包含玻璃导航栏
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(backdropLayer)
                        .background(rootPageColor)
                ) {
                    if (!isMaterial && overlay > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = overlay.coerceIn(0f, 1f) * 0.3f))
                        )
                    }
                    val pageContent: @Composable (PaddingValues) -> Unit = { contentPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(contentPadding)
                        ) {
                            when (selectedTab) {
                                AppTab.Home -> if (isMaterial) {
                                    MaterialHomeScreen(
                                        onOpenBath = {
                                            context.startActivity(BathActivity.intent(context))
                                        },
                                        onOpenLaundry = {
                                            context.startActivity(LaundryActivity.intent(context))
                                        },
                                        onOpenDrinking = {
                                            context.startActivity(DrinkingActivity.intent(context))
                                        },
                                        onOpenBlower = launchScanner,
                                        onStartScan = launchScanner
                                    )
                                } else {
                                    HomeScreen(
                                        cardAlpha = cardAlpha,
                                        onOpenBath = {
                                            context.startActivity(BathActivity.intent(context))
                                        },
                                        onOpenLaundry = {
                                            context.startActivity(LaundryActivity.intent(context))
                                        },
                                        onOpenDrinking = {
                                            context.startActivity(DrinkingActivity.intent(context))
                                        },
                                        onOpenBlower = launchScanner,
                                        onStartScan = launchScanner
                                    )
                                }

                                AppTab.Orders -> OrderScreen(
                                    userApi = userApi,
                                    onAuthExpired = logout,
                                    uiMode = uiMode
                                )

                                AppTab.Profile -> when {
                                    isLoggedIn -> if (isMaterial) {
                                        MaterialProfileScreen(
                                            userName = profileName,
                                            walletBalance = walletBalance,
                                            onThemeSettings = {
                                                context.startActivity(SettingsActivity.intent(context))
                                            },
                                            onOpenOrders = { selectedTab = AppTab.Orders },
                                            onLogout = logout
                                        )
                                    } else {
                                        ProfileScreen(
                                            userName = profileName,
                                            walletBalance = walletBalance,
                                            onThemeSettings = {
                                                context.startActivity(SettingsActivity.intent(context))
                                            },
                                            onOpenOrders = { selectedTab = AppTab.Orders },
                                            onLogout = logout
                                        )
                                    }

                                    isLoginVisible -> if (isMaterial) {
                                        MaterialLoginScreen(
                                            onLogin = loginAction,
                                            onLoginByCode = loginByCodeAction,
                                            onSendCode = sendCodeAction,
                                            onRegister = registerAction,
                                            onForgotPassword = forgotPasswordAction,
                                            onBack = { isLoginVisible = false }
                                        )
                                    } else {
                                        LoginScreen(
                                            onLogin = loginAction,
                                            onLoginByCode = loginByCodeAction,
                                            onSendCode = sendCodeAction,
                                            onRegister = registerAction,
                                            onForgotPassword = forgotPasswordAction,
                                            onBack = { isLoginVisible = false }
                                        )
                                    }

                                    else -> if (isMaterial) {
                                        MaterialGuestProfileScreen(
                                            onThemeSettings = {
                                                context.startActivity(SettingsActivity.intent(context))
                                            },
                                            onLogin = { isLoginVisible = true }
                                        )
                                    } else {
                                        GuestProfileScreen(
                                            onThemeSettings = {
                                                context.startActivity(SettingsActivity.intent(context))
                                            },
                                            onLogin = { isLoginVisible = true }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (isMaterial) {
                        MaterialScaffold(
                            containerColor = Color.Transparent,
                            content = pageContent,
                        )
                    } else {
                        Scaffold(
                            containerColor = Color.Transparent,
                            content = pageContent,
                        )
                    }
                }

                // 底部导航栏：Miuix / Material 两套外观共用同一个 backdrop 采样层
                val tabs = AppTabs
                val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
                val tabIconPaths = tabIcons
                val materialBarItems = remember(tabIconPaths) {
                    tabs.map { tab ->
                        MaterialBarItem(
                            label = tab.label,
                            icon = tab.materialIcon,
                            iconPath = tabIconPaths[tab].orEmpty(),
                        )
                    }
                }
                val dockItems = remember(tabIconPaths) {
                    tabs.map { tab ->
                        GlassDockItem(
                            icon = tab.icon,
                            iconPath = tabIconPaths[tab].orEmpty(),
                            label = tab.label,
                            contentDescription = tab.label,
                            badge = null,
                        )
                    }
                }

                if (uiMode == 1) {
                    MaterialBottomBar(
                        items = materialBarItems,
                        selectedIndex = selectedIndex,
                        onSelect = { index -> selectedTab = tabs[index] },
                        floating = floatingBar && enableBlur,
                        backdrop = backdropLayer,
                        enableProgressiveBlur = enableBlur,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                    )
                } else if (floatingBar) {
                    val bottomPadding = WindowInsets.navigationBars.asPaddingValues()
                        .calculateBottomPadding()
                        .let { inset -> if (inset != 0.dp) 8.dp + inset else 28.dp }
                    FloatingBottomBar(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(start = 28.dp, end = 28.dp, bottom = bottomPadding)
                            .pointerInput(Unit) { detectTapGestures { } },
                        selectedIndex = selectedIndex,
                        onSelected = { index -> selectedTab = tabs[index] },
                        backdrop = backdropLayer,
                        tabsCount = tabs.size,
                        isBlurEnabled = isRuntimeShaderSupported(),
                    ) { activateTab ->
                        tabs.forEachIndexed { index, tab ->
                            FloatingBottomBarItem(
                                selected = selectedIndex == index,
                                onClick = { activateTab(index) },
                                modifier = Modifier.defaultMinSize(minWidth = 76.dp)
                            ) {
                                val iconPath = tabIconPaths[tab].orEmpty()
                                BottomBarIconContent(
                                    icon = tab.icon,
                                    iconPath = iconPath,
                                    contentDescription = tab.label,
                                    tint = LocalContentColor.current,
                                )
                                Text(
                                    text = tab.label,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Visible
                                )
                            }
                        }
                    }
                } else {
                    val glassBackdrop = backdropLayer.takeIf { enableBlur && isRuntimeShaderSupported() }
                    GlassDockMiuix(
                        items = dockItems,
                        selectedIndex = selectedIndex,
                        onSelect = { index -> selectedTab = tabs[index] },
                        backdrop = glassBackdrop,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 24.dp)
                            .widthIn(max = 400.dp)
                            .pointerInput(Unit) { detectTapGestures { } },
                    )
                }
            }
        }
    }
}


@Composable
private fun HomeScreen(
    cardAlpha: Float,
    onOpenBath: () -> Unit,
    onOpenLaundry: () -> Unit,
    onOpenDrinking: () -> Unit,
    onOpenBlower: () -> Unit,
    onStartScan: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(28.dp))
        Text(
            text = "简扫",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "选择服务，或直接扫码使用",
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurfaceSecondary
        )
        Spacer(Modifier.height(28.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ServiceControl(
                    modifier = Modifier.fillMaxWidth(),
                    title = "洗浴",
                    icon = ShowerIcon,
                    cardAlpha = cardAlpha,
                    onClick = onOpenBath
                )
                ServiceControl(
                    modifier = Modifier.fillMaxWidth(),
                    title = "饮水",
                    icon = DrinkingIcon,
                    cardAlpha = cardAlpha,
                    onClick = onOpenDrinking
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ServiceControl(
                    modifier = Modifier.fillMaxWidth(),
                    title = "洗衣",
                    icon = LaundryIcon,
                    cardAlpha = cardAlpha,
                    onClick = onOpenLaundry
                )
                ServiceControl(
                    modifier = Modifier.fillMaxWidth(),
                    title = "吹风",
                    icon = BlowerIcon,
                    cardAlpha = cardAlpha,
                    onClick = onOpenBlower
                )
            }
        }

        Spacer(Modifier.weight(1f))

        ScanControl(onClick = onStartScan)

        Spacer(Modifier.height(100.dp))
    }
}

@Composable
private fun ServiceControl(
    modifier: Modifier,
    title: String,
    icon: ImageVector,
    cardAlpha: Float,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .height(132.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(MiuixTheme.colorScheme.secondaryContainer.copy(alpha = cardAlpha))
            .clickable(onClick = onClick)
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Image(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(40.dp),
            colorFilter = ColorFilter.tint(MiuixTheme.colorScheme.primary)
        )
        Text(
            text = title,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onSecondaryContainer
        )
    }
}

@Composable
private fun ScanControl(onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(MiuixTheme.colorScheme.primary)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Image(
                imageVector = ScanIcon,
                contentDescription = "扫码",
                modifier = Modifier.size(44.dp),
                colorFilter = ColorFilter.tint(MiuixTheme.colorScheme.onPrimary)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "扫码",
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun GuestProfileScreen(
    onThemeSettings: () -> Unit,
    onLogin: () -> Unit
) {
    var showAbout by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(20.dp))
        MiuixUserCard(name = "访客", subtitle = "登录后同步账户与余额")
        SmallTitle(text = "账户")
        Card(modifier = Modifier.fillMaxWidth()) {
            ArrowPreference(
                title = "登录 / 注册",
                summary = "登录后可使用洗浴、洗衣、饮水与吹风",
                onClick = onLogin,
            )
        }
        SmallTitle(text = "设置")
        Card(modifier = Modifier.fillMaxWidth()) {
            ArrowPreference(
                title = "主题设置",
                summary = "外观模式、背景图片、底部导航栏",
                onClick = onThemeSettings,
            )
        }
        SmallTitle(text = "其他")
        Card(modifier = Modifier.fillMaxWidth()) {
            ArrowPreference(
                title = "关于简扫",
                summary = "版本 0.1.2",
                onClick = { showAbout = true },
            )
        }
        Spacer(Modifier.height(24.dp))
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "简扫 · 让校园生活更简单",
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
        }
        Spacer(Modifier.height(88.dp))
    }

    if (showAbout) {
        MiuixAboutDialog(onDismiss = { showAbout = false })
    }
}

@Composable
private fun ProfileScreen(
    userName: String,
    walletBalance: String,
    onThemeSettings: () -> Unit,
    onOpenOrders: () -> Unit,
    onLogout: () -> Unit
) {
    var showAbout by remember { mutableStateOf(false) }
    var showLogout by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(20.dp))
        MiuixUserCard(name = userName.ifBlank { "简扫用户" }, subtitle = "简扫用户")
        SmallTitle(text = "账户")
        Card(modifier = Modifier.fillMaxWidth()) {
            ArrowPreference(
                title = "账户余额",
                summary = if (walletBalance.isBlank()) "同步中…" else "$walletBalance 元",
            )
            HorizontalDivider()
            ArrowPreference(
                title = "我的订单",
                summary = "查看消费记录",
                onClick = onOpenOrders,
            )
        }
        SmallTitle(text = "设置")
        Card(modifier = Modifier.fillMaxWidth()) {
            ArrowPreference(
                title = "主题设置",
                summary = "外观模式、背景图片、底部导航栏",
                onClick = onThemeSettings,
            )
        }
        SmallTitle(text = "其他")
        Card(modifier = Modifier.fillMaxWidth()) {
            ArrowPreference(
                title = "关于简扫",
                summary = "版本 0.1.2",
                onClick = { showAbout = true },
            )
            HorizontalDivider()
            ArrowPreference(
                title = "退出登录",
                titleColor = BasicComponentColors(
                    color = Color(0xFFE5484D),
                    disabledColor = Color(0xFFE5484D)
                ),
                onClick = { showLogout = true },
            )
        }
        Spacer(Modifier.height(96.dp))
    }

    if (showAbout) {
        MiuixAboutDialog(onDismiss = { showAbout = false })
    }
    if (showLogout) {
        MiuixLogoutDialog(
            onConfirm = {
                showLogout = false
                onLogout()
            },
            onDismiss = { showLogout = false },
        )
    }
}

/** Miuix 个人页用户卡：头像 + 昵称 + 副标题。 */
@Composable
private fun MiuixUserCard(name: String, subtitle: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        insideMargin = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(MiuixTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = name.firstOrNull()?.toString() ?: "简",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onPrimary
                )
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    name,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    subtitle,
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary
                )
            }
        }
    }
}

/** Miuix 个人页"关于简扫"弹窗。 */
@Composable
private fun MiuixAboutDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            cornerRadius = 24.dp,
            insideMargin = PaddingValues(horizontal = 24.dp, vertical = 22.dp),
        ) {
            Text(
                "关于简扫",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "简扫 Lite · 版本 0.1.2\n校园洗浴、洗衣、饮水与吹风服务",
                fontSize = 14.sp,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Text(
                    "知道了",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** Miuix 个人页退出登录确认弹窗。 */
@Composable
private fun MiuixLogoutDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            cornerRadius = 24.dp,
            insideMargin = PaddingValues(horizontal = 24.dp, vertical = 22.dp),
        ) {
            Text(
                "退出登录",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "确定要退出当前账号吗？",
                fontSize = 14.sp,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "取消",
                    fontSize = 14.sp,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "退出",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE5484D),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onConfirm)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** 短信验证码 60 秒倒计时状态。 */
private class SmsCountdownState(
    val seconds: Int,
    val start: () -> Unit,
)

@Composable
private fun rememberSmsCountdown(): SmsCountdownState {
    var seconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(seconds) {
        while (seconds > 0) {
            delay(1000)
            seconds -= 1
        }
    }
    return SmsCountdownState(seconds) { seconds = 60 }
}

@Composable
private fun LoginScreen(
    onLogin: suspend (String, String) -> Unit,
    onLoginByCode: suspend (String, String) -> Unit,
    onSendCode: suspend (String, String) -> Unit,
    onRegister: suspend (String, String, String, String) -> Unit,
    onForgotPassword: suspend (String, String, String) -> Unit,
    onBack: () -> Unit
) {
    var panel by rememberSaveable { mutableStateOf("login") }
    var prefillMobile by rememberSaveable { mutableStateOf("") }

    if (panel == "register") {
        MiuxSmsFormScreen(
            title = "注册账号",
            subtitle = "使用手机号验证码注册",
            submitLabel = "注册并登录",
            showInviteCode = true,
            prefillMobile = prefillMobile,
            codeType = "register",
            onSendCode = onSendCode,
            onSubmit = onRegister,
            onBack = { panel = "login" }
        )
        return
    }
    if (panel == "forgot") {
        MiuxSmsFormScreen(
            title = "忘记密码",
            subtitle = "通过短信验证码重置密码",
            submitLabel = "重置密码",
            showInviteCode = false,
            prefillMobile = prefillMobile,
            codeType = "forgetUserPassword",
            onSendCode = onSendCode,
            onSubmit = { mobile, password, code, _ ->
                onForgotPassword(mobile, password, code)
            },
            onBack = { panel = "login" },
            successMessage = "密码已重置，请使用新密码登录"
        )
        return
    }

    val accountState = rememberTextFieldState()
    val passwordState = remember { TextFieldState() }
    val codeState = remember { TextFieldState() }
    val scope = rememberCoroutineScope()
    var loginMode by rememberSaveable { mutableIntStateOf(0) }
    var errorMessage by rememberSaveable { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var sendingCode by remember { mutableStateOf(false) }
    val countdown = rememberSmsCountdown()

    val startCountdown: () -> Unit = {
        val mobile = accountState.text.toString().trim()
        if (mobile.length != 11) {
            errorMessage = "请输入正确的手机号"
        } else if (!sendingCode && countdown.seconds == 0) {
            errorMessage = ""
            sendingCode = true
            scope.launch {
                try {
                    onSendCode(mobile, "login")
                    countdown.start()
                } catch (exception: CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    errorMessage = exception.message ?: "验证码发送失败"
                } finally {
                    sendingCode = false
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Button(onClick = onBack) {
            Text("返回个人页")
        }
        Spacer(Modifier.height(24.dp))
        Text("登录简扫")
        Spacer(Modifier.height(8.dp))
        Text(
            "登录后查看账户资料和余额",
            color = MiuixTheme.colorScheme.onSurfaceSecondary
        )
        Spacer(Modifier.height(16.dp))
        AppSegmentedControl(
            uiMode = 0,
            options = listOf("密码登录", "验证码登录"),
            selectedIndex = loginMode,
            onSelect = { index ->
                loginMode = index
                errorMessage = ""
            },
        )
        Spacer(Modifier.height(16.dp))
        Text("手机号")
        Spacer(Modifier.height(8.dp))
        TextField(
            state = accountState,
            useLabelAsPlaceholder = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next
            )
        )
        Spacer(Modifier.height(14.dp))
        if (loginMode == 0) {
            SecurePasswordField(passwordState)
        } else {
            Text("验证码")
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextField(
                    state = codeState,
                    modifier = Modifier.weight(1f),
                    useLabelAsPlaceholder = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    )
                )
                Button(onClick = startCountdown) {
                    Text(
                        when {
                            sendingCode -> "发送中"
                            countdown.seconds > 0 -> "${countdown.seconds}s"
                            else -> "发送验证码"
                        }
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        if (errorMessage.isNotEmpty()) {
            Text(errorMessage, color = MiuixTheme.colorScheme.error)
            if (loginMode == 1 && errorMessage.contains("未注册")) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "该手机号未注册，去注册 →",
                    color = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.clickable {
                        prefillMobile = accountState.text.toString().trim()
                        panel = "register"
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                if (!isLoading) {
                    val mobile = accountState.text.toString().trim()
                    when {
                        mobile.isEmpty() -> errorMessage = "请输入手机号"
                        loginMode == 0 && passwordState.text.isEmpty() ->
                            errorMessage = "请输入密码"
                        loginMode == 1 && codeState.text.isEmpty() ->
                            errorMessage = "请输入验证码"
                        else -> {
                            errorMessage = ""
                            isLoading = true
                            scope.launch {
                                try {
                                    if (loginMode == 0) {
                                        onLogin(mobile, passwordState.text.toString())
                                    } else {
                                        onLoginByCode(mobile, codeState.text.toString())
                                    }
                                } catch (exception: CancellationException) {
                                    throw exception
                                } catch (exception: Exception) {
                                    errorMessage = exception.message ?: "登录失败，请稍后重试"
                                } finally {
                                    isLoading = false
                                }
                            }
                        }
                    }
                }
            }
        ) {
            Text(
                when {
                    isLoading -> "正在登录…"
                    loginMode == 0 -> "登录并查看个人页"
                    else -> "验证码登录"
                }
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "注册账号",
                color = MiuixTheme.colorScheme.primary,
                modifier = Modifier.clickable {
                    prefillMobile = accountState.text.toString().trim()
                    panel = "register"
                }
            )
            Text(
                "忘记密码",
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                modifier = Modifier.clickable {
                    prefillMobile = accountState.text.toString().trim()
                    panel = "forgot"
                }
            )
        }
    }
}

/** Miuix 风格的验证码表单页：注册 / 忘记密码共用。 */
@Composable
private fun MiuxSmsFormScreen(
    title: String,
    subtitle: String,
    submitLabel: String,
    showInviteCode: Boolean,
    prefillMobile: String,
    codeType: String,
    onSendCode: suspend (String, String) -> Unit,
    onSubmit: suspend (String, String, String, String) -> Unit,
    onBack: () -> Unit,
    successMessage: String = ""
) {
    val accountState = remember { TextFieldState(prefillMobile) }
    val codeState = remember { TextFieldState() }
    val passwordState = remember { TextFieldState() }
    val inviteState = remember(showInviteCode) { TextFieldState() }
    val scope = rememberCoroutineScope()
    var errorMessage by rememberSaveable { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var sendingCode by remember { mutableStateOf(false) }
    var done by rememberSaveable { mutableStateOf(false) }
    val countdown = rememberSmsCountdown()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Button(onClick = onBack) {
            Text("返回")
        }
        Spacer(Modifier.height(24.dp))
        Text(title)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, color = MiuixTheme.colorScheme.onSurfaceSecondary)
        Spacer(Modifier.height(16.dp))
        Text("手机号")
        Spacer(Modifier.height(8.dp))
        TextField(
            state = accountState,
            useLabelAsPlaceholder = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next
            )
        )
        Spacer(Modifier.height(14.dp))
        Text("验证码")
        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TextField(
                state = codeState,
                modifier = Modifier.weight(1f),
                useLabelAsPlaceholder = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                )
            )
            Button(onClick = {
                val mobile = accountState.text.toString().trim()
                if (mobile.length != 11) {
                    errorMessage = "请输入正确的手机号"
                } else if (!sendingCode && countdown.seconds == 0) {
                    errorMessage = ""
                    sendingCode = true
                    scope.launch {
                        try {
                            onSendCode(mobile, codeType)
                            countdown.start()
                        } catch (exception: CancellationException) {
                            throw exception
                        } catch (exception: Exception) {
                            errorMessage = exception.message ?: "验证码发送失败"
                        } finally {
                            sendingCode = false
                        }
                    }
                }
            }) {
                Text(
                    when {
                        sendingCode -> "发送中"
                        countdown.seconds > 0 -> "${countdown.seconds}s"
                        else -> "发送验证码"
                    }
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        SecurePasswordField(passwordState)
        if (showInviteCode) {
            Spacer(Modifier.height(14.dp))
            Text("邀请码（选填）")
            Spacer(Modifier.height(8.dp))
            TextField(
                state = inviteState,
                useLabelAsPlaceholder = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
            )
        }
        Spacer(Modifier.height(10.dp))

        if (errorMessage.isNotEmpty()) {
            Text(errorMessage, color = MiuixTheme.colorScheme.error)
            Spacer(Modifier.height(8.dp))
        }
        if (done && successMessage.isNotBlank()) {
            Text(successMessage, color = MiuixTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
        }

        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                if (!isLoading && !done) {
                    val mobile = accountState.text.toString().trim()
                    val code = codeState.text.toString().trim()
                    val password = passwordState.text.toString()
                    when {
                        mobile.length != 11 -> errorMessage = "请输入正确的手机号"
                        code.isEmpty() -> errorMessage = "请输入验证码"
                        password.length < 6 -> errorMessage = "密码至少 6 位"
                        else -> {
                            errorMessage = ""
                            isLoading = true
                            scope.launch {
                                try {
                                    onSubmit(mobile, password, code, inviteState.text.toString().trim())
                                    if (successMessage.isNotBlank()) {
                                        done = true
                                    }
                                } catch (exception: CancellationException) {
                                    throw exception
                                } catch (exception: Exception) {
                                    errorMessage = exception.message ?: "操作失败，请稍后重试"
                                } finally {
                                    isLoading = false
                                }
                            }
                        }
                    }
                }
            }
        ) {
            Text(
                when {
                    isLoading -> "请稍候…"
                    done -> "已完成"
                    else -> submitLabel
                }
            )
        }
        if (done) {
            Spacer(Modifier.height(8.dp))
            Text(
                "返回登录",
                color = MiuixTheme.colorScheme.primary,
                modifier = Modifier.clickable(onClick = onBack)
            )
        }
    }
}

@Composable
private fun SecurePasswordField(state: TextFieldState) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("密码")
        BasicSecureTextField(
            state = state,
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = MiuixTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(horizontal = 16.dp, vertical = 16.dp),
            textObfuscationMode = TextObfuscationMode.Hidden,
            textStyle = MiuixTheme.textStyles.main.copy(
                color = MiuixTheme.colorScheme.onSurface
            ),
            cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            )
        )
    }
}
// ---------------------------------------------------------------------------
// Material 3 screens (m3.material.io)
// ---------------------------------------------------------------------------

@Composable
private fun MaterialHomeScreen(
    onOpenBath: () -> Unit,
    onOpenLaundry: () -> Unit,
    onOpenDrinking: () -> Unit,
    onOpenBlower: () -> Unit,
    onStartScan: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        // Top App Bar: 16dp padding with a centered 20sp bold title.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            MaterialText(
                text = "简扫",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MaterialFeatureCard(
                    modifier = Modifier.weight(1f),
                    title = "洗浴",
                    desc = "查看空闲浴室",
                    icon = DesignShowerIcon,
                    onClick = onOpenBath,
                )
                MaterialFeatureCard(
                    modifier = Modifier.weight(1f),
                    title = "洗衣",
                    desc = "查看空闲洗衣机",
                    icon = DesignLaundryIcon,
                    onClick = onOpenLaundry,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MaterialFeatureCard(
                    modifier = Modifier.weight(1f),
                    title = "饮水",
                    desc = "扫码取水",
                    icon = DesignWaterDropIcon,
                    onClick = onOpenDrinking,
                )
                MaterialFeatureCard(
                    modifier = Modifier.weight(1f),
                    title = "吹风",
                    desc = "扫码使用吹风机",
                    icon = DesignAirIcon,
                    onClick = onOpenBlower,
                )
            }

            Spacer(Modifier.weight(1f))

            // Scan section: 96dp circular FAB with shadow + 16sp label underneath.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .shadow(
                            elevation = 10.dp,
                            shape = CircleShape,
                            ambientColor = Color(0x66000000),
                            spotColor = Color(0x66000000),
                        )
                        .clip(CircleShape)
                        .background(scheme.primary)
                        .clickable(onClick = onStartScan),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        imageVector = DesignQrScanFabIcon,
                        contentDescription = "扫码",
                        modifier = Modifier.size(40.dp),
                        colorFilter = ColorFilter.tint(scheme.onPrimary),
                    )
                }
                MaterialText(
                    text = "扫码",
                    fontSize = 16.sp,
                    color = scheme.onSurface,
                )
            }
            Spacer(Modifier.height(76.dp))
        }
    }
}

/** 2x2 feature card: surfaceContainerHigh, 20dp radius, 48dp icon tile + 13sp description. */
@Composable
private fun MaterialFeatureCard(
    modifier: Modifier,
    title: String,
    desc: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(scheme.surfaceContainerHigh.copy(alpha = customBackgroundSurfaceAlpha()))
            .clickable(onClick = onClick)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(scheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                colorFilter = ColorFilter.tint(scheme.onSecondaryContainer),
            )
        }
        MaterialText(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurface,
        )
        MaterialText(
            text = desc,
            fontSize = 13.sp,
            color = scheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MaterialProfileHeader(
    name: String,
    subtitle: String,
    guest: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val avatarContainer = if (guest) scheme.secondaryContainer else scheme.primaryContainer
    val avatarContent = if (guest) scheme.onSecondaryContainer else scheme.onPrimaryContainer
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(avatarContainer),
            contentAlignment = Alignment.Center,
        ) {
            MaterialText(
                text = name.firstOrNull()?.toString() ?: "简",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = avatarContent,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            MaterialText(
                text = name,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
            )
            MaterialText(
                text = subtitle,
                fontSize = 13.sp,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

/** Design menu row: surfaceContainer card, icon 22, label 15sp, trailing chevron or slot. */
@Composable
private fun MaterialMenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Image(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            colorFilter = ColorFilter.tint(scheme.onSurfaceVariant),
        )
        MaterialText(
            text = label,
            fontSize = 15.sp,
            color = scheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            trailing()
        } else {
            Image(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                colorFilter = ColorFilter.tint(scheme.outline),
            )
        }
    }
}

@Composable
private fun MaterialGuestProfileScreen(
    onThemeSettings: () -> Unit,
    onLogin: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MaterialText(
                text = "我的",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MaterialProfileHeader(
                name = "访客",
                subtitle = "登录后同步账户与余额",
                guest = true,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(scheme.surfaceContainer.copy(alpha = customBackgroundSurfaceAlpha()))
                    .padding(4.dp),
            ) {
                MaterialMenuRow(
                    icon = Icons.Filled.Person,
                    label = "登录 / 注册",
                    onClick = onLogin,
                )
                MaterialMenuRow(
                    icon = Icons.Filled.Settings,
                    label = "设置",
                    onClick = onThemeSettings,
                )
            }
        }
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun MaterialProfileScreen(
    userName: String,
    walletBalance: String,
    onThemeSettings: () -> Unit,
    onOpenOrders: () -> Unit,
    onLogout: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var showAbout by remember { mutableStateOf(false) }
    var showNotice by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MaterialText(
                text = "我的",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MaterialProfileHeader(name = userName.ifBlank { "简扫用户" }, subtitle = "简扫用户")

            // Balance card: primaryContainer, r24, 32sp value + outlined wallet button.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(scheme.primaryContainer)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MaterialText(
                    text = "账户余额",
                    fontSize = 13.sp,
                    color = scheme.onPrimaryContainer,
                )
                MaterialText(
                    text = "$walletBalance 元",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onPrimaryContainer,
                )
                Row(
                    modifier = Modifier
                        .heightIn(min = 30.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .border(1.dp, scheme.onPrimaryContainer, RoundedCornerShape(15.dp))
                        .clickable(onClick = onOpenOrders)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MaterialText(
                        text = "钱包",
                        fontSize = 12.sp,
                        color = scheme.onPrimaryContainer,
                    )
                }
            }

            // Settings menu: surfaceContainer, r16, 4dp inner padding, 56dp rows.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(scheme.surfaceContainer.copy(alpha = customBackgroundSurfaceAlpha()))
                    .padding(4.dp),
            ) {
                MaterialMenuRow(
                    icon = WalletIcon,
                    label = "余额明细",
                    onClick = onOpenOrders,
                )
                MaterialMenuRow(
                    icon = Icons.Filled.Notifications,
                    label = "消息通知",
                    onClick = { showNotice = true },
                )
                MaterialMenuRow(
                    icon = Icons.Filled.Palette,
                    label = "主题设置",
                    onClick = onThemeSettings,
                )
                MaterialMenuRow(
                    icon = Icons.Filled.Info,
                    label = "关于",
                    onClick = { showAbout = true },
                )
            }
        }
        Spacer(Modifier.height(96.dp))
    }

    if (showNotice) {
        MaterialMessageDialog(
            title = "消息通知",
            message = "暂无新消息",
            onDismiss = { showNotice = false },
        )
    }
    if (showAbout) {
        MaterialAboutDialog(
            onDismiss = { showAbout = false },
            onLogout = {
                showAbout = false
                onLogout()
            },
        )
    }
}

@Composable
private fun MaterialMessageDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(scheme.surfaceContainerHigh)
                .padding(24.dp),
        ) {
            MaterialText(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            MaterialText(
                text = message,
                fontSize = 14.sp,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                MaterialText(
                    text = "知道了",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun MaterialAboutDialog(
    onDismiss: () -> Unit,
    onLogout: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(scheme.surfaceContainerHigh)
                .padding(24.dp),
        ) {
            MaterialText(
                text = "关于简扫",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            MaterialText(
                text = "简扫 Lite · 版本 0.1.2\n校园洗浴、洗衣、饮水与吹风服务",
                fontSize = 14.sp,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MaterialText(
                    text = "退出登录",
                    fontSize = 14.sp,
                    color = scheme.error,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onLogout)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
                Spacer(Modifier.width(8.dp))
                MaterialText(
                    text = "关闭",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun MaterialLoginScreen(
    onLogin: suspend (String, String) -> Unit,
    onLoginByCode: suspend (String, String) -> Unit,
    onSendCode: suspend (String, String) -> Unit,
    onRegister: suspend (String, String, String, String) -> Unit,
    onForgotPassword: suspend (String, String, String) -> Unit,
    onBack: () -> Unit,
) {
    var panel by rememberSaveable { mutableStateOf("login") }
    var prefillMobile by rememberSaveable { mutableStateOf("") }

    if (panel == "register") {
        MaterialSmsFormScreen(
            title = "注册账号",
            subtitle = "使用手机号验证码注册",
            submitLabel = "注册并登录",
            showInviteCode = true,
            prefillMobile = prefillMobile,
            codeType = "register",
            onSendCode = onSendCode,
            onSubmit = onRegister,
            onBack = { panel = "login" }
        )
        return
    }
    if (panel == "forgot") {
        MaterialSmsFormScreen(
            title = "忘记密码",
            subtitle = "通过短信验证码重置密码",
            submitLabel = "重置密码",
            showInviteCode = false,
            prefillMobile = prefillMobile,
            codeType = "forgetUserPassword",
            onSendCode = onSendCode,
            onSubmit = { mobile, password, code, _ ->
                onForgotPassword(mobile, password, code)
            },
            onBack = { panel = "login" },
            successMessage = "密码已重置，请使用新密码登录"
        )
        return
    }

    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var loginMode by rememberSaveable { mutableIntStateOf(0) }
    var mobile by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var code by rememberSaveable { mutableStateOf("") }
    var errorMessage by rememberSaveable { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var sendingCode by remember { mutableStateOf(false) }
    val countdown = rememberSmsCountdown()

    val startCountdown: () -> Unit = {
        val trimmed = mobile.trim()
        if (trimmed.length != 11) {
            errorMessage = "请输入正确的手机号"
        } else if (!sendingCode && countdown.seconds == 0) {
            errorMessage = ""
            sendingCode = true
            scope.launch {
                try {
                    onSendCode(trimmed, "login")
                    countdown.start()
                } catch (exception: CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    errorMessage = exception.message ?: "验证码发送失败"
                } finally {
                    sendingCode = false
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 32.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Box(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    imageVector = BackArrowIcon,
                    contentDescription = "返回",
                    modifier = Modifier.size(22.dp),
                    colorFilter = ColorFilter.tint(scheme.onSurface),
                )
            }
        }
        MaterialText(
            text = "简扫",
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))

        AppSegmentedControl(
            uiMode = 1,
            options = listOf("密码登录", "验证码登录"),
            selectedIndex = loginMode,
            onSelect = { index ->
                loginMode = index
                errorMessage = ""
            },
            height = 40.dp,
        )
        MaterialLoginField(
            label = "手机号",
            value = mobile,
            onValueChange = { mobile = it },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next,
            ),
        )
        if (loginMode == 0) {
            MaterialLoginField(
                label = "密码",
                value = password,
                onValueChange = { password = it },
                visualTransformation = if (passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                trailing = {
                    Image(
                        imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = if (passwordVisible) "隐藏密码" else "显示密码",
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { passwordVisible = !passwordVisible },
                        colorFilter = ColorFilter.tint(scheme.onSurfaceVariant),
                    )
                },
            )
        } else {
            MaterialLoginField(
                label = "验证码",
                value = code,
                onValueChange = { code = it },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                trailing = {
                    MaterialText(
                        text = when {
                            sendingCode -> "发送中"
                            countdown.seconds > 0 -> "${countdown.seconds}s"
                            else -> "发送验证码"
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary,
                        modifier = Modifier.clickable(onClick = startCountdown),
                    )
                },
            )
        }

        if (errorMessage.isNotEmpty()) {
            MaterialText(
                text = errorMessage,
                fontSize = 13.sp,
                color = scheme.error,
            )
            if (loginMode == 1 && errorMessage.contains("未注册")) {
                MaterialText(
                    text = "该手机号未注册，去注册 →",
                    fontSize = 13.sp,
                    color = scheme.primary,
                    modifier = Modifier.clickable {
                        prefillMobile = mobile.trim()
                        panel = "register"
                    },
                )
            }
        }

        MaterialButton(
            onClick = {
                if (!isLoading) {
                    val trimmedMobile = mobile.trim()
                    when {
                        trimmedMobile.isEmpty() -> errorMessage = "请输入手机号"
                        loginMode == 0 && password.isEmpty() -> errorMessage = "请输入密码"
                        loginMode == 1 && code.isEmpty() -> errorMessage = "请输入验证码"
                        else -> {
                            errorMessage = ""
                            isLoading = true
                            scope.launch {
                                try {
                                    if (loginMode == 0) {
                                        onLogin(trimmedMobile, password)
                                    } else {
                                        onLoginByCode(trimmedMobile, code)
                                    }
                                } catch (exception: CancellationException) {
                                    throw exception
                                } catch (exception: Exception) {
                                    errorMessage = exception.message ?: "登录失败，请稍后重试"
                                } finally {
                                    isLoading = false
                                }
                            }
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            enabled = !isLoading,
            shape = RoundedCornerShape(26.dp),
            colors = MaterialButtonDefaults.buttonColors(
                containerColor = scheme.primary,
                contentColor = scheme.onPrimary,
                disabledContainerColor = scheme.primary,
                disabledContentColor = scheme.onPrimary,
            ),
        ) {
            MaterialText(
                text = when {
                    isLoading -> "正在登录…"
                    loginMode == 0 -> "登录"
                    else -> "验证码登录"
                },
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            MaterialText(
                text = "注册账号",
                fontSize = 13.sp,
                color = scheme.primary,
                modifier = Modifier.clickable {
                    prefillMobile = mobile.trim()
                    panel = "register"
                },
            )
            MaterialText(
                text = "忘记密码",
                fontSize = 13.sp,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.clickable {
                    prefillMobile = mobile.trim()
                    panel = "forgot"
                },
            )
        }
        Box(modifier = Modifier.weight(1f))
    }
}

/** Material 风格的验证码表单页：注册 / 忘记密码共用。 */
@Composable
private fun MaterialSmsFormScreen(
    title: String,
    subtitle: String,
    submitLabel: String,
    showInviteCode: Boolean,
    prefillMobile: String,
    codeType: String,
    onSendCode: suspend (String, String) -> Unit,
    onSubmit: suspend (String, String, String, String) -> Unit,
    onBack: () -> Unit,
    successMessage: String = ""
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var mobile by rememberSaveable { mutableStateOf(prefillMobile) }
    var code by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var inviteCode by rememberSaveable { mutableStateOf("") }
    var errorMessage by rememberSaveable { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var sendingCode by remember { mutableStateOf(false) }
    var done by rememberSaveable { mutableStateOf(false) }
    val countdown = rememberSmsCountdown()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 32.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Box(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    imageVector = BackArrowIcon,
                    contentDescription = "返回",
                    modifier = Modifier.size(22.dp),
                    colorFilter = ColorFilter.tint(scheme.onSurface),
                )
            }
        }
        MaterialText(
            text = title,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurface,
        )
        MaterialText(
            text = subtitle,
            fontSize = 14.sp,
            color = scheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))

        MaterialLoginField(
            label = "手机号",
            value = mobile,
            onValueChange = { mobile = it },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next,
            ),
        )
        MaterialLoginField(
            label = "验证码",
            value = code,
            onValueChange = { code = it },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next,
            ),
            trailing = {
                MaterialText(
                    text = when {
                        sendingCode -> "发送中"
                        countdown.seconds > 0 -> "${countdown.seconds}s"
                        else -> "发送验证码"
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary,
                    modifier = Modifier.clickable {
                        val trimmed = mobile.trim()
                        if (trimmed.length != 11) {
                            errorMessage = "请输入正确的手机号"
                        } else if (!sendingCode && countdown.seconds == 0) {
                            errorMessage = ""
                            sendingCode = true
                            scope.launch {
                                try {
                                    onSendCode(trimmed, codeType)
                                    countdown.start()
                                } catch (exception: CancellationException) {
                                    throw exception
                                } catch (exception: Exception) {
                                    errorMessage = exception.message ?: "验证码发送失败"
                                } finally {
                                    sendingCode = false
                                }
                            }
                        }
                    },
                )
            },
        )
        MaterialLoginField(
            label = "新密码",
            value = password,
            onValueChange = { password = it },
            visualTransformation = if (passwordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = if (showInviteCode) ImeAction.Next else ImeAction.Done,
            ),
            trailing = {
                Image(
                    imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                    contentDescription = if (passwordVisible) "隐藏密码" else "显示密码",
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { passwordVisible = !passwordVisible },
                    colorFilter = ColorFilter.tint(scheme.onSurfaceVariant),
                )
            },
        )
        if (showInviteCode) {
            MaterialLoginField(
                label = "邀请码（选填）",
                value = inviteCode,
                onValueChange = { inviteCode = it },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            )
        }

        if (errorMessage.isNotEmpty()) {
            MaterialText(
                text = errorMessage,
                fontSize = 13.sp,
                color = scheme.error,
            )
        }
        if (done && successMessage.isNotBlank()) {
            MaterialText(
                text = successMessage,
                fontSize = 13.sp,
                color = scheme.primary,
            )
        }

        MaterialButton(
            onClick = {
                if (!isLoading && !done) {
                    val trimmedMobile = mobile.trim()
                    val trimmedCode = code.trim()
                    when {
                        trimmedMobile.length != 11 -> errorMessage = "请输入正确的手机号"
                        trimmedCode.isEmpty() -> errorMessage = "请输入验证码"
                        password.length < 6 -> errorMessage = "密码至少 6 位"
                        else -> {
                            errorMessage = ""
                            isLoading = true
                            scope.launch {
                                try {
                                    onSubmit(
                                        trimmedMobile,
                                        password,
                                        trimmedCode,
                                        inviteCode.trim()
                                    )
                                    if (successMessage.isNotBlank()) {
                                        done = true
                                    }
                                } catch (exception: CancellationException) {
                                    throw exception
                                } catch (exception: Exception) {
                                    errorMessage = exception.message ?: "操作失败，请稍后重试"
                                } finally {
                                    isLoading = false
                                }
                            }
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            enabled = !isLoading && !done,
            shape = RoundedCornerShape(26.dp),
            colors = MaterialButtonDefaults.buttonColors(
                containerColor = scheme.primary,
                contentColor = scheme.onPrimary,
                disabledContainerColor = scheme.primary,
                disabledContentColor = scheme.onPrimary,
            ),
        ) {
            MaterialText(
                text = when {
                    isLoading -> "请稍候…"
                    done -> "已完成"
                    else -> submitLabel
                },
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        if (done) {
            MaterialText(
                text = "返回登录",
                fontSize = 14.sp,
                color = scheme.primary,
                modifier = Modifier.clickable(onClick = onBack),
            )
        }
        Box(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun MaterialLoginField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardOptions: KeyboardOptions,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        textStyle = androidx.compose.ui.text.TextStyle(
            fontSize = 15.sp,
            color = scheme.onSurface,
        ),
        cursorBrush = SolidColor(scheme.primary),
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        singleLine = true,
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(shape)
                    .border(1.dp, scheme.outline, shape)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MaterialText(
                    text = label,
                    fontSize = 14.sp,
                    color = scheme.onSurfaceVariant,
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) {
                        MaterialText(
                            text = "请输入$label",
                            fontSize = 15.sp,
                            color = scheme.onSurfaceVariant.copy(alpha = 0.55f),
                        )
                    }
                    inner()
                }
                if (trailing != null) {
                    trailing()
                }
            }
        },
    )
}
