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

/**
 * Metadata for Bluetooth Internet Access profile preference.
 */
class BluetoothProfileInternetAccessMetadata @JvmOverloads constructor(
    override val context: Context,
    override val key: String = context.getString(R.string.pk_bluetooth_profile_internet_access)
) : BaseTogglePreferenceMetadata {

    override val keyIdRes: Int
        get() = R.id.pk_bluetooth_profile_internet_access

    override val keyStringRes: Int
        get() = R.string.pk_bluetooth_profile_internet_access

    override val purpose: Int
        get() = R.string.bluetooth_profile_internet_access_purpose

    override val title: Int
        get() = R.string.bluetooth_profile_internet_access

    override val keyParametersSchema: KeyParametersSchema
        get() = BluetoothConnectionMetadata.KEY_PARAMETERS_SCHEMA
}
