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
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.UserHandle;
import android.util.Log;

import androidx.annotation.VisibleForTesting;
import androidx.preference.Preference;
import androidx.preference.PreferenceGroup;

import com.android.car.settings.R;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.PreferenceController;
import com.android.car.ui.preference.CarUiPreference;
import com.android.settingslib.Utils;

import java.util.Map;

/**
 * Controller for listing target apps allowed to be automated by a specific digital assistant
 * Agent app.
 * TODO(b/525542615): Extract shared ComputerControlUiUtil for Screen Automation list controllers.
 */
public class ComputerControlAgentListPreferenceController
        extends PreferenceController<PreferenceGroup> {

    private static final String TAG = "ComputerControlAgentLst";
    private final VirtualDeviceManager mVirtualDeviceManager;
    private final ComputerControlConsentManager mConsentManager;
    private final PackageManager mPackageManager;
    private ApplicationInfo mAppInfo; // The Agent App

    public ComputerControlAgentListPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        this(context, preferenceKey, fragmentController, uxRestrictions,
                context.getSystemService(VirtualDeviceManager.class), context.getPackageManager());
    }

    @VisibleForTesting
    ComputerControlAgentListPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions,
            VirtualDeviceManager virtualDeviceManager, PackageManager packageManager) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
        mVirtualDeviceManager = virtualDeviceManager;
        mConsentManager = mVirtualDeviceManager != null
                ? mVirtualDeviceManager.getComputerControlConsentManager() : null;
        mPackageManager = packageManager;
    }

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

    @Override
    protected void updateState(PreferenceGroup preferenceGroup) {
        preferenceGroup.removeAll();

        if (mConsentManager == null || mAppInfo == null) {
            return;
        }

        Map<String, Integer> consents = mConsentManager.getUserConsents(
                mAppInfo.uid, mAppInfo.packageName);

        if (consents.isEmpty()) {
            CharSequence appLabel = mAppInfo.loadLabel(mPackageManager);
            Preference emptyPreference = new Preference(getContext());
            emptyPreference.setTitle(getContext().getString(
                    R.string.computer_control_automation_target_list_of_agent_empty_title,
                    appLabel));
            emptyPreference.setSelectable(false);
            preferenceGroup.addPreference(emptyPreference);
            return;
        }

        UserHandle user = UserHandle.getUserHandleForUid(mAppInfo.uid);

        for (Map.Entry<String, Integer> entry : consents.entrySet()) {
            String targetPackageName = entry.getKey();
            int consentState = entry.getValue();

            try {
                ApplicationInfo targetAppInfo = mPackageManager
                        .getApplicationInfoAsUser(targetPackageName, 0, user);
                CharSequence label = targetAppInfo.loadLabel(mPackageManager);
                Drawable icon = Utils.getBadgedIcon(getContext(), targetAppInfo);

                CarUiPreference preference = new CarUiPreference(getContext());
                preference.setTitle(label);
                preference.setIcon(icon);

                String summary;
                if (consentState == ComputerControlConsentManager.ALLOWED) {
                    summary = getContext().getString(R.string.computer_control_consent_allowed);
                } else if (consentState == ComputerControlConsentManager.NOT_ALLOWED) {
                    summary = getContext().getString(R.string.computer_control_consent_not_allowed);
                } else {
                    summary = getContext().getString(R.string.computer_control_consent_ask);
                }
                preference.setSummary(summary);
                preference.setSelectable(true);
                preference.setOnPreferenceClickListener(pref -> {
                    getFragmentController().launchFragment(
                            ComputerControlConsentDetailsFragment.getInstance(
                                    mAppInfo.packageName, user.getIdentifier(),
                                    targetPackageName));
                    return true;
                });
                preferenceGroup.addPreference(preference);
            } catch (PackageManager.NameNotFoundException e) {
                Log.e(TAG, "Failed to resolve target application info for " + targetPackageName, e);
            }
        }
    }
}
