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
import com.android.car.settings.preferenceservice.preference.BasePreferenceMetadata
import com.android.settingslib.metadata.KeyParametersSchema

/**
 * Metadata for profile rename settings.
 */
class ProfileRenameMetadata @JvmOverloads constructor(
    context: Context,
    override val key: String = context.getString(R.string.pk_profile_rename)
) : BasePreferenceMetadata {

    override val purpose: Int
        get() = R.string.profile_rename_purpose

    override val title: Int
        get() = R.string.edit_user_name_title

    override fun getValueType(): Class<*>? = null

    override fun isReadOnly(): Boolean = true

    override fun getHint(): Int = R.string.profile_rename_hint

    override fun getKeyParametersSchema(): KeyParametersSchema {
        return CommonKeyParameters.PROFILE_ID_SCHEMA
    }
}
