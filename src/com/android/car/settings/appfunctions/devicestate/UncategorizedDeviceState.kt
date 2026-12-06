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
import com.android.car.settings.preferenceservice.preferencescreen.ScreenCategory

/** Implementation of the uncategorizedDeviceState app function. */
open class UncategorizedDeviceState(context: Context) :
    WritableDeviceState(ScreenCategory.UNCATEGORIZED, context) {

    override val appFunctionCategory: String = "UNCATEGORIZED"

    override fun handlesKey(key: String): Boolean {
        return key == getString(R.string.invisible_screen_driving_state_key) ||
            super.handlesKey(key)
    }

    companion object {
        private var isDriving = true
    }

    override suspend fun provideStates(): List<PerScreenDeviceStates> {
        val result = discoverDeviceStates().toMutableList()
        result.add(buildUncategorizedStates())
        return result
    }

    override suspend fun provideMetadata(): List<InternalPerScreenMetadata> {
        val result = discoverMetadata().toMutableList()
        result.add(buildUncategorizedMetadata())
        return result
    }

    protected fun buildUncategorizedMetadata(): InternalPerScreenMetadata {
        return InternalPerScreenMetadata(
            id = getString(R.string.invisible_screen_id),
            description = getString(R.string.invisible_screen_hint),
            deviceStateItemsMetadata = listOf(drivingStateMeta()),
        )
    }

    protected fun drivingStateMeta(): DeviceStateItemMetadata {
        val res = context.resources
        return DeviceStateItemMetadata(
            key = getString(R.string.invisible_screen_driving_state_key),
            purpose = getString(R.string.invisible_screen_driving_state_purpose),
            name = localizedString(R.string.invisible_screen_driving_state_name),
            sensitivity = null,
            possibleValues = String.format(
                res.getString(R.string.invisible_screen_driving_state_values),
                res.getString(R.string.invisible_screen_driving_state_driving),
                res.getString(R.string.invisible_screen_driving_state_parked)
            ),
            hint = getString(R.string.invisible_screen_driving_state_hint)
        )
    }

    protected fun buildUncategorizedStates(): PerScreenDeviceStates {
        return PerScreenDeviceStates(
            id = getString(R.string.invisible_screen_id),
            description = getString(R.string.invisible_screen_hint),
            deviceStateItems = listOf(drivingState()),
        )
    }

    protected fun drivingState(): DeviceStateItem {
        val stateResId =
            if (isDriving) {
                R.string.invisible_screen_driving_state_driving
            } else {
                R.string.invisible_screen_driving_state_parked
            }
        return DeviceStateItem(
            key = getString(R.string.invisible_screen_driving_state_key),
            purpose = getString(R.string.invisible_screen_driving_state_purpose),
            name = localizedString(R.string.invisible_screen_driving_state_name),
            jsonValue = getString(stateResId),
            hintText = getString(R.string.invisible_screen_driving_state_hint)
        )
    }

    override suspend fun setToValue(
        key: String,
        value: String,
        itemizationKeys: List<String>?
    ): ActionSummary {
        val drivingStateKey = getString(R.string.invisible_screen_driving_state_key)
        if (key == drivingStateKey || key == "Driving State") {
            val drivingValue = getString(R.string.invisible_screen_driving_state_driving)
            val parkedValue = getString(R.string.invisible_screen_driving_state_parked)

            when (value.uppercase()) {
                drivingValue.uppercase() -> isDriving = true
                parkedValue.uppercase() -> isDriving = false
                else -> return ActionSummary(
                    id = key,
                    result = "Error: Invalid value $value. Use $drivingValue or $parkedValue"
                )
            }

            return ActionSummary(id = key, result = "Successfully set $key to $value")
        }
        return super.setToValue(key, value, itemizationKeys)
    }
}
