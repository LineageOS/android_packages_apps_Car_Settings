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

import androidx.appfunctions.AppFunctionSerializable

/**
 * Represents a localized string for a device setting name.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class LocalizedString(
    /** The English display string for the setting name. */
    val english: String,
    /** The localized display string for the setting name. */
    val localized: String
)

/**
 * Represents the current state of a specific device setting.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class DeviceStateItem(
    /** The unique identifier key for this setting. */
    val key: String,
    /** A description of what this setting controls. */
    val purpose: String,
    /** The localized name of the setting. */
    val name: LocalizedString,
    /** The current value of the setting, represented as a JSON string. */
    val jsonValue: String?,
    /** Optional hint text providing more context about the setting's state or effects. */
    val hintText: String?,
    /** Optional resource ID string for UI testing and focus navigation. */
    val resourceId: String? = null
)

/**
 * Represents a collection of device states grouped by a logical screen or category.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class PerScreenDeviceStates(
    /** The unique identifier for this screen. */
    val id: String,
    /** A description of the screen's content or category. */
    val description: String,
    /** The list of individual device state items on this screen. */
    val deviceStateItems: List<DeviceStateItem>,
    /** The Intent URI entry point for this screen (optional). */
    val intentUri: String? = null
)

/**
 * Core metadata for a setting returned by the [getDeviceStateMetadata] function.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class SettingMetadata(
    /** The unique identifier key for the setting. */
    val key: String,
    /** A description of what the setting controls. */
    val purpose: String,
    /** The localized name of the setting. */
    val name: LocalizedString,
    /** The sensitivity level of the setting (if any). */
    val sensitivity: String? = null,
    /** A JSON-formatted string describing the possible values for this setting. */
    val possibleValues: String? = null,
    /** Optional hint text providing more context about the setting. */
    val hint: String? = null,
    /** Optional resource ID string for UI testing and focus navigation. */
    val resourceId: String? = null
)

/**
 * Represents the request parameters for getting device state metadata.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class GetDeviceStateMetadataParams(
    /** Indicates if the request was initiated while unlocked. */
    val requestInitiatedWhileUnlocked: Boolean? = null
)

/**
 * Metadata for a logical Settings screen or section.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class PerScreenMetadata(
    /** A description of the screen's content or category. */
    val description: String,
    /** The type of itemization for this screen, if applicable. */
    val type: String? = null,
    /** The metadata for individual settings available on this screen. */
    val settingMetadata: List<SettingMetadata>
)

/**
 * Detail for a specific itemization option.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class ItemizationDetail(
    /** The key of the itemization detail. */
    val key: String,
    /** The value of the itemization detail. */
    val value: String
)

/**
 * Represents an itemization type, allowing structured modification of lists of settings.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class ItemizationType(
    /** The key identifying the itemization type. */
    val key: String,
    /** The specific details or values for this itemization type. */
    val values: List<ItemizationDetail>
)

/**
 * The top-level response containing device state metadata across multiple screens.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class DeviceStateMetadataResponse(
    /** A list of setting metadata grouped by logical screens. */
    val perScreenMetadata: List<PerScreenMetadata>,
    /** A list of itemization types available for modifying settings. */
    val itemizationTypes: List<ItemizationType>,
    /** The BCP 47 language tag of the active device locale. */
    val deviceLocale: String
)

/**
 * The summary of an action performed by a setter function (e.g., [setToValue]).
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class ActionSummary(
    /** The ID or key of the setting that was modified. */
    val id: String?,
    /** A human-readable string describing the result of the modification attempt. */
    val result: String
)
