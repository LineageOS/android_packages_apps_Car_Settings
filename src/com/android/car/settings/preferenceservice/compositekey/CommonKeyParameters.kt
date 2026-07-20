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

package com.android.car.settings.preferenceservice.compositekey

import com.android.car.settings.R
import com.android.settingslib.metadata.KeyParametersSchema
import com.android.settingslib.metadata.preferencesapi.types.AnyString

/**
 * Reusable key parameter schemas used across CarSettings preferences.
 */
object CommonKeyParameters {

    /** Query parameter name for package-scoped settings. */
    const val PARAM_PACKAGE_NAME = "package_name"

    /** Query parameter name for profile-scoped settings. */
    const val PARAM_PROFILE_ID = "profile_id"

    /** Query parameter name for Wi-Fi network-scoped settings. */
    const val PARAM_WIFI_KEY = "wifi_key"

    /** Standard schema for settings parameterized by an application package_name. */
    @JvmField
    val PACKAGE_NAME_SCHEMA = KeyParametersSchema {
        parameter(
            PARAM_PACKAGE_NAME,
            R.string.common_package_name_parameter_purpose,
            required = true,
            type = AnyString,
        )
    }

    /** Standard schema for settings parameterized by a profile ID. */
    @JvmField
    val PROFILE_ID_SCHEMA = KeyParametersSchema {
        parameter(
            PARAM_PROFILE_ID,
            R.string.profile_id_purpose,
            required = true,
            type = AnyString,
        )
    }

    /** Standard schema for settings parameterized by a Wi-Fi network key. */
    @JvmField
    val WIFI_KEY_SCHEMA =
        KeyParametersSchema {
            parameter(
                PARAM_WIFI_KEY,
                R.string.wifi_network_key_purpose,
                required = true,
                type = AnyString,
            )
        }
}
