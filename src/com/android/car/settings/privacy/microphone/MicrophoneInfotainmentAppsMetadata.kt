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

package com.android.car.settings.privacy.microphone

import android.content.Context
import com.android.car.settings.R
import com.android.car.settings.preferenceservice.compositekey.CommonKeyParameters
import com.android.car.settings.preferenceservice.preference.BaseReadOnlyPreferenceMetadata
import com.android.settingslib.metadata.KeyParametersSchema

/**
 * Metadata implementation for Microphone Infotainment Apps list preference.
 */
class MicrophoneInfotainmentAppsMetadata @JvmOverloads constructor(
    override val context: Context,
    override val key: String = context.getString(R.string.pk_microphone_infotainment_apps_list)
) : BaseReadOnlyPreferenceMetadata {

    override val keyIdRes: Int
        get() = R.id.pk_microphone_infotainment_apps_list

    override val keyStringRes: Int
        get() = R.string.pk_microphone_infotainment_apps_list

    override val purpose: Int
        get() = R.string.microphone_infotainment_apps_list_purpose

    override val title: Int
        get() = R.string.microphone_infotainment_apps_toggle_title

    override val keyParametersSchema: KeyParametersSchema
        get() = CommonKeyParameters.PACKAGE_NAME_SCHEMA
}
