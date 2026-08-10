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
import com.android.car.settings.preferenceservice.preference.BaseRangePreferenceMetadata;

/**
 * Metadata for Display Brightness preference.
 */
public class DisplayBrightnessMetadata implements BaseRangePreferenceMetadata {
    private final Context mContext;
    private final String mKey;

    public DisplayBrightnessMetadata(Context context) {
        mContext = context;
        mKey = context.getString(R.string.display_settings_screen_brightness_key);
    }

    @NonNull
    @Override
    public Context getContext() {
        return mContext;
    }

    @NonNull
    @Override
    public String getKey() {
        return mKey;
    }

    @Override
    public int getKeyIdRes() {
        return R.id.pk_brightness_level;
    }

    @Override
    public int getKeyStringRes() {
        return R.string.pk_brightness_level;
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

    @Override
    public int getMin() {
        return 0;
    }

    @Override
    public int getMax() {
        return 100;
    }

    @Override
    public int getStep() {
        return 1;
    }
}
