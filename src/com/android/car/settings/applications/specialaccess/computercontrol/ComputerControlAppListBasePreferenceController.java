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
import android.companion.virtual.computercontrol.ComputerControlConsentManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import androidx.annotation.VisibleForTesting;
import androidx.preference.PreferenceGroup;

import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.PreferenceController;

/**
 * Abstract base preference controller for App Info-driven Computer Control list preference groups.
 * TODO(b/525542615): Extract shared ComputerControlUiUtil for Screen Automation list controllers.
 */
public abstract class ComputerControlAppListBasePreferenceController
        extends PreferenceController<PreferenceGroup> {

    protected final VirtualDeviceManager mVirtualDeviceManager;
    protected final ComputerControlConsentManager mConsentManager;
    protected final PackageManager mPackageManager;
    protected ApplicationInfo mAppInfo;

    public ComputerControlAppListBasePreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        this(context, preferenceKey, fragmentController, uxRestrictions,
                context.getSystemService(VirtualDeviceManager.class), context.getPackageManager());
    }

    @VisibleForTesting
    public ComputerControlAppListBasePreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions,
            VirtualDeviceManager virtualDeviceManager, PackageManager packageManager) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
        mVirtualDeviceManager = virtualDeviceManager;
        mConsentManager = mVirtualDeviceManager != null
                ? mVirtualDeviceManager.getComputerControlConsentManager() : null;
        mPackageManager = packageManager;
    }

    /** Sets the application info. */
    public void setApplicationInfo(ApplicationInfo appInfo) {
        mAppInfo = appInfo;
    }

    @Override
    protected Class<PreferenceGroup> getPreferenceType() {
        return PreferenceGroup.class;
    }

    @Override
    protected int getDefaultAvailabilityStatus() {
        if (mConsentManager == null || mAppInfo == null) {
            return CONDITIONALLY_UNAVAILABLE;
        }
        return AVAILABLE;
    }
}
