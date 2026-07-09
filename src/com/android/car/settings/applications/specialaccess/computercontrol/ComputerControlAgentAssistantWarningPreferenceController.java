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

import android.app.role.RoleManager;
import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.UserHandle;
import android.os.UserManager;
import android.provider.Settings;

import androidx.annotation.VisibleForTesting;
import androidx.preference.Preference;

import com.android.car.settings.R;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.PreferenceController;

import java.util.List;

/**
 * Preference controller for the assistant warning banner in Computer Control settings.
 */
public class ComputerControlAgentAssistantWarningPreferenceController
        extends PreferenceController<Preference> {

    private final RoleManager mRoleManager;
    private final UserManager mUserManager;
    private final PackageManager mPackageManager;
    private ApplicationInfo mAppInfo;

    public ComputerControlAgentAssistantWarningPreferenceController(Context context,
            String preferenceKey, FragmentController fragmentController,
            CarUxRestrictions uxRestrictions) {
        this(context, preferenceKey, fragmentController, uxRestrictions,
                context.getSystemService(RoleManager.class),
                context.getSystemService(UserManager.class),
                context.getPackageManager());
    }

    @VisibleForTesting
    ComputerControlAgentAssistantWarningPreferenceController(Context context, String preferenceKey,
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
        if (mAppInfo == null) {
            return CONDITIONALLY_UNAVAILABLE;
        }
        return isDefaultAssistant() ? CONDITIONALLY_UNAVAILABLE : AVAILABLE;
    }

    @Override
    protected void updateState(Preference preference) {
        if (mAppInfo == null) {
            return;
        }
        CharSequence appLabel = mAppInfo.loadLabel(mPackageManager);
        preference.setTitle(getContext().getString(
                R.string.computer_control_automation_banner_to_change_assistant_title, appLabel));
        preference.setSummary(getContext().getString(
                R.string.computer_control_automation_banner_to_change_assistant_text, appLabel));
    }

    @Override
    protected boolean handlePreferenceClicked(Preference preference) {
        Intent intent = new Intent(Settings.ACTION_VOICE_INPUT_SETTINGS);
        if (mUserManager != null && mAppInfo != null) {
            UserHandle user = UserHandle.getUserHandleForUid(mAppInfo.uid);
            UserHandle parentUser = mUserManager.getProfileParent(user);
            if (parentUser == null) {
                parentUser = user;
            }
            getContext().startActivityAsUser(intent, parentUser);
            return true;
        }
        return false;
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
