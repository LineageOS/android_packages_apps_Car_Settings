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

package com.android.car.settings.preferenceservice.preference;

import android.content.Context;

import androidx.annotation.Nullable;

import com.android.settingslib.metadata.KeyParametersSchema;
import com.android.settingslib.metadata.PreferenceMetadata;
/**
 * Base metadata for a preference base on SettingsLib's {@link PreferenceMetadata}. Returns stubbed
 * values or raise Exceptions for operations not yet supported in CarSettings.
 */
public interface BasePreferenceMetadata extends PreferenceMetadata {

    /** Stubbed to return empty array by default until tags are supported. */
    default String[] getTags() {
        return new String[0];
    }

    /** Returns the resource ID for the hint, or 0 if none. */
    default int getHint() {
        return 0;
    }

    /** Returns a string representation of possible values, or null if not applicable. */
    @Nullable
    default String getPossibleValues(Context context) {
        return null;
    }

    /**
     * Stubbed to {@code false} until search indexing is migrated to new architecture.
     */
    default boolean isIndexable() {
        return false;
    }

    /** Returns the value type if the preference holds a value, otherwise null. */
    default Class<?> getValueType() {
        return null;
    }

    /** Returns the schema for key parameters, or null if not parameterized. */
    @Nullable
    default KeyParametersSchema getKeyParametersSchema() {
        return null;
    }

    /** Returns whether the preference is read-only. */
    default boolean isReadOnly() {
        return false;
    }
}
