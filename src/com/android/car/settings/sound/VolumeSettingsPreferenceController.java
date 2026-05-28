/*
 * Copyright (C) 2018 The Android Open Source Project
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

package com.android.car.settings.sound;

import static android.car.media.CarAudioManager.AUDIO_FEATURE_DYNAMIC_ROUTING;
import static android.car.media.CarAudioManager.AUDIO_FEATURE_VOLUME_GROUP_MUTING;
import static android.os.UserManager.DISALLOW_ADJUST_VOLUME;

import static com.android.car.settings.enterprise.ActionDisabledByAdminDialogFragment.DISABLED_BY_ADMIN_CONFIRM_DIALOG_TAG;
import static com.android.car.settings.enterprise.EnterpriseUtils.hasUserRestrictionByDpm;
import static com.android.car.settings.enterprise.EnterpriseUtils.hasUserRestrictionByUm;
import static com.android.car.settings.sound.VolumeItemParser.VolumeItem;

import android.car.CarNotConnectedException;
import android.car.drivingstate.CarUxRestrictions;
import android.car.media.CarAudioManager;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.SparseArray;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.annotation.VisibleForTesting;
import androidx.annotation.XmlRes;
import androidx.preference.PreferenceGroup;

import com.android.car.settings.CarSettingsApplication;
import com.android.car.settings.R;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.Logger;
import com.android.car.settings.enterprise.EnterpriseUtils;
import com.android.car.settings.preferenceservice.preference.ExportedPreferenceController;
import com.android.settingslib.datastore.KeyedObserver;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

/**
 * Business logic which parses car volume items into groups, creates a seek bar preference for each
 * group, and interfaces with the ringtone manager and audio manager.
 *
 * @see VolumeSettingsRingtoneManager
 * @see android.car.media.CarAudioManager
 */
public class VolumeSettingsPreferenceController extends
        ExportedPreferenceController<Map<String, Integer>, PreferenceGroup> {
    private static final Logger LOG = new Logger(VolumeSettingsPreferenceController.class);
    private static final String VOLUME_GROUP_KEY = "volume_group_key";
    private static final String VOLUME_USAGE_KEY = "volume_usage_key";

    private final SparseArray<VolumeItem> mVolumeItems;
    private final List<VolumeSeekBarPreference> mVolumePreferences = new ArrayList<>();
    private final VolumeSettingsRingtoneManager mRingtoneManager;

    private final Handler mUiHandler;
    private final Executor mExecutor;
    private final VolumeStore mVolumeStore;

    private final KeyedObserver<String> mObserver = (key, reason) -> {
        LOG.d("onKeyChanged key=" + key);
        updatePreferenceByKey(key);
    };

    private final KeyedObserver<String> mConfigObserver;

    public VolumeSettingsPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        this(context, preferenceKey, fragmentController, uxRestrictions,
                new VolumeSettingsRingtoneManager(context));
    }

    @VisibleForTesting
    VolumeSettingsPreferenceController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions,
            VolumeSettingsRingtoneManager ringtoneManager) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
        mRingtoneManager = ringtoneManager;
        mVolumeItems = VolumeItemParser.loadAudioUsageItems(context, carVolumeItemsXml());
        mUiHandler = new Handler(Looper.getMainLooper());
        mExecutor = context.getMainExecutor();
        mVolumeStore = new VolumeStore(context);

        mConfigObserver = (key, reason) -> {
            LOG.d("onConfigChanged");
            CarAudioManager carAudioManager = getCarAudioManager();
            if (carAudioManager != null) {
                for (VolumeSeekBarPreference pref : mVolumePreferences) {
                    String prefKey = pref.getKey();
                    if (prefKey != null) {
                        mVolumeStore.removeObserver(prefKey, mObserver);
                    }
                }
                generateVolumePreferences(carAudioManager);
                for (VolumeSeekBarPreference pref : mVolumePreferences) {
                    String prefKey = pref.getKey();
                    if (prefKey != null) {
                        mVolumeStore.addObserver(prefKey, mObserver,
                                getContext().getMainExecutor());
                    }
                }
                refreshUi();
            }
        };

        CarAudioManager carAudioManager = getCarAudioManager();
        if (carAudioManager == null) {
            return;
        }
        generateVolumePreferences(carAudioManager);
    }

    @Override
    public Map<String, Integer> getPreferenceValue() {
        Map<String, Integer> values = new HashMap<>();
        for (VolumeSeekBarPreference pref : mVolumePreferences) {
            String key = pref.getKey();
            if (key != null) {
                Integer value = mVolumeStore.getValue(key, Integer.class);
                if (value != null) {
                    values.put(key, value);
                }
            }
        }
        return values;
    }

    @Override
    public boolean setPreferenceValue(Map<String, Integer> value) {
        if (value != null) {
            for (Map.Entry<String, Integer> entry : value.entrySet()) {
                mVolumeStore.setValue(entry.getKey(), Integer.class, entry.getValue());
            }
            return true;
        }
        return false;
    }

    @Override
    protected void onStartInternal() {
        for (VolumeSeekBarPreference pref : mVolumePreferences) {
            String key = pref.getKey();
            if (key != null) {
                mVolumeStore.addObserver(key, mObserver, getContext().getMainExecutor());
            }
        }
        mVolumeStore.addObserver(VolumeStore.KEY_VOLUME_CONFIG_CHANGED, mConfigObserver,
                getContext().getMainExecutor());
    }

    @Override
    protected void onStopInternal() {
        for (VolumeSeekBarPreference pref : mVolumePreferences) {
            String key = pref.getKey();
            if (key != null) {
                mVolumeStore.removeObserver(key, mObserver);
            }
        }
        mVolumeStore.removeObserver(VolumeStore.KEY_VOLUME_CONFIG_CHANGED, mConfigObserver);
    }

    @VisibleForTesting
    void triggerObserverForKey(String key) {
        mObserver.onKeyChanged(key, com.android.settingslib.metadata.PreferenceChangeReason.VALUE);
    }

    @VisibleForTesting
    void triggerConfigObserver() {
        mConfigObserver.onKeyChanged(VolumeStore.KEY_VOLUME_CONFIG_CHANGED,
                com.android.settingslib.metadata.PreferenceChangeReason.VALUE);
    }

    @VisibleForTesting
    VolumeStore getVolumeStore() {
        return mVolumeStore;
    }

    private void generateVolumePreferences(CarAudioManager carAudioManager) {
        LOG.i("generateVolumePreferences");
        if (carAudioManager != null) {
            int zoneId = getMyAudioZoneId();
            int volumeGroupCount = carAudioManager.getVolumeGroupCount(zoneId);
            cleanUpVolumePreferences();
            // Populates volume slider items from volume groups to UI.
            for (int groupId = 0; groupId < volumeGroupCount; groupId++) {
                VolumeItem volumeItem = VolumeItemParser.getVolumeItemForUsages(mVolumeItems,
                        carAudioManager.getUsagesForVolumeGroupId(zoneId, groupId));
                VolumeSeekBarPreference volumePreference = createVolumeSeekBarPreference(
                        groupId, volumeItem.getUsage(), volumeItem.getIcon(),
                        volumeItem.getMuteIcon(), volumeItem.getTitle());
                setClickableWhileDisabled(volumePreference, /* clickable= */ true, p -> {
                    if (hasUserRestrictionByDpm(getContext(), DISALLOW_ADJUST_VOLUME)) {
                        showActionDisabledByAdminDialog();
                    } else {
                        Toast.makeText(getContext(),
                                getContext().getString(R.string.action_unavailable),
                                Toast.LENGTH_LONG).show();
                    }
                });
                mVolumePreferences.add(volumePreference);
            }
        }
    }

    @Override
    protected Class<PreferenceGroup> getPreferenceType() {
        return PreferenceGroup.class;
    }

    /** Disconnect from car on destroy. */
    @Override
    protected void onDestroyInternal() {
        cleanupAudioManager();
    }

    @Override
    protected void updateState(PreferenceGroup preferenceGroup) {
        preferenceGroup.removeAll();
        CarAudioManager carAudioManager = getCarAudioManager();
        if (carAudioManager == null) {
            androidx.preference.Preference errorPreference =
                    new androidx.preference.Preference(getContext());
            errorPreference.setTitle("Sound settings are currently unavailable");
            errorPreference.setKey("sound_settings_unavailable");
            errorPreference.setSelectable(false);
            preferenceGroup.addPreference(errorPreference);
            return;
        }
        for (VolumeSeekBarPreference preference : mVolumePreferences) {
            updatePreferenceState(preference);
            preferenceGroup.addPreference(preference);
        }
    }

    private void updatePreferenceState(VolumeSeekBarPreference preference) {
        String key = preference.getKey();
        if (key != null) {
            Integer value = mVolumeStore.getValue(key, Integer.class);
            if (value != null && value != preference.getValue()) {
                preference.setValue(value);
            }
        }
        int volumeGroupId = preference.getExtras().getInt(VOLUME_GROUP_KEY);
        CarAudioManager carAudioManager = getCarAudioManager();
        if (carAudioManager != null) {
            preference.setIsMuted(isGroupMuted(carAudioManager, volumeGroupId));
        }
    }

    private void updatePreferenceByKey(String key) {
        for (VolumeSeekBarPreference preference : mVolumePreferences) {
            if (key.equals(preference.getKey())) {
                updatePreferenceState(preference);
                break;
            }
        }
    }

    /**
     * The resource which lists the car volume resources associated with the various usage enums.
     */
    @XmlRes
    @VisibleForTesting
    int carVolumeItemsXml() {
        return R.xml.car_volume_items;
    }

    private VolumeSeekBarPreference createVolumeSeekBarPreference(
            int volumeGroupId, int usage, @DrawableRes int primaryIconResId,
            @DrawableRes int secondaryIconResId, @StringRes int titleId) {
        VolumeSeekBarPreference preference = new VolumeSeekBarPreference(getContext());
        preference.setTitle(getContext().getString(titleId));
        preference.setUnMutedIcon(getContext().getDrawable(primaryIconResId));
        preference.getUnMutedIcon().setTintList(
                getContext().getColorStateList(R.color.icon_color_default));
        preference.setMutedIcon(getContext().getDrawable(secondaryIconResId));
        preference.getMutedIcon().setTintList(
                getContext().getColorStateList(R.color.icon_color_default));

        String usageStr = VolumeUsageMapper.INSTANCE.getUsageString(usage);
        String key = "volume_" + (usageStr != null ? usageStr : usage);
        preference.setKey(key);

        int zoneId = getMyAudioZoneId();
        CarAudioManager carAudioManager = getCarAudioManager();
        try {
            if (carAudioManager != null) {
                Integer value = mVolumeStore.getValue(key, Integer.class);
                if (value != null) {
                    preference.setValue(value);
                }
                preference.setMin(carAudioManager.getGroupMinVolume(zoneId, volumeGroupId));
                preference.setMax(carAudioManager.getGroupMaxVolume(zoneId, volumeGroupId));
                preference.setIsMuted(isGroupMuted(carAudioManager, volumeGroupId));
            }
        } catch (CarNotConnectedException e) {
            LOG.e("Car is not connected!", e);
        }
        preference.setContinuousUpdate(true);
        preference.setShowSeekBarValue(false);
        Bundle bundle = preference.getExtras();
        bundle.putInt(VOLUME_GROUP_KEY, volumeGroupId);
        bundle.putInt(VOLUME_USAGE_KEY, usage);
        preference.setOnPreferenceChangeListener((pref, newValue) -> {
            int prefGroup = pref.getExtras().getInt(VOLUME_GROUP_KEY);
            int prefUsage = pref.getExtras().getInt(VOLUME_USAGE_KEY);
            int newVolume = (Integer) newValue;

            mVolumeStore.setValue(pref.getKey(), Integer.class, newVolume);

            if (carAudioManager != null
                    && (!carAudioManager.isAudioFeatureEnabled(AUDIO_FEATURE_DYNAMIC_ROUTING)
                    || !carAudioManager.isPlaybackOnVolumeGroupActive(zoneId, volumeGroupId))) {
                mRingtoneManager.playAudioFeedback(prefGroup, prefUsage);
            }
            return true;
        });
        return preference;
    }

    private boolean isGroupMuted(CarAudioManager carAudioManager, int volumeGroupId) {
        if (!carAudioManager.isAudioFeatureEnabled(AUDIO_FEATURE_VOLUME_GROUP_MUTING)) {
            return false;
        }
        return carAudioManager.isVolumeGroupMuted(getMyAudioZoneId(), volumeGroupId);
    }



    private void cleanupAudioManager() {
        cleanUpVolumePreferences();
    }

    private void cleanUpVolumePreferences() {
        mRingtoneManager.stopCurrentRingtone();
        mVolumePreferences.clear();
    }



    @Override
    public int getDefaultAvailabilityStatus() {
        if (hasUserRestrictionByUm(getContext(), DISALLOW_ADJUST_VOLUME)
                || hasUserRestrictionByDpm(getContext(), DISALLOW_ADJUST_VOLUME)) {
            return AVAILABLE_FOR_VIEWING;
        }
        return AVAILABLE;
    }

    private void showActionDisabledByAdminDialog() {
        getFragmentController().showDialog(
                EnterpriseUtils.getActionDisabledByAdminDialog(getContext(),
                        DISALLOW_ADJUST_VOLUME),
                DISABLED_BY_ADMIN_CONFIRM_DIALOG_TAG);
    }

    private int getMyAudioZoneId() {
        return ((CarSettingsApplication) getContext().getApplicationContext())
                .getMyAudioZoneId();
    }

    @VisibleForTesting
    protected CarAudioManager getCarAudioManager() {
        return ((CarSettingsApplication) getContext().getApplicationContext())
                .getCarAudioManager();
    }


}
