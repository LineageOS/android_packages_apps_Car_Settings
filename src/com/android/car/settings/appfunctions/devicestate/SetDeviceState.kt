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
import com.android.car.settings.common.Logger
import com.google.android.appfunctions.schema.common.v1.devicestate.SetDeviceStateItemResponse

/** AppFunctions for setting device state. */
enum class SetDeviceStateAfType(val functionId: String) {

    SET_ITEM("setDeviceStateItem"),
    ADJUST_BY_PERCENTAGE("adjustNumericDeviceStateItemByPercentage"),
    OFFSET_BY_VALUE("offsetNumericDeviceStateItemByValue");

    companion object {
        fun fromId(functionId: String): SetDeviceStateAfType? {
            return entries.firstOrNull { it.functionId == functionId }
        }
    }
}

class SetDeviceState(val afType: SetDeviceStateAfType, delegate: Delegate) :
    AppFunctionBase(afType.functionId, delegate) {

    private companion object {
        val LOG = Logger(SetDeviceState::class.java)
    }

    override fun onExecuteAppFunction(
        request: ExecuteAppFunctionRequest,
        cancellationSignal: CancellationSignal,
        callback: OutcomeReceiver<ExecuteAppFunctionResponse?, AppFunctionException?>,
    ) {
        LOG.d(
            "onExecuteAppFunction " + request.functionIdentifier + " params: " + request.parameters
        )

        val helper = SetterHelper(afType, request.parameters)
        val controller = delegate.getDeviceStatePreferenceManager(helper.getKey())
        if (controller == null) {
            sendError(R.string.set_device_state_controller_not_found, helper, callback)
            return
        } else if (controller.isReadOnly()) {
            sendError(R.string.set_device_state_controller_read_ony, helper, callback)
            return
        } else {
            val stateResponse = controller.changeValue(helper)
            val response = buildResponse(stateResponse)
            callback.onResult(response)
        }
    }

    private fun sendError(
        errorResId: Int,
        helper: SetterHelper,
        callback: OutcomeReceiver<ExecuteAppFunctionResponse?, AppFunctionException?>,
    ) {
        val ctx = delegate.getContext()
        val stateResponse =
            SetDeviceStateItemResponse(
                isSuccessful = false,
                currentValue = ctx.getString(R.string.set_device_state_current_value_unknown),
                failureReason = ctx.getString(errorResId, helper.getKey()),
            )

        callback.onResult(buildResponse(stateResponse))
    }
}
