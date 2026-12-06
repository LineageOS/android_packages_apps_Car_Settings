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

package com.android.car.settings.sound

import android.content.Context
import com.android.car.settings.R
import com.android.car.settings.preferenceservice.preference.BaseReadOnlyPreferenceMetadata

/**
 * Metadata implementation for the default ringtone preference.
 */
class RingtoneMetadata(override val context: Context) : BaseReadOnlyPreferenceMetadata {

    override val keyIdRes: Int
        get() = R.id.pk_default_ringtone

    override val keyStringRes: Int
        get() = R.string.pk_default_ringtone

    override val key: String = context.getString(R.string.pk_default_ringtone)

    override val purpose: Int = R.string.ringtone_purpose

    override val title: Int = R.string.ringtone_title
}
