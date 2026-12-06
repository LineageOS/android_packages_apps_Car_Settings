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

package com.android.car.settings.profiles.details

import android.content.Context
import com.android.car.settings.R
import com.android.car.settings.preferenceservice.compositekey.CommonKeyParameters
import com.android.car.settings.preferenceservice.preference.BaseTogglePreferenceMetadata
import com.android.settingslib.metadata.KeyParametersSchema

/**
 * Metadata for profile selection/switching settings.
 */
class ProfileSelectionMetadata @JvmOverloads constructor(
    override val context: Context,
    override val key: String = context.getString(R.string.pk_profile_selection)
) : BaseTogglePreferenceMetadata {

    override val keyIdRes: Int
        get() = R.id.pk_profile_selection

    override val keyStringRes: Int
        get() = R.string.pk_profile_selection

    override val purpose: Int
        get() = R.string.profile_selection_purpose

    override val title: Int
        get() = R.string.profiles_list_title

    override val valueType: Class<*>
        get() = Boolean::class.javaObjectType

    override val keyParametersSchema: KeyParametersSchema
        get() = CommonKeyParameters.PROFILE_ID_SCHEMA
}
