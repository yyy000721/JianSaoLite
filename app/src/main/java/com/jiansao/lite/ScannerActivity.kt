package com.jiansao.lite

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.core.content.ContextCompat

/**
 * 独立的扫码页面。扫码成功通过 Intent 把二维码内容返回给 MainActivity。
 */
class ScannerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppThemedPage { config ->
                ScannerContent(
                    uiConfig = config,
                    onBack = {
                        setResult(RESULT_CANCELED)
                        finish()
                    },
                    onDetected = { value ->
                        setResult(
                            RESULT_OK,
                            Intent().putExtra(EXTRA_QR_VALUE, value)
                        )
                        finish()
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_QR_VALUE = "qr_value"

        fun intent(context: Context): Intent =
            Intent(context, ScannerActivity::class.java)
    }
}

@Composable
private fun ScannerContent(
    uiConfig: AppUiConfig,
    onBack: () -> Unit,
    onDetected: (String) -> Unit,
) {
    val context = LocalContext.current
    val uiMode = uiConfig.uiMode
    val colors = rememberAppColors(uiMode, uiConfig.cardAlpha)
    var permissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
    }

    LaunchedEffect(Unit) {
        if (!permissionGranted) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (permissionGranted) {
        QrScannerScreen(
            onBack = onBack,
            onDetected = onDetected
        )
    } else {
        val background = if (uiMode == 1) MaterialTheme.colorScheme.surface else uiConfig.appBackground
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppText(
                text = "扫一扫需要相机权限",
                uiMode = uiMode,
                color = colors.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            AppActionButton(
                text = "授予相机权限",
                uiMode = uiMode,
                colors = colors,
                filled = true,
                enabled = true,
                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            AppActionButton(
                text = "返回",
                uiMode = uiMode,
                colors = colors,
                filled = false,
                enabled = true,
                onClick = onBack,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}