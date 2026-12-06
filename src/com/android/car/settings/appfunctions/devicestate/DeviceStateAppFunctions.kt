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
import android.content.Intent
import android.os.UserHandle
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunction
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import com.android.car.settings.trampoline.SettingsLaunchpadActivity
import java.util.Locale

/**
 * Entry point for the device_assistance AppFunctions.
 * This class maps high-level agent requests to internal logic delegates using a shared [HeadlessFragmentHost].
 */
@RequiresApi(36)
@AppFunctionServiceEntryPoint(
    serviceName = "DeviceStateAppFunctionService",
    appFunctionXmlFileName = "app_functions"
)
abstract class DeviceStateAppFunctions : AppFunctionService() {

    private var registry: DeviceStateRegistry? = null

    private fun getRegistry(context: Context): DeviceStateRegistry {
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
     * * SOUND - Sound and volume settings.
     * * NOTIFICATIONS - Notification settings.
     * * PRIVACY - Privacy and permissions settings.
     * * ACCESSIBILITY - Accessibility settings.
     * * PROFILE_MANAGEMENT - User profile management settings.
     * * UNCATEGORIZED - All other settings.
     *
     * Caller should determine which of the above categories are relevant to the user's query.
     * Multiple categories should be used in a single request if the match is unclear.
     */
    @AppFunction(isEnabled = true, isDescribedByKDoc = true)
    suspend fun getSettingsInfo(
        categories: List<String>
    ): List<PerScreenDeviceStates> {
        val results = mutableListOf<PerScreenDeviceStates>()
        val registry = getRegistry(this)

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
        key: String,
        itemizationKeys: List<String>? = null
    ): DeviceStateItem {
        val registry = getRegistry(this)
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
    suspend fun getDeviceStateMetadata(): DeviceStateMetadataResponse {
        val registry = getRegistry(this)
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
        key: String,
        value: String,
        itemizationKeys: List<String>? = null
    ): ActionSummary {
        val registry = getRegistry(this)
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
    @AppFunction(isEnabled = true, isDescribedByKDoc = true)
    suspend fun offsetByValue(
        key: String,
        offset: Double,
        itemizationKeys: List<String>? = null
    ): ActionSummary {
        val registry = getRegistry(this)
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
    @AppFunction(isEnabled = true, isDescribedByKDoc = true)
    suspend fun adjustByPercentage(
        key: String,
        percentage: Int,
        itemizationKeys: List<String>? = null
    ): ActionSummary {
        val registry = getRegistry(this)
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

    /**
     * Launches an intent on the device.
     *
     * Use [launchIntent] to open a specific settings screen when direct modification is not supported
     * and the setting is read-only. The intent URI should be obtained from [getSettingsInfo].
     *
     * @param intentUri The intent URI to launch.
     */
    @AppFunction(isEnabled = true, isDescribedByKDoc = true)
    suspend fun launchIntent(
        intentUri: String
    ): ActionSummary {
        try {
            val normalizedUri =
                if (intentUri.startsWith("#Intent;")) "intent:$intentUri" else intentUri
            val parsedIntent = Intent.parseUri(normalizedUri, Intent.URI_INTENT_SCHEME)
            if (!SUPPORTED_INTENT_ACTIONS.contains(parsedIntent.action)) {
                return ActionSummary(
                    id = "launch_intent",
                    result = "FAILED_UNSAFE_INTENT: ${parsedIntent.action}"
                )
            }

            when (parsedIntent.action) {
                SettingsLaunchpadActivity.ACTION_LAUNCH_SETTINGS_PAGES -> {
                    val screenKey = parsedIntent.getStringExtra(
                        SettingsLaunchpadActivity.EXTRA_SCREEN_KEY
                    )
                    if (screenKey != null) {
                        // Recreate intent to prevent Intent Redirection vulnerabilities (e.g. selector injection).
                        val safeIntent = Intent(
                            SettingsLaunchpadActivity.ACTION_LAUNCH_SETTINGS_PAGES
                        ).apply {
                            setClass(
                                this@DeviceStateAppFunctions,
                                SettingsLaunchpadActivity::class.java
                            )
                            putExtra(SettingsLaunchpadActivity.EXTRA_SCREEN_KEY, screenKey)
                            putExtra(Intent.EXTRA_USER_ID, getUserId())
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        startActivity(safeIntent)
                        return ActionSummary(id = "launch_intent", result = "SUCCESS")
                    } else {
                        return ActionSummary(
                            id = "launch_intent",
                            result = "FAILED_MALFORMED_INTENT: missing screen_key"
                        )
                    }
                }
                Intent.ACTION_MANAGE_APP_PERMISSION -> {
                    val packageName = parsedIntent.getStringExtra(Intent.EXTRA_PACKAGE_NAME)
                    val permissionGroup =
                        parsedIntent.getStringExtra(Intent.EXTRA_PERMISSION_GROUP_NAME)
                    val userId = parsedIntent.getIntExtra(Intent.EXTRA_USER_ID, getUserId())

                    if (packageName != null && permissionGroup != null) {
                        val safeIntent = Intent(Intent.ACTION_MANAGE_APP_PERMISSION).apply {
                            putExtra(Intent.EXTRA_PACKAGE_NAME, packageName)
                            putExtra(Intent.EXTRA_PERMISSION_GROUP_NAME, permissionGroup)
                            putExtra(Intent.EXTRA_USER, UserHandle.of(userId))
                            putExtra(Intent.EXTRA_USER_ID, userId)
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        startActivity(safeIntent)
                        return ActionSummary(id = "launch_intent", result = "SUCCESS")
                    } else {
                        return ActionSummary(
                            id = "launch_intent",
                            result =
                                "FAILED_MALFORMED_INTENT: missing package_name or permission_group"
                        )
                    }
                }
                else -> {
                    return ActionSummary(
                        id = "launch_intent",
                        result = "FAILED_UNSAFE_INTENT: ${parsedIntent.action}"
                    )
                }
            }
        } catch (e: Exception) {
            return ActionSummary(
                id = "launch_intent",
                result = "FAILED_EXCEPTION: ${e.message ?: e.javaClass.simpleName}"
            )
        }
    }

    companion object {
        val SUPPORTED_INTENT_ACTIONS: Set<String> = setOf(
            SettingsLaunchpadActivity.ACTION_LAUNCH_SETTINGS_PAGES,
            Intent.ACTION_MANAGE_APP_PERMISSION
        )
    }
}
