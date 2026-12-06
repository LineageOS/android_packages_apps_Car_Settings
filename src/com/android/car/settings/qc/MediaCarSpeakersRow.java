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

package com.android.car.settings.qc;

import static com.android.car.qc.QCItem.QC_TYPE_ACTION_BUTTON;
import static com.android.car.settings.qc.SettingsQCRegistry.MEDIA_CAR_SPEAKERS_URI;

import android.app.PendingIntent;
import android.car.media.CarAudioManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.net.Uri;

import com.android.car.qc.QCActionItem;
import com.android.car.qc.QCItem;
import com.android.car.qc.QCList;
import com.android.car.qc.QCRow;
import com.android.car.settings.CarSettingsApplication;
import com.android.car.settings.Flags;
import com.android.car.settings.R;
import com.android.car.settings.common.SubSettingsActivity;
import com.android.car.settings.deeplink.DeepLinkHomepageActivity;
import com.android.car.settings.sound.AudioRoutePickerFragment;

/**
 * Quick control for showing Sound settings button.
 */
public class MediaCarSpeakersRow extends SettingsQCItem {

    public MediaCarSpeakersRow(Context context) {
        super(context);
    }

    @Override
    QCItem getQCItem() {
        if (!Flags.newAudioRoutingUi()) {
            return null;
        }
        if (isHiddenForZone()) {
            return null;
        }
        CarAudioManager carAudioManager = getCarAudioManager();
        if (carAudioManager == null || !carAudioManager.isAudioFeatureEnabled(
                CarAudioManager.AUDIO_FEATURE_DYNAMIC_ROUTING)) {
            return null;
        }
        QCActionItem button = new QCActionItem.Builder(QC_TYPE_ACTION_BUTTON)
                .setText(getContext().getString(R.string.media_car_speakers))
                .setIcon(Icon.createWithResource(getContext(), R.drawable.ic_directions_car))
                .setAction(getPrimaryAction())
                .build();

        QCRow row = new QCRow.Builder()
                .setTitle(getContext().getString(R.string.media_title))
                .addEndItem(button)
                .build();

        return new QCList.Builder().addRow(row).build();
    }

    PendingIntent getPrimaryAction() {
        Intent targetIntent = new Intent(getContext(), SubSettingsActivity.class);
        targetIntent.putExtra(SubSettingsActivity.KEY_SUB_SETTINGS_FRAGMENT,
                AudioRoutePickerFragment.class.getName());

        Intent trampolineIntent = DeepLinkHomepageActivity
                .convertToDeepLinkHomepageIntent(targetIntent);

        return PendingIntent.getActivity(getContext(), /* requestCode= */ 0,
                trampolineIntent, PendingIntent.FLAG_IMMUTABLE, null);
    }

    @Override
    Uri getUri() {
        return MEDIA_CAR_SPEAKERS_URI;
    }

    @Override
    Class getBackgroundWorkerClass() {
        return null;
    }

    private CarAudioManager getCarAudioManager() {
        return ((CarSettingsApplication) getContext().getApplicationContext())
                .getCarAudioManager();
    }
}
