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

package com.android.car.settings.display

import android.content.Context
import com.android.car.settings.R
import com.android.car.settings.preferenceservice.preference.BaseSelectionPreferenceMetadata

/**
 * Metadata for the Theme Toggle preference.
 */
class ThemeToggleMetadata(override val context: Context) : BaseSelectionPreferenceMetadata<Int> {
    override val keyIdRes: Int
        get() = R.id.pk_theme_toggle
    override val keyStringRes: Int
        get() = R.string.pk_theme_toggle
    override val key: String = context.getString(R.string.pk_theme_toggle)
    override val purpose: Int = R.string.display_theme_toggle_purpose
    override val title: Int = R.string.theme_toggle_title

    override fun getPossibleValueList(): List<Int> {
        // Auto (FORCED_SENSOR_MODE), Day (FORCED_DAY_MODE), Night (FORCED_NIGHT_MODE)
        return listOf(0, 1, 2)
    }

    override val hint: Int
        get() = R.string.display_theme_selection_hint
}
