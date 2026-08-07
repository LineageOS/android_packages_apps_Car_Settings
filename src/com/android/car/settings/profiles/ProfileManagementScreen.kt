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

package com.android.car.settings.profiles

import android.content.Context
import com.android.car.settings.R
import com.android.car.settings.preferenceservice.preferencescreen.PreferenceScreen
import com.android.car.settings.preferenceservice.preferencescreen.ScreenCategory
import com.android.car.settings.profiles.details.ProfileAddPreference
import com.android.car.settings.profiles.details.ProfileRenamePreference
import com.android.car.settings.profiles.details.ProfileSelectionPreference

/**
 * PreferenceScreen implementation for Profile Management settings.
 */
class ProfileManagementScreen(context: Context) : PreferenceScreen(context) {

    init {
        registerPreference(ProfileSelectionPreference(context))
        registerPreference(ProfileRenamePreference(context))
        registerPreference(ProfileAddPreference(context))
    }

    override fun getFragmentClass(): Class<*>? = ProfileDetailsFragment::class.java

    override fun getScreenKeyIdRes(): Int = R.id.psk_profile_management

    override fun getScreenKeyStringRes(): Int = R.string.psk_profile_management

    override fun getTitleStringRes(): Int = R.string.profiles_and_accounts_settings_title

    override fun getScreenCategory(): ScreenCategory = ScreenCategory.PROFILE_MANAGEMENT
}
