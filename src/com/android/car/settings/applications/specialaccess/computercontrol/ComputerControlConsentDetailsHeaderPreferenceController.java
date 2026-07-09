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
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.UserHandle;

import com.android.car.settings.Flags;
import com.android.car.settings.R;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.PreferenceController;
import com.android.settingslib.Utils;

/**
 * Controller for the combo App Header on the Consent Detail screen.
 */
public class ComputerControlConsentDetailsHeaderPreferenceController
        extends PreferenceController<ComputerControlConsentDetailsHeaderPreference> {

    private String mAgentPackageName;
    private int mUserId;
    private String mTargetPackageName;

    public ComputerControlConsentDetailsHeaderPreferenceController(Context context,
            String preferenceKey, FragmentController fragmentController,
            CarUxRestrictions uxRestrictions) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
    }

    public void setAgentPackageName(String agentPackageName) {
        mAgentPackageName = agentPackageName;
    }

    public void setUserId(int userId) {
        mUserId = userId;
    }

    public void setTargetPackageName(String targetPackageName) {
        mTargetPackageName = targetPackageName;
    }

    @Override
    protected Class<ComputerControlConsentDetailsHeaderPreference> getPreferenceType() {
        return ComputerControlConsentDetailsHeaderPreference.class;
    }

    @Override
    protected int getDefaultAvailabilityStatus() {
        if (!Flags.computerControlPermissions()) {
            return CONDITIONALLY_UNAVAILABLE;
        }
        if (mAgentPackageName == null || mTargetPackageName == null) {
            return CONDITIONALLY_UNAVAILABLE;
        }
        return AVAILABLE;
    }

    @Override
    protected void updateState(ComputerControlConsentDetailsHeaderPreference preference) {
        super.updateState(preference);

        UserHandle user = UserHandle.of(mUserId);
        Context userContext = getContext().createContextAsUser(user, 0);
        PackageManager pm = userContext.getPackageManager();

        try {
            ApplicationInfo agentApp = pm.getApplicationInfo(mAgentPackageName, 0);
            ApplicationInfo targetApp = pm.getApplicationInfo(mTargetPackageName, 0);

            CharSequence agentLabel = agentApp.loadLabel(pm);
            CharSequence targetLabel = targetApp.loadLabel(pm);

            Drawable agentIcon = Utils.getBadgedIcon(getContext(), agentApp);
            Drawable targetIcon = Utils.getBadgedIcon(getContext(), targetApp);

            preference.setAgentIcon(agentIcon);
            preference.setTargetIcon(targetIcon);
            preference.setAgentLabel(agentLabel);

            preference.setSubHeading(getContext().getString(
                    R.string.computer_control_automation_target_app_sub_heading, targetLabel));
            preference.setContentHeading(getContext().getString(
                    R.string.computer_control_automation_target_app_content_heading,
                    agentLabel, targetLabel));
        } catch (PackageManager.NameNotFoundException e) {
            // Ignore
        }
    }
}
