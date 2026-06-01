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
import com.android.car.settings.preferenceservice.preference.BasePreferenceMetadata
import com.android.settingslib.metadata.KeyParametersSchema
import com.android.settingslib.metadata.preferencesapi.types.AnyString

/**
 * Metadata for Bluetooth connection preferences.
 */
class BluetoothConnectionMetadata @JvmOverloads constructor(
    context: Context,
    override val key: String = context.getString(R.string.pk_bluetooth_device_connection_state)
) : BasePreferenceMetadata {

    override val purpose: Int
        get() = R.string.bluetooth_connection_state_content_description

    override val title: Int
        get() = R.string.connect

    override fun getValueType(): Class<*> = Boolean::class.javaObjectType

    override fun getKeyParametersSchema(): KeyParametersSchema {
        return KEY_PARAMETERS_SCHEMA
    }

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
