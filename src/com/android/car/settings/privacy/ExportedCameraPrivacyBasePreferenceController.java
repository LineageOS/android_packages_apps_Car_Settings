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

package com.android.car.settings.privacy;

import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.hardware.SensorPrivacyManager;

import androidx.preference.Preference;

import com.android.car.settings.common.FragmentController;
import com.android.car.settings.preferenceservice.preference.PreferenceValueExporter;

/**
 * Base class for camera-privacy preference controllers that are able to export their get() and
 * set() logic to external apps.
 *
 * @param <T> the type of the preference value
 * @param <P> the type of the Preference
 */
public abstract class ExportedCameraPrivacyBasePreferenceController<T, P extends Preference>
        extends CameraPrivacyBasePreferenceController<P> implements PreferenceValueExporter<T> {

    public ExportedCameraPrivacyBasePreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        super(context, preferenceKey, fragmentController, uxRestrictions,
                SensorPrivacyManager.getInstance(context));
    }

    public ExportedCameraPrivacyBasePreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions,
            SensorPrivacyManager sensorPrivacyManager) {
        super(context, preferenceKey, fragmentController, uxRestrictions, sensorPrivacyManager);
    }

    /** Returns the current value of the preference. */
    @Override
    public abstract T getPreferenceValue();

    /** Sets the value of the preference. */
    @Override
    public abstract boolean setPreferenceValue(T value);
}
