/*
 * Copyright 2018 The Android Open Source Project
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

package com.android.car.settings.bluetooth;

import static android.bluetooth.BluetoothProfile.STATE_CONNECTED;

import android.content.Context;

import androidx.annotation.VisibleForTesting;

import com.android.car.settings.R;
import com.android.car.settings.bluetooth.togglestate.BluetoothProfileStore;
import com.android.car.settings.preferenceservice.PreferenceScreenRegistry;
import com.android.car.settings.preferenceservice.preference.ExportedPreference;
import com.android.car.ui.preference.CarUiSwitchPreference;
import com.android.settingslib.bluetooth.CachedBluetoothDevice;
import com.android.settingslib.bluetooth.LocalBluetoothProfile;
import com.android.settingslib.bluetooth.PanProfile;

/**
 * Preference that represents a {@link LocalBluetoothProfile} for a {@link CachedBluetoothDevice}.
 */
public class BluetoothDeviceProfilePreference extends CarUiSwitchPreference {

    private final LocalBluetoothProfile mProfile;
    private final CachedBluetoothDevice mCachedDevice;
    private final CachedBluetoothDevice.Callback mDeviceCallback = this::refreshUi;

    public BluetoothDeviceProfilePreference(Context context, LocalBluetoothProfile profile,
            CachedBluetoothDevice cachedDevice) {
        super(context);
        mProfile = profile;
        mCachedDevice = cachedDevice;
        setKey(profile.toString());
        setTitle(profile.getNameResource(cachedDevice.getDevice()));
    }

    /**
     * Returns the {@link LocalBluetoothProfile} represented by this preference.
     */
    public LocalBluetoothProfile getProfile() {
        return mProfile;
    }

    /**
     * Returns the {@link CachedBluetoothDevice} used to construct this preference.
     */
    public CachedBluetoothDevice getCachedDevice() {
        return mCachedDevice;
    }

    @Override
    public void onAttached() {
        super.onAttached();
        mCachedDevice.registerCallback(mDeviceCallback);
        refreshUi();
    }

    @Override
    public void onDetached() {
        super.onDetached();
        mCachedDevice.unregisterCallback(mDeviceCallback);
    }

    @VisibleForTesting
    void refreshUi() {
        setEnabled(!mCachedDevice.isBusy());
        ExportedPreference exportedPref = getExportedPreference();
        if (exportedPref != null) {
            String dynamicKey = BluetoothProfileStore.getKeyForDevice(
                    exportedPref.getKey(), mCachedDevice.getAddress());
            setChecked(Boolean.TRUE.equals(
                    exportedPref.getPreferenceStorage().getValue(dynamicKey, Boolean.class)));
        } else {
            if (mProfile instanceof PanProfile) {
                setChecked(
                        mProfile.getConnectionStatus(mCachedDevice.getDevice()) == STATE_CONNECTED);
            } else {
                setChecked(mProfile.isEnabled(mCachedDevice.getDevice()));
            }
        }
    }

    private ExportedPreference getExportedPreference() {
        String baseKey = getBaseKeyForProfile(mProfile);
        if (baseKey == null) return null;
        String screenKey = getContext().getString(R.string.psk_bluetooth_device_details);
        return PreferenceScreenRegistry.getInstance(getContext())
                .getExportedPreference(screenKey, baseKey);
    }

    private String getBaseKeyForProfile(LocalBluetoothProfile profile) {
        return BluetoothProfileStore.getBaseKeyForProfileId(profile.getProfileId());
    }
}
