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

import com.android.car.settings.R

/**
 * Base metadata interface for selection-based preferences.
 *
 * @param T The type of the preference values (e.g. [Int], [String]).
 * NOTE: [T]'s [toString] method must output a valid JSON primitive representation. Any complex
 * characters requiring JSON escaping should be avoided or pre-processed.
 */
interface BaseSelectionPreferenceMetadata<T : Any> : BasePreferenceMetadata {

    /** Returns the list of possible values for this preference. The returned list must not be empty. */
    fun getPossibleValueList(): List<T>

    override val valueType: Class<*>
        get() {
            val firstVal = getPossibleValueList().firstOrNull()
                ?: throw IllegalStateException("Possible value list must not be empty")
            return firstVal.javaClass
        }

    override val possibleValues: String?
        get() {
            val list = getPossibleValueList()
            if (list.isEmpty()) {
                throw IllegalStateException("Possible value list must not be empty")
            }
            val valuesString = list.joinToString(
                prefix = "[",
                postfix = "]",
                separator = ", "
            ) {
                if (it is String) "\"$it\"" else it.toString()
            }
            return context.getString(R.string.base_selection_values, valuesString)
        }

    /**
     * Abstract method to provide the resource ID for the hint.
     * This method is left abstract to be implemented by the preference-specific subclass.
     */
    override val hint: Int
}
