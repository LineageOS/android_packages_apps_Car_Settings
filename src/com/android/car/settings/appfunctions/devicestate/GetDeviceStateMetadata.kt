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

import android.app.appfunctions.AppFunctionException
import android.app.appfunctions.ExecuteAppFunctionRequest
import android.app.appfunctions.ExecuteAppFunctionResponse
import android.os.CancellationSignal
import android.os.OutcomeReceiver
import com.android.car.settings.R
import com.google.android.appfunctions.schema.common.v1.devicestate.DeviceStateItemMetadata
import com.google.android.appfunctions.schema.common.v1.devicestate.DeviceStateMetadataResponse
import com.google.android.appfunctions.schema.common.v1.devicestate.PerScreenMetadata
import java.util.Locale

/** Implementation of the getDeviceStateMetadata app function. */
open class GetDeviceStateMetadata(del: Delegate) : AppFunctionBase("getDeviceStateMetadata", del) {

    override fun onExecuteAppFunction(
        request: ExecuteAppFunctionRequest,
        signal: CancellationSignal,
        callback: OutcomeReceiver<ExecuteAppFunctionResponse?, AppFunctionException?>,
    ) {
        val metadata =
            DeviceStateMetadataResponse(
                perScreenMetadata = perScreenMetadata(),
                deviceLocale = Locale.getDefault().toLanguageTag(),
            )
        val response = buildResponse(metadata)
        callback.onResult(response)
    }

    fun perScreenMetadata(): List<PerScreenMetadata> {
        val preferences = delegate.getTopLevelPreferences()
        val metadataList = mutableListOf<PerScreenMetadata>()
        for (preference in preferences) {
            if ((preference.screenType != ScreenType.UNDEFINED) && (preference.fragment != null)) {
                val fragment = delegate.getDeviceStateScreenDataProvider(preference.fragment)
                val metadata = fragment?.buildPerScreenMetadata(delegate.getContext())
                if (metadata != null) {
                    metadataList.add(metadata)
                }
            }
        }
        metadataList.add(buildInvisibleScreen())
        return metadataList
    }

    protected fun buildInvisibleScreen(): PerScreenMetadata {
        return PerScreenMetadata(
            id = getString(R.string.invisible_screen_id),
            description = getString(R.string.invisible_screen_hint),
            intentUri = null,
            deviceStateItemsMetadata = listOf(drivingStateMeta()),
        )
    }

    protected fun drivingStateMeta(): DeviceStateItemMetadata {
        val res = delegate.getContext().resources
        return deviceStateItemMetadata(
            delegate.getContext(),
            key = res.getString(R.string.invisible_screen_driving_state_key),
            purposeResId = R.string.invisible_screen_driving_state_purpose,
            name = res.getString(R.string.invisible_screen_driving_state_name),
            sensitiveResId = null,
            writable = null,
            possibleValues =
                res.getString(
                    R.string.invisible_screen_driving_state_values,
                    res.getString(R.string.invisible_screen_driving_state_driving),
                    res.getString(R.string.invisible_screen_driving_state_parked),
                ),
            R.string.invisible_screen_driving_state_hint,
        )
    }
}
