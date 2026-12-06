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

/**
 * The response containing the device state information across multiple screens.
 */
data class DeviceStateResponse(
    /** A list of device states grouped by screen. */
    val perScreenDeviceStates: List<PerScreenDeviceStates>,
    /** The current locale of the device. */
    val deviceLocale: String
)

/**
 * Metadata describing a specific device setting, including whether it can be modified.
 */
data class DeviceStateItemMetadata(
    /** The unique identifier key for this setting. */
    val key: String,
    /** A description of what this setting controls. */
    val purpose: String,
    /** The localized name of the setting. */
    val name: LocalizedString,
    /** The sensitivity level of the setting (if any). */
    val sensitivity: String?,
    /** A JSON-formatted string representing the possible values this setting can accept. */
    val possibleValues: String?,
    /** Hint text providing more context about the setting. */
    val hint: String?,
    /** Optional resource ID string for UI testing and focus navigation. */
    val resourceId: String? = null
)

/**
 * Metadata describing a collection of setting metadata grouped by a logical screen.
 */
data class InternalPerScreenMetadata(
    /** The unique identifier for this screen. */
    val id: String,
    /** A description of the screen's content or category. */
    val description: String,
    /** The list of metadata for individual device state items on this screen. */
    val deviceStateItemsMetadata: List<DeviceStateItemMetadata>,
    /** The type of itemization for this screen, if applicable. */
    val type: String? = null,
    /** The Intent URI entry point for this screen (optional). */
    val intentUri: String? = null
)

/**
 * The response containing the setting metadata across multiple screens.
 */
data class InternalDeviceStateMetadataResponse(
    /** A list of setting metadata grouped by screen. */
    val perScreenMetadata: List<InternalPerScreenMetadata>,
    /** A list of itemization types available for modifying settings. */
    val itemizations: List<ItemizationType>,
    /** The current locale of the device. */
    val deviceLocale: String
)
