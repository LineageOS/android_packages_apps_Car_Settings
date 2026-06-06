/*
 * Copyright (C) 2019 The Android Open Source Project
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
import android.net.TetheringManager;

import androidx.annotation.XmlRes;

import com.android.car.settings.R;
import com.android.car.settings.common.CarSettingActivities.WifiTetherActivity;
import com.android.car.settings.preferenceservice.PreferenceScreenRegistry;
import com.android.car.settings.preferenceservice.preferencescreen.PreferenceScreen;
import com.android.car.settings.preferenceservice.preferencescreen.PreferenceScreenFragment;
import com.android.car.settings.search.CarBaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;

/**
 * Fragment to host tethering-related preferences.
 */
@SearchIndexable
public class WifiTetherFragment extends PreferenceScreenFragment {

    @Override
    protected PreferenceScreen createScreen(Context context) {
        return PreferenceScreenRegistry.getInstance(context)
                .getExportedScreen(context.getString(R.string.psk_wifi_tether));
    }

    @XmlRes
    protected int getPreferenceScreenResId() {
        return R.xml.wifi_tether_fragment;
    }

    /**
     * Data provider for Settings Search.
     */
    public static final CarBaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new CarBaseSearchIndexProvider(R.xml.wifi_tether_fragment,
                    WifiTetherActivity.class) {
                @Override
                public boolean isPageSearchEnabled(Context context) {
                    TetheringManager tetheringManager =
                            context.getSystemService(TetheringManager.class);
                    return tetheringManager.isTetheringSupported();
                }
            };
}
