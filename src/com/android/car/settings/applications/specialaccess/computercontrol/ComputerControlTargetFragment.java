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
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.UserHandle;

import com.android.car.settings.R;
import com.android.car.settings.common.Logger;
import com.android.car.settings.common.SettingsFragment;

/**
 * Fragment for Computer Control Target flow.
 */
public class ComputerControlTargetFragment extends SettingsFragment {

    private static final Logger LOG = new Logger(ComputerControlTargetFragment.class);
    public static final String EXTRA_PACKAGE_NAME = "extra_package_name";
    public static final String EXTRA_USER_ID = "extra_user_id";
    private ApplicationInfo mAppInfo;

    /** Returns a new instance of the fragment for the given package name. */
    public static ComputerControlTargetFragment getInstance(String packageName) {
        return getInstance(packageName, UserHandle.myUserId());
    }

    /** Returns a new instance of the fragment for the given package name and user ID. */
    public static ComputerControlTargetFragment getInstance(String packageName, int userId) {
        ComputerControlTargetFragment fragment = new ComputerControlTargetFragment();
        Bundle bundle = new Bundle();
        bundle.putString(EXTRA_PACKAGE_NAME, packageName);
        bundle.putInt(EXTRA_USER_ID, userId);
        fragment.setArguments(bundle);
        return fragment;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.computer_control_target_fragment;
    }

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);

        Bundle args = getArguments();
        String packageName = args != null ? args.getString(EXTRA_PACKAGE_NAME) : null;
        int userId = args != null
                ? args.getInt(EXTRA_USER_ID, UserHandle.myUserId())
                : UserHandle.myUserId();
        if (packageName != null) {
            try {
                Context userContext = context.createContextAsUser(
                        UserHandle.of(userId), /* flags= */ 0);
                mAppInfo = userContext.getPackageManager().getApplicationInfo(packageName, 0);
            } catch (PackageManager.NameNotFoundException e) {
                LOG.w("Failed to retrieve ApplicationInfo for package: " + packageName, e);
            }
        }

        use(ComputerControlHeaderPreferenceController.class,
                R.string.pk_computer_control_target_header).setApplicationInfo(mAppInfo);
        use(ComputerControlTargetListPreferenceController.class,
                R.string.pk_computer_control_target_list).setApplicationInfo(mAppInfo);
        use(ComputerControlTargetFooterPreferenceController.class,
                R.string.pk_computer_control_target_footer).setApplicationInfo(mAppInfo);
    }
}
