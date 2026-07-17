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

package com.android.car.settings.privacy.camera

import android.content.Context
import com.android.car.settings.R
import com.android.car.settings.preferenceservice.preferencescreen.PreferenceScreen
import com.android.car.settings.preferenceservice.preferencescreen.ScreenCategory
import com.android.car.settings.privacy.CameraAccessFragment
import com.android.car.settings.trampoline.SettingsLaunchpadActivity

/**
 * PreferenceScreen implementation for Camera Access settings.
 */
class CameraAccessScreen(context: Context) : PreferenceScreen(context) {
    private val screenKey = context.getString(R.string.psk_camera_access)

    init {
        registerPreference(CameraStateSwitchPreference(context))
        registerPreference(CameraInfotainmentAppsPreference(context))
    }

    override fun getScreenKey(): String = screenKey

    override fun getTitleResId(): Int = R.string.camera_access_settings_title

    override fun getFragmentClass(): Class<*>? = CameraAccessFragment::class.java

    override fun getIntentUri(): String? = SettingsLaunchpadActivity.createIntentUri(screenKey)

    override fun getScreenCategory(): ScreenCategory = ScreenCategory.PRIVACY
}
