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
import com.android.car.settings.R
import com.android.car.settings.preferenceservice.ItemizableStore
import com.android.car.settings.preferenceservice.PreferenceScreenRegistry
import com.android.car.settings.preferenceservice.preferencescreen.ScreenCategory

/**
 * Delegate that handles Network/Mobile Data settings by reusing core PreferenceControllers.
 */
class NetworkDeviceState(context: Context) :
    WritableDeviceState(ScreenCategory.NETWORK, context) {

    override val appFunctionCategory: String = "NETWORK"

    override suspend fun provideStates(): List<PerScreenDeviceStates> {
        return discoverDeviceStates()
    }

    override suspend fun provideMetadata(): List<InternalPerScreenMetadata> {
        return discoverMetadata()
    }

    override fun getScreenItemizationType(screenKey: String): String? {
        return when (screenKey) {
            context.getString(R.string.psk_bluetooth_device_details) -> "bluetooth_device"
            context.getString(R.string.psk_wifi_detail) -> "wifi_network"
            else -> super.getScreenItemizationType(screenKey)
        }
    }

    override fun getGlobalItemizations(): List<ItemizationType> {
        return getStoreItemizations(context)
    }

    private fun getStoreItemizations(context: Context): List<ItemizationType> {
        val registry = PreferenceScreenRegistry.getInstance(context)
        val itemizations = mutableListOf<ItemizationType>()

        // Bluetooth devices
        val btScreenKey = context.getString(R.string.psk_bluetooth_device_details)
        val btScreen = registry.getExportedScreen(btScreenKey)
        val btConnectionKey = context.getString(R.string.pk_bluetooth_device_connection_state)
        val btStore = btScreen?.getStore(btConnectionKey)
        if (btStore is ItemizableStore) {
            btStore.getItems().forEach { (type, items) ->
                itemizations.add(
                    ItemizationType(
                        key = type,
                        values = items.map { ItemizationDetail(key = it.key, value = it.name) }
                    )
                )
            }
        }

        // Wifi networks
        val wifiScreenKey = context.getString(R.string.psk_wifi_detail)
        val wifiScreen = registry.getExportedScreen(wifiScreenKey)
        val wifiConnectionKey = context.getString(R.string.pk_wifi_details_action_buttons)
        val wifiStore = wifiScreen?.getStore(wifiConnectionKey)
        if (wifiStore is ItemizableStore) {
            wifiStore.getItems().forEach { (type, items) ->
                itemizations.add(
                    ItemizationType(
                        key = type,
                        values = items.map { ItemizationDetail(key = it.key, value = it.name) }
                    )
                )
            }
        }

        return itemizations
    }
}
