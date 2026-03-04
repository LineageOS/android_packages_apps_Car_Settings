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
import android.content.res.Configuration
import com.google.android.appfunctions.schema.common.v1.devicestate.DeviceStateItem
import com.google.android.appfunctions.schema.common.v1.devicestate.DeviceStateItemMetadata
import com.google.android.appfunctions.schema.common.v1.devicestate.LocalizedString
import com.google.android.appfunctions.schema.common.v1.devicestate.PerScreenDeviceStates
import com.google.android.appfunctions.schema.common.v1.devicestate.PerScreenMetadata
import com.google.android.appfunctions.schema.common.v1.devicestate.SetDeviceStateItemResponse
import java.util.Locale

/**
 * Represents the type of screen a TopLevelPreference can link to. The integer values must match the
 * enum values defined in res/values/attrs.xml for TopLevelPreference_screenType.
 */
enum class ScreenType(val value: Int) {
    UNDEFINED(0),
    UNCATEGORIZED(1),
    STORAGE(2),
    BATTERY(3),
    MOBILE_DATA_USAGE(4),
    PERMISSIONS(5),
    NOTIFICATIONS(6),
    WELL_BEING(7),
    APPS(8);

    companion object {
        fun fromInt(value: Int) = entries.firstOrNull { it.value == value } ?: UNDEFINED
    }
}

/**
 * Creates a [PerScreenMetadata] object.
 *
 * @param id The unique identifier for the screen.
 * @param description A description of the screen.
 * @param intentUri An optional Intent URI to launch the screen.
 * @return A [PerScreenMetadata] instance.
 */
fun perScreenMetadata(
    context: Context,
    id: Int,
    description: Int,
    intentUri: Int?,
    deviceStateItemsMetadata: List<DeviceStateItemMetadata>,
): PerScreenMetadata {
    return PerScreenMetadata(
        id = context.getString(id),
        description = context.getString(description),
        intentUri = if (intentUri != null) context.getString(intentUri) else null,
        deviceStateItemsMetadata = deviceStateItemsMetadata,
    )
}

/** Creates a [DeviceStateItemMetadata] object. */
fun deviceStateItemMetadata(
    context: Context,
    key: String,
    purposeResId: Int,
    name: String,
    sensitiveResId: Int?,
    writable: Boolean?,
    possibleValues: String?,
    hintResId: Int,
): DeviceStateItemMetadata {
    return DeviceStateItemMetadata(
        key = key,
        purpose = context.getString(purposeResId),
        name = todoLocalizedString(name),
        sensitivity = if (sensitiveResId != null) context.getString(sensitiveResId) else null,
        writable = writable,
        possibleValues = possibleValues,
        hintText = context.getString(hintResId),
    )
}

fun perScreenDeviceStates(
    context: Context,
    id: Int,
    description: Int,
    intentUri: Int?,
    deviceStateItems: List<DeviceStateItem>,
): PerScreenDeviceStates {
    return PerScreenDeviceStates(
        id = context.getString(id),
        description = context.getString(description),
        intentUri = if (intentUri != null) context.getString(intentUri) else null,
        deviceStateItems = deviceStateItems,
    )
}

fun deviceStateItem(
    context: Context,
    keyResId: Int,
    purposeResId: Int,
    name: String,
    hintResId: Int,
    jsonValue: String,
): DeviceStateItem {
    return DeviceStateItem(
        key = context.getString(keyResId),
        purpose = context.getString(purposeResId),
        name = todoLocalizedString(name),
        jsonValue = jsonValue,
        hintText = context.getString(hintResId),
    )
}

fun setDeviceStateItemResponse(
    isSuccessful: Boolean,
    currentValue: String,
    failureReason: String?,
): SetDeviceStateItemResponse {
    return SetDeviceStateItemResponse(
        isSuccessful = isSuccessful,
        currentValue = currentValue,
        failureReason = failureReason,
    )
}

private fun todoLocalizedString(value: String): LocalizedString {
    return LocalizedString(
        english = value, // TODO: we need the non localized string for english!
        localized = value,
    )
}

private fun localizedString(context: Context, resId: Int): LocalizedString {
    val englishContext: Context by lazy { // TODO: clean this AI mess.
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(Locale.ENGLISH)
        context.createConfigurationContext(configuration)
    }
    return LocalizedString(
        english = englishContext.resources.getString(resId),
        localized = context.resources.getString(resId),
    )
}
