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

package com.android.car.settings.network.mobiledata

import android.content.Context
import com.android.car.settings.R
import com.android.car.settings.preferenceservice.preference.BaseTogglePreferenceMetadata

/**
 * Metadata for mobile data toggle preference.
 */
class MobileDataToggleMetadata(override val context: Context) : BaseTogglePreferenceMetadata {
    override val keyIdRes: Int
        get() = R.id.pk_mobile_data_toggle
    override val keyStringRes: Int
        get() = R.string.pk_mobile_data_toggle
    override val key: String = context.getString(R.string.pk_mobile_data_toggle)
    override val purpose: Int = R.string.mobile_data_toggle_purpose
    override val title: Int = R.string.mobile_network_toggle_title
}
