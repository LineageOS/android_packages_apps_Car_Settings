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
import android.os.Process;
import android.os.UserHandle;

import androidx.annotation.VisibleForTesting;
import androidx.preference.Preference;
import androidx.preference.PreferenceGroup;

import com.android.car.settings.Flags;
import com.android.car.settings.R;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.PreferenceController;
import com.android.car.ui.preference.CarUiRadioButtonPreference;

import java.util.ArrayList;
import java.util.List;

/**
 * Controller for the tri-state radio buttons on the Consent Detail screen.
 */
public class ComputerControlConsentDetailsPreferenceController
        extends PreferenceController<PreferenceGroup> {

    private final VirtualDeviceManager mVirtualDeviceManager;
    private ComputerControlConsentManager mConsentManager;
    private String mAgentPackageName;
    private int mUserId;
    private int mAgentUid = Process.INVALID_UID;
    private String mTargetPackageName;
    private List<CarUiRadioButtonPreference> mRadioButtons = new ArrayList<>();

    public ComputerControlConsentDetailsPreferenceController(Context context,
            String preferenceKey, FragmentController fragmentController,
            CarUxRestrictions uxRestrictions) {
        this(context, preferenceKey, fragmentController, uxRestrictions,
                context.getSystemService(VirtualDeviceManager.class));
    }

    @VisibleForTesting
    ComputerControlConsentDetailsPreferenceController(Context context,
            String preferenceKey, FragmentController fragmentController,
            CarUxRestrictions uxRestrictions, VirtualDeviceManager virtualDeviceManager) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
        mVirtualDeviceManager = virtualDeviceManager;
        if (mVirtualDeviceManager != null) {
            mConsentManager = mVirtualDeviceManager.getComputerControlConsentManager();
        }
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
    protected Class<PreferenceGroup> getPreferenceType() {
        return PreferenceGroup.class;
    }

    @Override
    protected int getDefaultAvailabilityStatus() {
        if (!Flags.computerControlPermissions()) {
            return CONDITIONALLY_UNAVAILABLE;
        }
        if (mConsentManager == null || mAgentPackageName == null || mTargetPackageName == null) {
            return CONDITIONALLY_UNAVAILABLE;
        }
        resolveAgentUid();
        if (mAgentUid == Process.INVALID_UID) {
            return CONDITIONALLY_UNAVAILABLE;
        }
        return AVAILABLE;
    }

    @Override
    protected void updateState(PreferenceGroup preferenceGroup) {
        super.updateState(preferenceGroup);
        resolveAgentUid();
        preferenceGroup.removeAll();
        mRadioButtons.clear();

        int currentConsent = mConsentManager.getUserConsent(
                mAgentUid, mAgentPackageName, mTargetPackageName);

        CarUiRadioButtonPreference alwaysAllow = createRadioButton(
                getContext().getString(R.string.computer_control_automation_always_allow),
                ComputerControlConsentManager.ALLOWED,
                currentConsent == ComputerControlConsentManager.ALLOWED);
        preferenceGroup.addPreference(alwaysAllow);

        CarUiRadioButtonPreference askEveryTime = createRadioButton(
                getContext().getString(R.string.computer_control_automation_ask_every_time),
                ComputerControlConsentManager.DEFAULT,
                currentConsent == ComputerControlConsentManager.DEFAULT);
        preferenceGroup.addPreference(askEveryTime);

        CarUiRadioButtonPreference dontAllow = createRadioButton(
                getContext().getString(R.string.computer_control_automation_dont_allow),
                ComputerControlConsentManager.NOT_ALLOWED,
                currentConsent == ComputerControlConsentManager.NOT_ALLOWED);
        preferenceGroup.addPreference(dontAllow);
    }

    private void resolveAgentUid() {
        if (mAgentPackageName != null && mAgentUid == Process.INVALID_UID) {
            UserHandle user = UserHandle.of(mUserId);
            Context userContext = getContext().createContextAsUser(user, 0);
            try {
                ApplicationInfo info = userContext.getPackageManager()
                        .getApplicationInfo(mAgentPackageName, 0);
                mAgentUid = info.uid;
            } catch (PackageManager.NameNotFoundException e) {
                // Ignore
            }
        }
    }

    private CarUiRadioButtonPreference createRadioButton(String title, int consentState,
            boolean isChecked) {
        CarUiRadioButtonPreference button = new CarUiRadioButtonPreference(getContext());
        button.setTitle(title);
        button.setChecked(isChecked);
        button.setOnPreferenceClickListener(pref -> {
            mConsentManager.setUserConsent(
                    mAgentUid, mAgentPackageName, mTargetPackageName, consentState);
            refreshRadioButtons(pref);
            return true;
        });
        mRadioButtons.add(button);
        return button;
    }

    private void refreshRadioButtons(Preference selectedPreference) {
        for (CarUiRadioButtonPreference button : mRadioButtons) {
            button.setChecked(button == selectedPreference);
        }
    }
}
