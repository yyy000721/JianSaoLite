package com.jiansao.lite

import org.json.JSONTokener

/**
 * 解密后的响应可能是 JSON，也可能是被再包一层的 JSON 字符串。
 * 统一解开这些字符串包装，返回数组或对象。
 */
internal fun parseJsonValue(decrypted: String): Any? {
    val trimmed = decrypted.trim()
    if (trimmed.isEmpty()) return null
    var value: Any? = try {
        JSONTokener(trimmed).nextValue()
    } catch (_: Exception) {
        return null
    }
    var depth = 0
    while (value is String && depth < 3) {
        val inner = value.trim()
        if (!inner.startsWith("[") && !inner.startsWith("{")) break
        value = try {
            JSONTokener(inner).nextValue()
        } catch (_: Exception) {
            break
        }
        depth++
    }
    return value
}
