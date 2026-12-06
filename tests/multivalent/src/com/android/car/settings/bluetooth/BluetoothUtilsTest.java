/*
 * Copyright (C) 2022 The Android Open Source Project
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

package com.android.car.settings.bluetooth;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.content.res.Resources;
import android.os.UserManager;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.settingslib.bluetooth.CachedBluetoothDevice;
import com.android.settingslib.bluetooth.LocalBluetoothProfile;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

@RunWith(AndroidJUnit4.class)
public final class BluetoothUtilsTest {
    private static final String SYSTEM_UI_PACKAGE_NAME = "com.package.systemui";
    private static final String SYSTEM_UI_COMPONENT_NAME = "com.package.systemui/testclass";
    private static final String ALLOWED_PACKAGE_NAME = "com.allowed.package";
    private static final String DISALLOWED_PACKAGE_NAME = "not.real.package";
    private final Context mContext = spy(ApplicationProvider.getApplicationContext());

    @Mock
    private UserManager mMockUserManager;
    @Mock
    private Resources mMockResources;

    @Before
    public void setUp() {
        BluetoothAdapter mockBluetoothAdapter = mock(BluetoothAdapter.class);
        when(mockBluetoothAdapter.isEnabled()).thenReturn(true);
        BluetoothManager mockBluetoothManager = mock(BluetoothManager.class);
        when(mockBluetoothManager.getAdapter()).thenReturn(mockBluetoothAdapter);
        doReturn(mockBluetoothManager).when(mContext).getSystemService(BluetoothManager.class);

        MockitoAnnotations.initMocks(this);

        doReturn(mMockUserManager).when(mContext).getSystemService(UserManager.class);
        doReturn(mMockResources).when(mContext).getResources();
        when(mMockResources.getString(anyInt())).thenReturn(SYSTEM_UI_COMPONENT_NAME);

        String[] allowedPackages = new String[1];
        allowedPackages[0] = ALLOWED_PACKAGE_NAME;
        when(mMockResources.getStringArray(anyInt())).thenReturn(allowedPackages);
    }

    @Test
    public void isSystemCallingPackage_shouldEnableBluetoothScanning() {
        String settingsPackage = mContext.getPackageName();

        assertThat(BluetoothUtils.shouldEnableBTScanning(mContext, settingsPackage))
                .isEqualTo(true);
        assertThat(BluetoothUtils.shouldEnableBTScanning(mContext, SYSTEM_UI_PACKAGE_NAME))
                .isEqualTo(true);
    }

    @Test
    public void isAllowedCallingPackage_shouldEnableBluetoothScanning() {
        assertThat(BluetoothUtils.shouldEnableBTScanning(mContext, ALLOWED_PACKAGE_NAME))
                .isEqualTo(true);
    }

    @Test
    public void isNotAllowedCallingPackage_shouldNotEnableBluetoothScanning() {
        assertThat(BluetoothUtils.shouldEnableBTScanning(mContext, DISALLOWED_PACKAGE_NAME))
                .isEqualTo(false);
    }

    @Test
    public void supportsPhoneCalls_nullDevice_returnsFalse() {
        assertThat(BluetoothUtils.supportsPhoneCalls(null)).isFalse();
    }

    @Test
    public void supportsPhoneCalls_withHeadsetClient_returnsTrue() {
        CachedBluetoothDevice mockDevice = mock(CachedBluetoothDevice.class);
        LocalBluetoothProfile phoneProfile = mock(LocalBluetoothProfile.class);
        when(phoneProfile.getProfileId()).thenReturn(BluetoothProfile.HEADSET_CLIENT);
        when(mockDevice.getProfiles()).thenReturn(List.of(phoneProfile));

        assertThat(BluetoothUtils.supportsPhoneCalls(mockDevice)).isTrue();
    }

    @Test
    public void supportsPhoneCalls_withoutHeadsetClient_returnsFalse() {
        CachedBluetoothDevice mockDevice = mock(CachedBluetoothDevice.class);
        LocalBluetoothProfile a2dpProfile = mock(LocalBluetoothProfile.class);
        when(a2dpProfile.getProfileId()).thenReturn(BluetoothProfile.A2DP);
        when(mockDevice.getProfiles()).thenReturn(List.of(a2dpProfile));

        assertThat(BluetoothUtils.supportsPhoneCalls(mockDevice)).isFalse();
    }

    @Test
    public void supportsMediaAudioSink_nullDevice_returnsFalse() {
        assertThat(BluetoothUtils.supportsMediaAudioSink(null)).isFalse();
    }

    @Test
    public void supportsMediaAudioSink_withA2dpSink_returnsTrue() {
        CachedBluetoothDevice mockDevice = mock(CachedBluetoothDevice.class);
        LocalBluetoothProfile mediaProfile = mock(LocalBluetoothProfile.class);
        when(mediaProfile.getProfileId()).thenReturn(BluetoothProfile.A2DP_SINK);
        when(mockDevice.getProfiles()).thenReturn(List.of(mediaProfile));

        assertThat(BluetoothUtils.supportsMediaAudioSink(mockDevice)).isTrue();
    }

    @Test
    public void supportsMediaAudioSink_withoutA2dpSink_returnsFalse() {
        CachedBluetoothDevice mockDevice = mock(CachedBluetoothDevice.class);
        LocalBluetoothProfile leAudioProfile = mock(LocalBluetoothProfile.class);
        when(leAudioProfile.getProfileId()).thenReturn(BluetoothProfile.LE_AUDIO);
        when(mockDevice.getProfiles()).thenReturn(List.of(leAudioProfile));

        assertThat(BluetoothUtils.supportsMediaAudioSink(mockDevice)).isFalse();
    }

    @Test
    public void getProfile_nullDevice_returnsNull() {
        assertThat(BluetoothUtils.getProfile(null, BluetoothProfile.HEADSET_CLIENT)).isNull();
    }

    @Test
    public void getProfile_profileFound_returnsProfile() {
        CachedBluetoothDevice mockDevice = mock(CachedBluetoothDevice.class);
        LocalBluetoothProfile phoneProfile = mock(LocalBluetoothProfile.class);
        when(phoneProfile.getProfileId()).thenReturn(BluetoothProfile.HEADSET_CLIENT);
        when(mockDevice.getProfiles()).thenReturn(List.of(phoneProfile));

        assertThat(BluetoothUtils.getProfile(mockDevice, BluetoothProfile.HEADSET_CLIENT))
                .isEqualTo(phoneProfile);
    }

    @Test
    public void getProfile_profileNotFound_returnsNull() {
        CachedBluetoothDevice mockDevice = mock(CachedBluetoothDevice.class);
        when(mockDevice.getProfiles()).thenReturn(List.of());

        assertThat(BluetoothUtils.getProfile(mockDevice, BluetoothProfile.HEADSET_CLIENT))
                .isNull();
    }

    @Test
    public void connectDevice_bothProfilesDisabled_enablesBothAndConnects() {
        CachedBluetoothDevice mockCachedDevice = mock(CachedBluetoothDevice.class);
        BluetoothDevice mockDevice = mock(BluetoothDevice.class);
        when(mockCachedDevice.getDevice()).thenReturn(mockDevice);

        LocalBluetoothProfile phoneProfile = mock(LocalBluetoothProfile.class);
        when(phoneProfile.getProfileId()).thenReturn(BluetoothProfile.HEADSET_CLIENT);
        when(phoneProfile.isEnabled(mockDevice)).thenReturn(false);

        LocalBluetoothProfile mediaProfile = mock(LocalBluetoothProfile.class);
        when(mediaProfile.getProfileId()).thenReturn(BluetoothProfile.A2DP_SINK);
        when(mediaProfile.isEnabled(mockDevice)).thenReturn(false);

        when(mockCachedDevice.getProfiles()).thenReturn(List.of(phoneProfile, mediaProfile));

        BluetoothUtils.connectDevice(mockCachedDevice);

        verify(phoneProfile).setEnabled(mockDevice, true);
        verify(mediaProfile).setEnabled(mockDevice, true);
        verify(mockCachedDevice).connect();
    }

    @Test
    public void connectDevice_oneProfileEnabled_doesNotForceEnableBothAndConnects() {
        CachedBluetoothDevice mockCachedDevice = mock(CachedBluetoothDevice.class);
        BluetoothDevice mockDevice = mock(BluetoothDevice.class);
        when(mockCachedDevice.getDevice()).thenReturn(mockDevice);

        LocalBluetoothProfile phoneProfile = mock(LocalBluetoothProfile.class);
        when(phoneProfile.getProfileId()).thenReturn(BluetoothProfile.HEADSET_CLIENT);
        when(phoneProfile.isEnabled(mockDevice)).thenReturn(true);

        LocalBluetoothProfile mediaProfile = mock(LocalBluetoothProfile.class);
        when(mediaProfile.getProfileId()).thenReturn(BluetoothProfile.A2DP_SINK);
        when(mediaProfile.isEnabled(mockDevice)).thenReturn(false);

        when(mockCachedDevice.getProfiles()).thenReturn(List.of(phoneProfile, mediaProfile));

        BluetoothUtils.connectDevice(mockCachedDevice);

        verify(phoneProfile, never()).setEnabled(mockDevice, true);
        verify(mediaProfile, never()).setEnabled(mockDevice, true);
        verify(mockCachedDevice).connect();
    }
}
