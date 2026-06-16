/*
 * Copyright (C) 2021 The Android Open Source Project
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

package com.android.car.settings.privacy;

import static com.android.car.settings.enterprise.EnterpriseUtils.getAvailabilityStatusRestricted;
import static com.android.car.settings.enterprise.EnterpriseUtils.hasUserRestrictionByDpm;
import static com.android.car.settings.enterprise.EnterpriseUtils.onClickWhileDisabled;

import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.hardware.SensorPrivacyManager;
import android.os.UserManager;

import com.android.car.settings.R;
import com.android.car.settings.common.ColoredSwitchPreference;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.preferenceservice.PreferenceScreenRegistry;
import com.android.car.settings.preferenceservice.preference.ExportedPreference;
import com.android.car.settings.preferenceservice.preference.ExportedPreferenceController;
import com.android.car.settings.privacy.microphone.MicrophoneStateStore;
import com.android.internal.annotations.VisibleForTesting;
import com.android.settingslib.datastore.KeyValueStore;
import com.android.settingslib.datastore.KeyedObserver;

/** Business logic for controlling the mute mic toggle. */
public class MicTogglePreferenceController extends
        ExportedPreferenceController<Boolean, ColoredSwitchPreference> {

    private final SensorPrivacyManager mSensorPrivacyManager;
    private final ExportedPreference mPreference;
    private final SensorPrivacyManager.OnSensorPrivacyChangedListener mListener =
            (sensor, enabled) -> refreshUi();

    private final KeyedObserver<String> mObserver = (key, reason) -> refreshUi();

    public MicTogglePreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController,
            CarUxRestrictions uxRestrictions) {
        this(context, preferenceKey, fragmentController, uxRestrictions,
                SensorPrivacyManager.getInstance(context));
    }

    @VisibleForTesting
    MicTogglePreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions,
            SensorPrivacyManager sensorPrivacyManager) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
        mSensorPrivacyManager = sensorPrivacyManager;
        mPreference = createExportedPreference();
    }

    @Override
    protected Class<ColoredSwitchPreference> getPreferenceType() {
        return ColoredSwitchPreference.class;
    }

    @Override
    protected void onStartInternal() {
        KeyValueStore storage = getPreferenceStorage();
        if (storage != null) {
            storage.addObserver(
                    MicrophoneStateStore.KEY, mObserver, getContext().getMainExecutor());
        } else {
            mSensorPrivacyManager.addSensorPrivacyListener(
                    SensorPrivacyManager.Sensors.MICROPHONE, mListener);
        }
    }

    @Override
    protected void onStopInternal() {
        KeyValueStore storage = getPreferenceStorage();
        if (storage != null) {
            storage.removeObserver(MicrophoneStateStore.KEY, mObserver);
        } else {
            mSensorPrivacyManager.removeSensorPrivacyListener(
                    SensorPrivacyManager.Sensors.MICROPHONE, mListener);
        }
    }

    @Override
    protected boolean handlePreferenceChanged(ColoredSwitchPreference preference,
            Object newValue) {
        boolean isChecked = (Boolean) newValue;
        setPreferenceValue(isChecked);
        return true;
    }

    @Override
    public Boolean getPreferenceValue() {
        KeyValueStore storage = getPreferenceStorage();
        if (storage != null) {
            return storage.getValue(MicrophoneStateStore.KEY, Boolean.class);
        }
        return !mSensorPrivacyManager.isSensorPrivacyEnabled(
                SensorPrivacyManager.Sensors.MICROPHONE);
    }

    @Override
    public boolean setPreferenceValue(Boolean value) {
        KeyValueStore storage = getPreferenceStorage();
        if (storage != null) {
            storage.setValue(MicrophoneStateStore.KEY, Boolean.class, value);
            return true;
        }
        boolean isMicMuted = mSensorPrivacyManager.isSensorPrivacyEnabled(
                SensorPrivacyManager.Sensors.MICROPHONE);
        if (value == isMicMuted) {
            mSensorPrivacyManager.setSensorPrivacyForProfileGroup(
                    SensorPrivacyManager.Sources.SETTINGS,
                    SensorPrivacyManager.Sensors.MICROPHONE,
                    !value);
        }
        return true;
    }

    @Override
    protected int getDefaultAvailabilityStatus() {
        if (!mSensorPrivacyManager.supportsSensorToggle(SensorPrivacyManager.Sensors.MICROPHONE)) {
            return UNSUPPORTED_ON_DEVICE;
        } else  {
            return getAvailabilityStatusRestricted(getContext(),
                    UserManager.DISALLOW_MICROPHONE_TOGGLE);
        }
    }

    @Override
    protected void updateState(ColoredSwitchPreference preference) {
        preference.setChecked(Boolean.TRUE.equals(getPreferenceValue()));
        if (hasUserRestrictionByDpm(getContext(), UserManager.DISALLOW_MICROPHONE_TOGGLE)) {
            setClickableWhileDisabled(preference, /* clickable= */ true, p ->
                    onClickWhileDisabled(getContext(), getFragmentController(),
                            UserManager.DISALLOW_MICROPHONE_TOGGLE));
        }
    }

    private KeyValueStore getPreferenceStorage() {
        return mPreference != null ? mPreference.getPreferenceStorage() : null;
    }

    private ExportedPreference createExportedPreference() {
        String infotainmentAppsSwitchKey = getContext().getString(
                R.string.pk_microphone_infotainment_apps_switch);
        if (infotainmentAppsSwitchKey.equals(getPreferenceKey())) {
            return PreferenceScreenRegistry.getInstance(getContext())
                    .getExportedPreference(
                            getContext().getString(R.string.psk_microphone_access),
                            getPreferenceKey());
        }
        return null;
    }
}
