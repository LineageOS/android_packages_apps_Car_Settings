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
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.UserHandle;
import android.os.UserManager;

import androidx.annotation.VisibleForTesting;
import androidx.preference.Preference;

import com.android.car.settings.R;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.PreferenceController;

import java.util.List;

/**
 * Preference controller for the agent description in Computer Control settings.
 */
public class ComputerControlAgentDescriptionPreferenceController
        extends PreferenceController<Preference> {

    private final RoleManager mRoleManager;
    private final UserManager mUserManager;
    private final PackageManager mPackageManager;
    private ApplicationInfo mAppInfo;

    public ComputerControlAgentDescriptionPreferenceController(Context context,
            String preferenceKey, FragmentController fragmentController,
            CarUxRestrictions uxRestrictions) {
        this(context, preferenceKey, fragmentController, uxRestrictions,
                context.getSystemService(RoleManager.class),
                context.getSystemService(UserManager.class),
                context.getPackageManager());
    }

    @VisibleForTesting
    ComputerControlAgentDescriptionPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions,
            RoleManager roleManager, UserManager userManager, PackageManager packageManager) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
        mRoleManager = roleManager;
        mUserManager = userManager;
        mPackageManager = packageManager;
    }

    /** Sets the agent application info. */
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
        if (mAppInfo == null) {
            return;
        }

        CharSequence appLabel = mAppInfo.loadLabel(mPackageManager);
        boolean isDefaultAssistant = isDefaultAssistant();

        int summaryResId = isDefaultAssistant
                ? R.string.computer_control_automation_sub_heading
                : R.string.computer_control_automation_sub_heading_non_default_assistant;

        preference.setSummary(getContext().getString(summaryResId, appLabel));
    }

    private boolean isDefaultAssistant() {
        if (mRoleManager == null || mUserManager == null || mAppInfo == null) {
            return false;
        }
        UserHandle user = UserHandle.getUserHandleForUid(mAppInfo.uid);
        UserHandle userToCheck = mUserManager.getProfileParent(user);
        if (userToCheck == null) {
            userToCheck = user;
        }
        List<String> roleHolders = mRoleManager.getRoleHoldersAsUser(
                RoleManager.ROLE_ASSISTANT, userToCheck);
        return roleHolders.contains(mAppInfo.packageName);
    }
}
