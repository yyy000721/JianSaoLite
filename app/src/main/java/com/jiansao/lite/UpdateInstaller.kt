package com.jiansao.lite

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 应用更新：下载与安装的公共入口，弹窗与设置页共用（完整照搬 NexioSchedule UpdateInstaller.kt，静默安装走系统安装器）。 */
internal object UpdateInstaller {

    private const val TAG = "UpdateInstaller"

    private val installScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun apkFile(context: Context, tag: String): File =
        File(context.filesDir, "update-$tag.apk")

    private fun partFile(context: Context, tag: String): File =
        File(context.filesDir, "update-$tag.apk.part")

    private fun showToast(text: String) {
        Toast.makeText(installAppContext ?: return, text, Toast.LENGTH_LONG).show()
    }

    /** Toast 需要任意 context；由 [attachContext] 在 Activity/应用入口注入。 */
    @Volatile
    private var installAppContext: Context? = null

    fun attachContext(context: Context) {
        installAppContext = context.applicationContext
    }

    /**
     * 本地是否已有一份**可安装**的安装包。
     *
     * 校验不通过时直接把文件删掉，避免损坏包被反复复用——
     * 这正是「安装报解析失败后，应用一直强制使用这个损坏包」的根因。
     */
    fun hasValidApk(context: Context, tag: String): Boolean {
        val file = apkFile(context, tag)
        val check = UpdateChecker.verifyApk(context, file, UpdateChecker.rememberedApkSha256(context, tag))
        if (!check.ok) {
            if (file.exists()) {
                android.util.Log.w(TAG, "本地安装包无效 ${tag}: ${check.reason}")
                runCatching { file.delete() }
            }
            return false
        }
        return true
    }

    /**
     * 下载 APK：先写 .part，通过完整性校验后再原子 rename。
     *
     * 校验链见 [UpdateChecker.verifyApk]；任一步失败都会删掉 .part，避免残留半成品被当成可安装包。
     *
     * @param onProgress 0f..1f，在主线程回调
     */
    suspend fun downloadApk(
        context: Context,
        apkUrl: String,
        tag: String,
        onProgress: suspend (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        if (apkUrl.isBlank()) throw IllegalArgumentException("未找到下载地址")
        val finalFile = apkFile(context, tag)
        val part = partFile(context, tag)
        if (part.exists()) part.delete()
        try {
            val connection = URL(apkUrl).openConnection() as HttpURLConnection
            connection.connectTimeout = 30000
            connection.readTimeout = 30000
            // 重定向到 CDN 时保持跟随，且不回退到缓存副本
            connection.instanceFollowRedirects = true
            connection.connect()
            val fileSize = connection.contentLength.toLong()
            connection.inputStream.use { input ->
                FileOutputStream(part).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var bytesRead: Int
                    var totalRead = 0L
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        totalRead += bytesRead
                        if (fileSize > 0) {
                            val p = (totalRead.toFloat() / fileSize).coerceIn(0f, 1f)
                            withContext(Dispatchers.Main) { onProgress(p) }
                        }
                    }
                    output.fd.sync()
                }
            }
            if (fileSize > 0 && part.length() != fileSize) {
                part.delete()
                throw java.io.IOException("下载不完整：${part.length()}/${fileSize} 字节")
            }
            if (fileSize <= 0) {
                // 未声明长度（如分块传输）时无法用体积判定，交给完整校验
                android.util.Log.w(TAG, "下载响应未声明内容长度 tag=$tag")
            }

            // 优先用服务端下发的 SHA-256 做字节级校验，没有则退回解析级校验
            val expectedSha = UpdateChecker.rememberedApkSha256(context, tag)
            val check = UpdateChecker.verifyApk(context, part, expectedSha)
            if (!check.ok) {
                part.delete()
                throw java.io.IOException("安装包校验失败：${check.reason}")
            }

            if (finalFile.exists()) finalFile.delete()
            if (!part.renameTo(finalFile)) {
                part.delete()
                throw java.io.IOException("安装包落盘失败")
            }

            finalFile
        } catch (e: Exception) {
            runCatching { part.delete() }
            throw e
        }
    }

    /**
     * 安装 APK：拉起系统安装器。
     * @param onInstallingChanged 主线程回调安装中状态
     * @param onFinished 主线程回调结束（系统安装器已拉起）
     */
    fun installApk(
        context: Context,
        file: File,
        onInstallingChanged: (Boolean) -> Unit,
        onFinished: (() -> Unit)? = null,
    ) {
        // 系统安装器是外部 Activity，会被用户随时取消：
        // 拉起后立刻交还 UI 状态，避免弹窗卡在「安装中」
        launchSystemInstaller(context, file)
        onInstallingChanged(false)
        onFinished?.invoke()
    }

    private fun launchSystemInstaller(context: Context, file: File) {
        if (!file.exists()) {
            showToast("安装包不存在，请重新下载")
            return
        }
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            showToast("安装失败：${e.message}")
        }
    }
}
