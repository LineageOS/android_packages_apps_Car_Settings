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

package com.android.car.settings.sound.audiozone;

import android.car.media.CarAudioZoneConfigInfo;

import androidx.annotation.NonNull;

import java.util.List;

/**
 * Interface for listening to audio zone configuration changes from CarAudioManager.
 * This interface is necessary to overcome the fact that CarAudioManager doesn't allow multiple
 * AudioZoneConfigurationsChangeCallback to be registered.
 */
public interface AudioZoneConfigObservable {
    /** Observer interface that listens to this class's change. */
    interface AudioZoneConfigObserver {
        /**
         * Method to be called by {@link AudioZoneConfigObservable} when the audio zone
         * configurations change.
         */
        void onAudioZoneConfigurationsChanged(@NonNull List<CarAudioZoneConfigInfo> configs,
                int status);
    }

    /** Self-explainatory. */
    void addObserver(AudioZoneConfigObserver observer);

    /** Self-explainatory. */
    void removeObserver(AudioZoneConfigObserver observer);
}
