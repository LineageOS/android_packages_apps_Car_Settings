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

package com.android.car.settings.network;

import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;

import androidx.annotation.VisibleForTesting;
import androidx.preference.TwoStatePreference;

import com.android.car.settings.R;
import com.android.car.settings.common.ConfirmationDialogFragment;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.Logger;
import com.android.car.settings.network.mobiledata.MobileDataStore;
import com.android.car.settings.preferenceservice.PreferenceScreenRegistry;
import com.android.car.settings.preferenceservice.preference.ExportedPreference;
import com.android.settingslib.datastore.KeyValueStore;
import com.android.settingslib.datastore.KeyedObserver;

/**
 * Business logic to control the toggle that enables/disables usage of mobile data.
 */
public class MobileDataTogglePreferenceController extends
        ExportedNetworkBasePreferenceController<Boolean, TwoStatePreference> implements
        MobileNetworkUpdateManager.MobileNetworkUpdateListener {

    private static final Logger LOG = new Logger(MobileDataTogglePreferenceController.class);

    @VisibleForTesting
    static final String DISABLE_DIALOG_TAG = ConfirmationDialogFragment.TAG + "_DisableData";
    @VisibleForTesting
    static final String ENABLE_MULTISIM_DIALOG_TAG =
            ConfirmationDialogFragment.TAG + "_EnableMultisim";

    private final SubscriptionManager mSubscriptionManager;
    private final ExportedPreference mPreference;



    private final KeyedObserver<String> mObserver = (key, reason) -> {
        LOG.d("onKeyChanged key=" + key);
        refreshUi();
    };

    private final ConfirmationDialogFragment.ConfirmListener mConfirmDisableListener =
            arguments -> setMobileDataEnabled(
                    /* enabled= */ false, /* disableOtherSubscriptions= */ false);
    private final ConfirmationDialogFragment.ConfirmListener mConfirmMultiSimListener =
            arguments -> setMobileDataEnabled(
                    /* enabled= */ true, /* disableOtherSubscriptions= */ true);
    private final ConfirmationDialogFragment.RejectListener mRejectRefreshListener =
            arguments -> refreshUi();

    public MobileDataTogglePreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        this(context, preferenceKey, fragmentController, uxRestrictions,
                context.getSystemService(SubscriptionManager.class));
    }

    @VisibleForTesting
    MobileDataTogglePreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions,
            SubscriptionManager subscriptionManager) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
        mSubscriptionManager = subscriptionManager;
        mPreference = createExportedPreference();
        if (mPreference == null) {
            throw new IllegalStateException("Preference with key '" + preferenceKey
                    + "' is not registered in PreferenceScreenRegistry.");
        }
    }

    @Override
    public void setFields(int subId) {
        super.setFields(subId);

        KeyValueStore storage = getPreferenceStorage();
        if (storage instanceof MobileDataStore) {
            ((MobileDataStore) storage).setSubId(subId);
        }
    }

    @Override
    protected Class<TwoStatePreference> getPreferenceType() {
        return TwoStatePreference.class;
    }

    @Override
    protected int getDefaultAvailabilityStatus() {
        return getSubId() != SubscriptionManager.INVALID_SUBSCRIPTION_ID ? AVAILABLE
                : CONDITIONALLY_UNAVAILABLE;
    }

    @Override
    protected void onCreateInternal() {
        ConfirmationDialogFragment.resetListeners(
                (ConfirmationDialogFragment) getFragmentController().findDialogByTag(
                        DISABLE_DIALOG_TAG),
                mConfirmDisableListener,
                mRejectRefreshListener,
                /* neutralListener= */ null);

        ConfirmationDialogFragment.resetListeners(
                (ConfirmationDialogFragment) getFragmentController().findDialogByTag(
                        ENABLE_MULTISIM_DIALOG_TAG),
                mConfirmMultiSimListener,
                mRejectRefreshListener,
                /* neutralListener= */ null);
    }

    @Override
    protected void onStartInternal() {
        getPreferenceStorage().addObserver(
                MobileDataStore.KEY, mObserver, getContext().getMainExecutor());
    }

    @Override
    protected void onStopInternal() {
        getPreferenceStorage().removeObserver(MobileDataStore.KEY, mObserver);
    }

    @Override
    protected void updateState(TwoStatePreference preference) {
        preference.setEnabled(!isOpportunistic());
        preference.setChecked(Boolean.TRUE.equals(getPreferenceValue()));
    }

    @Override
    protected boolean handlePreferenceChanged(TwoStatePreference preference, Object newValue) {
        boolean newToggleValue = (boolean) newValue;
        boolean isMultiSim = (getTelephonyManager() != null
                && getTelephonyManager().getSimCount() > 1);
        int defaultSubId = SubscriptionManager.getDefaultDataSubscriptionId();
        boolean needToDisableOthers = mSubscriptionManager.isActiveSubscriptionId(defaultSubId)
                && getSubId() != defaultSubId;

        if (!newToggleValue && !isMultiSim) {
            getFragmentController().showDialog(getConfirmDataDisableDialog(), DISABLE_DIALOG_TAG);
        } else if (newToggleValue && isMultiSim && needToDisableOthers) {
            getFragmentController().showDialog(getConfirmMultisimEnableDialog(),
                    ENABLE_MULTISIM_DIALOG_TAG);
        } else {
            setMobileDataEnabled(newToggleValue, /* disableOtherSubscriptions= */ false);
        }
        return false;
    }

    @Override
    public void onMobileNetworkUpdated(int subId) {
        setFields(subId);
        refreshUi();
    }

    private void setMobileDataEnabled(boolean enabled, boolean disableOtherSubscriptions) {
        KeyValueStore storage = getPreferenceStorage();
        if (storage instanceof MobileDataStore) {
            ((MobileDataStore) storage).setMobileDataEnabled(enabled, disableOtherSubscriptions);
        } else {
            setPreferenceValue(enabled);
        }
        refreshUi();
    }

    private boolean isOpportunistic() {
        SubscriptionInfo info = mSubscriptionManager.getActiveSubscriptionInfo(getSubId());
        return info != null && info.isOpportunistic();
    }

    private ConfirmationDialogFragment getConfirmDataDisableDialog() {
        return new ConfirmationDialogFragment.Builder(getContext())
                .setMessage(R.string.confirm_mobile_data_disable)
                .setPositiveButton(android.R.string.ok, mConfirmDisableListener)
                .setNegativeButton(android.R.string.cancel, mRejectRefreshListener)
                .build();
    }

    private ConfirmationDialogFragment getConfirmMultisimEnableDialog() {
        SubscriptionInfo previousSubInfo =
                mSubscriptionManager.getDefaultDataSubscriptionInfo();
        SubscriptionInfo newSubInfo =
                mSubscriptionManager.getActiveSubscriptionInfo(getSubId());

        String previousName = (previousSubInfo == null)
                ? getContext().getResources().getString(R.string.sim_selection_required_pref)
                : previousSubInfo.getDisplayName().toString();

        String newName = (newSubInfo == null)
                ? getContext().getResources().getString(R.string.sim_selection_required_pref)
                : newSubInfo.getDisplayName().toString();

        return new ConfirmationDialogFragment.Builder(getContext())
                .setTitle(getContext().getString(R.string.sim_change_data_title, newName))
                .setMessage(getContext().getString(R.string.sim_change_data_message,
                        newName, previousName))
                .setPositiveButton(getContext().getString(R.string.sim_change_data_ok, newName),
                        mConfirmMultiSimListener)
                .setNegativeButton(android.R.string.cancel, mRejectRefreshListener)
                .build();
    }

    protected KeyValueStore getPreferenceStorage() {
        return mPreference.getPreferenceStorage();
    }

    @Override
    public Boolean getPreferenceValue() {
        return Boolean.TRUE.equals(
                getPreferenceStorage().getValue(MobileDataStore.KEY, Boolean.class));
    }

    @Override
    public boolean setPreferenceValue(Boolean value) {
        getPreferenceStorage().setValue(MobileDataStore.KEY, Boolean.class, value);
        return true;
    }

    /** Self-explanatory */
    public ExportedPreference createExportedPreference() {
        return PreferenceScreenRegistry.getInstance(getContext())
                .getExportedPreference(getPreferenceKey());
    }
}
