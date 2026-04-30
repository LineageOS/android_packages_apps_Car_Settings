/*
 * Copyright (C) 2017 The Android Open Source Project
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
package com.android.car.settings.display;

import android.content.Context;
import android.provider.Settings;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.XmlRes;

import com.android.car.settings.R;
import com.android.car.settings.common.DeviceStateMetadataProvider;
import com.android.car.settings.common.DeviceStatePreferenceMetadata;
import com.android.car.settings.common.PreferenceController;
import com.android.car.settings.common.PreferenceValueModifier;
import com.android.car.settings.common.RangeValueModifier;
import com.android.car.settings.common.SettingsFragment;
import com.android.car.settings.search.CarBaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;

import java.util.ArrayList;
import java.util.List;

/**
 * Preference fragment to host Display related preferences.
 */
@SearchIndexable
public class DisplaySettingsFragment extends SettingsFragment
        implements DeviceStateMetadataProvider {

    private static final String TAG = "DisplaySettingsFragment";

    @Override
    @XmlRes
    protected int getPreferenceScreenResId() {
        return R.xml.display_settings_fragment;
    }

    @Override
    @NonNull
    public List<DeviceStatePreferenceMetadata> getSettingsMetadata(@NonNull Context context) {
        List<DeviceStatePreferenceMetadata> metadataList = new ArrayList<>();

        for (PreferenceController controller : getPreferenceControllersLookup().values()) {
            DeviceStatePreferenceMetadata metadata =
                    createMetadataForController(context, controller);
            if (metadata != null) {
                metadataList.add(metadata);
            }
        }
        return metadataList;
    }

    private DeviceStatePreferenceMetadata createMetadataForController(
            Context context, PreferenceController controller) {
        if (!(controller instanceof PreferenceValueModifier)) {
            return null;
        }

        String key = controller.getPreferenceKey();
        if (key == null) {
            return null;
        }

        MetadataStrings strings = getMetadataStringsForKey(key);
        if (strings == null) {
            Log.w(TAG, "No metadata strings defined for key: " + key);
            return null;
        }

        String values = null;

        if (controller instanceof RangeValueModifier) {
            RangeValueModifier rangeModifier = (RangeValueModifier) controller;
            int min = rangeModifier.getMin();
            int max = rangeModifier.getMax();
            int step = rangeModifier.getStep();

            if (strings.mValuesResId != 0) {
                values = context.getString(strings.mValuesResId, min, max, step);
            }
        } else if (strings.mValuesResId != 0) {
            values = context.getString(strings.mValuesResId);
        }

        return new DeviceStatePreferenceMetadata(
                key,
                context.getString(strings.mNameResId),
                context.getString(strings.mPurposeResId),
                context.getString(strings.mHintResId),
                values,
                !((PreferenceValueModifier) controller).isReadOnly(),
                getSettingValue(context, key)
        );
    }

    @Override
    public String getSettingValue(@NonNull Context context, @NonNull String key) {
        if (context.getString(R.string.display_settings_screen_brightness_key).equals(key)) {
            // Find the controller and get its value
            PreferenceValueModifier modifier = getPreferenceControllersLookup().values().stream()
                    .filter(c -> c instanceof PreferenceValueModifier
                            && c.getPreferenceKey().equals(key))
                    .map(c -> (PreferenceValueModifier) c)
                    .findFirst()
                    .orElse(null);
            if (modifier != null) {
                return modifier.getValue();
            }
        }
        return null;
    }

    private static class MetadataStrings {
        final int mNameResId;
        final int mPurposeResId;
        final int mHintResId;
        final int mValuesResId;
        MetadataStrings(int name, int purpose, int hint, int values) {
            this.mNameResId = name;
            this.mPurposeResId = purpose;
            this.mHintResId = hint;
            this.mValuesResId = values;
        }
    }

    private MetadataStrings getMetadataStringsForKey(String key) {
        switch (key) {
            case "brightness_level":
                return new MetadataStrings(
                        R.string.display_settings_screen_brightness_name,
                        R.string.display_settings_screen_brightness_purpose,
                        R.string.display_settings_screen_brightness_hint,
                        R.string.display_settings_screen_brightness_values
                );
            default:
                return null;
        }
    }

    public static final CarBaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new CarBaseSearchIndexProvider(R.xml.display_settings_fragment,
                    Settings.ACTION_DISPLAY_SETTINGS);
}
