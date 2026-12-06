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

import android.companion.virtual.VirtualDeviceManager;
import android.companion.virtual.computercontrol.ComputerControlConsentManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.UserHandle;
import android.util.Log;
import android.widget.Toast;

import androidx.preference.PreferenceGroup;

import com.android.car.settings.R;
import com.android.car.settings.common.SettingsFragment;
import com.android.car.ui.toolbar.MenuItem;

import java.util.Collections;
import java.util.List;

/**
 * Fragment for Computer Control Agent flow.
 */
public class ComputerControlAgentFragment extends SettingsFragment {

    private static final String TAG = "ComputerControlAgentFrg";
    public static final String EXTRA_PACKAGE_NAME = "extra_package_name";
    public static final String EXTRA_USER_ID = "extra_user_id";
    private ApplicationInfo mAppInfo;
    private MenuItem mRemoveAllHeaderButton;

    /** Returns a new instance of the fragment for the given package name. */
    public static ComputerControlAgentFragment getInstance(String packageName) {
        return getInstance(packageName, UserHandle.myUserId());
    }

    /** Returns a new instance of the fragment for the given package name and user ID. */
    public static ComputerControlAgentFragment getInstance(String packageName, int userId) {
        ComputerControlAgentFragment fragment = new ComputerControlAgentFragment();
        Bundle bundle = new Bundle();
        bundle.putString(EXTRA_PACKAGE_NAME, packageName);
        bundle.putInt(EXTRA_USER_ID, userId);
        fragment.setArguments(bundle);
        return fragment;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.computer_control_agent_fragment;
    }

    @Override
    public List<MenuItem> getToolbarMenuItems() {
        return Collections.singletonList(mRemoveAllHeaderButton);
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mRemoveAllHeaderButton = new MenuItem.Builder(getContext())
                .setTitle(R.string.computer_control_remove_all_title)
                .setOnClickListener(i -> removeAllConsents())
                .build();
    }

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);

        Bundle args = getArguments();
        if (args != null) {
            String packageName = args.getString(EXTRA_PACKAGE_NAME);
            int userId = args.getInt(EXTRA_USER_ID, UserHandle.myUserId());
            if (packageName != null) {
                try {
                    Context userContext = context.createContextAsUser(
                            UserHandle.of(userId), /* flags= */ 0);
                    mAppInfo = userContext.getPackageManager().getApplicationInfo(packageName, 0);
                } catch (PackageManager.NameNotFoundException e) {
                    Log.e(TAG, "Failed to resolve agent application info for " + packageName, e);
                }
            }
        }

        use(ComputerControlHeaderPreferenceController.class,
                R.string.pk_computer_control_agent_header).setApplicationInfo(mAppInfo);
        use(ComputerControlAgentDescriptionPreferenceController.class,
                R.string.pk_computer_control_agent_description).setApplicationInfo(mAppInfo);
        use(ComputerControlAgentAssistantWarningPreferenceController.class,
                R.string.pk_computer_control_agent_assistant_warning).setApplicationInfo(mAppInfo);
        use(ComputerControlAgentListPreferenceController.class,
                R.string.pk_computer_control_agent_list).setApplicationInfo(mAppInfo);
        use(ComputerControlAgentFooterPreferenceController.class,
                R.string.pk_computer_control_agent_footer).setApplicationInfo(mAppInfo);
    }

    @Override
    public void onResume() {
        super.onResume();
        updateToolbar();
    }

    private void removeAllConsents() {
        VirtualDeviceManager vdm = getContext().getSystemService(VirtualDeviceManager.class);
        ComputerControlConsentManager consentManager = vdm != null
                ? vdm.getComputerControlConsentManager() : null;
        if (consentManager != null && mAppInfo != null) {
            consentManager.clearAllUserConsents(mAppInfo.uid, mAppInfo.packageName);
            Toast.makeText(getContext(),
                    R.string.computer_control_automation_automatable_all_apps_removed,
                    Toast.LENGTH_SHORT).show();

            ComputerControlAgentListPreferenceController listController = use(
                    ComputerControlAgentListPreferenceController.class,
                    R.string.pk_computer_control_agent_list);
            if (listController != null) {
                PreferenceGroup preferenceGroup = getPreferenceScreen().findPreference(
                        getString(R.string.pk_computer_control_agent_list));
                if (preferenceGroup != null) {
                    listController.updateState(preferenceGroup);
                }
            }
            updateToolbar();
        }
    }

    private void updateToolbar() {
        if (mRemoveAllHeaderButton != null) {
            mRemoveAllHeaderButton.setEnabled(hasConsents());
            getToolbar().setMenuItems(getToolbarMenuItems());
        }
    }

    private boolean hasConsents() {
        if (mAppInfo == null) {
            return false;
        }
        VirtualDeviceManager vdm = getContext().getSystemService(VirtualDeviceManager.class);
        ComputerControlConsentManager consentManager = vdm != null
                ? vdm.getComputerControlConsentManager() : null;
        if (consentManager == null) {
            return false;
        }
        return !consentManager.getUserConsents(mAppInfo.uid, mAppInfo.packageName).isEmpty();
    }
}
