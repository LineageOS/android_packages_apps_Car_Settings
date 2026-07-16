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

package com.android.car.settings.appfunctions.devicestate

import android.content.Context
import com.android.car.settings.preferenceservice.preferencescreen.ScreenCategory

/**
 * Delegate that handles Accessibility-related settings by reusing core PreferenceControllers.
 */
class AccessibilityDeviceState(context: Context) :
    WritableDeviceState(ScreenCategory.ACCESSIBILITY, context) {

    override val appFunctionCategory: String = "ACCESSIBILITY"

    override suspend fun provideStates(): List<PerScreenDeviceStates> {
        return discoverDeviceStates()
    }

    override suspend fun provideMetadata(): List<InternalPerScreenMetadata> {
        return discoverMetadata()
    }
}
