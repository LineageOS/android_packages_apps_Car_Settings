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

import androidx.appfunctions.AppFunctionContext
import androidx.appfunctions.service.AppFunction
import java.util.Locale

/**
 * Entry point for the device_assistance AppFunctions.
 * This class maps high-level agent requests to internal logic delegates using a shared [HeadlessFragmentHost].
 */
class DeviceStateAppFunctions {

    private var registry: DeviceStateRegistry? = null

    private fun getRegistry(appFunctionContext: AppFunctionContext): DeviceStateRegistry {
        val context = appFunctionContext.context
        return registry ?: DeviceStateRegistry(context).also { registry = it }
    }

    /**
     * Provides information about settings and state of the device.
     *
     * Use [getSettingsInfo] when user wants to read settings state for a given categories.
     * @param categories the list of categories names.
     *
     * The categories can be one of the following:
     * * DISPLAY - Display settings (brightness, etc.).
     * * NETWORK - Network settings (Wi-Fi, Hotspot, etc.).
     * * UNCATEGORIZED - All other settings.
     *
     * Caller should determine which of the above categories are relevant to the user's query.
     * Multiple categories should be used in a single request if the match is unclear.
     */
    @AppFunction(isEnabled = true, isDescribedByKDoc = true)
    suspend fun getSettingsInfo(
        appFunctionContext: AppFunctionContext,
        categories: List<String>
    ): List<PerScreenDeviceStates> {
        val results = mutableListOf<PerScreenDeviceStates>()
        val registry = getRegistry(appFunctionContext)

        for (category in categories) {
            val response = registry.getDelegateForCategory(category)?.fetchStates()
            response?.perScreenDeviceStates?.let { results.addAll(it) }
        }
        return results
    }

    /**
     * Retrieves the current value of a specific device setting.
     *
     * Use [getSettingValue] when the user wants to read the state of a specific setting.
     * To get the valid keys, you should typically call [getDeviceStateMetadata] or [getSettingsInfo] first.
     *
     * @param key The unique identifier key for the setting.
     * @param itemizationKeys Optional list of keys to address a specific part of a composite setting.
     *                         For example, a Bluetooth device MAC address.
     */
    @AppFunction(isEnabled = true, isDescribedByKDoc = true)
    suspend fun getSettingValue(
        appFunctionContext: AppFunctionContext,
        key: String,
        itemizationKeys: List<String>? = null
    ): DeviceStateItem {
        val registry = getRegistry(appFunctionContext)
        val reader = findReaderForKey(registry, key)
            ?: throw IllegalArgumentException("Setting $key is not readable")
        return reader.getSettingValue(key, itemizationKeys)
    }

    /**
     * Provides a list of device settings and their metadata across logical screens.
     *
     * Use [getDeviceStateMetadata] when user wants to discover available settings or modify settings for given categories on their device.
     * Result may contain [itemizationTypes] field. In that case the setting is composite and agents should use
     * the [itemizationKeys] argument to address the correct part of it.
     * For example key may reference an audio channel to adjust volume or a Bluetooth device to connect to.
     */
    @AppFunction(isEnabled = true, isDescribedByKDoc = true)
    suspend fun getDeviceStateMetadata(
        appFunctionContext: AppFunctionContext
    ): DeviceStateMetadataResponse {
        val registry = getRegistry(appFunctionContext)
        val metadataResponse = fetchMetadata(registry)

        return metadataResponse.toPublicModel()
    }

    private suspend fun fetchMetadata(
        registry: DeviceStateRegistry
    ): InternalDeviceStateMetadataResponse {
        val combinedMetadata = registry.getAllDelegates().flatMap { it.provideMetadata() }
        val combinedItemizations = registry.getAllDelegates()
            .flatMap { it.getGlobalItemizations() }
            .distinctBy { it.key }

        return InternalDeviceStateMetadataResponse(
            perScreenMetadata = combinedMetadata,
            itemizations = combinedItemizations,
            deviceLocale = Locale.getDefault().toLanguageTag(),
        )
    }

    /**
     * Sets a device setting to a specific value.
     *
     * Use [setToValue] to modify a setting to a specific value. This could be used to toggle a setting to "True" or "False" or set a numerical or percentage setting to a very specific value like "0" or "100%".
     * To get values of the input parameters you must always call [getDeviceStateMetadata] first.
     *
     */
    @AppFunction(isEnabled = true, isDescribedByKDoc = true)
    suspend fun setToValue(
        appFunctionContext: AppFunctionContext,
        key: String,
        value: String,
        itemizationKeys: List<String>? = null
    ): ActionSummary {
        val registry = getRegistry(appFunctionContext)
        val modifier = findModifierForKey(registry, key)
        return modifier?.setToValue(key, value, itemizationKeys)
            ?: ActionSummary(id = key, result = "Setting $key to $value is not supported")
    }

    /**
     * Offsets a numeric device setting by a specific value.
     *
     * Use [offsetByValue] to offset a numeric setting value. This could be used to increase or decrease a setting by a specific amount.
     * To get values of the input parameters you must always call [getDeviceStateMetadata] first.
     *
     */
    @AppFunction(isEnabled = false, isDescribedByKDoc = true)
    suspend fun offsetByValue(
        appFunctionContext: AppFunctionContext,
        key: String,
        offset: Double,
        itemizationKeys: List<String>? = null
    ): ActionSummary {
        val registry = getRegistry(appFunctionContext)
        val modifier = findModifierForKey(registry, key)
        return modifier?.offsetByValue(key, offset, itemizationKeys)
            ?: ActionSummary(id = key, result = "Offsetting $key by $offset is not supported")
    }

    /**
     * Adjusts a numeric device setting by a percentage.
     *
     * Use [adjustByPercentage] to adjust a numeric setting by a percentage. This could be used to increase or decrease a setting by a percentage relative to its current value or range.
     * To get values of the input parameters you must always call [getDeviceStateMetadata] first.
     *
     */
    @AppFunction(isEnabled = false, isDescribedByKDoc = true)
    suspend fun adjustByPercentage(
        appFunctionContext: AppFunctionContext,
        key: String,
        percentage: Int,
        itemizationKeys: List<String>? = null
    ): ActionSummary {
        val registry = getRegistry(appFunctionContext)
        val modifier = findModifierForKey(registry, key)
        return modifier?.adjustByPercentage(key, percentage, itemizationKeys)
            ?: ActionSummary(
                id = key,
                result = "Adjusting $key by $percentage% is not supported"
            )
    }

    private fun findModifierForKey(
        registry: DeviceStateRegistry,
        key: String
    ): WritableDeviceState? {
        return registry.getWritableDelegates().firstOrNull { it.handlesKey(key) }
    }

    private fun findReaderForKey(
        registry: DeviceStateRegistry,
        key: String
    ): ReadableDeviceState? {
        return registry.getAllDelegates()
            .filterIsInstance<ReadableDeviceState>()
            .firstOrNull { it.handlesKey(key) }
    }
}
