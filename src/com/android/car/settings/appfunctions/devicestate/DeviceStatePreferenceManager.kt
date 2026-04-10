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
import com.google.android.appfunctions.schema.common.v1.devicestate.DeviceStateItem
import com.google.android.appfunctions.schema.common.v1.devicestate.DeviceStateItemMetadata
import com.google.android.appfunctions.schema.common.v1.devicestate.SetDeviceStateItemResponse

/** Allows app functions to be connected to components that manage the preferences. */
interface DeviceStatePreferenceManager {

    fun isReadOnly(): Boolean

    /** Returns a [DeviceStateItemMetadata] for the preference controlled by this manager. */
    fun getDeviceStateItemMetadata(context: Context): DeviceStateItemMetadata

    /** Returns a [DeviceStateItem] for the preference controlled by this manager. */
    fun getDeviceStateItem(context: Context): DeviceStateItem

    /**
     * Returns a [SetDeviceStateItemResponse] for the preference controlled by this manager after
     * changing its value depending on the given [SetterHelper].
     */
    fun changeValue(helper: SetterHelper): SetDeviceStateItemResponse
}
