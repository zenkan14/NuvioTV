package com.nuvio.tv.data.zina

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
        return api.login(zinaLoginParameters(parameters, macAddress))
    }
}

internal fun zinaLoginParameters(
    parameters: Map<String, String>,
    resolvedMacAddress: String
): Map<String, String> {
    val macAddress = MacAddress.normalize(resolvedMacAddress)
        ?: throw IllegalStateException("Resolved Zina MAC address is not valid.")
    val result = LinkedHashMap<String, String>()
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
