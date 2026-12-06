/*
 * Copyright 2026 The Android Open Source Project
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

package com.android.car.settings.preferenceservice.preferencescreen

/** Categorization for settings screens, used to route external requests. */
enum class ScreenCategory(val value: Int) {
    UNDEFINED(0),
    UNCATEGORIZED(1),
    DISPLAY(2),
    NETWORK(3),
    SOUND(4),
    NOTIFICATIONS(5),
    PRIVACY(6),
    ACCESSIBILITY(7),
    PROFILE_MANAGEMENT(8);

    companion object {
        @JvmStatic
        fun fromInt(value: Int) = entries.firstOrNull { it.value == value } ?: UNDEFINED
    }
}
