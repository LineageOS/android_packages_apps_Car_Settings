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
        return if (screenKey == context.getString(R.string.psk_bluetooth_device_details)) {
            "bluetooth_device"
        } else {
            super.getScreenItemizationType(screenKey)
        }
    }

    override fun getGlobalItemizations(): List<ItemizationType> {
        return getStoreItemizations(context)
    }

    private fun getStoreItemizations(context: Context): List<ItemizationType> {
        val registry = PreferenceScreenRegistry.getInstance(context)
        val screenKey = context.getString(
            com.android.car.settings.R.string.psk_bluetooth_device_details
        )
        val exportedScreen = registry.getExportedScreen(screenKey) ?: return emptyList()

        val connectionStateKey = context.getString(
            com.android.car.settings.R.string.pk_bluetooth_device_connection_state
        )
        val store = exportedScreen.getStore(connectionStateKey)

        if (store is ItemizableStore) {
            return store.getItems().map { (type, items) ->
                ItemizationType(
                    key = type,
                    values = items.map { item ->
                        ItemizationDetail(key = item.key, value = item.name)
                    }
                )
            }
        }
        return emptyList()
    }
}
