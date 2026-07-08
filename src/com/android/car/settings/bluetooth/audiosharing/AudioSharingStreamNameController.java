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

import androidx.fragment.app.Fragment;

import com.android.car.settings.R;
import com.android.car.settings.bluetooth.audiosharing.audiostreaming.AudioStreamFragment;
import com.android.car.settings.common.FragmentController;

/**
 * Controls the Audio Sharing Stream Name preference.
 */
public class AudioSharingStreamNameController extends
        BaseAudioSharingPreferenceController<AudioSharingStreamNamePreference> {

    public AudioSharingStreamNameController(Context context, String preferenceKey,
            FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
        super(context, preferenceKey, fragmentController, uxRestrictions);
    }

    @Override
    protected Class<AudioSharingStreamNamePreference> getPreferenceType() {
        return AudioSharingStreamNamePreference.class;
    }

    @Override
    protected void updateState(AudioSharingStreamNamePreference preference) {
        super.updateState(preference);
        if (mLeBroadcastProfile != null) {
            preference.setSummary(mLeBroadcastProfile.getBroadcastName());
        }

        // Show QR icon only when audio sharing is enabled (toggled ON)
        boolean isSharingEnabled = isUserEnabled();
        preference.setSecondaryActionVisible(isSharingEnabled);
        if (isSharingEnabled) {
            preference.setSecondaryActionIcon(R.drawable.ic_qr);
            preference.setOnSecondaryActionClickListener(() -> {
                getFragmentController().launchFragment(new AudioStreamFragment());
            });
        }
    }

    @Override
    protected boolean handlePreferenceClicked(AudioSharingStreamNamePreference preference) {
        String currentName = mLeBroadcastProfile != null
                ? mLeBroadcastProfile.getBroadcastName() : "";
        StreamNameEditDialogFragment dialogFragment = StreamNameEditDialogFragment.newInstance(
                getPreferenceKey(), currentName);
        FragmentController fc = getFragmentController();
        if (fc instanceof Fragment) {
            dialogFragment.setTargetFragment((Fragment) fc, 0);
        }
        fc.showDialog(dialogFragment, StreamNameEditDialogFragment.TAG);
        return true;
    }

    @Override
    protected int getDefaultAvailabilityStatus() {
        return isBroadcastAvailable() ? AVAILABLE : CONDITIONALLY_UNAVAILABLE;
    }
}
