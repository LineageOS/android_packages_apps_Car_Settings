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

import android.content.Context;
import android.os.Bundle;
import android.os.UserHandle;

import com.android.car.settings.R;
import com.android.car.settings.common.SettingsFragment;

/**
 * Fragment for displaying and modifying active explicit consents between an Agent and Target app.
 */
public class ComputerControlConsentDetailsFragment extends SettingsFragment {

    public static final String EXTRA_AGENT_PACKAGE_NAME = "extra_agent_package_name";
    public static final String EXTRA_AGENT_USER_ID = "extra_agent_user_id";
    public static final String EXTRA_TARGET_PACKAGE_NAME = "extra_target_package_name";

    private String mAgentPackageName;
    private int mUserId;
    private String mTargetPackageName;

    /** Returns a new instance of the Fragment. */
    public static ComputerControlConsentDetailsFragment getInstance(
            String agentPackageName, int agentUserId, String targetPackageName) {
        ComputerControlConsentDetailsFragment fragment =
                new ComputerControlConsentDetailsFragment();
        Bundle args = new Bundle();
        args.putString(EXTRA_AGENT_PACKAGE_NAME, agentPackageName);
        args.putInt(EXTRA_AGENT_USER_ID, agentUserId);
        args.putString(EXTRA_TARGET_PACKAGE_NAME, targetPackageName);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.computer_control_consent_details;
    }

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);

        Bundle args = getArguments();
        if (args != null) {
            mAgentPackageName = args.getString(EXTRA_AGENT_PACKAGE_NAME);
            mUserId = args.getInt(EXTRA_AGENT_USER_ID, UserHandle.myUserId());
            mTargetPackageName = args.getString(EXTRA_TARGET_PACKAGE_NAME);
        }

        ComputerControlConsentDetailsHeaderPreferenceController headerController =
                use(ComputerControlConsentDetailsHeaderPreferenceController.class,
                        R.string.pk_computer_control_consent_details_header);
        if (headerController != null) {
            headerController.setAgentPackageName(mAgentPackageName);
            headerController.setUserId(mUserId);
            headerController.setTargetPackageName(mTargetPackageName);
        }

        ComputerControlConsentDetailsPreferenceController radioController =
                use(ComputerControlConsentDetailsPreferenceController.class,
                        R.string.pk_computer_control_consent_details_category);
        if (radioController != null) {
            radioController.setAgentPackageName(mAgentPackageName);
            radioController.setUserId(mUserId);
            radioController.setTargetPackageName(mTargetPackageName);
        }

        ComputerControlConsentDetailsFooterPreferenceController footerController =
                use(ComputerControlConsentDetailsFooterPreferenceController.class,
                        R.string.pk_computer_control_consent_details_footer);
        if (footerController != null) {
            footerController.setAgentPackageName(mAgentPackageName);
            footerController.setUserId(mUserId);
            footerController.setTargetPackageName(mTargetPackageName);
        }
    }
}
