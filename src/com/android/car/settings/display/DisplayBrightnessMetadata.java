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

package com.android.car.settings.display;

import android.content.Context;

import androidx.annotation.NonNull;

import com.android.car.settings.R;
import com.android.car.settings.preferenceservice.preference.BasePreferenceMetadata;

/**
 * Metadata for Display Brightness preference.
 */
public class DisplayBrightnessMetadata implements BasePreferenceMetadata {
    private final String mKey;

    public DisplayBrightnessMetadata(Context context) {
        mKey = context.getString(R.string.display_settings_screen_brightness_key);
    }

    @NonNull
    @Override
    public String getKey() {
        return mKey;
    }

    @Override
    public int getPurpose() {
        return R.string.display_settings_screen_brightness_purpose;
    }

    @Override
    public int getHint() {
        return R.string.display_settings_screen_brightness_hint;
    }

    @Override
    public int getTitle() {
        return R.string.display_settings_screen_brightness_name;
    }

    @NonNull
    @Override
    public Class<Integer> getValueType() {
        return Integer.class;
    }

    @Override
    public String getPossibleValues(Context context) {
        return context.getString(R.string.display_settings_screen_brightness_values, 0, 100, 1);
    }
}
