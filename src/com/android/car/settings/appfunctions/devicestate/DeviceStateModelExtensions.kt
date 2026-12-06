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
 * Extension functions to map internal device state models to public AppFunction models.
 */

fun InternalDeviceStateMetadataResponse.toPublicModel(): DeviceStateMetadataResponse {
    return DeviceStateMetadataResponse(
        perScreenMetadata = this.perScreenMetadata.map { it.toPublicModel() },
        itemizationTypes = this.itemizations,
        deviceLocale = this.deviceLocale
    )
}

fun InternalPerScreenMetadata.toPublicModel(): PerScreenMetadata {
    return PerScreenMetadata(
        description = this.description,
        type = this.type,
        settingMetadata = this.deviceStateItemsMetadata.map { it.toPublicModel() }
    )
}

fun DeviceStateItemMetadata.toPublicModel(): SettingMetadata {
    return SettingMetadata(
        key = this.key,
        purpose = this.purpose,
        name = this.name,
        sensitivity = this.sensitivity,
        possibleValues = this.possibleValues,
        hint = this.hint,
        resourceId = this.resourceId
    )
}
