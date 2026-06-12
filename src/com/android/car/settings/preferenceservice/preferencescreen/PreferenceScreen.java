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

package com.android.car.settings.preferenceservice.preferencescreen;

import android.content.Context;

import androidx.annotation.Nullable;

import com.android.car.settings.preferenceservice.ItemizableStore;
import com.android.car.settings.preferenceservice.OpaqueKeyCoder;
import com.android.car.settings.preferenceservice.preference.BasePreferenceMetadata;
import com.android.car.settings.preferenceservice.preference.ExportedPreference;
import com.android.settingslib.datastore.KeyValueStore;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for PreferenceScreens. Functions as a data only mediator and abstraction.
 */
public abstract class PreferenceScreen {
    protected final Context mContext;
    private final List<ExportedPreference> mPreferenceHierarchy = new ArrayList<>();

    public PreferenceScreen(Context context) {
        mContext = context;
    }

    /**
     * Return the unique preference screen key.
     */
    public abstract String getScreenKey();

    /**
     * Return the title resource ID for the screen.
     */
    public abstract int getTitleResId();

    /**
     * Registers a preference with its metadata and store. Subclasses should call this in their
     * constructor to build the screen.
     */
    protected void registerPreference(ExportedPreference record) {
        mPreferenceHierarchy.add(record);
    }

    /**
     * Returns the hierarchy representation of this PreferenceScreen.
     */
    public List<BasePreferenceMetadata> getPreferenceHierarchy() {
        List<BasePreferenceMetadata> hierarchy = new ArrayList<>();
        for (ExportedPreference record : mPreferenceHierarchy) {
            hierarchy.add(record.getMetadata());
        }
        return hierarchy;
    }

    /**
     * Returns the matching preference in hierarchy given a key, or {@code null} otherwise.
     */
    @Nullable
    public ExportedPreference getPreference(String preferenceKey) {
        // Try exact match first
        for (ExportedPreference record : mPreferenceHierarchy) {
            if (record.getKey().equals(preferenceKey)) {
                return record;
            }
        }
        // Delegate opaque decoding to itemized domain stores
        for (ExportedPreference record : mPreferenceHierarchy) {
            KeyValueStore store = record.getPreferenceStorage();
            if (store instanceof ItemizableStore) {
                OpaqueKeyCoder coder = ((ItemizableStore) store).getKeyCoder();
                if (coder != null && coder.decode(preferenceKey) != null) {
                    return record;
                }
            }
        }
        return null;
    }

    /**
     * Returns the {@link KeyValueStore} associated with the given preference key.
     *
     * @param preferenceKey The UNIQUE key of the preference.
     * @return The {@link KeyValueStore} for the preference, or {@code null} if not found.
     */
    @Nullable
    public KeyValueStore getStore(String preferenceKey) {
        ExportedPreference record = getPreference(preferenceKey);
        return record != null ? record.getPreferenceStorage() : null;
    }

    /**
     * Returns the {@link BasePreferenceMetadata} associated with the given preference key.
     *
     * @param preferenceKey The UNIQUE key of the preference.
     * @return The {@link BasePreferenceMetadata} for the preference, or {@code null} if not found.
     */
    @Nullable
    public BasePreferenceMetadata getMetadata(String preferenceKey) {
        ExportedPreference record = getPreference(preferenceKey);
        return record != null ? record.getMetadata() : null;
    }
}
