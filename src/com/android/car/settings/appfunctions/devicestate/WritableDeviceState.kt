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

import com.android.car.settings.common.PreferenceValueModifier
import com.android.car.settings.common.ScreenCategory
import kotlin.math.roundToInt

/**
 * Base class for logic delegates that can both retrieve and modify device setting values.
 */
abstract class WritableDeviceState(
    category: ScreenCategory,
    host: AppFunctionHost
) : ReadableDeviceState(category, host) {

    override val isWritableByDefault: Boolean = true

    /**
     * Returns true if this delegate handles the given key, either manually or via a preference controller.
     */
    open fun handlesKey(key: String): Boolean = getModifier(key) != null

    /**
     * Sets the setting with the given key to a specific value.
     */
    open suspend fun setToValue(
        key: String,
        value: String,
        itemizationKeys: List<String>?
    ): ActionSummary {
        val modifier = getModifier(key)
            ?: return ActionSummary(id = key, result = "Setting $key to $value is not supported")

        val response = modifier.setValue(value)
        return ActionSummary(
            id = key,
            result = if (response.isSuccess) {
                "Successfully set $key to $value"
            } else {
                "Failed to set $key: ${response.errorMessage}"
            }
        )
    }

    /**
     * Offsets the numeric setting with the given key by a specific amount.
     */
    open suspend fun offsetByValue(
        key: String,
        offset: Double,
        itemizationKeys: List<String>?
    ): ActionSummary {
        val modifier = getModifier(key)
            ?: return ActionSummary(
                id = key,
                result = "Offsetting $key by $offset is not supported")

        val currentValStr = modifier.getValue()
        val currentVal = currentValStr.toDoubleOrNull()
            ?: return ActionSummary(
                id = key,
                result = "Failed to offset $key: current value '$currentValStr' is not numeric"
            )

        val newValue = (currentVal + offset).roundToInt()
        val response = modifier.setValue(newValue.toString())
        return ActionSummary(
            id = key,
            result = if (response.isSuccess) {
                "Successfully offset $key by $offset (new value: $newValue)"
            } else {
                "Failed to offset $key: ${response.errorMessage}"
            }
        )
    }

    /**
     * Adjusts the numeric setting with the given key by a specified percentage.
     */
    open suspend fun adjustByPercentage(
        key: String,
        percentage: Int,
        itemizationKeys: List<String>?
    ): ActionSummary {
        val modifier = getModifier(key)
            ?: return ActionSummary(
                id = key,
                result = "Adjusting $key by $percentage% is not supported"
            )

        val currentValStr = modifier.getValue()
        val currentVal = currentValStr.toDoubleOrNull()
            ?: return ActionSummary(
                id = key,
                result = "Failed to adjust $key: current value '$currentValStr' is not numeric"
            )

        val newValue = if (currentVal == 0.0 && percentage > 0) {
            // If current is 0, we treat percentage as absolute for convenience
            percentage.toDouble()
        } else {
            currentVal * (1.0 + percentage.toDouble() / 100.0)
        }.roundToInt()

        val response = modifier.setValue(newValue.toString())
        return ActionSummary(
            id = key,
            result = if (response.isSuccess) {
                "Successfully adjusted $key by $percentage% (new value: $newValue)"
            } else {
                "Failed to adjust $key: ${response.errorMessage}"
            }
        )
    }

    protected fun getModifier(key: String): PreferenceValueModifier? {
        var modifier = host.getPreferenceValueModifier(key)
        if (modifier == null) {
            discoverDeviceStates()
            modifier = host.getPreferenceValueModifier(key)
        }
        return modifier
    }
}
