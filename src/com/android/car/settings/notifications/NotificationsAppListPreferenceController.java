/*
 * Copyright (C) 2021 The Android Open Source Project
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

package com.android.car.settings.notifications;

import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.graphics.drawable.Drawable;

import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;

import com.android.car.settings.R;
import com.android.car.settings.applications.AppNotificationStore;
import com.android.car.settings.applications.ApplicationDetailsFragment;
import com.android.car.settings.applications.ApplicationListItemManager;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.Logger;
import com.android.car.settings.preferenceservice.PreferenceScreenRegistry;
import com.android.car.settings.preferenceservice.preferencescreen.PreferenceScreen;
import com.android.car.ui.preference.CarUiTwoActionSwitchPreference;
import com.android.settingslib.applications.ApplicationsState;
import com.android.settingslib.datastore.KeyValueStore;
import com.android.settingslib.datastore.KeyedObserver;

import java.util.ArrayList;
import java.util.List;

/**
 * Controller for of list of preferences that enable / disable showing notifications for an
 * application.
 */
public class NotificationsAppListPreferenceController extends
        BaseNotificationsPreferenceController<PreferenceCategory> implements
        ApplicationListItemManager.AppListItemListener {

    private static final Logger LOG = new Logger(NotificationsAppListPreferenceController.class);

    private final List<String> mObservedKeys = new ArrayList<>();
    private KeyValueStore mStorage;
    private NotificationsFragment.NotificationSwitchListener mNotificationSwitchListener;
    private boolean mIsStarted = false;

    private final KeyedObserver<String> mObserver = (key, reason) -> {
        LOG.d("mObserver triggered for key=" + key + ", reason=" + reason);
        PreferenceCategory category = getPreference();
        if (category == null || mStorage == null) {
            LOG.d("mObserver: category or mStorage is null");
            return;
        }
        for (int i = 0; i < category.getPreferenceCount(); i++) {
            Preference preference = category.getPreference(i);
            if (preference instanceof CarUiTwoActionSwitchPreference) {
                String packageName = preference.getKey();
                String encodedKey =
                        AppNotificationStore.getKeyForPackage(getBaseKey(), packageName);
                if (key.equals(encodedKey)) {
                    LOG.d("mObserver: updating preference for package=" + packageName + " to "
                            + mStorage.getValue(key, Boolean.class));
                    getContext().getMainExecutor().execute(() -> {
                        ((CarUiTwoActionSwitchPreference) preference)
                                .setSecondaryActionChecked(
                                        Boolean.TRUE.equals(mStorage.getValue(key, Boolean.class)));
                    });
                    break;
                }
            }
        }
    };

    public NotificationsAppListPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        this(context, preferenceKey, fragmentController, uxRestrictions,
                getStorageFromRegistry(context));
    }

    @VisibleForTesting
    NotificationsAppListPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions,
            @Nullable KeyValueStore storage) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
        mStorage = storage;
        LOG.d("Constructor: mStorage initialized=" + (mStorage != null));
    }

    private static KeyValueStore getStorageFromRegistry(Context context) {
        PreferenceScreen screen = PreferenceScreenRegistry.getInstance(context)
                .getExportedScreen(context.getString(R.string.psk_application_details));
        return screen != null ? screen.getStore(
                context.getString(R.string.pk_application_details_notifications)) : null;
    }

    @Override
    protected void onStartInternal() {
        super.onStartInternal();
        LOG.d("onStartInternal: registering observers");
        mIsStarted = true;
        registerObservers();
    }

    @Override
    protected void onStopInternal() {
        super.onStopInternal();
        LOG.d("onStopInternal: unregistering observers");
        mIsStarted = false;
        unregisterObservers();
    }

    private void registerObservers() {
        if (!mIsStarted || mStorage == null) return;
        LOG.d("registerObservers: count=" + mObservedKeys.size());
        for (String key : mObservedKeys) {
            LOG.d("registerObservers: key=" + key);
            mStorage.addObserver(key, mObserver, getContext().getMainExecutor());
        }
    }

    private void unregisterObservers() {
        if (!mIsStarted || mStorage == null) return;
        LOG.d("unregisterObservers: count=" + mObservedKeys.size());
        for (String key : mObservedKeys) {
            mStorage.removeObserver(key, mObserver);
        }
    }

    public void setNotificationSwitchListener(
            NotificationsFragment.NotificationSwitchListener listener) {
        mNotificationSwitchListener = listener;
    }

    @Override
    protected Class<PreferenceCategory> getPreferenceType() {
        return PreferenceCategory.class;
    }

    @Override
    public void onDataLoaded(ArrayList<ApplicationsState.AppEntry> apps) {
        unregisterObservers();
        mObservedKeys.clear();
        getPreference().removeAll();
        for (ApplicationsState.AppEntry appEntry : apps) {
            getPreference().addPreference(
                    createPreference(appEntry.label, appEntry.icon, appEntry.info));
            String encodedKey = AppNotificationStore.getKeyForPackage(
                    getBaseKey(), appEntry.info.packageName);
            mObservedKeys.add(encodedKey);
        }
        registerObservers();
    }

    private Preference createPreference(String title, Drawable icon, ApplicationInfo appInfo) {
        String packageName = appInfo.packageName;
        int uid = appInfo.uid;

        CarUiTwoActionSwitchPreference preference = createPreference();
        preference.setTitle(title);
        preference.setIcon(icon);
        preference.setKey(packageName);
        preference.setOnPreferenceClickListener(p -> onPrimaryActionClick(packageName));

        preference.setOnSecondaryActionClickListener((newValue) -> {
            onSecondaryActionClick(packageName, uid, newValue);
        });

        String encodedKey = AppNotificationStore.getKeyForPackage(getBaseKey(), packageName);
        boolean isEnabled = mStorage != null
                ? Boolean.TRUE.equals(mStorage.getValue(encodedKey, Boolean.class))
                : areNotificationsEnabled(packageName, uid);
        preference.setSecondaryActionChecked(isEnabled);
        preference.setSecondaryActionEnabled(areNotificationsChangeable(appInfo));

        return preference;
    }

    @VisibleForTesting
    CarUiTwoActionSwitchPreference createPreference() {
        return new CarUiTwoActionSwitchPreference(getContext());
    }

    @VisibleForTesting
    boolean onPrimaryActionClick(String packageName) {
        getFragmentController().launchFragment(
                ApplicationDetailsFragment.getInstance(packageName));
        return true;
    }

    @VisibleForTesting
    void onSecondaryActionClick(String packageName, int uid, boolean newValue) {
        if (mStorage != null) {
            String encodedKey = AppNotificationStore.getKeyForPackage(getBaseKey(), packageName);
            try {
                mStorage.setValue(encodedKey, Boolean.class, newValue);
            } catch (Exception e) {
                LOG.e("Error toggling notification setting for package: " + packageName, e);
            }
        } else {
            toggleNotificationsSetting(packageName, uid, newValue);
        }
        if (mNotificationSwitchListener != null) {
            mNotificationSwitchListener.onSwitchChanged();
        }
    }

    private String getBaseKey() {
        return getContext().getString(R.string.pk_application_details_notifications);
    }
}
