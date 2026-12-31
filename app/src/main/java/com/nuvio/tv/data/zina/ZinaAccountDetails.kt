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
    private val nestedObjectKeys = listOf("data", "account", "result", "user", "details")

    fun parse(responseBody: String?, moshi: Moshi): ZinaAccountDetails? {
        if (responseBody.isNullOrBlank()) return null
        val parsed = try {
            moshi.adapter(Any::class.java).fromJson(responseBody)
        } catch (_: IOException) {
            return null
        } catch (_: com.squareup.moshi.JsonDataException) {
            return null
        }
        val root = parsed as? Map<*, *> ?: return null
        val candidates = buildList {
            add(root)
            nestedObjectKeys.forEach { key ->
                (root[key] as? Map<*, *>)?.let(::add)
            }
        }
        val details = ZinaAccountDetails(
            status = candidates.firstString("status"),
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
}
