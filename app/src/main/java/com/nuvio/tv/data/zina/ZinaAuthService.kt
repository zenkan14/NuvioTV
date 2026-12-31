package com.nuvio.tv.data.zina

import android.os.Build
import com.nuvio.tv.BuildConfig
import com.nuvio.tv.data.local.ZinaDevicePreferences
import kotlinx.coroutines.flow.first
import okhttp3.ResponseBody
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ZinaAuthService @Inject constructor(
    private val preferences: ZinaDevicePreferences,
    private val api: ZinaAuthApi
) {
    suspend fun login(parameters: Map<String, String> = emptyMap()): Response<ResponseBody> {
        val macAddress = preferences.resolvedMacAddress.first()
        val authenticationParameters = LinkedHashMap(parameters)
        BuildConfig.ZINA_API_HASH.takeIf(String::isNotBlank)?.let {
            authenticationParameters["hash"] = it
        }
        BuildConfig.ZINA_API_KEY.takeIf(String::isNotBlank)?.let {
            authenticationParameters["key"] = it
        }
        return api.login(
            parameters = zinaLoginParameters(
                parameters = authenticationParameters,
                resolvedMacAddress = macAddress,
                deviceModel = Build.MODEL,
                apiLevel = Build.VERSION.SDK_INT.toString()
            ),
            userId = MacAddress.normalize(macAddress)
                ?: throw IllegalStateException("Resolved Zina MAC address is not valid."),
            platform = ZINA_PLATFORM,
            appAuthToken = BuildConfig.ZINA_APP_AUTH_TOKEN.takeIf(String::isNotBlank)
        )
    }
}

internal const val ZINA_PLATFORM = "android_shark_tv_v4"

internal fun zinaLoginParameters(
    parameters: Map<String, String>,
    resolvedMacAddress: String,
    deviceModel: String = "Android",
    apiLevel: String = "0"
): Map<String, String> {
    val macAddress = MacAddress.normalize(resolvedMacAddress)
        ?: throw IllegalStateException("Resolved Zina MAC address is not valid.")
    val result = linkedMapOf(
        "app" to ZINA_PLATFORM,
        "ac" to "0000000000",
        "model" to ZINA_PLATFORM,
        "version" to "1.0.2",
        "device" to deviceModel.ifBlank { "Android" },
        "api" to apiLevel
    )
    parameters.forEach { (key, value) ->
        if (!key.equals("target", ignoreCase = true) &&
            !key.equals("device_id", ignoreCase = true) &&
            !key.equals("mc", ignoreCase = true)
        ) {
            result[key] = value
        }
    }
    result["target"] = "login"
    result["device_id"] = macAddress
    result["mc"] = macAddress
    return result
}
