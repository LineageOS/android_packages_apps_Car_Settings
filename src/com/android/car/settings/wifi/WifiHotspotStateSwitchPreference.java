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

package com.android.car.settings.wifi;

import android.content.Context;

import com.android.car.settings.preferenceservice.preference.BasePreferenceMetadata;
import com.android.car.settings.preferenceservice.preference.ExportedPreference;
import com.android.car.settings.wifi.hotspot.WifiHotspotMetadata;
import com.android.car.settings.wifi.hotspot.WifiHotspotStore;
import com.android.settingslib.datastore.KeyValueStore;

/**
 * Preference definition for Wi-Fi Tether State Switch.
 */
public class WifiHotspotStateSwitchPreference implements ExportedPreference {
    private final WifiHotspotMetadata mMetadata;
    private final WifiHotspotStore mStorage;

    public WifiHotspotStateSwitchPreference(Context context) {
        mMetadata = new WifiHotspotMetadata(context);
        mStorage = new WifiHotspotStore(context);
    }

    @Override
    public BasePreferenceMetadata getMetadata() {
        return mMetadata;
    }

    @Override
    public KeyValueStore getPreferenceStorage() {
        return mStorage;
    }
}
