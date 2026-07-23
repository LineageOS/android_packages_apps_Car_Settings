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

package com.android.car.settings.integration.appfunctions

/**
 * Declares target package and method signatures for Car Settings AppFunctions. Defined using
 * Kotlin object feature to cleanly group each signature into nested objects.
 */
object DeviceStateSignatures {

    const val PACKAGE_NAME = "com.android.car.settings"

    object GetSettingsInfo {
        const val FUNCTION_ID =
            "$PACKAGE_NAME.appfunctions.devicestate.DeviceStateAppFunctions#getSettingsInfo"
        const val PARAM_CATEGORIES = "categories"
    }

    object LaunchIntent {
        const val FUNCTION_ID =
            "$PACKAGE_NAME.appfunctions.devicestate.DeviceStateAppFunctions#launchIntent"
        const val PARAM_INTENT_URI = "intentUri"
    }

    object GetSettingValue {
        const val FUNCTION_ID =
            "$PACKAGE_NAME.appfunctions.devicestate.DeviceStateAppFunctions#getSettingValue"
        const val PARAM_KEY = "key"
        const val PARAM_ITEMIZATION_KEYS = "itemizationKeys"
    }

    object GetDeviceStateMetadata {
        const val FUNCTION_ID =
            "$PACKAGE_NAME.appfunctions.devicestate.DeviceStateAppFunctions#getDeviceStateMetadata"
    }

    object SetToValue {
        const val FUNCTION_ID =
            "$PACKAGE_NAME.appfunctions.devicestate.DeviceStateAppFunctions#setToValue"
        const val PARAM_KEY = "key"
        const val PARAM_VALUE = "value"
        const val PARAM_ITEMIZATION_KEYS = "itemizationKeys"
    }

    object OffsetByValue {
        const val FUNCTION_ID =
            "$PACKAGE_NAME.appfunctions.devicestate.DeviceStateAppFunctions#offsetByValue"
        const val PARAM_KEY = "key"
        const val PARAM_OFFSET = "offset"
        const val PARAM_ITEMIZATION_KEYS = "itemizationKeys"
    }

    object AdjustByPercentage {
        const val FUNCTION_ID =
            "$PACKAGE_NAME.appfunctions.devicestate.DeviceStateAppFunctions#adjustByPercentage"
        const val PARAM_KEY = "key"
        const val PARAM_PERCENTAGE = "percentage"
        const val PARAM_ITEMIZATION_KEYS = "itemizationKeys"
    }
}
