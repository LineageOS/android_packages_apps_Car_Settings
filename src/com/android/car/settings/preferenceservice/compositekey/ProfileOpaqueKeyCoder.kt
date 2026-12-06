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

package com.android.car.settings.preferenceservice.compositekey

import com.android.settingslib.metadata.ValidatedKeyParameters

/**
 * Type-safe helper for encoding and decoding opaque keys parameterized by profile_id.
 */
class ProfileOpaqueKeyCoder(val baseKey: String) {

    val rawCoder = OpaqueKeyCoder(baseKey, CommonKeyParameters.PROFILE_ID_SCHEMA)

    /** Encodes a raw profile ID into a validated setting URI. */
    fun encode(profileId: Int): String = rawCoder.encode(listOf(profileId.toString()))

    /** Decodes an opaque setting URI and returns the profile_id, or null if invalid. */
    fun decodeProfileId(key: String): Int? {
        val validatedParams: ValidatedKeyParameters = rawCoder.decode(key) ?: return null
        return validatedParams.get(CommonKeyParameters.PARAM_PROFILE_ID)?.toIntOrNull()
    }
}
