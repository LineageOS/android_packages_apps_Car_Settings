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

package com.android.car.settings.wifi.hotspot;

import android.content.Context;

import com.android.car.settings.R;
import com.android.car.settings.preferenceservice.preferencescreen.PreferenceScreen;
import com.android.car.settings.preferenceservice.preferencescreen.ScreenCategory;
import com.android.car.settings.trampoline.SettingsLaunchpadActivity;
import com.android.car.settings.wifi.WifiHotspotStateSwitchPreference;
import com.android.car.settings.wifi.WifiTetherFragment;

/**
 * PreferenceScreen implementation for Wi-Fi Hotspot.
 */
public class WifiHotspotScreen extends PreferenceScreen {
    private final String mKey;

    public WifiHotspotScreen(Context context) {
        super(context);
        mKey = context.getString(R.string.psk_wifi_tether);

        // Register the preference using the standalone definition class
        registerPreference(new WifiHotspotStateSwitchPreference(context));
    }

    @Override
    public Class<?> getFragmentClass() {
        return WifiTetherFragment.class;
    }

    @Override
    public String getIntentUri() {
        return SettingsLaunchpadActivity.createIntentUri(mKey);
    }

    @Override
    public String getScreenKey() {
        return mKey;
    }

    @Override
    public int getTitleResId() {
        return R.string.tether_settings_title_all;
    }

    @Override
    public ScreenCategory getScreenCategory() {
        return ScreenCategory.NETWORK;
    }
}
