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
import android.companion.virtual.VirtualDeviceManager;
import android.companion.virtual.computercontrol.ComputerControlConsentManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.UserHandle;

import androidx.annotation.VisibleForTesting;
import androidx.preference.Preference;

import com.android.car.settings.R;
import com.android.car.settings.common.FragmentController;
import com.android.settingslib.utils.StringUtil;

import java.util.List;
import java.util.Map;

/**
 * Controller for the "Screen Automation" entry point on a Target app's info page.
 */
public class ComputerControlTargetAppInfoPreferenceController
        extends BaseComputerControlAppInfoPreferenceController {

    private final ComputerControlConsentManager mConsentManager;

    public ComputerControlTargetAppInfoPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
        mConsentManager = mVirtualDeviceManager != null
                ? mVirtualDeviceManager.getComputerControlConsentManager() : null;
    }

    @VisibleForTesting
    ComputerControlTargetAppInfoPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions,
            VirtualDeviceManager virtualDeviceManager, PackageManager packageManager) {
        super(context, preferenceKey, fragmentController, uxRestrictions,
                virtualDeviceManager, packageManager);
        mConsentManager = mVirtualDeviceManager != null
                ? mVirtualDeviceManager.getComputerControlConsentManager() : null;
    }

    @Override
    protected boolean isValidPackage(ApplicationInfo appInfo) {
        int userId = UserHandle.getUserId(appInfo.uid);

        boolean isTargetable =
                mVirtualDeviceManager.isPackageTargetableForComputerControlAutomation(
                        appInfo.packageName, userId);

        if (isTargetable) {
            return true;
        }

        if (mConsentManager != null && mPackageManager != null) {
            List<PackageInfo> holdingPackages = mPackageManager.getPackagesHoldingPermissions(
                    new String[]{android.Manifest.permission.ACCESS_COMPUTER_CONTROL}, 0);
            for (PackageInfo packageInfo : holdingPackages) {
                ApplicationInfo agentAppInfo = packageInfo.applicationInfo;
                if (agentAppInfo != null) {
                    Map<String, Integer> consents = mConsentManager.getUserConsents(
                            agentAppInfo.uid, packageInfo.packageName);
                    if (consents.containsKey(appInfo.packageName)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    @Override
    protected void updateState(Preference preference) {
        super.updateState(preference);
        if (mAppInfo == null || mConsentManager == null || mPackageManager == null) {
            return;
        }

        int allowedCount = 0;
        List<PackageInfo> holdingPackages = mPackageManager.getPackagesHoldingPermissions(
                new String[]{android.Manifest.permission.ACCESS_COMPUTER_CONTROL}, 0);
        for (PackageInfo packageInfo : holdingPackages) {
            ApplicationInfo agentAppInfo = packageInfo.applicationInfo;
            if (agentAppInfo != null) {
                Map<String, Integer> consents = mConsentManager.getUserConsents(
                        agentAppInfo.uid, packageInfo.packageName);
                Integer state = consents.get(mAppInfo.packageName);
                if (state != null && state == ComputerControlConsentManager.ALLOWED) {
                    allowedCount++;
                }
            }
        }

        String summary;
        if (allowedCount == 0) {
            summary = getContext().getString(
                    R.string.computer_control_automation_no_agents_allowed);
        } else {
            summary = StringUtil.getIcuPluralsString(getContext(), allowedCount,
                    R.string.computer_control_automation_agents_allowed);
        }
        preference.setSummary(summary);
    }

    @Override
    protected boolean handlePreferenceClicked(Preference preference) {
        if (mAppInfo != null) {
            int userId = UserHandle.getUserId(mAppInfo.uid);
            getFragmentController().launchFragment(
                    ComputerControlTargetFragment.getInstance(mAppInfo.packageName, userId));
            return true;
        }
        return false;
    }
}
