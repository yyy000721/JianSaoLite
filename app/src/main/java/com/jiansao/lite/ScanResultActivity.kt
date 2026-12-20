package com.jiansao.lite

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * 扫码结果独立界面。
 * 从 ScannerActivity 扫码完成后直接启动，不再在主页面内嵌显示。
 */
class ScanResultActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val value = intent.getStringExtra(EXTRA_QR_VALUE).orEmpty()

        setContent {
            AppThemedPage { config ->
                val context = LocalContext.current
                val userApi = remember(context) { UserApi(context) }
                val scanAgainLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == RESULT_OK) {
                        val scanned = result.data
                            ?.getStringExtra(ScannerActivity.EXTRA_QR_VALUE)
                            .orEmpty()
                        if (scanned.isNotBlank()) {
                            startActivity(intent(this@ScanResultActivity, scanned))
                            finish()
                        }
                    }
                }
                ScanResultScreen(
                    value = value,
                    userApi = userApi,
                    uiConfig = config,
                    onScanAgain = {
                        scanAgainLauncher.launch(ScannerActivity.intent(this@ScanResultActivity))
                    },
                    onOpenBlower = { qrValue ->
                        startActivity(BlowerActivity.intent(this@ScanResultActivity, qrValue))
                        finish()
                    },
                )
            }
        }
    }

    companion object {
        const val EXTRA_QR_VALUE = "qr_value"

        fun intent(context: Context, qrValue: String): Intent =
            Intent(context, ScanResultActivity::class.java)
                .putExtra(EXTRA_QR_VALUE, qrValue)
    }
}