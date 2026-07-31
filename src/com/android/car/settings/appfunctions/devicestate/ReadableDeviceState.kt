/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.android.car.settings.appfunctions.devicestate

import android.content.Context
import android.util.Log
import com.android.car.settings.R
import com.android.car.settings.preferenceservice.ItemizableStore
import com.android.car.settings.preferenceservice.PreferenceScreenRegistry
import com.android.car.settings.preferenceservice.preference.BasePreferenceMetadata
import com.android.car.settings.preferenceservice.preference.ExportedPreference
import com.android.car.settings.preferenceservice.preferencescreen.ScreenCategory
import com.android.settingslib.datastore.KeyValueStore
import java.util.Locale

/**
 * Parent class for internal logic delegates that retrieve device setting values.
 *
 * Implementations should override the `fetchStatesInternal` method to return the current state
 * of settings in their specific category.
 */
abstract class ReadableDeviceState(
    val category: ScreenCategory,
    context: Context
) : DeviceStateDelegateBase(context) {

    companion object {
        private const val TAG = "ReadableDeviceState"
    }

    /**
     * Internal method to be implemented by subclasses to retrieve the list of states.
     */
    abstract suspend fun provideStates(): List<PerScreenDeviceStates>

    protected open fun discoverDeviceStates(): List<PerScreenDeviceStates> {
        val statesList = mutableListOf<PerScreenDeviceStates>()
        val registry = PreferenceScreenRegistry.getInstance(context)
        val screenKeys = getScreenKeysForCategory(category)
        for (screenKey in screenKeys) {
            val exportedScreen = registry.getExportedScreen(screenKey)
            if (exportedScreen != null) {
                Log.d(TAG, "Found exported screen for key: $screenKey")
                val deviceStateItems = exportedScreen.preferenceHierarchy.map { meta ->
                    val store = exportedScreen.getStore(meta.key)
                    val value = meta.valueType?.let { type ->
                        store?.getValue(meta.key, type)
                    }
                    val jsonValue = value?.toString()

                    DeviceStateItem(
                        key = meta.key,
                        purpose = context.getString(meta.purpose),
                        name = toLocalizedString(context.getString(meta.title)),
                        jsonValue = jsonValue,
                        hintText = if (meta.hint != 0) context.getString(meta.hint) else "",
                        resourceId = meta.keyIdEntryName
                    )
                }
                statesList.add(
                    PerScreenDeviceStates(
                        id = screenKey,
                        description = context.getString(exportedScreen.titleStringRes),
                        deviceStateItems = deviceStateItems,
                        intentUri = exportedScreen.intentUri ?: ""
                    )
                )
            }
        }
        return statesList
    }

    protected open fun discoverMetadata(): List<InternalPerScreenMetadata> {
        val metadataList = mutableListOf<InternalPerScreenMetadata>()
        val registry = PreferenceScreenRegistry.getInstance(context)
        val screenKeys = getScreenKeysForCategory(category)
        for (screenKey in screenKeys) {
            val exportedScreen = registry.getExportedScreen(screenKey)
            if (exportedScreen != null) {
                Log.d(TAG, "Found exported screen for key: $screenKey")
                val deviceStateItemsMetadata = exportedScreen.preferenceHierarchy.map { meta ->
                    DeviceStateItemMetadata(
                        key = meta.key,
                        purpose = context.getString(meta.purpose),
                        name = toLocalizedString(context.getString(meta.title)),
                        sensitivity = null,
                        possibleValues = meta.possibleValues,
                        hint = if (meta.hint != 0) context.getString(meta.hint) else "",
                        resourceId = meta.keyIdEntryName
                    )
                }
                metadataList.add(
                    InternalPerScreenMetadata(
                        id = screenKey,
                        description = context.getString(exportedScreen.titleStringRes),
                        type = getScreenItemizationType(screenKey),
                        deviceStateItemsMetadata = deviceStateItemsMetadata,
                        intentUri = exportedScreen.intentUri ?: ""
                    )
                )
            }
        }
        return metadataList
    }

    private fun getScreenKeysForCategory(category: ScreenCategory): List<String> {
        return when (category) {
            ScreenCategory.DISPLAY -> listOf(
                // Display settings (top-level)
                context.getString(R.string.pk_display_settings_entry)
            )
            ScreenCategory.NETWORK -> listOf(
                // Network & Internet (top-level)
                context.getString(R.string.psk_network_and_internet),
                // WiFi settings (toggle and list of networks)
                context.getString(R.string.psk_wifi_list),
                // WiFi tethering (Hotspot)
                context.getString(R.string.psk_wifi_tether),
                // Mobile network settings
                context.getString(R.string.psk_mobile_network),
                // Bluetooth settings
                context.getString(R.string.psk_bluetooth_settings),
                // Bluetooth device details
                context.getString(R.string.psk_bluetooth_device_details),
                // Wifi details
                context.getString(R.string.psk_wifi_detail),
            )
            ScreenCategory.SOUND -> listOf(
                // Sound settings
                context.getString(R.string.psk_sound_settings)
            )
            ScreenCategory.NOTIFICATIONS -> listOf(
                // Application details
                context.getString(R.string.psk_application_details)
            )
            ScreenCategory.PRIVACY -> listOf(
                // Location access (infotainment app toggle and required apps)
                context.getString(R.string.psk_location_access),
                // Microphone access
                context.getString(R.string.psk_microphone_access),
                // Camera access
                context.getString(R.string.psk_camera_access)
            )
            ScreenCategory.ACCESSIBILITY -> listOf(
                // Captions settings
                context.getString(R.string.psk_captions_settings)
            )
            ScreenCategory.PROFILE_MANAGEMENT -> listOf(
                context.getString(R.string.psk_profile_management)
            )
            ScreenCategory.UNCATEGORIZED -> emptyList()
            else -> emptyList()
        }
    }

    /**
     * Entry point for retrieving the device state response.
     */
    suspend fun fetchStates(): DeviceStateResponse {
        return DeviceStateResponse(
            perScreenDeviceStates = provideStates(),
            deviceLocale = Locale.getDefault().toLanguageTag(),
        )
    }

    private fun toLocalizedString(value: String): LocalizedString {
        return LocalizedString(
            english = value,
            localized = value,
        )
    }

    protected fun resolveKey(
        store: KeyValueStore,
        key: String,
        itemizationKeys: List<String>?
    ): String {
        return if (store is ItemizableStore && itemizationKeys != null) {
            store.getKeyCoder().encode(itemizationKeys)
        } else {
            key
        }
    }

    protected fun getValueFromStore(
        store: KeyValueStore,
        meta: BasePreferenceMetadata,
        key: String,
        itemizationKeys: List<String>?
    ): Any? {
        val valueType = meta.valueType ?: return null
        val resolvedKey = resolveKey(store, key, itemizationKeys)
        return store.getValue(resolvedKey, valueType)
    }

    open suspend fun getSettingValue(
        key: String,
        itemizationKeys: List<String>?
    ): DeviceStateItem {
        val exportedPref = getExportedPreference(key)
            ?: throw IllegalArgumentException("Setting $key is not supported")

        val store = exportedPref.preferenceStorage
        val meta = exportedPref.metadata

        val value = getValueFromStore(store, meta, key, itemizationKeys)
        val jsonValue = value?.toString()

        return DeviceStateItem(
            key = key,
            purpose = context.getString(meta.purpose),
            name = localizedString(meta.title),
            jsonValue = jsonValue,
            hintText = if (meta.hint != 0) context.getString(meta.hint) else ""
        )
    }

    open fun handlesKey(key: String): Boolean =
        getExportedPreference(key) != null

    protected fun getExportedPreference(key: String): ExportedPreference? {
        val registry = PreferenceScreenRegistry.getInstance(context)
        return registry.getExportedPreference(key)
    }
}
