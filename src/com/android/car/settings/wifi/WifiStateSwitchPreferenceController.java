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

import static android.car.hardware.power.PowerComponent.WIFI;

import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.net.wifi.WifiManager;
import android.widget.Toast;

import androidx.annotation.VisibleForTesting;

import com.android.car.settings.R;
import com.android.car.settings.common.ColoredSwitchPreference;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.Logger;
import com.android.car.settings.common.PowerPolicyListener;
import com.android.car.settings.preferenceservice.PreferenceScreenRegistry;
import com.android.car.settings.preferenceservice.preference.ExportedPreference;
import com.android.car.settings.preferenceservice.preference.ExportedPreferenceController;
import com.android.car.settings.wifi.togglestate.WifiStateStore;
import com.android.settingslib.datastore.KeyValueStore;
import com.android.settingslib.datastore.KeyedObserver;

/**
 * Enables/disables Wifi state via ColoredSwitchPreference.
 */
public class WifiStateSwitchPreferenceController extends
        ExportedPreferenceController<Boolean, ColoredSwitchPreference> {

    private static final Logger LOG = new Logger(WifiStateSwitchPreferenceController.class);

    @VisibleForTesting
    final PowerPolicyListener mPowerPolicyListener;

    private final WifiManager mWifiManager;
    private final ExportedPreference mPreference;

    private boolean mIsPowerPolicyOn = true;

    private final KeyedObserver<String> mObserver = (key, reason) -> {
        LOG.d("onKeyChanged key=" + key);
        refreshUi();
    };

    public WifiStateSwitchPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController,
            CarUxRestrictions uxRestrictions) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
        mPowerPolicyListener = new PowerPolicyListener(context, WIFI, isOn -> {
            // refresh power state
            mIsPowerPolicyOn = isOn;
            refreshUi();
        });
        mWifiManager = context.getSystemService(WifiManager.class);
        mPreference = createExportedPreference();
    }

    @Override
    protected Class<ColoredSwitchPreference> getPreferenceType() {
        return ColoredSwitchPreference.class;
    }

    @Override
    protected void updateState(ColoredSwitchPreference preference) {
        preference.setChecked(Boolean.TRUE.equals(getPreferenceValue()));
        // Disable preference during transient states
        int state = mWifiManager != null
                ? mWifiManager.getWifiState() : WifiManager.WIFI_STATE_UNKNOWN;
        boolean isTransient = (state == WifiManager.WIFI_STATE_ENABLING
                || state == WifiManager.WIFI_STATE_DISABLING);
        preference.setEnabled(!isTransient && getAvailabilityStatus() == AVAILABLE);
    }

    @Override
    protected boolean handlePreferenceChanged(ColoredSwitchPreference preference,
            Object newValue) {
        boolean wifiEnabled = (Boolean) newValue;
        preference.setChecked(wifiEnabled);
        setPreferenceValue(wifiEnabled);
        return true;
    }

    protected KeyValueStore getPreferenceStorage() {
        return mPreference.getPreferenceStorage();
    }

    @Override
    public Boolean getPreferenceValue() {
        return getPreferenceStorage().getValue(WifiStateStore.KEY, Boolean.class);
    }

    @Override
    public boolean setPreferenceValue(Boolean value) {
        getPreferenceStorage().setValue(WifiStateStore.KEY, Boolean.class, value);
        return true;
    }

    @Override
    protected void onCreateInternal() {
        super.onCreateInternal();
        getPreference().setContentDescription(
                getContext().getString(R.string.wifi_state_switch_content_description));
        setClickableWhileDisabled(getPreference(), /* clickable= */ true, p -> {
            if (mIsPowerPolicyOn) {
                // ActionDisabledByAdminDialog will be shown if DISALLOW_CONFIG_WIFI
                // is set by a device admin; otherwise, a default Toast will be shown
                WifiUtil.runClickableWhileDisabled(getContext(), getFragmentController());
            } else {
                Toast.makeText(getContext(),
                        getContext().getString(R.string.power_component_disabled),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    protected void onStartInternal() {
        getPreferenceStorage().addObserver(
                WifiStateStore.KEY, mObserver, getContext().getMainExecutor());
    }

    @Override
    protected void onStopInternal() {
        getPreferenceStorage().removeObserver(WifiStateStore.KEY, mObserver);
    }

    @Override
    protected void onResumeInternal() {
        mPowerPolicyListener.handleCurrentPolicy();
    }

    @Override
    protected void onDestroyInternal() {
        mPowerPolicyListener.release();
    }

    @Override
    public int getDefaultAvailabilityStatus() {
        if (mIsPowerPolicyOn) {
            return WifiUtil.getAvailabilityStatus(getContext());
        }
        return AVAILABLE_FOR_VIEWING;
    }

    /** Self-explanatory */
    public ExportedPreference createExportedPreference() {
        String screenKey;
        if (getContext().getString(R.string.pk_wifi_entry_state_switch)
                .equals(getPreferenceKey())) {
            screenKey = getContext().getString(R.string.psk_network_and_internet);
        } else {
            screenKey = getContext().getString(R.string.psk_wifi_list);
        }
        return PreferenceScreenRegistry.getInstance(getContext())
                .getExportedPreference(screenKey, getPreferenceKey());
    }
}
