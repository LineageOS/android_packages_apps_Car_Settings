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

package com.android.car.settings.preferenceservice.preference

import android.content.Context
import android.content.res.Resources.ID_NULL
import com.android.settingslib.metadata.KeyParametersSchema
import com.android.settingslib.metadata.PreferenceMetadata

/**
 * Base metadata for a preference based on SettingsLib's [PreferenceMetadata].
 * Returns stubbed values or raises Exceptions for operations not yet supported in CarSettings.
 */
interface BasePreferenceMetadata : PreferenceMetadata {

    val context: Context

    /** Returns the value type if the preference holds a value, otherwise null. */
    val valueType: Class<out Any>?
        get() = null

    /** Returns whether the preference is read-only. */
    val readOnly: Boolean
        get() = false

    /** Returns the resource ID for the hint, or 0 if none. */
    val hint: Int
        get() = ID_NULL

    /** Returns the schema for key parameters, or null if not parameterized. */
    val keyParametersSchema: KeyParametersSchema?
        get() = null

    /** Returns a string representation of possible values, or null if not applicable. */
    val possibleValues: String?
        get() = null

    /** Stubbed to false until search indexing is migrated to new architecture. */
    override val indexable: Boolean
        get() = false

    /** Stubbed to return empty array by default until tags are supported. */
    override fun tags(context: Context): Array<String> = emptyArray()
}
