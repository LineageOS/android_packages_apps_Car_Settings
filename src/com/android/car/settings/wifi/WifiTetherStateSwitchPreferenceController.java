/*
 * Copyright (C) 2020 The Android Open Source Project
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

import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.net.wifi.WifiManager;

import com.android.car.settings.R;
import com.android.car.settings.common.ColoredSwitchPreference;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.Logger;
import com.android.car.settings.preferenceservice.PreferenceScreenRegistry;
import com.android.car.settings.preferenceservice.preference.ExportedPreference;
import com.android.car.settings.preferenceservice.preference.ExportedPreferenceController;
import com.android.car.settings.wifi.hotspot.WifiHotspotStore;
import com.android.settingslib.datastore.KeyValueStore;
import com.android.settingslib.datastore.KeyedObserver;

/**
 * Controller for Wi-Fi tethering state switch.
 */
public class WifiTetherStateSwitchPreferenceController extends
        ExportedPreferenceController<Boolean, ColoredSwitchPreference> {

    private static final Logger LOG = new Logger(WifiTetherStateSwitchPreferenceController.class);
    private final WifiManager mWifiManager;
    private final ExportedPreference mPreference;

    private final KeyedObserver<String> mObserver = (key, reason) -> {
        LOG.d("onKeyChanged key=" + key);
        refreshUi();
    };

    public WifiTetherStateSwitchPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
        mWifiManager = context.getSystemService(WifiManager.class);
        mPreference = createExportedPreference();
    }

    @Override
    protected void updateState(ColoredSwitchPreference preference) {
        preference.setChecked(Boolean.TRUE.equals(getPreferenceValue()));
        // Disable preference during transient states
        int state = mWifiManager.getWifiApState();
        boolean isTransient = (state == WifiManager.WIFI_AP_STATE_ENABLING
                || state == WifiManager.WIFI_AP_STATE_DISABLING);
        preference.setEnabled(!isTransient && getAvailabilityStatus() == AVAILABLE);
    }

    @Override
    protected boolean handlePreferenceChanged(ColoredSwitchPreference preference, Object newValue) {
        boolean switchOn = (Boolean) newValue;
        preference.setChecked(switchOn);
        setPreferenceValue(switchOn);
        return true;
    }
    protected KeyValueStore getPreferenceStorage() {
        return mPreference.getPreferenceStorage();
    }

    @Override
    public Boolean getPreferenceValue() {
        return getPreferenceStorage().getValue(WifiHotspotStore.KEY, Boolean.class);
    }

    @Override
    public boolean setPreferenceValue(Boolean value) {
        getPreferenceStorage().setValue(WifiHotspotStore.KEY, Boolean.class, value);
        return true;
    }

    @Override
    protected void onCreateInternal() {
        getPreference().setContentDescription(
                getContext().getString(R.string.wifi_hotspot_state_switch_content_description));
    }

    @Override
    protected void onStartInternal() {
        getPreferenceStorage().addObserver(
                WifiHotspotStore.KEY, mObserver, getContext().getMainExecutor());
    }

    @Override
    protected void onStopInternal() {
        getPreferenceStorage().removeObserver(WifiHotspotStore.KEY, mObserver);
    }

    @Override
    protected Class<ColoredSwitchPreference> getPreferenceType() {
        return ColoredSwitchPreference.class;
    }

    /** Self-explanatory */
    public ExportedPreference createExportedPreference() {
        return PreferenceScreenRegistry.getInstance(getContext())
                .getExportedPreference(
                        getContext().getString(R.string.psk_wifi_tether),
                        getPreferenceKey());
    }
}
