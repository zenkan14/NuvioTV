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
    private val customMacAddressesKey = stringPreferencesKey("custom_mac_addresses")
    private val selectedMacAddressKey = stringPreferencesKey("selected_mac_address")

    val savedMacAddresses: Flow<List<String>> = store.data.map { preferences ->
        preferences.savedMacAddresses()
    }

    val resolvedMacAddress: Flow<String> = store.data.map { preferences ->
        MacAddress.resolveSavedAddress(
            addresses = preferences.savedMacAddresses(),
            selectedAddress = preferences[selectedMacAddressKey]
        )
    }

    suspend fun saveCustomMacAddress(value: String) {
        val normalized = MacAddress.normalize(value)
            ?: throw IllegalArgumentException("MAC address must use AA:BB:CC:DD:EE:FF format.")
        store.edit { preferences ->
            val addresses = preferences.savedMacAddresses().toMutableList()
            if (normalized !in addresses) {
                addresses += normalized
            }
            preferences[customMacAddressesKey] = addresses.joinToString("\n")
            preferences[selectedMacAddressKey] = normalized
            preferences.remove(customMacAddressKey)
        }
    }

    suspend fun selectMacAddress(value: String) {
        val normalized = MacAddress.normalize(value)
            ?: throw IllegalArgumentException("MAC address must use AA:BB:CC:DD:EE:FF format.")
        store.edit { preferences ->
            require(normalized in preferences.savedMacAddresses()) {
                "Cannot select a MAC address that has not been saved."
            }
            preferences[selectedMacAddressKey] = normalized
        }
    }

    suspend fun removeMacAddress(value: String) {
        val normalized = MacAddress.normalize(value)
            ?: throw IllegalArgumentException("MAC address must use AA:BB:CC:DD:EE:FF format.")
        store.edit { preferences ->
            val remaining = preferences.savedMacAddresses().filterNot { it == normalized }
            preferences[customMacAddressesKey] = remaining.joinToString("\n")
            if (MacAddress.normalize(preferences[selectedMacAddressKey]) !in remaining) {
                if (remaining.isEmpty()) {
                    preferences.remove(selectedMacAddressKey)
                } else {
                    preferences[selectedMacAddressKey] = remaining.first()
                }
            }
            preferences.remove(customMacAddressKey)
        }
    }

    private fun Preferences.savedMacAddresses(): List<String> =
        MacAddress.savedAddresses(
            serialized = this[customMacAddressesKey],
            legacyAddress = this[customMacAddressKey]
        )
}
