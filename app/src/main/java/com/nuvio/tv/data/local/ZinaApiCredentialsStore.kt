package com.nuvio.tv.data.local

import android.content.Context
import com.nuvio.tv.core.profile.ProtectedProfilePreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.security.GeneralSecurityException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
internal data class ZinaApiCredentials(
    val apiHash: String = "",
    val apiKey: String = "",
    val appAuthToken: String = ""
) {
    fun normalized() = copy(
        apiHash = apiHash.trim(),
        apiKey = apiKey.trim(),
        appAuthToken = appAuthToken.trim()
    )

    fun isEmpty() = apiHash.isBlank() && apiKey.isBlank() && appAuthToken.isBlank()
}

@Singleton
class ZinaApiCredentialsStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val protectedPreferences = ProtectedProfilePreferences(
        context = context,
        name = PREFERENCES_NAME,
        keyAlias = KEY_ALIAS
    )
    private val json = Json { ignoreUnknownKeys = true }

    internal suspend fun load(): ZinaApiCredentials = withContext(Dispatchers.IO) {
        val stored = protectedPreferences.read(DEVICE_SCOPE_ID)
            ?: return@withContext ZinaApiCredentials()
        try {
            json.decodeFromString<ZinaApiCredentials>(stored)
        } catch (exception: SerializationException) {
            throw IOException("Saved Zina API credentials could not be read.", exception)
        }
    }

    internal suspend fun save(credentials: ZinaApiCredentials) = withContext(Dispatchers.IO) {
        val normalized = credentials.normalized()
        val serialized = if (normalized.isEmpty()) null else json.encodeToString(normalized)
        try {
            protectedPreferences.write(DEVICE_SCOPE_ID, serialized)
        } catch (exception: GeneralSecurityException) {
            throw IOException("Zina API credentials could not be stored securely.", exception)
        }
    }

    private companion object {
        const val DEVICE_SCOPE_ID = 0
        const val PREFERENCES_NAME = "zina_api_credentials"
        const val KEY_ALIAS = "com.nuvio.tv.zina.api.credentials"
    }
}
