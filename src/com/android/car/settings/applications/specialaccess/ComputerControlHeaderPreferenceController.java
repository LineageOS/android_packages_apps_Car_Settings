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

package com.android.car.settings.applications.specialaccess;

import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import androidx.annotation.VisibleForTesting;
import androidx.preference.Preference;

import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.PreferenceController;

/**
 * Preference controller for the app header in Computer Control settings (used for both Agent
 * and Target).
 */
public class ComputerControlHeaderPreferenceController
        extends PreferenceController<Preference> {

    private final PackageManager mPackageManager;
    private ApplicationInfo mAppInfo;

    public ComputerControlHeaderPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        this(context, preferenceKey, fragmentController, uxRestrictions,
                context.getPackageManager());
    }

    @VisibleForTesting
    ComputerControlHeaderPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions,
            PackageManager packageManager) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
        mPackageManager = packageManager;
    }

    /** Sets the application info. */
    public void setApplicationInfo(ApplicationInfo appInfo) {
        mAppInfo = appInfo;
    }

    @Override
    protected Class<Preference> getPreferenceType() {
        return Preference.class;
    }

    @Override
    protected int getDefaultAvailabilityStatus() {
        return mAppInfo != null ? AVAILABLE : CONDITIONALLY_UNAVAILABLE;
    }

    @Override
    protected void updateState(Preference preference) {
        if (mAppInfo != null) {
            preference.setTitle(mAppInfo.loadLabel(mPackageManager));
            preference.setIcon(mAppInfo.loadIcon(mPackageManager));
        }
    }
}
