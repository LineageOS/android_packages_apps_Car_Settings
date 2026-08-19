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

import static android.bluetooth.BluetoothAdapter.STATE_ON;

import static com.android.car.settings.common.PreferenceController.AVAILABLE;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.Mockito.when;

import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.content.SharedPreferences;
import android.platform.test.annotations.EnableFlags;
import android.platform.test.flag.junit.SetFlagsRule;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.settings.Flags;
import com.android.car.settings.common.FragmentController;
import com.android.settingslib.bluetooth.LeAudioProfile;
import com.android.settingslib.bluetooth.LocalBluetoothAdapter;
import com.android.settingslib.bluetooth.LocalBluetoothLeBroadcast;
import com.android.settingslib.bluetooth.LocalBluetoothLeBroadcastAssistant;
import com.android.settingslib.bluetooth.LocalBluetoothManager;
import com.android.settingslib.bluetooth.LocalBluetoothProfileManager;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Field;

@RunWith(AndroidJUnit4.class)
public class PlaySoundPreferenceControllerTest {

    @Rule
    public final SetFlagsRule mSetFlagsRule = new SetFlagsRule();

    private final Context mContext = ApplicationProvider.getApplicationContext();
    private CarUxRestrictions mCarUxRestrictions;

    @Mock
    private FragmentController mFragmentController;
    @Mock
    private LocalBluetoothManager mLocalBluetoothManager;
    @Mock
    private LocalBluetoothAdapter mLocalBluetoothAdapter;
    @Mock
    private LocalBluetoothProfileManager mProfileManager;
    @Mock
    private LeAudioProfile mLeAudioProfile;
    @Mock
    private LocalBluetoothLeBroadcast mLeBroadcastProfile;
    @Mock
    private LocalBluetoothLeBroadcastAssistant mLeBroadcastAssistantProfile;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.initMocks(this);

        mCarUxRestrictions = new CarUxRestrictions.Builder(
                /* reqOpt= */ true, CarUxRestrictions.UX_RESTRICTIONS_BASELINE, /* timestamp= */ 0)
                .build();

        // Configure LocalBluetoothManager mocks with active LE broadcast profiles
        when(mLocalBluetoothManager.getBluetoothAdapter()).thenReturn(mLocalBluetoothAdapter);
        when(mLocalBluetoothAdapter.getBluetoothState()).thenReturn(STATE_ON);
        when(mLocalBluetoothManager.getProfileManager()).thenReturn(mProfileManager);
        when(mProfileManager.getLeAudioProfile()).thenReturn(mLeAudioProfile);
        when(mProfileManager.getLeAudioBroadcastProfile()).thenReturn(mLeBroadcastProfile);
        when(mProfileManager.getLeAudioBroadcastAssistantProfile())
                .thenReturn(mLeBroadcastAssistantProfile);
        when(mLeBroadcastProfile.isProfileReady()).thenReturn(true);
        when(mLeBroadcastAssistantProfile.isProfileReady()).thenReturn(true);

        // Inject mock LocalBluetoothManager into singleton instance
        Field field = LocalBluetoothManager.class.getDeclaredField("sInstance");
        field.setAccessible(true);
        field.set(null, mLocalBluetoothManager);
    }

    @After
    public void tearDown() throws Exception {
        Field field = LocalBluetoothManager.class.getDeclaredField("sInstance");
        field.setAccessible(true);
        field.set(null, null);
    }

    @Test
    @EnableFlags(Flags.FLAG_NEW_AUDIO_ROUTING_UI)
    public void getAvailabilityStatus_audioSharingDisabled_returnsAvailable() {
        // Ensure user Audio Sharing preference is OFF (zero state)
        SharedPreferences sharedPrefs = mContext.getSharedPreferences(
                BaseAudioSharingPreferenceController.USER_ENABLE_AUDIO_SHARING_KEY,
                Context.MODE_PRIVATE);
        sharedPrefs.edit().putBoolean(
                BaseAudioSharingPreferenceController.USER_ENABLE_AUDIO_SHARING_KEY,
                false).commit();

        PlaySoundPreferenceController controller = new PlaySoundPreferenceController(
                mContext, "key", mFragmentController, mCarUxRestrictions);

        // Verify "Play a test sound" is still AVAILABLE (shown) when sharing is OFF
        assertThat(controller.getAvailabilityStatus()).isEqualTo(AVAILABLE);
    }
}
