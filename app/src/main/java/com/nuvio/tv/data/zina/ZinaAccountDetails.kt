package com.nuvio.tv.data.zina

import com.squareup.moshi.Moshi
import java.io.IOException

internal data class ZinaAccountDetails(
    val status: String?,
    val message: String?,
    val activeCode: String?,
    val startDate: String?,
    val expireDate: String?
) {
    val isAuthenticated: Boolean
        get() = status == "1"
}

internal object ZinaAccountDetailsParser {
    private val nestedObjectKeys = listOf(
        "data", "response", "result", "payload", "account", "user", "details"
    )

    fun parse(responseBody: String?, moshi: Moshi): ZinaAccountDetails? {
        if (responseBody.isNullOrBlank()) return null
        val parsed = parseJson(responseBody, moshi)
        val root = parsed as? Map<*, *>
            ?: (parsed as? String)?.let { parseJson(it, moshi) as? Map<*, *> }
            ?: return null
        val candidates = nestedMaps(root, moshi)
        val details = ZinaAccountDetails(
            status = candidates.firstString("login_status", "loginStatus")
                ?: candidates.firstString("status"),
            message = candidates.firstString("message"),
            activeCode = candidates.firstString("active_code", "activeCode", "user_code"),
            startDate = candidates.firstString("start_date", "startDate", "activation_date", "start"),
            expireDate = candidates.firstString(
                "expire_date",
                "expireDate",
                "expiry_date",
                "expiration_date",
                "expires_at",
                "expire"
            )
        )
        return details.takeIf {
            it.status != null ||
                it.message != null ||
                it.activeCode != null ||
                it.startDate != null ||
                it.expireDate != null
        }
    }

    private fun nestedMaps(root: Map<*, *>, moshi: Moshi): List<Map<*, *>> {
        val candidates = mutableListOf(root)
        var index = 0
        while (index < candidates.size && candidates.size < MAX_NESTED_OBJECTS) {
            val current = candidates[index++]
            nestedObjectKeys.forEach { key ->
                val nested = when (val value = current[key]) {
                    is Map<*, *> -> value
                    is String -> parseJson(value, moshi) as? Map<*, *>
                    else -> null
                }
                if (nested != null) candidates += nested
            }
        }
        return candidates
    }

    private fun parseJson(value: String, moshi: Moshi): Any? = try {
        moshi.adapter(Any::class.java).fromJson(value)
    } catch (_: IOException) {
        null
    } catch (_: com.squareup.moshi.JsonDataException) {
        null
    }

    private fun List<Map<*, *>>.firstString(vararg keys: String): String? {
        for (candidate in this) {
            for (key in keys) {
                val value = when (val field = candidate[key]) {
                    is String -> field.trim()
                    is Number -> field.toLong().takeIf { it.toDouble() == field.toDouble() }?.toString()
                        ?: field.toString()
                    else -> null
                }
                if (!value.isNullOrBlank()) return value
            }
        }
        return null
    }

    private const val MAX_NESTED_OBJECTS = 32
}
