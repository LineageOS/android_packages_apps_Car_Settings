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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.car.media.AudioZoneConfigurationsChangeCallback;
import android.car.media.CarAudioManager;
import android.car.media.CarAudioZoneConfigInfo;
import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.settings.CarSettingsApplication;
import com.android.car.settings.sound.audiozone.AudioZoneConfigObservable.AudioZoneConfigObserver;

import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.List;

@RunWith(AndroidJUnit4.class)
public class AudioZoneConfigObservableFactoryTest {

    @Mock
    private Context mContext;
    @Mock
    private CarSettingsApplication mApplication;

    // Shared mock instance to avoid stale mock references in the singleton.
    private static CarAudioManager sCarAudioManager;

    private AudioZoneConfigObservable mObservable;
    private List<AudioZoneConfigObserver> mAddedObservers = new ArrayList<>();

    @BeforeClass
    public static void setUpClass() {
        sCarAudioManager = mock(CarAudioManager.class);
    }

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        when(mContext.getApplicationContext()).thenReturn(mApplication);
        when(mApplication.getCarAudioManager()).thenReturn(sCarAudioManager);

        // Clear invocations to ensure test isolation
        clearInvocations(sCarAudioManager);

        mObservable = AudioZoneConfigObservableFactory.get(mContext);
    }

    @After
    public void tearDown() {
        for (AudioZoneConfigObserver observer : mAddedObservers) {
            mObservable.removeObserver(observer);
        }
        mAddedObservers.clear();
    }

    private void addObserver(AudioZoneConfigObserver observer) {
        mObservable.addObserver(observer);
        mAddedObservers.add(observer);
    }

    /** Self-explanatory. */
    @Test
    public void addObserver_firstObserver_registersWithCarAudioManager() {
        AudioZoneConfigObserver observer = mock(AudioZoneConfigObserver.class);

        addObserver(observer);

        verify(sCarAudioManager).setAudioZoneConfigsChangeCallback(any(), any());
    }

    /**
     * When multiple observers are added, the callback should only be registered with
     * CarAudioManager once. Otherwise an Exception is thrown by CarAudioManager, which
     * is the reason why we are creating an Observable pattern in the first place.
     */
    @Test
    public void addObserver_secondObserver_doesNotRegisterAgain() {
        AudioZoneConfigObserver observer1 = mock(AudioZoneConfigObserver.class);
        AudioZoneConfigObserver observer2 = mock(AudioZoneConfigObserver.class);

        addObserver(observer1);
        // Reset mock to verify the second invocation is not registered
        clearInvocations(sCarAudioManager);

        addObserver(observer2);

        verify(sCarAudioManager, never()).setAudioZoneConfigsChangeCallback(any(), any());
    }

    /** Self-explanatory. */
    @Test
    public void removeObserver_lastObserver_unregistersFromCarAudioManager() {
        AudioZoneConfigObserver observer = mock(AudioZoneConfigObserver.class);
        addObserver(observer);

        mObservable.removeObserver(observer);
        mAddedObservers.remove(observer);

        verify(sCarAudioManager).clearAudioZoneConfigsCallback();
    }

    /** Self-explanatory. This is the main behavior of this class. */
    @Test
    public void onAudioZoneConfigurationsChanged_delegatesToObservers() {
        AudioZoneConfigObserver observer = mock(AudioZoneConfigObserver.class);
        addObserver(observer);

        // Capture the callback passed to CarAudioManager
        ArgumentCaptor<AudioZoneConfigurationsChangeCallback> callbackCaptor =
                ArgumentCaptor.forClass(AudioZoneConfigurationsChangeCallback.class);
        verify(sCarAudioManager).setAudioZoneConfigsChangeCallback(any(), callbackCaptor.capture());
        AudioZoneConfigurationsChangeCallback callback = callbackCaptor.getValue();

        // Simulate event from CarAudioManager
        List<CarAudioZoneConfigInfo> configs = new ArrayList<>();
        int status = 1;
        callback.onAudioZoneConfigurationsChanged(configs, status);

        // Verify observer received it
        verify(observer).onAudioZoneConfigurationsChanged(configs, status);
    }
}
