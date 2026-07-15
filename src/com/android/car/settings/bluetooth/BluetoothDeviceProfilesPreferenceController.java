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

import static android.os.UserManager.DISALLOW_CONFIG_BLUETOOTH;

import static com.android.car.settings.enterprise.EnterpriseUtils.hasUserRestrictionByDpm;
import static com.android.car.settings.enterprise.EnterpriseUtils.onClickWhileDisabled;

import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.os.SystemProperties;
import android.os.UserManager;

import androidx.annotation.VisibleForTesting;
import androidx.preference.Preference;
import androidx.preference.PreferenceGroup;

import com.android.car.settings.R;
import com.android.car.settings.bluetooth.togglestate.BluetoothProfileStore;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.preferenceservice.PreferenceScreenRegistry;
import com.android.car.settings.preferenceservice.preference.ExportedPreference;
import com.android.settingslib.bluetooth.A2dpProfile;
import com.android.settingslib.bluetooth.CachedBluetoothDevice;
import com.android.settingslib.bluetooth.LeAudioProfile;
import com.android.settingslib.bluetooth.LocalBluetoothManager;
import com.android.settingslib.bluetooth.LocalBluetoothProfile;
import com.android.settingslib.bluetooth.LocalBluetoothProfileManager;

/**
 * Displays toggles for Bluetooth profiles supported by a device. Toggling a profile on will set it
 * as preferred and attempt a connection. Toggling a profile off will disconnect the profile. If no
 * profiles are supported, the preference is hidden.
 */
public class BluetoothDeviceProfilesPreferenceController extends
        BluetoothDevicePreferenceController<PreferenceGroup> {

    private static final String ENABLE_DUAL_MODE_AUDIO = "persist.bluetooth.enable_dual_mode_audio";

    private final Preference.OnPreferenceChangeListener mProfileChangeListener =
            (preference, newValue) -> {
                boolean isChecked = (boolean) newValue;
                BluetoothDeviceProfilePreference profilePref =
                        (BluetoothDeviceProfilePreference) preference;
                LocalBluetoothProfile profile = profilePref.getProfile();

                // Only when enabling a profile do we disable other profiles. This allows both LE
                // Audio and A2DP to be disabled simultaneously.
                if (profile instanceof LeAudioProfile) {
                    boolean dualModeEnabled =
                            SystemProperties.getBoolean(ENABLE_DUAL_MODE_AUDIO, false);
                    LocalBluetoothProfileManager profileManager =
                            getBluetoothManager().getProfileManager();

                    if (isChecked && !dualModeEnabled) {
                        setProfileEnabled(
                                profilePref.getCachedDevice(),
                                profileManager.getA2dpProfile(),
                                false);
                    }

                    setProfileEnabled(
                            profilePref.getCachedDevice(),
                            profileManager.getLeAudioBroadcastAssistantProfile(),
                            isChecked);
                } else if (profile instanceof A2dpProfile) {
                    boolean dualModeEnabled =
                            SystemProperties.getBoolean(ENABLE_DUAL_MODE_AUDIO, false);
                    LocalBluetoothProfileManager profileManager =
                            getBluetoothManager().getProfileManager();

                    if (isChecked && !dualModeEnabled) {
                        setProfileEnabled(
                                profilePref.getCachedDevice(),
                                profileManager.getLeAudioProfile(),
                                false);
                        setProfileEnabled(
                                profilePref.getCachedDevice(),
                                profileManager.getLeAudioBroadcastAssistantProfile(),
                                false);
                    }
                }
                setProfileEnabled(profilePref.getCachedDevice(), profile, isChecked);
                return true;
            };

    private void setProfileEnabled(
            CachedBluetoothDevice cachedDevice, LocalBluetoothProfile profile, boolean enabled) {
        if (cachedDevice == null || profile == null) {
            return;
        }

        ExportedPreference exportedPref = getExportedPreference(profile);
        if (exportedPref != null) {
            String dynamicKey = BluetoothProfileStore.getKeyForDevice(
                    exportedPref.getKey(), cachedDevice.getAddress());
            exportedPref.getPreferenceStorage().setValue(
                    dynamicKey, Boolean.class, enabled);
        } else {
            profile.setEnabled(cachedDevice.getDevice(), enabled);
        }
    }

    private ExportedPreference getExportedPreference(LocalBluetoothProfile profile) {
        String baseKey = getBaseKeyForProfile(profile);
        if (baseKey == null) return null;
        String screenKey = getContext().getString(R.string.psk_bluetooth_device_details);
        return PreferenceScreenRegistry.getInstance(getContext())
                .getExportedPreference(screenKey, baseKey);
    }

    private String getBaseKeyForProfile(LocalBluetoothProfile profile) {
        return BluetoothProfileStore.getBaseKeyForProfileId(profile.getProfileId());
    }

    public BluetoothDeviceProfilesPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
    }


    @VisibleForTesting
    BluetoothDeviceProfilesPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions,
            LocalBluetoothManager localBluetoothManager, UserManager userManager) {
        super(context, preferenceKey, fragmentController, uxRestrictions, localBluetoothManager,
                userManager);
    }

    @Override
    protected Class<PreferenceGroup> getPreferenceType() {
        return PreferenceGroup.class;
    }

    @Override
    protected void updateState(PreferenceGroup preferenceGroup) {
        for (LocalBluetoothProfile profile : getCachedDevice().getProfiles()) {
            // Do not show if the user should not be able to access this profile from the UI
            if (!profile.accessProfileEnabled()) {
                continue;
            }

            Preference profilePref = preferenceGroup.findPreference(profile.toString());
            if (profilePref == null) {
                profilePref = new BluetoothDeviceProfilePreference(getContext(), profile,
                        getCachedDevice());
                profilePref.setOnPreferenceChangeListener(mProfileChangeListener);
                if (hasUserRestrictionByDpm(getContext(), DISALLOW_CONFIG_BLUETOOTH)) {
                    setClickableWhileDisabled(profilePref, /* clickable= */ true, p ->
                            onClickWhileDisabled(getContext(),
                                    getFragmentController(), DISALLOW_CONFIG_BLUETOOTH));
                }
                preferenceGroup.addPreference(profilePref);
            }
        }
        for (LocalBluetoothProfile removedProfile : getCachedDevice().getRemovedProfiles()) {
            Preference prefToRemove = preferenceGroup.findPreference(removedProfile.toString());
            if (prefToRemove != null) {
                preferenceGroup.removePreference(prefToRemove);
            }
        }
        preferenceGroup.setVisible(preferenceGroup.getPreferenceCount() > 0);
    }
}
