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

package com.android.car.settings.display;

import android.content.Context;

import com.android.car.settings.R;
import com.android.car.settings.preferenceservice.preferencescreen.PreferenceScreen;
import com.android.car.settings.preferenceservice.preferencescreen.ScreenCategory;
import com.android.car.settings.trampoline.SettingsLaunchpadActivity;

/**
 * PreferenceScreen implementation for Display Settings.
 */
public class DisplaySettingsScreen extends PreferenceScreen {
    private final String mKey;

    public DisplaySettingsScreen(Context context) {
        super(context);
        mKey = context.getString(R.string.pk_display_settings_entry);

        // Register the display brightness preference
        registerPreference(new DisplayBrightnessPreference(context));

        // Register the theme toggle preference
        registerPreference(new ThemeTogglePreference(context));
    }

    @Override
    public Class<?> getFragmentClass() {
        return DisplaySettingsFragment.class;
    }

    @Override
    public String getIntentUri() {
        return SettingsLaunchpadActivity.createIntentUri(getScreenKey());
    }

    @Override
    public String getScreenKey() {
        return mKey;
    }

    @Override
    public int getTitleResId() {
        return R.string.display_settings;
    }

    @Override
    public ScreenCategory getScreenCategory() {
        return ScreenCategory.DISPLAY;
    }
}
