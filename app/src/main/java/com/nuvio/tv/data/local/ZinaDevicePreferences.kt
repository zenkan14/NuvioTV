package com.nuvio.tv.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.nuvio.tv.data.zina.MacAddress
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ZinaDevicePreferences @Inject constructor(
    @ApplicationContext context: Context
) {
    private val store: DataStore<Preferences> = PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
    ) {
        context.preferencesDataStoreFile("zina_device_prefs")
    }

    private val customMacAddressKey = stringPreferencesKey("custom_mac_address")

    val resolvedMacAddress: Flow<String> = store.data.map { preferences ->
        MacAddress.normalize(preferences[customMacAddressKey]) ?: MacAddress.FALLBACK
    }

    suspend fun saveCustomMacAddress(value: String) {
        val normalized = MacAddress.normalize(value)
            ?: throw IllegalArgumentException("MAC address must use AA:BB:CC:DD:EE:FF format.")
        store.edit { preferences ->
            preferences[customMacAddressKey] = normalized
        }
    }
}
