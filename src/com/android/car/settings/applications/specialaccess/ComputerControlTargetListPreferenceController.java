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

import android.app.role.RoleManager;
import android.car.drivingstate.CarUxRestrictions;
import android.companion.virtual.VirtualDeviceManager;
import android.companion.virtual.computercontrol.ComputerControlConsentManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.UserHandle;
import android.os.UserManager;

import androidx.annotation.VisibleForTesting;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroup;

import com.android.car.settings.R;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.PreferenceController;
import com.android.car.ui.preference.CarUiPreference;
import com.android.settingslib.Utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Controller for listing digital assistant Agent apps allowed to automate a specific Target app.
 * TODO(b/525542615): Extract shared ComputerControlUiUtil for Screen Automation list controllers.
 */
public class ComputerControlTargetListPreferenceController
        extends PreferenceController<PreferenceGroup> {

    private final VirtualDeviceManager mVirtualDeviceManager;
    private final ComputerControlConsentManager mConsentManager;
    private final PackageManager mPackageManager;
    private final RoleManager mRoleManager;
    private final UserManager mUserManager;
    private ApplicationInfo mAppInfo; // The Target App

    public ComputerControlTargetListPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        this(context, preferenceKey, fragmentController, uxRestrictions,
                context.getSystemService(VirtualDeviceManager.class), context.getPackageManager(),
                context.getSystemService(RoleManager.class),
                context.getSystemService(UserManager.class));
    }

    @VisibleForTesting
    ComputerControlTargetListPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions,
            VirtualDeviceManager virtualDeviceManager, PackageManager packageManager,
            RoleManager roleManager, UserManager userManager) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
        mVirtualDeviceManager = virtualDeviceManager;
        mConsentManager = mVirtualDeviceManager != null
                ? mVirtualDeviceManager.getComputerControlConsentManager() : null;
        mPackageManager = packageManager;
        mRoleManager = roleManager;
        mUserManager = userManager;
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

        // Add the explanation text as a preference at the top
        CharSequence appLabel = mAppInfo.loadLabel(mPackageManager);
        Preference descriptionPreference = new Preference(getContext());
        descriptionPreference.setSummary(getContext().getString(
                R.string.computer_control_automation_target_list_header, appLabel));
        descriptionPreference.setSelectable(false);
        preferenceGroup.addPreference(descriptionPreference);

        List<PackageInfo> packagesHoldingPermissions =
                mPackageManager.getPackagesHoldingPermissions(
                        new String[]{android.Manifest.permission.ACCESS_COMPUTER_CONTROL},
                        /* flags= */ 0);

        String targetPackageName = mAppInfo.packageName;

        // Get default assistant packages
        UserHandle appUser = UserHandle.getUserHandleForUid(mAppInfo.uid);
        UserHandle userToCheck = mUserManager.getProfileParent(appUser);
        if (userToCheck == null) {
            userToCheck = appUser;
        }
        List<String> defaultAssistantPackages = mRoleManager.getRoleHoldersAsUser(
                RoleManager.ROLE_ASSISTANT, userToCheck);

        List<CarUiPreference> defaultPrefs = new ArrayList<>();
        List<CarUiPreference> otherPrefs = new ArrayList<>();

        for (PackageInfo packageInfo : packagesHoldingPermissions) {
            ApplicationInfo agentAppInfo = packageInfo.applicationInfo;
            if (agentAppInfo == null) {
                continue;
            }

            Map<String, Integer> agentConsents = mConsentManager.getUserConsents(
                    agentAppInfo.uid, agentAppInfo.packageName);

            if (!agentConsents.containsKey(targetPackageName)) {
                continue;
            }

            int consentState = agentConsents.get(targetPackageName);

            CarUiPreference preference = createAssistantPreference(agentAppInfo, consentState,
                    targetPackageName);

            if (defaultAssistantPackages.contains(agentAppInfo.packageName)) {
                defaultPrefs.add(preference);
            } else {
                otherPrefs.add(preference);
            }
        }

        if (defaultPrefs.isEmpty() && otherPrefs.isEmpty()) {
            Preference emptyPreference = new Preference(getContext());
            emptyPreference.setTitle(getContext().getString(
                    R.string.computer_control_automation_agent_list_of_target_empty_title,
                    appLabel));
            emptyPreference.setSelectable(false);
            preferenceGroup.addPreference(emptyPreference);
            return;
        }

        if (!defaultPrefs.isEmpty()) {
            PreferenceCategory defaultCategory = new PreferenceCategory(getContext());
            defaultCategory.setTitle(
                    R.string.computer_control_automation_default_digital_assistant);
            preferenceGroup.addPreference(defaultCategory);
            for (CarUiPreference pref : defaultPrefs) {
                defaultCategory.addPreference(pref);
            }
        }

        if (!otherPrefs.isEmpty()) {
            PreferenceCategory otherCategory = new PreferenceCategory(getContext());
            if (!defaultPrefs.isEmpty()) {
                otherCategory.setTitle(
                        R.string.computer_control_automation_other_digital_assistants);
            } else {
                otherCategory.setTitle(
                        R.string.computer_control_automation_digital_assistants);
            }
            preferenceGroup.addPreference(otherCategory);
            for (CarUiPreference pref : otherPrefs) {
                otherCategory.addPreference(pref);
            }
        }
    }

    private CarUiPreference createAssistantPreference(ApplicationInfo agentAppInfo,
            int consentState, String targetPackageName) {
        CharSequence label = agentAppInfo.loadLabel(mPackageManager);
        Drawable icon = Utils.getBadgedIcon(getContext(), agentAppInfo);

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
        int userId = UserHandle.getUserId(agentAppInfo.uid);
        preference.setSelectable(true);
        preference.setOnPreferenceClickListener(pref -> {
            getFragmentController().launchFragment(
                    ComputerControlConsentDetailsFragment.getInstance(
                            agentAppInfo.packageName, userId, targetPackageName));
            return true;
        });
        return preference;
    }
}
