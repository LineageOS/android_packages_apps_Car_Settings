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

import com.android.car.settings.Flags;
import com.android.car.settings.R;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.PreferenceController;
import com.android.car.ui.preference.CarUiPreference;
import com.android.settingslib.Utils;
import com.android.settingslib.utils.StringUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Controller for listing screen automation Agent apps inside Special App Access.
 */
public class ComputerControlSpecialAccessAgentListPreferenceController
        extends PreferenceController<PreferenceGroup> {

    private final VirtualDeviceManager mVirtualDeviceManager;
    private final ComputerControlConsentManager mConsentManager;
    private final PackageManager mPackageManager;
    private final RoleManager mRoleManager;
    private final UserManager mUserManager;

    public ComputerControlSpecialAccessAgentListPreferenceController(Context context,
            String preferenceKey, FragmentController fragmentController,
            CarUxRestrictions uxRestrictions) {
        this(context, preferenceKey, fragmentController, uxRestrictions,
                context.getSystemService(VirtualDeviceManager.class),
                context.getPackageManager(),
                context.getSystemService(RoleManager.class),
                context.getSystemService(UserManager.class));
    }

    @VisibleForTesting
    ComputerControlSpecialAccessAgentListPreferenceController(Context context,
            String preferenceKey, FragmentController fragmentController,
            CarUxRestrictions uxRestrictions, VirtualDeviceManager virtualDeviceManager,
            PackageManager packageManager, RoleManager roleManager, UserManager userManager) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
        mVirtualDeviceManager = virtualDeviceManager;
        mConsentManager = mVirtualDeviceManager != null
                ? mVirtualDeviceManager.getComputerControlConsentManager() : null;
        mPackageManager = packageManager;
        mRoleManager = roleManager;
        mUserManager = userManager;
    }

    @Override
    protected Class<PreferenceGroup> getPreferenceType() {
        return PreferenceGroup.class;
    }

    @Override
    protected int getDefaultAvailabilityStatus() {
        if (!Flags.computerControlPermissions() || mVirtualDeviceManager == null
                || mConsentManager == null) {
            return CONDITIONALLY_UNAVAILABLE;
        }
        return AVAILABLE;
    }

    @Override
    protected void updateState(PreferenceGroup preferenceGroup) {
        preferenceGroup.removeAll();

        if (mVirtualDeviceManager == null || mConsentManager == null || mPackageManager == null) {
            return;
        }

        List<PackageInfo> packagesHoldingPermissions =
                mPackageManager.getPackagesHoldingPermissions(
                        new String[]{Manifest.permission.ACCESS_COMPUTER_CONTROL},
                        /* flags= */ 0);

        UserHandle currentUser = UserHandle.of(UserHandle.myUserId());
        UserHandle userToCheck = mUserManager != null
                ? mUserManager.getProfileParent(currentUser) : null;
        if (userToCheck == null) {
            userToCheck = currentUser;
        }
        List<String> defaultAssistantPackages = mRoleManager != null
                ? mRoleManager.getRoleHoldersAsUser(RoleManager.ROLE_ASSISTANT, userToCheck)
                : new ArrayList<>();

        List<CarUiPreference> defaultPrefs = new ArrayList<>();
        List<CarUiPreference> otherPrefs = new ArrayList<>();

        for (PackageInfo packageInfo : packagesHoldingPermissions) {
            ApplicationInfo agentAppInfo = packageInfo.applicationInfo;
            if (agentAppInfo == null) {
                continue;
            }

            int userId = UserHandle.getUserId(agentAppInfo.uid);
            if (!mVirtualDeviceManager.isPackageApprovedToRunComputerControlAutomation(
                    packageInfo.packageName, userId)) {
                continue;
            }

            CharSequence label = agentAppInfo.loadLabel(mPackageManager);
            Drawable icon = Utils.getBadgedIcon(getContext(), agentAppInfo);

            CarUiPreference preference = new CarUiPreference(getContext());
            preference.setTitle(label);
            preference.setIcon(icon);

            Map<String, Integer> agentConsents = mConsentManager.getUserConsents(
                    agentAppInfo.uid, agentAppInfo.packageName);
            int allowedCount = 0;
            for (Integer state : agentConsents.values()) {
                if (state != null && state == ComputerControlConsentManager.ALLOWED) {
                    allowedCount++;
                }
            }

            String summary;
            if (allowedCount == 0) {
                summary = getContext().getString(
                        R.string.computer_control_automation_no_apps_allowed);
            } else {
                summary = StringUtil.getIcuPluralsString(getContext(), allowedCount,
                        R.string.computer_control_automation_apps_allowed);
            }
            preference.setSummary(summary);

            preference.setSelectable(true);
            preference.setOnPreferenceClickListener(pref -> {
                getFragmentController().launchFragment(
                        ComputerControlAgentFragment.getInstance(agentAppInfo.packageName, userId));
                return true;
            });

            if (defaultAssistantPackages.contains(agentAppInfo.packageName)) {
                defaultPrefs.add(preference);
            } else {
                otherPrefs.add(preference);
            }
        }

        if (defaultPrefs.isEmpty() && otherPrefs.isEmpty()) {
            Preference emptyPreference = new Preference(getContext());
            emptyPreference.setTitle(getContext().getString(
                    R.string.computer_control_automation_agent_list_empty_title));
            emptyPreference.setSelectable(false);
            preferenceGroup.addPreference(emptyPreference);
            return;
        }

        Preference headerPreference = new Preference(getContext());
        headerPreference.setSummary(getContext().getString(
                R.string.computer_control_automation_agent_list_header));
        headerPreference.setSelectable(false);
        preferenceGroup.addPreference(headerPreference);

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

        Preference footerPreference = new Preference(getContext());
        footerPreference.setSummary(getContext().getString(
                R.string.computer_control_automation_footer_requirement));
        footerPreference.setSelectable(false);
        preferenceGroup.addPreference(footerPreference);
    }
}
