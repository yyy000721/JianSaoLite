package com.jiansao.lite

import android.content.Context
import android.os.Build
import android.util.Base64
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.zip.GZIPInputStream
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONException
import org.json.JSONObject
import androidx.core.content.edit

private const val API_BASE_URL = "http://newxiaotian.tianji-inc.com/api/v1/"
private const val SOURCE_VERSION = "1.4.26"
private const val KEY_TOKEN = "api_token"
private const val KEY_USER_NICKNAME = "user_nickname"
private const val KEY_WALLET_BALANCE = "wallet_balance"
private const val KEY_ORG_AREA_ID = "org_area_id"
private const val KEY_DEVICE_AREA_ID = "device_area_id"
private const val KEY_USER_ID = "user_id"
private const val KEY_MOBILE = "user_mobile"
private val DES_KEY = "5yoOxt9w".toByteArray(StandardCharsets.US_ASCII)
private val DES_IV = "20190829".toByteArray(StandardCharsets.US_ASCII)

class UserApi(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        AppThemePrefs.NAME,
        Context.MODE_PRIVATE
    )
    private val random = SecureRandom()
    private var token: String? = preferences.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }

    fun login(mobile: String, password: String): JSONObject {
        clearSession()
        val loginData = post(
            path = "UserApi/loginByPwd",
            action = "loginByPwd",
            data = JSONObject().put("mobile", mobile).put("pwd", password),
            authToken = null
        )
        return completeLogin(loginData)
    }

    /**
     * 发送短信验证码。官方场景 type="login" 为登录验证码，
     * 注册/忘记密码场景分别传 "register"/"forgetUserPassword"。
     */
    fun sendSmsCode(mobile: String, type: String = "login"): JSONObject = post(
        path = "UserApi/sendCode",
        action = "sendCode",
        data = JSONObject().put("mobile", mobile).put("type", type),
        authToken = null
    )

    /** 短信验证码登录；code==102（手机号未注册）会抛出带服务端提示的 UserApiException。 */
    fun loginByCode(mobile: String, code: String): JSONObject {
        clearSession()
        val loginData = post(
            path = "UserApi/loginByCode",
            action = "loginByCode",
            data = JSONObject().put("mobile", mobile).put("code", code),
            authToken = null
        )
        return completeLogin(loginData)
    }

    /**
     * 注册。inviteCode 选填。
     * 注册成功后若响应带 token 直接进入登录态；否则用刚设置的密码自动登录。
     */
    fun register(
        mobile: String,
        password: String,
        code: String,
        inviteCode: String = ""
    ): JSONObject {
        clearSession()
        val payload = JSONObject()
            .put("mobile", mobile)
            .put("password", password)
            .put("code", code)
        if (inviteCode.isNotBlank()) payload.put("invite_code", inviteCode)
        val response = post(
            path = "UserApi/register",
            action = "register",
            data = payload,
            authToken = null
        )
        return if (response.optString("token").isNotBlank()) {
            completeLogin(response)
        } else {
            login(mobile, password)
        }
    }

    /** 忘记密码（用短信验证码重置密码）。 */
    fun forgetUserPassword(mobile: String, password: String, code: String): JSONObject = post(
        path = "UserApi/forgetUserPassword",
        action = "forgetUserPassword",
        data = JSONObject()
            .put("mobile", mobile)
            .put("password", password)
            .put("code", code),
        authToken = null
    )

    /** 登录/验证码登录/注册 共用的收尾：取 token 并拉取、持久化用户信息。 */
    private fun completeLogin(loginData: JSONObject): JSONObject {
        val newToken = loginData.optString("token")
        if (newToken.isBlank()) {
            throw UserApiException("登录响应中没有获取到 token")
        }
        token = newToken
        return try {
            val userInfo = getUserInfo()
            persistUserInfo(userInfo, newToken)
            userInfo
        } catch (exception: Exception) {
            token = null
            throw exception
        }
    }

    fun getDeviceType(deviceKeyUrl: String): JSONObject = post(
        path = "http://iot.tianji-inc.com/index.php/drinking/send_command/getDeviceType",
        action = "getDeviceType",
        data = JSONObject().put("device_key", deviceKeyUrl),
        authToken = token,
        strict = false
    )

    fun getQrDrinkingStatus(deviceKeyUrl: String, orderSn: String = ""): JSONObject = post(
        path = "http://iot.tianji-inc.com/index.php/drinking/qrcode_drinking/getQrDrinkingStatu",
        action = "getQrDrinkingStatu",
        data = JSONObject().put("device_key", deviceKeyUrl).apply {
            if (orderSn.isNotBlank()) put("order_sn", orderSn)
        },
        authToken = token,
        strict = false
    )

    fun sendDrinkingCommand(deviceKeyUrl: String, orderSn: String): JSONObject = post(
        path = "http://iot.tianji-inc.com/index.php/drinking/send_command/send",
        action = "send",
        data = JSONObject()
            .put("device_key", deviceKeyUrl)
            .put("order_sn", orderSn),
        authToken = token,
        strict = false
    )

    fun sendDrinkingCommand(deviceKeyUrl: String): JSONObject = post(
        path = "http://iot.tianji-inc.com/index.php/drinking/send_command/send",
        action = "send",
        data = JSONObject().put("device_key", deviceKeyUrl),
        authToken = token,
        strict = false
    )

    fun hasToken(): Boolean = !token.isNullOrBlank()

    fun savedNickname(): String = preferences.getString(KEY_USER_NICKNAME, "").orEmpty()

    fun savedWalletBalance(): String = preferences.getString(KEY_WALLET_BALANCE, "").orEmpty()

    fun savedOrgAreaId(): Int = preferences.getInt(KEY_ORG_AREA_ID, 0)

    fun savedDeviceAreaId(): Int = preferences.getInt(KEY_DEVICE_AREA_ID, 0)

    fun savedUserId(): Int = preferences.getInt(KEY_USER_ID, 0)

    fun savedMobile(): String = preferences.getString(KEY_MOBILE, "").orEmpty()

    fun fetchUserInfo(): JSONObject {
        val userInfo = getUserInfo()
        persistUserInfo(userInfo)
        return userInfo
    }

    private fun persistUserInfo(userInfo: JSONObject, newToken: String? = null) {
        val nickname = userInfo.optString("user_nickname")
        val walletBalance = userInfo.optJSONObject("wallet")?.optString("balance").orEmpty()
        val orgAreaId = userInfo.optInt("default_org_area_id", 0)
        val deviceAreaId = userInfo.optInt("default_device_area_id", 0)
        val userId = userInfo.optInt("id", 0)
        val userMobile = userInfo.optString("mobile")
        preferences.edit {
            if (!newToken.isNullOrBlank()) putString(KEY_TOKEN, newToken)
            if (orgAreaId > 0) putInt(KEY_ORG_AREA_ID, orgAreaId)
            if (deviceAreaId > 0) putInt(KEY_DEVICE_AREA_ID, deviceAreaId)
            if (userId > 0) putInt(KEY_USER_ID, userId)
            if (userMobile.isNotBlank()) putString(KEY_MOBILE, userMobile)
            if (nickname.isNotBlank()) putString(KEY_USER_NICKNAME, nickname)
            if (walletBalance.isNotBlank()) putString(KEY_WALLET_BALANCE, walletBalance)
        }
    }

    /**
     * 设备区域列表，faucet 为洗浴，drinking 为直饮水。
     * 官方请求明文：{"device_type_key":"faucet","org_area_id":93}
     */
    fun selectDeviceAreaList(
        orgAreaId: Int,
        deviceTypeKey: String = "faucet"
    ): JSONObject = post(
        path = "DeviceApi/selectDeviceAreaList",
        action = "selectDeviceAreaList",
        data = JSONObject()
            .put("device_type_key", deviceTypeKey)
            .put("org_area_id", orgAreaId),
        authToken = token,
        strict = false
    )

    /**
     * 某个洗浴区域下的设备列表。
     * 官方请求明文：{"device_area_id":943,"device_type_key":"faucet"}
     */
    fun selectDeviceList(deviceAreaId: Int, deviceTypeKey: String = "faucet"): JSONObject = post(
        path = "DeviceApi/selectDeviceList",
        action = "selectDeviceList",
        data = JSONObject()
            .put("device_area_id", deviceAreaId)
            .put("device_type_key", deviceTypeKey),
        authToken = token,
        strict = false
    )

    /**
     * 洗浴预约。
     * 官方请求明文：{"device_key":"..._faucet_21"}
     * 返回 data 解密后含 reserveTime（预约时间戳，秒）、maxWaitTime（等待秒数，官方为 480 即 8 分钟）。
     */
    fun reserveBathDevice(deviceKey: String): JSONObject = post(
        path = "DeviceApi/deviceReserve",
        action = "deviceReserve",
        data = JSONObject().put("device_key", deviceKey),
        authToken = token,
        strict = false
    )

    /**
     * 取消洗浴预约。
     * 官方接口校验：传 device_key 即可。
     */
    fun cancelBathReserve(deviceKey: String): JSONObject = post(
        path = "DeviceApi/deviceCancelReserve",
        action = "deviceCancelReserve",
        data = JSONObject().put("device_key", deviceKey),
        authToken = token,
        strict = false
    )

    /**
     * 开启洗浴（开启后设备开始出水计费）。
     * 官方请求明文：
     * {"charge_type":0,"device_key":"..._faucet_21","device_type_key":"faucet","prepaid_amount":0}
     */
    fun startBathDevice(deviceKey: String, deviceTypeKey: String = "faucet"): JSONObject = post(
        path = "DeviceApi/userTurnOnDeviceByPhone",
        action = "userTurnOnDeviceByPhone",
        data = JSONObject()
            .put("charge_type", 0)
            .put("device_key", deviceKey)
            .put("device_type_key", deviceTypeKey)
            .put("prepaid_amount", 0),
        authToken = token,
        strict = false
    )

    /**
     * 结束洗浴（关闭服务）。
     * 官方请求明文：{"device_key":"..._faucet_21","device_type_key":"faucet"}
     */
    fun stopBathDevice(deviceKey: String, deviceTypeKey: String = "faucet"): JSONObject = post(
        path = "DeviceApi/userTurnOffDeviceByPhone",
        action = "userTurnOffDeviceByPhone",
        data = JSONObject()
            .put("device_key", deviceKey)
            .put("device_type_key", deviceTypeKey),
        authToken = token,
        strict = false
    )

    /**
     * iot 洗衣区域列表。
     * 官方请求明文：{}；传 device_area_id 时返回该区域设备信息。
     */
    fun getWasherList(deviceAreaId: Int? = null): JSONObject = post(
        path = "http://iot.tianji-inc.com/index.php/drinking/qrcode_washer/getWasherList",
        action = "getWasherList",
        data = JSONObject().apply {
            if (deviceAreaId != null) put("device_area_id", deviceAreaId)
        },
        authToken = token,
        strict = false
    )

    /**
     * 扫码洗衣机后获取可选洗衣模式和价格。
     * 官方请求明文：{"device_key":"http://weixin.qq.com/q/..."}
     */
    fun getQrcodeWasherPrice(deviceKeyUrl: String): JSONObject = post(
        path = "http://iot.tianji-inc.com/index.php/drinking/qrcode_washer/getQrcodeWasherPrice",
        action = "getQrcodeWasherPrice",
        data = JSONObject().put("device_key", deviceKeyUrl),
        authToken = token,
        strict = false
    )

    /**
     * 发送洗衣机指令（官方 getSend）。
     * 官方请求明文：{"device_key":"..."} 或 {"device_key":"...","extend_option":"..."}；
     * extend_option 仅在非空时携带。
     */
    fun sendWasherCommand(deviceKeyUrl: String, modeCode: String): JSONObject = post(
        path = "http://iot.tianji-inc.com/index.php/drinking/send_command/send",
        action = "send",
        data = JSONObject()
            .put("device_key", deviceKeyUrl)
            .apply { if (modeCode.isNotBlank()) put("extend_option", modeCode) },
        authToken = token,
        strict = false
    )

    /**
     * 查询当前用户进行中的洗衣订单状态（官方 QrcodeWasherActivity 轮询接口）。
     * 官方请求明文：{}（仅靠 header.token 识别用户）。
     * 响应 code：200=data 为 QrcodeEntity 数组（order.idle_time 为剩余分钟）；
     * 0=无进行中订单；100=订单已结束；-1=稍后重试；-101=设备开启失败；-102=余额不足。
     */
    fun getQrWasherStatu(): JSONObject = post(
        path = "http://iot.tianji-inc.com/index.php/drinking/qrcode_washer/getQrWasherStatu",
        action = "getQrWasherStatu",
        data = JSONObject(),
        authToken = token,
        strict = false
    )

    /**
     * 扫码吹风机二维码后获取区域、吹风机列表和可选时长价格。
     * 官方请求明文：{"uuid":"http://weixin.qq.com/q/..."}
     */
    fun getQrBlowerList(uuid: String): JSONObject = post(
        path = "http://iot.tianji-inc.com/index.php/drinking/qrcode_blower/getQrBlowerList",
        action = "getQrBlowerList",
        data = JSONObject().put("uuid", uuid),
        authToken = token,
        strict = false
    )

    /**
     * 开启吹风机。
     * 官方请求明文：{"device_key":"..._qrcodeBlower_01","extend_option":"60"}
     * extend_option 为开启秒数（60/120/180/240/300）。
     */
    fun sendQrBlowerCommand(deviceKey: String, seconds: Int): JSONObject = post(
        path = "http://iot.tianji-inc.com/index.php/drinking/send_command/send",
        action = "send",
        data = JSONObject()
            .put("device_key", deviceKey)
            .put("extend_option", seconds.toString()),
        authToken = token,
        strict = false
    )

    /**
     * 订单列表。
     * 官方请求明文：{"limit":20,"mobile":"...","page":1,"uid":...}
     */
    fun getOrderList(
        uid: Int,
        mobile: String,
        page: Int = 1,
        limit: Int = 20
    ): JSONObject = post(
        path = "Applet/getOrderList",
        action = "getOrderList",
        data = JSONObject()
            .put("limit", limit)
            .put("mobile", mobile)
            .put("page", page)
            .put("uid", uid),
        authToken = token,
        strict = false
    )

    fun clearSession() {
        token = null
        preferences.edit {
            remove(KEY_TOKEN)
                .remove(KEY_USER_NICKNAME)
                .remove(KEY_WALLET_BALANCE)
                .remove(KEY_ORG_AREA_ID)
                .remove(KEY_DEVICE_AREA_ID)
                .remove(KEY_USER_ID)
                .remove(KEY_MOBILE)
        }
    }

    private fun getUserInfo(): JSONObject = post(
        path = "UserInfoApi/getUserInfo",
        action = "getUserInfo",
        data = JSONObject(),
        authToken = token
    )

    private fun post(
        path: String,
        action: String,
        data: JSONObject,
        authToken: String?,
        strict: Boolean = true
    ): JSONObject {
        val envelope = JSONObject()
            .put("data", encrypt(data.toString()))
            .put("header", createHeader(action, authToken))
        val formBody = "gptechMsg=${URLEncoder.encode(envelope.toString(), "UTF-8")}"
        val fullUrl = if (path.startsWith("http", ignoreCase = true)) {
            path
        } else {
            API_BASE_URL + path
        }
        val connection = URL(fullUrl).openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 15_000
        connection.readTimeout = 15_000
        connection.doOutput = true
        connection.setRequestProperty(
            "Content-Type",
            "application/x-www-form-urlencoded; charset=UTF-8"
        )
        connection.setRequestProperty("Accept", "application/json")
        // iot.tianji-inc.com 在收到 gzip 协商时会返回 gzip 响应；
        // 显式要求不压缩，并保留下面的 gzip 兜底解压，避免响应体变成二进制导致 JSON 解析失败。
        connection.setRequestProperty("Accept-Encoding", "identity")
        connection.setRequestProperty("User-Agent", createUserAgent())

        try {
            connection.outputStream.use {
                it.write(formBody.toByteArray(StandardCharsets.UTF_8))
            }
            val status = connection.responseCode
            val rawStream: InputStream? =
                if (status in 200..299) connection.inputStream else connection.errorStream
            val encoding = connection.contentEncoding.orEmpty().lowercase()
            val stream = if (rawStream != null && encoding.contains("gzip")) {
                GZIPInputStream(rawStream)
            } else {
                rawStream
            }
            val body = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (status !in 200..299) {
                throw UserApiException(
                    "接口 $action 请求失败（HTTP $status）：${body.take(200)}"
                )
            }

            val response = try {
                parseResponseObject(body)
            } catch (exception: Exception) {
                val contentType = connection.contentType.orEmpty()
                throw UserApiException(
                    "接口 $action 返回的数据格式无效（HTTP $status, $contentType, len=${body.length}）：${body.take(200)}",
                    exception
                )
            }
            val code = response.optInt("code", -1)
            val message = response.optString("msg")

            if (strict && code != 200) {
                throw UserApiException(message.ifBlank { "接口 $action 业务请求失败" })
            }

            if (!strict) {
                return response
            }

            val encryptedData = response.optString("data")
            if (encryptedData.isBlank()) {
                return JSONObject()
            }

            return try {
                JSONObject(decrypt(encryptedData))
            } catch (exception: Exception) {
                throw UserApiException("接口 $action 解密后的数据格式无效", exception)
            }
        } finally {
            connection.disconnect()
        }
    }

    /**
     * iot.tianji-inc.com 的部分接口会把正常 JSON 再包一层 JSON 字符串，
     * 例如响应体是 "{\"code\":200,\"data\":\"...\"}"。
     * 这里统一解开字符串包装后再返回 JSONObject，同时兼容正常 JSON 对象响应。
     */
    private fun parseResponseObject(body: String): JSONObject {
        val normalized = body.trim().removePrefix("\uFEFF").trim()
        val value = parseJsonValue(normalized)
        return value as? JSONObject
            ?: throw JSONException(
                "Expected a JSON object, got ${value?.javaClass?.simpleName ?: "null"}"
            )
    }

    private fun createHeader(action: String, authToken: String?): JSONObject {
        // 官方抓包：uuid 为当前秒级时间戳，msg_id = uuid + 6 位随机数
        val uuidEpochSeconds = System.currentTimeMillis() / 1000
        val messageId = "${uuidEpochSeconds}${100000 + random.nextInt(900000)}"
        val manufacturer = Build.MANUFACTURER.orEmpty().lowercase()
        val sourceModel = if (manufacturer.isBlank()) {
            Build.MODEL
        } else {
            "${manufacturer}_${Build.MODEL}"
        }
        val systemVersion = Build.VERSION.INCREMENTAL
            .ifBlank { Build.DISPLAY }
            .ifBlank { Build.VERSION.RELEASE.orEmpty() }

        return JSONObject()
            .put("act", action)
            .put("device_type", "android")
            .put("msg_id", messageId)
            .put("source_model", sourceModel)
            .put("source_sys_version", systemVersion)
            .put("source_version", SOURCE_VERSION)
            .put("token", authToken.orEmpty())
            .put("uuid", uuidEpochSeconds)
    }

    private fun createUserAgent(): String {
        val androidVersion = Build.VERSION.RELEASE.orEmpty()
        val model = Build.MODEL.orEmpty()
        val build = Build.DISPLAY.orEmpty()
        return "Mozilla/5.0 (Linux; U; Android $androidVersion; zh-cn; $model Build/$build) " +
            "AppleWebKit/533.1 (KHTML, like Gecko) Version/5.0 Mobile Safari/533.1"
    }

    private fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance("DES/CBC/PKCS5Padding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(DES_KEY, "DES"),
            IvParameterSpec(DES_IV)
        )
        val encrypted = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(encrypted, Base64.NO_WRAP)
    }

    fun decryptResponseData(encrypted: String): String {
        if (encrypted.isBlank()) return ""
        return decrypt(encrypted)
    }

    private fun decrypt(ciphertext: String): String {
        val base64 = ciphertext.trim()
            .replace("\"", "")
            .replace("\\/", "/")
        val cipher = Cipher.getInstance("DES/CBC/PKCS5Padding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(DES_KEY, "DES"),
            IvParameterSpec(DES_IV)
        )
        val decrypted = cipher.doFinal(Base64.decode(base64, Base64.DEFAULT))
        return String(decrypted, StandardCharsets.UTF_8)
    }
}

class UserApiException(message: String, cause: Throwable? = null) : Exception(message, cause)

internal fun isAuthErrorMessage(message: String?): Boolean {
    val text = message.orEmpty()
    return text.contains("用户数据为空") ||
        text.contains("token", ignoreCase = true) ||
        text.contains("未登录") ||
        text.contains("登录失效") ||
        text.contains("登录已失效")
}
