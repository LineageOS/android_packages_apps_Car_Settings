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
import com.google.android.appfunctions.schema.common.v1.devicestate.DeviceStateResponse
import com.google.android.appfunctions.schema.common.v1.devicestate.PerScreenDeviceStates
import java.util.Locale

/**
 * Parent class for any app function returning a {@link DeviceStateResponse} which is a List of
 * PerScreenDeviceStates.
 */
open class GetDeviceState(val screenType: ScreenType, id: String, delegate: Delegate) :
    AppFunctionBase(id, delegate) {

    protected open fun perScreenDeviceStates(): MutableList<PerScreenDeviceStates> {
        val preferences = delegate.getTopLevelPreferences()
        val statesList = mutableListOf<PerScreenDeviceStates>()
        for (preference in preferences) {
            if ((screenType == preference.screenType) && (preference.fragment != null)) {
                val fragment = delegate.getDeviceStateScreenDataProvider(preference.fragment)
                val states = fragment?.buildPerScreenDeviceStates(delegate.getContext())
                if (states != null) {
                    statesList.add(states)
                }
            }
        }
        return statesList
    }

    final override fun onExecuteAppFunction(
        request: ExecuteAppFunctionRequest,
        signal: CancellationSignal,
        callback: OutcomeReceiver<ExecuteAppFunctionResponse?, AppFunctionException?>,
    ) {
        val deviceState =
            DeviceStateResponse(
                perScreenDeviceStates = perScreenDeviceStates(),
                deviceLocale = Locale.getDefault().toLanguageTag(),
            )
        val response = buildResponse(deviceState)
        callback.onResult(response)
    }
}
