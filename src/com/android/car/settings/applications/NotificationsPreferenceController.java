/*
 * Copyright (C) 2019 The Android Open Source Project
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

package com.android.car.settings.applications;

import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;

import androidx.preference.TwoStatePreference;

import com.android.car.settings.R;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.Logger;
import com.android.car.settings.notifications.BaseNotificationsPreferenceController;
import com.android.car.settings.preferenceservice.PreferenceScreenRegistry;
import com.android.car.settings.preferenceservice.preference.PreferenceValueExporter;
import com.android.settingslib.datastore.KeyValueStore;
import com.android.settingslib.datastore.KeyedObserver;

/**
 * Controller for preference which enables / disables showing notifications for an application.
 */
public class NotificationsPreferenceController extends
        BaseNotificationsPreferenceController<TwoStatePreference>
        implements PreferenceValueExporter<Boolean> {

    private static final Logger LOG = new Logger(NotificationsPreferenceController.class);

    private String mPackageName;
    private int mUid;
    private ApplicationInfo mAppInfo;
    private KeyValueStore mStorage;
    private String mEncodedKey;
    private boolean mIsStarted = false;

    private final KeyedObserver<String> mObserver = (key, reason) -> {
        LOG.d("onKeyChanged key=" + key);
        refreshUi();
    };

    public NotificationsPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
    }

    public void setPackageInfo(PackageInfo packageInfo) {
        if (mStorage != null && mEncodedKey != null) {
            mStorage.removeObserver(mEncodedKey, mObserver);
        }

        mPackageName = packageInfo.packageName;
        mUid = packageInfo.applicationInfo.uid;
        mAppInfo = packageInfo.applicationInfo;
        mEncodedKey = AppNotificationStore.getKeyForPackage(getPreferenceKey(), mPackageName);

        com.android.car.settings.preferenceservice.preferencescreen.PreferenceScreen screen =
                PreferenceScreenRegistry.getInstance(getContext())
                        .getExportedScreen(
                                getContext().getString(R.string.psk_application_details));
        mStorage = screen != null ? screen.getStore(getPreferenceKey()) : null;

        if (mIsStarted && mStorage != null) {
            mStorage.addObserver(mEncodedKey, mObserver, getContext().getMainExecutor());
        }
    }

    @Override
    protected Class<TwoStatePreference> getPreferenceType() {
        return TwoStatePreference.class;
    }

    @Override
    protected void updateState(TwoStatePreference preference) {
        preference.setChecked(Boolean.TRUE.equals(getPreferenceValue()));
        preference.setEnabled(areNotificationsChangeable(mAppInfo));
    }

    @Override
    protected boolean handlePreferenceChanged(TwoStatePreference preference, Object newValue) {
        boolean enabled = (boolean) newValue;
        return setPreferenceValue(enabled);
    }

    @Override
    public Boolean getPreferenceValue() {
        if (mStorage == null) {
            return areNotificationsEnabled(mPackageName, mUid);
        }
        return mStorage.getValue(mEncodedKey, Boolean.class);
    }

    @Override
    public boolean setPreferenceValue(Boolean value) {
        if (mStorage == null) {
            return toggleNotificationsSetting(mPackageName, mUid, value);
        }
        try {
            mStorage.setValue(mEncodedKey, Boolean.class, value);
        } catch (Exception e) {
            LOG.e("Error setting notification value", e);
            return false;
        }
        return true;
    }

    @Override
    protected void onStartInternal() {
        super.onStartInternal();
        mIsStarted = true;
        if (mStorage != null) {
            mStorage.addObserver(mEncodedKey, mObserver, getContext().getMainExecutor());
        }
    }

    @Override
    protected void onStopInternal() {
        super.onStopInternal();
        mIsStarted = false;
        if (mStorage != null) {
            mStorage.removeObserver(mEncodedKey, mObserver);
        }
    }
}
