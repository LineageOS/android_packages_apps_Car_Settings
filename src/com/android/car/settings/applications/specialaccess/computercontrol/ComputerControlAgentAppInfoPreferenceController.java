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
import android.companion.virtual.computercontrol.ComputerControlConsentManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.UserHandle;

import androidx.annotation.VisibleForTesting;
import androidx.preference.Preference;

import com.android.car.settings.R;
import com.android.car.settings.common.FragmentController;
import com.android.settingslib.utils.StringUtil;

import java.util.Map;

/**
 * Controller for the "Screen Automation" entry point on an Agent app's info page.
 */
public class ComputerControlAgentAppInfoPreferenceController
        extends BaseComputerControlAppInfoPreferenceController {

    public ComputerControlAgentAppInfoPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
    }

    @VisibleForTesting
    ComputerControlAgentAppInfoPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions,
            VirtualDeviceManager virtualDeviceManager, PackageManager packageManager) {
        super(context, preferenceKey, fragmentController, uxRestrictions,
                virtualDeviceManager, packageManager);
    }

    @Override
    protected boolean isValidPackage(ApplicationInfo appInfo) {
        if (mPackageManager.checkPermission(Manifest.permission.ACCESS_COMPUTER_CONTROL,
                appInfo.packageName) != PackageManager.PERMISSION_GRANTED) {
            return false;
        }

        int userId = UserHandle.getUserId(appInfo.uid);
        return mVirtualDeviceManager.isPackageApprovedToRunComputerControlAutomation(
                appInfo.packageName, userId);
    }

    @Override
    protected void updateState(Preference preference) {
        super.updateState(preference);
        if (mAppInfo == null || mVirtualDeviceManager == null) {
            return;
        }
        ComputerControlConsentManager consentManager =
                mVirtualDeviceManager.getComputerControlConsentManager();
        if (consentManager == null) {
            return;
        }

        Map<String, Integer> consents = consentManager.getUserConsents(
                mAppInfo.uid, mAppInfo.packageName);
        int allowedCount = 0;
        for (Integer state : consents.values()) {
            if (state != null && state == ComputerControlConsentManager.ALLOWED) {
                allowedCount++;
            }
        }

        String summary;
        if (allowedCount == 0) {
            summary = getContext().getString(R.string.computer_control_automation_no_apps_allowed);
        } else {
            summary = StringUtil.getIcuPluralsString(getContext(), allowedCount,
                    R.string.computer_control_automation_apps_allowed);
        }
        preference.setSummary(summary);
    }

    @Override
    protected boolean handlePreferenceClicked(Preference preference) {
        if (mAppInfo != null) {
            int userId = UserHandle.getUserId(mAppInfo.uid);
            getFragmentController().launchFragment(
                    ComputerControlAgentFragment.getInstance(mAppInfo.packageName, userId));
            return true;
        }
        return false;
    }
}
