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

import static android.content.pm.PackageManager.FEATURE_TELEPHONY_DATA;

import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.os.PersistableBundle;
import android.telephony.CarrierConfigManager;
import android.telephony.SubscriptionManager;

import androidx.preference.TwoStatePreference;

import com.android.car.settings.R;
import com.android.car.settings.common.ConfirmationDialogFragment;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.Logger;
import com.android.car.settings.network.mobiledata.DataRoamingStore;
import com.android.car.settings.preferenceservice.PreferenceScreenRegistry;
import com.android.car.settings.preferenceservice.preference.ExportedPreference;
import com.android.settingslib.datastore.KeyValueStore;
import com.android.settingslib.datastore.KeyedObserver;

/** Business logic for toggling the roaming state. */
// TODO: This preference should be available but unsearchable if subscription id is invalid.
public class RoamingPreferenceController extends
        ExportedNetworkBasePreferenceController<Boolean, TwoStatePreference> implements
        MobileNetworkUpdateManager.MobileNetworkUpdateListener {

    private static final Logger LOG = new Logger(RoamingPreferenceController.class);

    private final CarrierConfigManager mCarrierConfigManager;
    private final ExportedPreference mPreference;

    private final KeyedObserver<String> mObserver = (key, reason) -> {
        LOG.d("onKeyChanged key=" + key);
        refreshUi();
    };

    private final ConfirmationDialogFragment.ConfirmListener mConfirmListener =
            arguments -> setRoamingEnabled(true);

    public RoamingPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
        mCarrierConfigManager = context.getSystemService(CarrierConfigManager.class);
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
        if (storage instanceof DataRoamingStore) {
            ((DataRoamingStore) storage).setSubId(subId);
        }
    }

    @Override
    protected Class<TwoStatePreference> getPreferenceType() {
        return TwoStatePreference.class;
    }

    @Override
    protected void onStartInternal() {
        getPreferenceStorage().addObserver(
                DataRoamingStore.KEY, mObserver, getContext().getMainExecutor());

        ConfirmationDialogFragment.resetListeners(
                (ConfirmationDialogFragment) getFragmentController().findDialogByTag(
                        ConfirmationDialogFragment.TAG),
                mConfirmListener,
                /* rejectListener= */ null,
                /* neutralListener= */ null);
    }

    @Override
    protected void onStopInternal() {
        getPreferenceStorage().removeObserver(DataRoamingStore.KEY, mObserver);
    }

    @Override
    protected void updateState(TwoStatePreference preference) {
        if (getContext().getPackageManager().hasSystemFeature(FEATURE_TELEPHONY_DATA)) {
            preference.setEnabled(getSubId() != SubscriptionManager.INVALID_SUBSCRIPTION_ID);
            preference.setChecked(Boolean.TRUE.equals(getPreferenceValue()));
            return;
        }
        preference.setEnabled(false);
        preference.setChecked(false);
    }

    @Override
    protected boolean handlePreferenceChanged(TwoStatePreference preference, Object newValue) {
        boolean isEnabled = (boolean) newValue;
        if (isEnabled && isDialogNeeded()) {
            getFragmentController().showDialog(getRoamingAlertDialog(),
                    ConfirmationDialogFragment.TAG);
            return false;
        }

        setRoamingEnabled(isEnabled);
        return true;
    }

    @Override
    public void onMobileNetworkUpdated(int subId) {
        setFields(subId);
        refreshUi();
    }

    private void setRoamingEnabled(boolean enabled) {
        setPreferenceValue(enabled);
        refreshUi();
    }

    private boolean isDialogNeeded() {
        boolean isRoamingEnabled = Boolean.TRUE.equals(getPreferenceValue());
        PersistableBundle carrierConfig = mCarrierConfigManager.getConfigForSubId(getSubId());

        // Need dialog if we need to turn on roaming and the roaming charge indication is allowed.
        if (!isRoamingEnabled && (carrierConfig == null || !carrierConfig.getBoolean(
                CarrierConfigManager.KEY_DISABLE_CHARGE_INDICATION_BOOL))) {
            return true;
        }
        return false;
    }

    private ConfirmationDialogFragment getRoamingAlertDialog() {
        return new ConfirmationDialogFragment.Builder(getContext())
                .setTitle(R.string.roaming_alert_title)
                .setMessage(R.string.roaming_warning)
                .setPositiveButton(android.R.string.ok, mConfirmListener)
                .setNegativeButton(android.R.string.cancel, /* rejectListener= */ null)
                .build();
    }

    @Override
    public Boolean getPreferenceValue() {
        return Boolean.TRUE.equals(
                getPreferenceStorage().getValue(DataRoamingStore.KEY, Boolean.class));
    }

    @Override
    public boolean setPreferenceValue(Boolean value) {
        getPreferenceStorage().setValue(DataRoamingStore.KEY, Boolean.class, value);
        return true;
    }

    protected KeyValueStore getPreferenceStorage() {
        return mPreference.getPreferenceStorage();
    }

    /**
     * Creates and returns the {@link ExportedPreference} associated with this controller.
     */
    public ExportedPreference createExportedPreference() {
        return PreferenceScreenRegistry.getInstance(getContext())
                .getExportedPreference(getPreferenceKey());
    }
}
