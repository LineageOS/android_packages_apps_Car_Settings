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
import com.android.car.settings.preferenceservice.preference.BasePreferenceMetadata
import com.android.car.settings.preferenceservice.preference.ExportedPreference
import com.android.settingslib.datastore.KeyValueStore

/**
 * Exported Preference definition for Microphone Infotainment Apps list.
 */
class MicrophoneInfotainmentAppsPreference @JvmOverloads constructor(
    context: Context,
    key: String = context.getString(R.string.pk_microphone_infotainment_apps_list)
) : ExportedPreference {

    private val metadata = MicrophoneInfotainmentAppsMetadata(context, key)
    private val storage = MicrophoneInfotainmentAppsStore(context)

    override fun getMetadata(): BasePreferenceMetadata = metadata

    override fun getPreferenceStorage(): KeyValueStore = storage

    override fun getKey(): String = metadata.key
}
