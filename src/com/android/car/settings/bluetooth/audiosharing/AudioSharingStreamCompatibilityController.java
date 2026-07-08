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

import androidx.preference.TwoStatePreference;

import com.android.car.settings.R;
import com.android.car.settings.common.FragmentController;

/**
 * Controls the Audio Sharing Stream Compatibility preference.
 */
public class AudioSharingStreamCompatibilityController extends
        BaseAudioSharingPreferenceController<TwoStatePreference> {

    private boolean mRestartPending = false;

    public AudioSharingStreamCompatibilityController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
    }

    @Override
    protected Class<TwoStatePreference> getPreferenceType() {
        return TwoStatePreference.class;
    }

    @Override
    protected void updateState(TwoStatePreference preference) {
        super.updateState(preference);
        if (mLeBroadcastProfile != null) {
            preference.setChecked(mLeBroadcastProfile.getImproveCompatibility());
        }

        // Disable toggle when audio sharing is ON, enable when OFF
        boolean isSharingOn = isUserEnabled();
        preference.setEnabled(!isSharingOn);

        // Update description based on sharing state
        if (isSharingOn) {
            preference.setSummary(R.string.audio_sharing_stream_compatibility_disabled_description);
        } else {
            preference.setSummary(R.string.audio_sharing_stream_compatibility_description);
        }
    }

    @Override
    protected boolean handlePreferenceChanged(TwoStatePreference preference,
            Object newValue) {
        boolean improveCompatibility = (boolean) newValue;
        if (mLeBroadcastProfile != null) {
            mLeBroadcastProfile.setImproveCompatibility(improveCompatibility);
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
