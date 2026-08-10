/*
 * Copyright (C) 2026 The Android Open Source Project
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

package com.android.car.settings.bluetooth.togglestate

import android.content.Context
import com.android.car.settings.R
import com.android.car.settings.preferenceservice.preference.BaseTogglePreferenceMetadata
import com.android.settingslib.metadata.KeyParametersSchema
import com.android.settingslib.metadata.preferencesapi.types.AnyString

/**
 * Metadata for Bluetooth connection preferences.
 */
class BluetoothConnectionMetadata @JvmOverloads constructor(
    override val context: Context,
    override val key: String = context.getString(R.string.pk_bluetooth_device_connection_state)
) : BaseTogglePreferenceMetadata {

    override val keyIdRes: Int
        get() = R.id.pk_bluetooth_device_connection_state

    override val keyStringRes: Int
        get() = R.string.pk_bluetooth_device_connection_state

    override val purpose: Int
        get() = R.string.bluetooth_connection_state_purpose

    override val title: Int
        get() = R.string.connect

    override val keyParametersSchema: KeyParametersSchema
        get() = KEY_PARAMETERS_SCHEMA

    companion object {
        val KEY_PARAMETERS_SCHEMA = KeyParametersSchema {
            parameter(
                "device_address",
                R.string.bluetooth_device_address_purpose,
                required = true,
                type = AnyString
            )
        }
    }
}
