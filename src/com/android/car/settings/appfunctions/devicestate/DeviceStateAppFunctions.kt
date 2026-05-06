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

    private var host: HeadlessFragmentHost? = null
    private var registry: DeviceStateRegistry? = null

    private fun getRegistry(appFunctionContext: AppFunctionContext): DeviceStateRegistry {
        val currentHost =
            host ?: HeadlessFragmentHost(appFunctionContext.context).also { host = it }
        return registry ?: DeviceStateRegistry(currentHost).also { registry = it }
    }

    /**
     * Provides information about settings and state of the device.
     *
     * Use [getSettingsInfo] when user wants to read settings state for a given categories.
     * @param categories the list of categories names.
     *
     * The categories can be one of the following:
     * * DISPLAY - Display settings - brightness level and other display related information.
     * * UNCATEGORIZED - All other settings that do not match existing category.
     *
     * Caller should determine which of the above categories are relevant to the user's query.
     * Multiple categories should be used in a single request if the match is unclear.
     */
    @AppFunction(isEnabled = false, isDescribedByKDoc = true)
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
     * Provides a list of writable device settings and their metadata.
     *
     * Use [getSettersList] when user wants to modify settings for a given categories on their device.
     * @param categories the list of categories names.
     *
     * @param categories the list of categories names.
     * @return list containing settings metadata that can be used to modify settings using [setToValue],
     * [offsetByValue], or [adjustByPercentage] methods.
     * Result may contain[itemization] field. In that case the setting is composite and setters should use
     * the [itemization_keys] argument to address the correct part of it.
     * For examples key may reference a audio channel to adjust a volume or device that we need to connect to.
     */
    @AppFunction(isEnabled = false, isDescribedByKDoc = true)
    suspend fun getSettersList(
        appFunctionContext: AppFunctionContext
    ): SettersListResult {
        val registry = getRegistry(appFunctionContext)
        val metadataResponse = fetchMetadata(registry)

        return metadataResponse.toSettersListResult()
    }

    private suspend fun fetchMetadata(registry: DeviceStateRegistry): DeviceStateMetadataResponse {
        val combinedMetadata = registry.getAllDelegates().flatMap { it.provideMetadata() }

        return DeviceStateMetadataResponse(
            perScreenMetadata = combinedMetadata,
            deviceLocale = Locale.getDefault().toLanguageTag(),
        )
    }

    /**
     * Sets a device setting to a specific value.
     *
     * Use [setToValue] to modify a setting to a specific value. This could be used to toggle a setting to "True" or "False" or set a numerical or percentage setting to a very specific value like "0" or "100%".
     * To get values of the input parameters you must always call [getSettersList] first.
     *
     */
    @AppFunction(isEnabled = false, isDescribedByKDoc = true)
    suspend fun setToValue(
        appFunctionContext: AppFunctionContext,
        key: String,
        value: String,
        itemization_keys: List<String>? = null
    ): ActionSummary {
        val registry = getRegistry(appFunctionContext)
        val modifier = findModifierForKey(registry, key)
        return modifier?.setToValue(key, value, itemization_keys)
            ?: ActionSummary(id = key, result = "Setting $key to $value is not supported")
    }

    /**
     * Offsets a numeric device setting by a specific value.
     *
     * Use [offsetByValue] to offset a numeric setting value. This could be used to increase or decrease a setting by a specific amount.
     * To get values of the input parameters you must always call [getSettersList] first.
     *
     */
    @AppFunction(isEnabled = false, isDescribedByKDoc = true)
    suspend fun offsetByValue(
        appFunctionContext: AppFunctionContext,
        key: String,
        offset: Double,
        itemization_keys: List<String>? = null
    ): ActionSummary {
        val registry = getRegistry(appFunctionContext)
        val modifier = findModifierForKey(registry, key)
        return modifier?.offsetByValue(key, offset, itemization_keys)
            ?: ActionSummary(id = key, result = "Offsetting $key by $offset is not supported")
    }

    /**
     * Adjusts a numeric device setting by a percentage.
     *
     * Use [adjustByPercentage] to adjust a numeric setting by a percentage. This could be used to increase or decrease a setting by a percentage relative to its current value or range.
     * To get values of the input parameters you must always call [getSettersList] first.
     *
     */
    @AppFunction(isEnabled = false, isDescribedByKDoc = true)
    suspend fun adjustByPercentage(
        appFunctionContext: AppFunctionContext,
        key: String,
        percentage: Int,
        itemization_keys: List<String>? = null
    ): ActionSummary {
        val registry = getRegistry(appFunctionContext)
        val modifier = findModifierForKey(registry, key)
        return modifier?.adjustByPercentage(key, percentage, itemization_keys)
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
}
