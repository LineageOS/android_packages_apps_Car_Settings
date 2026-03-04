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

import android.app.appsearch.GenericDocument
import android.util.Log
import com.google.android.appfunctions.schema.common.v1.devicestate.AdjustNumericDeviceStateItemByPercentageParams
import com.google.android.appfunctions.schema.common.v1.devicestate.OffsetNumericDeviceStateItemByValueParams
import com.google.android.appfunctions.schema.common.v1.devicestate.SetDeviceStateItemParams

/**
 * A wrapper class for the different types of device state setter params. It accepts a
 * GenericDocument and parses it according to the provided {@link SetDeviceStateAfType}.
 */
class SetterHelper(private val afType: SetDeviceStateAfType, unparsedParams: GenericDocument) {

    private val key: String
    private val setItemParams: SetDeviceStateItemParams?
    private val offsetByValueParams: OffsetNumericDeviceStateItemByValueParams?
    private val adjustByPercentageParams: AdjustNumericDeviceStateItemByPercentageParams?

    init {
        when (afType) {
            SetDeviceStateAfType.SET_ITEM -> {
                setItemParams = parseSetDeviceStateItemParams(unparsedParams)
                offsetByValueParams = null
                adjustByPercentageParams = null
                key = setItemParams.key
            }
            SetDeviceStateAfType.OFFSET_BY_VALUE -> {
                setItemParams = null
                offsetByValueParams = parseOffsetNumericDeviceStateItemByValueParams(unparsedParams)
                adjustByPercentageParams = null
                key = offsetByValueParams.key
            }
            SetDeviceStateAfType.ADJUST_BY_PERCENTAGE -> {
                setItemParams = null
                offsetByValueParams = null
                adjustByPercentageParams =
                    parseAdjustNumericDeviceStateItemByPercentageParams(unparsedParams)
                key = adjustByPercentageParams.key
            }
        }
    }

    fun getAfType(): SetDeviceStateAfType {
        return afType
    }

    fun getSetItemParams(): SetDeviceStateItemParams {
        return setItemParams!!
    }

    fun getOffsetByValueParams(): OffsetNumericDeviceStateItemByValueParams {
        return offsetByValueParams!!
    }

    fun getAdjustByPercentageParams(): AdjustNumericDeviceStateItemByPercentageParams {
        return adjustByPercentageParams!!
    }

    /** Returns the non-parametrized preference key. */
    fun getKey(): String {
        return key
    }

    private fun parseSetDeviceStateItemParams(params: GenericDocument): SetDeviceStateItemParams {
        val unparsedParams =
            requireNotNull(params.getPropertyDocument(SET_DEVICE_STATE_ITEM_PARAMS)) {
                "Missing setDeviceStateItemParams in the request: $params"
            }
        Log.i(TAG, "Found setDeviceStateItemParams: $unparsedParams")
        val key =
            requireNotNull(unparsedParams.getPropertyString(PREFERENCE_KEY)) {
                "Missing key in the params: $unparsedParams"
            }
        val itemizationKeys =
            unparsedParams.getPropertyStringArray(ITEMIZATION_KEYS)?.toList() ?: emptyList()
        val value =
            requireNotNull(unparsedParams.getPropertyString(VALUE)) {
                "Missing value in the params: $unparsedParams"
            }
        val requestInitiatedWhileUnlocked =
            unparsedParams.getPropertyBoolean(REQUEST_INITIATED_WHILE_UNLOCKED)
        return SetDeviceStateItemParams(
            key = key,
            value = value,
            itemizationKeys = itemizationKeys,
            requestInitiatedWhileUnlocked = requestInitiatedWhileUnlocked,
        )
    }

    private fun parseOffsetNumericDeviceStateItemByValueParams(
        params: GenericDocument
    ): OffsetNumericDeviceStateItemByValueParams {
        val unparsedParams =
            requireNotNull(
                params.getPropertyDocument(OFFSET_NUMERIC_DEVICE_STATE_ITEM_BY_VALUE_PARAMS)
            ) {
                "Missing offsetNumericDeviceStateItemByValueParams in the request: $params"
            }
        Log.i(TAG, "Found offsetNumericDeviceStateItemByValueParams: $unparsedParams")
        val key =
            requireNotNull(unparsedParams.getPropertyString(PREFERENCE_KEY)) {
                "Missing key in the params: $unparsedParams"
            }
        val itemizationKeys =
            unparsedParams.getPropertyStringArray(ITEMIZATION_KEYS)?.toList() ?: emptyList()
        val valueAdjustment =
            requireNotNull(unparsedParams.getPropertyDouble(VALUE_ADJUSTMENT)) {
                "Missing valueAdjustment in the params: $unparsedParams"
            }
        val requestInitiatedWhileUnlocked =
            unparsedParams.getPropertyBoolean(REQUEST_INITIATED_WHILE_UNLOCKED)
        return OffsetNumericDeviceStateItemByValueParams(
            key = key,
            valueAdjustment = valueAdjustment,
            itemizationKeys = itemizationKeys,
            requestInitiatedWhileUnlocked = requestInitiatedWhileUnlocked,
        )
    }

    private fun parseAdjustNumericDeviceStateItemByPercentageParams(
        params: GenericDocument
    ): AdjustNumericDeviceStateItemByPercentageParams {
        val unparsedParams =
            requireNotNull(
                params.getPropertyDocument(ADJUST_NUMERIC_DEVICE_STATE_ITEM_BY_PERCENTAGE_PARAMS)
            ) {
                "Missing adjustNumericDeviceStateItemByPercentageParams in the request: $params"
            }
        Log.i(TAG, "Found adjustNumericDeviceStateItemByPercentageParams: $unparsedParams")
        val key =
            requireNotNull(unparsedParams.getPropertyString(PREFERENCE_KEY)) {
                "Missing key in the params: $unparsedParams"
            }
        val itemizationKeys =
            unparsedParams.getPropertyStringArray(ITEMIZATION_KEYS)?.toList() ?: emptyList()
        val percentageAdjustment =
            requireNotNull(unparsedParams.getPropertyLong(PERCENTAGE_ADJUSTMENT).toInt()) {
                "Missing valueAdjustment in the params: $unparsedParams"
            }
        val requestInitiatedWhileUnlocked =
            unparsedParams.getPropertyBoolean(REQUEST_INITIATED_WHILE_UNLOCKED)
        return AdjustNumericDeviceStateItemByPercentageParams(
            key = key,
            percentageAdjustment = percentageAdjustment,
            itemizationKeys = itemizationKeys,
            requestInitiatedWhileUnlocked = requestInitiatedWhileUnlocked,
        )
    }

    companion object {
        private const val TAG = "SetterHelper"

        private const val SET_DEVICE_STATE_ITEM_PARAMS = "setDeviceStateItemParams"
        private const val OFFSET_NUMERIC_DEVICE_STATE_ITEM_BY_VALUE_PARAMS =
            "offsetNumericDeviceStateItemByValueParams"
        private const val ADJUST_NUMERIC_DEVICE_STATE_ITEM_BY_PERCENTAGE_PARAMS =
            "adjustNumericDeviceStateItemByPercentageParams"

        private const val PREFERENCE_KEY = "key"
        private const val ITEMIZATION_KEYS = "itemizationKeys"
        private const val VALUE = "value"
        private const val VALUE_ADJUSTMENT = "valueAdjustment"
        private const val PERCENTAGE_ADJUSTMENT = "percentageAdjustment"
        private const val REQUEST_INITIATED_WHILE_UNLOCKED = "requestInitiatedWhileUnlocked"
    }
}
