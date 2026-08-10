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
import android.content.res.Resources;

import androidx.annotation.IdRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.android.car.settings.preferenceservice.ItemizableStore;
import com.android.car.settings.preferenceservice.KeyResourcePolicy;
import com.android.car.settings.preferenceservice.compositekey.OpaqueKeyCoder;
import com.android.car.settings.preferenceservice.preference.BasePreferenceMetadata;
import com.android.car.settings.preferenceservice.preference.ExportedPreference;
import com.android.car.settings.trampoline.SettingsLaunchpadActivity;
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
        // TODO: calling a validation method in constructor is risky. Consider making constructor
        // private and use a PreferenceScreen.create() that will ensure the validations are always
        // called.
        validateScreenKeyResources();
    }

    /**
     * Return the associated Fragment class containing the UI presenting the business logic.
     *
     * Returning {@code null} indicates that the PreferenceScreen does not have a dedicated
     * Fragment (i.e Activity only), or this PreferenceScreen is a background only screen
     * without a dedicated UI.
     */
    @Nullable
    public abstract Class<?> getFragmentClass();

    /**
     * Return the Intent URI representing the entry point for this screen. It should either
     * point to a Setting Intent exposed as Public API, or a trampoline activity in Settings
     * that is securely permission gated.
     *
     * Returning {@code null} indicates that either the screen should not be accessible via
     * a launchable Intent (e.g certain Security screens), or PreferenceScreen is a background
     * only screen without a dedicated UI.
     */

    @Nullable
    public final String getIntentUri() {
        // This method is set to `final` to prepare for migration to Kotlin. In the future if
        // getIntentUri() will require arguments we may drop the `final` key word.
        if (getScreenKey() == null) {
            return null;
        }
        return SettingsLaunchpadActivity.createIntentUri(getScreenKey());
    }

    /**
     * Return the screen key string resource ID for the screen. It should follow the pattern of
     * 1. With name space R.id.psk_sundried_cabbage_details.
     * 2. Must match in name with getScreenKeyIdRes (psk_sundried_cabbage_details).
     */
    @IdRes
    public abstract int getScreenKeyIdRes();

    /**
     * Return the unique preference screen key for the screen. It should follow the pattern of
     * 1. With name space R.string.psk_sundried_cabbage_details.
     * 2. Must match in resource name with getScreenKeyIdRes (psk_sundried_cabbage_details).
     */
    @StringRes
    public abstract int getScreenKeyStringRes();

    /**
     * Return the unique preference screen key.
     */
    @Nullable
    public final String getScreenKey() {
        // This method is set to `final` to prepare for migration to Kotlin. In the future it will
        // be retrieved via screenKey : String = context.getString(titleStringRes);
        if (getScreenKeyStringRes() == Resources.ID_NULL) {
            return null;
        }
        return mContext.getString(getScreenKeyStringRes());
    }

    /**
     * Return the title string resource ID for the screen.
     */
    @StringRes
    public abstract int getTitleStringRes();

    /**
     * Return the category of the preference screen.
     */
    public ScreenCategory getScreenCategory() {
        return ScreenCategory.UNDEFINED;
    }

    /**
     * Registers a preference with its metadata and store. Subclasses should call this in their
     * constructor to build the screen.
     *
     * TODO(b/543954876) raise exception during registerPreference() if it's not properly defined
     * such as having mismatching preference screen key ID and String resource names.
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

    private void validateScreenKeyResources() {
        KeyResourcePolicy.validate(mContext, getScreenKeyIdRes(), getScreenKeyStringRes(),
                KeyResourcePolicy.PREFIX_PSK);
    }
}
