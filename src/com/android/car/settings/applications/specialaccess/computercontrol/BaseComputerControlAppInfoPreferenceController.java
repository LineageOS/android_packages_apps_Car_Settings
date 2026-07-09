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

package com.android.car.settings.applications.specialaccess.computercontrol;

import android.car.drivingstate.CarUxRestrictions;
import android.companion.virtual.VirtualDeviceManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import androidx.annotation.VisibleForTesting;
import androidx.preference.Preference;

import com.android.car.settings.Flags;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.PreferenceController;

/**
 * An abstract base controller for Computer Control entry points on an app's info page.
 */
public abstract class BaseComputerControlAppInfoPreferenceController
        extends PreferenceController<Preference> {

    protected final VirtualDeviceManager mVirtualDeviceManager;
    protected final PackageManager mPackageManager;
    protected ApplicationInfo mAppInfo;

    public BaseComputerControlAppInfoPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        this(context, preferenceKey, fragmentController, uxRestrictions,
                context.getSystemService(VirtualDeviceManager.class), context.getPackageManager());
    }

    @VisibleForTesting
    BaseComputerControlAppInfoPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions,
            VirtualDeviceManager virtualDeviceManager, PackageManager packageManager) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
        mVirtualDeviceManager = virtualDeviceManager;
        mPackageManager = packageManager;
    }

    public void setApplicationInfo(ApplicationInfo appInfo) {
        mAppInfo = appInfo;
    }

    @Override
    protected Class<Preference> getPreferenceType() {
        return Preference.class;
    }

    @Override
    protected int getDefaultAvailabilityStatus() {
        if (!Flags.computerControlPermissions()) {
            return CONDITIONALLY_UNAVAILABLE;
        }

        if (mVirtualDeviceManager == null) {
            return CONDITIONALLY_UNAVAILABLE;
        }

        ApplicationInfo appInfo = mAppInfo;
        if (appInfo == null) {
            return CONDITIONALLY_UNAVAILABLE;
        }

        if (isValidPackage(appInfo)) {
            return AVAILABLE;
        }

        return CONDITIONALLY_UNAVAILABLE;
    }

    /**
     * Determines whether the specified application package is eligible for this entry point.
     */
    protected abstract boolean isValidPackage(ApplicationInfo appInfo);
}
