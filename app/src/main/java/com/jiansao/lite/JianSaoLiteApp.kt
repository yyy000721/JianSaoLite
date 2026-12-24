package com.jiansao.lite

import android.app.Application

/** 应用入口：启动时在后台清理过期的更新安装包（照搬 NexioApplication 的清理入口）。 */
class JianSaoLiteApp : Application() {
    override fun onCreate() {
        super.onCreate()
        UpdateInstaller.attachContext(this)
        Thread {
            // 更新 APK 按 latest_tag 保留完整包，不按 mtime 只留最新。
            UpdateChecker.cleanupTransientApks(this)
        }.start()
    }
}
