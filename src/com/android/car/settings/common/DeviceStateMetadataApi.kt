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

package com.android.car.settings.common

import android.content.Context

/** Result of an action performed on a preference from an external source. */
data class PreferenceActionResult(
    val isSuccess: Boolean,
    val currentValue: String? = null,
    val errorMessage: String? = null
)

/** Interface for components that can modify preference values from external requests. */
interface PreferenceValueModifier {
    fun getValue(): String
    fun setValue(value: String): PreferenceActionResult
    fun isReadOnly(): Boolean
}

/** Interface for components that can expose a range of values. */
interface RangeValueModifier : PreferenceValueModifier {
    fun getMin(): Int
    fun getMax(): Int
    fun getStep(): Int
}

/** Metadata for a preference that can be exposed externally. */
data class DeviceStatePreferenceMetadata(
    val key: String,
    val name: String,
    val purpose: String,
    val hint: String,
    val possibleValues: String? = null,
    val isWritable: Boolean = true,
    val jsonValue: String? = null
)

/** Interface for screens (Fragments) to expose their settings state and metadata. */
interface DeviceStateMetadataProvider {
    /** Returns metadata for all settings on this screen. */
    fun getSettingsMetadata(context: Context): List<DeviceStatePreferenceMetadata>

    /** Returns the current value of a specific setting as a JSON string. */
    fun getSettingValue(context: Context, key: String): String?
}

/** Categorization for settings screens, used to route external requests. */
enum class ScreenCategory(val value: Int) {
    UNDEFINED(0),
    UNCATEGORIZED(1),
    STORAGE(2),
    BATTERY(3),
    MOBILE_DATA_USAGE(4),
    PERMISSIONS(5),
    NOTIFICATIONS(6),
    WELL_BEING(7),
    APPS(8),
    DISPLAY(9),
    NETWORK(10);

    companion object {
        @JvmStatic
        fun fromInt(value: Int) = entries.firstOrNull { it.value == value } ?: UNDEFINED
    }
}
