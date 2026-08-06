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

import android.Manifest;
import android.car.drivingstate.CarUxRestrictions;
import android.companion.virtual.VirtualDeviceManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.UserHandle;

import androidx.annotation.VisibleForTesting;
import androidx.preference.Preference;

import com.android.car.settings.Flags;
import com.android.car.settings.R;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.PreferenceController;

import java.util.List;

/**
 * Controller for the "Screen Automation" entry point in Special App Access.
 * This entry point is dynamically hidden if there are no valid agents on the device.
 */
public class ComputerControlSpecialAccessPreferenceController
        extends PreferenceController<Preference> {

    private final VirtualDeviceManager mVirtualDeviceManager;

    public ComputerControlSpecialAccessPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        this(context, preferenceKey, fragmentController, uxRestrictions,
                context.getSystemService(VirtualDeviceManager.class));
    }

    @VisibleForTesting
    ComputerControlSpecialAccessPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions,
            VirtualDeviceManager virtualDeviceManager) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
        mVirtualDeviceManager = virtualDeviceManager;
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

        PackageManager pm = getContext().getPackageManager();
        List<PackageInfo> holdingPackages = pm.getPackagesHoldingPermissions(
                new String[]{Manifest.permission.ACCESS_COMPUTER_CONTROL}, 0);

        for (PackageInfo packageInfo : holdingPackages) {
            ApplicationInfo appInfo = packageInfo.applicationInfo;
            if (appInfo != null) {
                if (mVirtualDeviceManager.isPackageApprovedToRunComputerControlAutomation(
                        packageInfo.packageName, UserHandle.getUserId(appInfo.uid))) {
                    return AVAILABLE;
                }
            }
        }

        return CONDITIONALLY_UNAVAILABLE;
    }

    @Override
    protected void updateState(Preference preference) {
        super.updateState(preference);
        preference.setSummary(getContext().getString(
                R.string.computer_control_automation_page_summary));
    }
}
