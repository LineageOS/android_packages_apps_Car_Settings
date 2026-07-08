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

package com.android.car.settings.bluetooth.audiosharing;

import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.text.InputType;

import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.ValidatedEditTextPreference;

import java.nio.charset.StandardCharsets;

/**
 * Controls the Audio Sharing Stream Password preference.
 */
public class AudioSharingStreamPasswordController extends
        BaseAudioSharingPreferenceController<ValidatedEditTextPreference> {

    private static final int MIN_PASSWORD_LEN = 4;
    private static final int MAX_PASSWORD_LEN = 16;
    private static final ValidatedEditTextPreference.Validator PASSWORD_VALIDATOR =
            value -> {
                int len = value.getBytes(StandardCharsets.UTF_8).length;
                return len >= MIN_PASSWORD_LEN && len <= MAX_PASSWORD_LEN;
            };

    private boolean mRestartPending = false;

    public AudioSharingStreamPasswordController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
    }

    @Override
    protected Class<ValidatedEditTextPreference> getPreferenceType() {
        return ValidatedEditTextPreference.class;
    }

    @Override
    protected void onCreateInternal() {
        super.onCreateInternal();
        getPreference().setValidator(PASSWORD_VALIDATOR);
    }

    @Override
    protected void updateState(ValidatedEditTextPreference preference) {
        super.updateState(preference);
        String password = getPassword();
        preference.setText(password);
        preference.setSummary(password);

        // Obscure the summary with dots matching the actual length
        preference.setSummaryInputType(
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    }

    @Override
    protected boolean handlePreferenceChanged(ValidatedEditTextPreference preference,
            Object newValue) {
        String newPassword = newValue.toString();
        if (mLeBroadcastProfile != null) {
            mLeBroadcastProfile.setBroadcastCode(newPassword.getBytes(StandardCharsets.UTF_8));
            if (isBroadcasting()) {
                mRestartPending = true;
                mLeBroadcastProfile.stopLatestBroadcast();
            } else {
                refreshUi();
            }
        }
        return true;
    }

    @Override
    protected void onBroadcastStoppedInternal(int broadcastId) {
        super.onBroadcastStoppedInternal(broadcastId);
        if (mRestartPending) {
            mRestartPending = false;
            startBroadcast();
        }
    }

    private String getPassword() {
        if (mLeBroadcastProfile == null) {
            return "";
        }
        byte[] code = mLeBroadcastProfile.getBroadcastCode();
        if (code == null || code.length == 0) {
            return "";
        }
        return new String(code, StandardCharsets.UTF_8);
    }

    private void startBroadcast() {
        if (mLeBroadcastProfile != null) {
            mLeBroadcastProfile.startBroadcast(getContext().getPackageName(), null);
        }
    }

    @Override
    protected int getDefaultAvailabilityStatus() {
        return isBroadcastAvailable() ? AVAILABLE : CONDITIONALLY_UNAVAILABLE;
    }
}
