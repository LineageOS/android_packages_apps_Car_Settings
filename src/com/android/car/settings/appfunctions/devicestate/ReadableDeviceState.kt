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

import android.util.Log
import com.android.car.settings.common.ScreenCategory
import java.util.Locale

/**
 * Parent class for internal logic delegates that retrieve device setting values.
 *
 * Implementations should override the `fetchStatesInternal` method to return the current state
 * of settings in their specific category.
 */
abstract class ReadableDeviceState(
    val category: ScreenCategory,
    host: AppFunctionHost
) : DeviceStateDelegateBase(host) {

    companion object {
        private const val TAG = "ReadableDeviceState"
    }

    /**
     * Internal method to be implemented by subclasses to retrieve the list of states.
     */
    abstract suspend fun provideStates(): List<PerScreenDeviceStates>

    /**
     * Default implementation that discovers states from core fragments based on [category].
     */
    protected open fun discoverDeviceStates(): List<PerScreenDeviceStates> {
        val preferences = host.getTopLevelPreferences()
        val statesList = mutableListOf<PerScreenDeviceStates>()
        val context = host.getContext()
        for (preference in preferences) {
            if ((category == preference.screenType) && (preference.fragment != null)) {
                val key = preference.key
                val title = preference.title?.toString()
                if (key == null || title == null) {
                    Log.w(
                        TAG,
                        "Skipping preference for category $category due to missing key or " +
                            "title: key=$key, title=$title"
                    )
                    continue
                }
                val provider = host.getDeviceStateMetadataProvider(preference.fragment)
                val metadata = provider?.getSettingsMetadata(context)
                if (metadata != null) {
                    val deviceStateItems = metadata.map { meta ->
                        DeviceStateItem(
                            key = meta.key,
                            purpose = meta.purpose,
                            name = toLocalizedString(meta.name),
                            jsonValue = meta.jsonValue,
                            hintText = meta.hint
                        )
                    }
                    statesList.add(
                        PerScreenDeviceStates(
                            id = key,
                            description = title,
                            deviceStateItems = deviceStateItems
                        )
                    )
                }
            }
        }
        return statesList
    }

    /**
     * Default implementation that discovers metadata from core fragments based on [category].
     */
    protected open fun discoverMetadata(): List<PerScreenMetadata> {
        val preferences = host.getTopLevelPreferences()
        val metadataList = mutableListOf<PerScreenMetadata>()
        val context = host.getContext()
        for (preference in preferences) {
            if ((category == preference.screenType) && (preference.fragment != null)) {
                val key = preference.key
                val title = preference.title?.toString()
                if (key == null || title == null) {
                    Log.w(
                        TAG,
                        "Skipping preference for category $category due to missing key or " +
                            "title: key=$key, title=$title"
                    )
                    continue
                }
                val provider = host.getDeviceStateMetadataProvider(preference.fragment)
                val metadata = provider?.getSettingsMetadata(context)
                if (metadata != null) {
                    val deviceStateItemsMetadata = metadata.map { meta ->
                        DeviceStateItemMetadata(
                            key = meta.key,
                            purpose = meta.purpose,
                            name = toLocalizedString(meta.name),
                            sensitivity = null,
                            possibleValues = meta.possibleValues,
                            hint = meta.hint
                        )
                    }
                    metadataList.add(
                        PerScreenMetadata(
                            id = key,
                            description = title,
                            deviceStateItemsMetadata = deviceStateItemsMetadata
                        )
                    )
                }
            }
        }
        return metadataList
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
}
