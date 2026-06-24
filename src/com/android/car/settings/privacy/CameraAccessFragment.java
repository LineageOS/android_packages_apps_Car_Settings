/*
 * Copyright (C) 2024 The Android Open Source Project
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

package com.android.car.settings.privacy;

import android.annotation.FlaggedApi;
import android.content.Context;

import com.android.car.settings.R;
import com.android.car.settings.preferenceservice.PreferenceScreenRegistry;
import com.android.car.settings.preferenceservice.preferencescreen.PreferenceScreen;
import com.android.car.settings.preferenceservice.preferencescreen.PreferenceScreenFragment;
import com.android.internal.camera.flags.Flags;

/**
 * Camera access page.
 */
@FlaggedApi(Flags.FLAG_CAMERA_PRIVACY_ALLOWLIST)
public class CameraAccessFragment extends PreferenceScreenFragment {

    @Override
    protected PreferenceScreen createScreen(Context context) {
        return PreferenceScreenRegistry.getInstance(context)
                .getExportedScreen(context.getString(R.string.psk_camera_access));
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.camera_access_fragment;
    }
}
