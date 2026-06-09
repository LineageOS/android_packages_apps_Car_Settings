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
import com.android.car.settings.R

/**
 * Base metadata interface for toggle-based (Boolean) preferences.
 */
interface BaseTogglePreferenceMetadata : BasePreferenceMetadata {

    override fun getValueType(): Class<*> {
        return Boolean::class.javaObjectType
    }

    override fun getPossibleValues(context: Context): String? {
        return context.getString(R.string.base_toggle_values)
    }

    /**
     * The default switch hint. Subclasses should fine-tune this value to describe the behavior
     * of the toggle if the expected behavior of true and false is not immediately clear from the
     * title, summary, or purpose of the switch.
     *
     * @return The hint string for a generic toggle switch.
     */
    override fun getHint(): Int {
        return R.string.base_toggle_switch_hint
    }
}
