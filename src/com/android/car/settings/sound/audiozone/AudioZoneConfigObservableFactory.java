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

import android.car.media.AudioZoneConfigurationsChangeCallback;
import android.car.media.CarAudioManager;
import android.car.media.CarAudioZoneConfigInfo;
import android.content.Context;

import androidx.annotation.NonNull;

import com.android.car.settings.CarSettingsApplication;
import com.android.car.settings.common.Logger;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Factory for {@link AudioZoneConfigObservable}.
 */
public class AudioZoneConfigObservableFactory {
    private static AudioZoneConfigObservable sInstance;

    private AudioZoneConfigObservableFactory() {
        // Private constructor to prevent instantiation.
    }

    /**
     * Gets the shared instance of {@link AudioZoneConfigObservable}.
     */
    public static synchronized AudioZoneConfigObservable get(Context context) {
        if (sInstance == null) {
            CarAudioManager carAudioManager =
                    ((CarSettingsApplication) context.getApplicationContext())
                    .getCarAudioManager();
            sInstance = new AudioZoneConfigObservableImpl(carAudioManager);
        }
        return sInstance;
    }

    /**
     * Package-private implementation of {@link AudioZoneConfigObservable}.
     */
    static class AudioZoneConfigObservableImpl implements AudioZoneConfigObservable {
        private static final Logger LOG = new Logger(AudioZoneConfigObservableImpl.class);
        private final CarAudioManager mCarAudioManager;
        private final Executor mExecutor = Executors.newSingleThreadExecutor();
        private boolean mIsAudioZoneCallbackRegistered = false;
        private final CopyOnWriteArrayList<AudioZoneConfigObserver> mObservers =
                new CopyOnWriteArrayList<>();

        private final AudioZoneConfigurationsChangeCallback mCallback =
                new AudioZoneConfigurationsChangeCallback() {
                    @Override
                    public void onAudioZoneConfigurationsChanged(
                            @NonNull List<CarAudioZoneConfigInfo> configs, int status) {
                        LOG.v("Delegating onAudioZoneConfigurationsChanged to observers. ");
                        for (AudioZoneConfigObserver observer : mObservers) {
                            observer.onAudioZoneConfigurationsChanged(configs, status);
                        }
                    }
                };

        AudioZoneConfigObservableImpl(CarAudioManager carAudioManager) {
            mCarAudioManager = carAudioManager;
        }

        @Override
        public void addObserver(AudioZoneConfigObserver observer) {
            if (mObservers.addIfAbsent(observer)) {
                LOG.d("Observer added: " + observer.getClass().getSimpleName());
                registerIfFirstObserverAdded();
            }
        }

        @Override
        public void removeObserver(AudioZoneConfigObserver observer) {
            if (mObservers.remove(observer)) {
                LOG.d("Observer removed: " + observer.getClass().getSimpleName());
                unregisterIfLastObserverRemoved();
            }
        }

        private synchronized void registerIfFirstObserverAdded() {
            if (!mIsAudioZoneCallbackRegistered && !mObservers.isEmpty()) {
                LOG.d("First observer added. Registering with CarAudioManager");
                mCarAudioManager.setAudioZoneConfigsChangeCallback(mExecutor, mCallback);
                mIsAudioZoneCallbackRegistered = true;
            }
        }

        private synchronized void unregisterIfLastObserverRemoved() {
            if (mIsAudioZoneCallbackRegistered && mObservers.isEmpty()) {
                LOG.d("Last observer removed. Unregistering from CarAudioManager");
                mCarAudioManager.clearAudioZoneConfigsCallback();
                mIsAudioZoneCallbackRegistered = false;
            }
        }
    }
}
