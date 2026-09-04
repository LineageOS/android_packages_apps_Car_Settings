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

package com.android.car.settings.sound;

import static android.car.media.CarAudioManager.AUDIO_FEATURE_DYNAMIC_ROUTING;
import static android.media.AudioAttributes.USAGE_MEDIA;
import static android.media.AudioDeviceInfo.TYPE_BLE_BROADCAST;
import static android.media.AudioDeviceInfo.TYPE_BLE_HEADSET;
import static android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP;
import static android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.bluetooth.BluetoothCsipSetCoordinator;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothLeBroadcast;
import android.bluetooth.BluetoothLeBroadcastAssistant;
import android.bluetooth.BluetoothLeBroadcastMetadata;
import android.bluetooth.BluetoothLeBroadcastReceiveState;
import android.bluetooth.BluetoothLeBroadcastSubgroup;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.BluetoothVolumeControl;
import android.car.media.CarAudioManager;
import android.car.media.CarAudioZoneConfigInfo;
import android.car.media.CarVolumeGroupInfo;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioDeviceAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.widget.Toast;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.settings.CarSettingsApplication;
import com.android.car.settings.R;
import com.android.car.settings.bluetooth.audiosharing.BaseAudioSharingPreferenceController;
import com.android.car.settings.sound.audiozone.AudioZoneConfigObservable;
import com.android.car.settings.sound.audiozone.AudioZoneConfigObservableFactory;
import com.android.car.settings.testutils.SkipOnRobolectric;
import com.android.dx.mockito.inline.extended.ExtendedMockito;
import com.android.settingslib.bluetooth.BluetoothCallback;
import com.android.settingslib.bluetooth.BluetoothEventManager;
import com.android.settingslib.bluetooth.CachedBluetoothDevice;
import com.android.settingslib.bluetooth.CachedBluetoothDeviceManager;
import com.android.settingslib.bluetooth.LeAudioProfile;
import com.android.settingslib.bluetooth.LocalBluetoothLeBroadcast;
import com.android.settingslib.bluetooth.LocalBluetoothLeBroadcastAssistant;
import com.android.settingslib.bluetooth.LocalBluetoothManager;
import com.android.settingslib.bluetooth.LocalBluetoothProfileManager;
import com.android.settingslib.bluetooth.VolumeControlProfile;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.MockitoSession;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@RunWith(AndroidJUnit4.class)
@SkipOnRobolectric(
        reason = SkipOnRobolectric.Reason.MOCK_INCOMPATIBILITY,
        details = "NPE: .Session is null and calling org.mockito.MockitoSession.finishMocking")
public class AudioRoutesManagerTest {

    private static final int USAGE = USAGE_MEDIA;
    private static final int TEST_ZONE_ID = 0;
    private static final String AUDIO_DEVICE_NAME = "device audio";
    private static final String AUDIO_DEVICE_ADDRESS = "device_audio_address";
    private static final String DEVICE_AUDIO_ZONE_CONFIG_NAME = "zone_config_device";
    private static final String A2DP_AUDIO_ZONE_CONFIG_NAME = "zone_config_bluetooth_a2dp";
    private static final String LE_AUDIO_ZONE_CONFIG_NAME = "zone_config_bluetooth_le_audio";
    private static final String LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME = "zone_config_le_broadcast";
    private static final String BT_A2DP_DEVICE_NAME = "bluetooth_a2dp";
    private static final String BT_A2DP_DEVICE_ADDRESS = "bluetooth_a2dp_address";
    private static final String BT_LE_AUDIO_DEVICE_NAME_1 = "bluetooth_le_audio_1";
    private static final String BT_LE_AUDIO_DEVICE_ADDRESS_1 = "bluetooth_le_audio_address_1";
    private static final String BT_LE_AUDIO_DEVICE_NAME_2 = "bluetooth_le_audio_2";
    private static final String BT_LE_AUDIO_DEVICE_ADDRESS_2 = "bluetooth_le_audio_address_2";
    private static final String BT_LE_AUDIO_DEVICE_NAME_3 = "bluetooth_le_audio_3";
    private static final String BT_LE_AUDIO_DEVICE_ADDRESS_3 = "bluetooth_le_audio_address_3";
    private static final String BT_LE_BROADCAST_DEVICE_NAME = "bluetooth_le_broadcast";
    private static final String BT_LE_BROADCAST_ADDRESS = "bluetooth_le_broadcast_address";
    private static final String CONFLICTING_ZONE_CONFIG_NAME = "conflicting_zone_config";
    private final Context mContext = spy(ApplicationProvider.getApplicationContext());
    private MockitoSession mSession;
    private AudioRoutesManager mAudioRoutesManager;
    @Mock
    private CarSettingsApplication mCarSettingsApplication;
    @Mock
    private CarAudioManager mCarAudioManager;
    @Mock
    private LocalBluetoothManager mBluetoothManager;
    @Mock
    private BluetoothEventManager mBluetoothEventManager;
    @Mock
    private LocalBluetoothProfileManager mLocalBluetoothProfileManager;
    @Mock
    private LocalBluetoothLeBroadcast mLocalBluetoothLeBroadcast;
    @Mock
    private LocalBluetoothLeBroadcastAssistant mLocalBluetoothLeBroadcastAssistant;
    @Mock
    private VolumeControlProfile mVolumeControlProfile;
    @Mock
    private LeAudioProfile mLeAudioProfile;
    @Mock
    private AudioRoutesManager.AudioRoutesUpdateListener mListener;
    @Mock
    private ScheduledExecutorService mMockExecutor;
    @Mock
    private Toast mMockToast;
    private ArgumentCaptor<List<AudioRouteItem>> mAudioRoutesCaptor;
    private ArgumentCaptor<BluetoothVolumeControl.Callback> mVolumeControlCallbackCaptor;
    private ArgumentCaptor<CarAudioManager.CarVolumeCallback> mCarVolumeCallbackCaptor;
    private ArgumentCaptor<BluetoothCallback> mBluetoothCallbackCaptor;
    private ArgumentCaptor<LocalBluetoothProfileManager.ServiceListener> mServiceListenerCaptor;

    @Mock
    private BluetoothDevice mReceivingBroadcastBluetoothDevice1;
    @Mock
    private BluetoothDevice mReceivingBroadcastBluetoothDevice2;
    @Mock
    private BluetoothDevice mReceivingBroadcastBluetoothDevice3;
    @Mock
    private BluetoothDevice mBroadcastBluetoothDevice;
    @Mock
    private BluetoothLeBroadcastMetadata mBluetoothLeBroadcastMetadata;
    @Mock
    private BluetoothLeBroadcastSubgroup mBluetoothLeBroadcastSubgroup;
    @Mock
    private BluetoothLeBroadcastReceiveState mBluetoothLeBroadcastReceiveState;
    @Mock
    private CachedBluetoothDeviceManager mCachedBluetoothDeviceManager;
    @Mock
    private AudioAttributes mAudioAttributes;
    @Mock
    private AudioDeviceAttributes mAudioDeviceAttributes;
    @Mock
    private AudioDeviceInfo mAudioDeviceInfo;
    @Mock
    private AudioManager mAudioManager;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mAudioRoutesCaptor = ArgumentCaptor.forClass(List.class);
        mVolumeControlCallbackCaptor = ArgumentCaptor.forClass(
                BluetoothVolumeControl.Callback.class);
        mCarVolumeCallbackCaptor = ArgumentCaptor.forClass(CarAudioManager.CarVolumeCallback.class);
        mBluetoothCallbackCaptor = ArgumentCaptor.forClass(BluetoothCallback.class);
        mServiceListenerCaptor = ArgumentCaptor.forClass(
                LocalBluetoothProfileManager.ServiceListener.class);
        initMocks();

        AudioZoneConfigObservable mockObservable = mock(AudioZoneConfigObservable.class);
        when(AudioZoneConfigObservableFactory.get(any()))
                .thenReturn(mockObservable);
    }

    @After
    public void tearDown() {
        mSession.finishMocking();
    }

    @Test
    public void getAudioRouteList_returnsDeviceAddresses() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo a2dpZoneConfig = createZoneConfig(
                /* name= */ A2DP_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* deviceName= */ BT_A2DP_DEVICE_NAME,
                /* type= */ TYPE_BLUETOOTH_A2DP,
                /* isActive= */ true,
                /* isSelected= */ false);
        CarAudioZoneConfigInfo leBroadcastZoneConfig = createZoneConfig(
                /* name= */ LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_BROADCAST_ADDRESS,
                /* deviceName= */ BT_LE_BROADCAST_DEVICE_NAME,
                /* type= */ TYPE_BLE_BROADCAST,
                /* isActive= */ true,
                /* isSelected= */ false);
        // This one overlaps A2DP_AUDIO_ZONE_CONFIG_NAME
        CachedBluetoothDevice a2dpBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_A2DP_DEVICE_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* device= */ null,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */false,
                /* isActiveA2dp= */ true,
                /* isActiveLeAudio= */ false);
        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */true,
                /* isActiveA2dp= */ true,
                /* isActiveLeAudio= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig, a2dpZoneConfig, leBroadcastZoneConfig),
                /* cachedDevices= */ List.of(a2dpBluetoothDevice, leAudioBluetoothDevice)
        );

        mAudioRoutesManager = createAudioRoutesManager();

        List<String> audioRouteList = mAudioRoutesManager.getAudioRouteList();
        assertThat(audioRouteList).containsExactly(
                AUDIO_DEVICE_ADDRESS,
                BT_A2DP_DEVICE_ADDRESS,
                BT_LE_AUDIO_DEVICE_ADDRESS_1,
                BT_LE_BROADCAST_ADDRESS
        );
    }

    @Test
    public void getOutputAddress_returnsActiveDeviceAddress() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo a2dpZoneConfig = createZoneConfig(
                /* name= */ A2DP_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* deviceName= */ BT_A2DP_DEVICE_NAME,
                /* type= */ TYPE_BLUETOOTH_A2DP,
                /* isActive= */ true,
                /* isSelected= */ false);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig, a2dpZoneConfig),
                /* cachedDevices= */ List.of()
        );

        mAudioRoutesManager = createAudioRoutesManager();

        assertThat(mAudioRoutesManager.getOutputAddress()).isEqualTo(AUDIO_DEVICE_ADDRESS);
    }

    @Test
    public void createAudioRoutes_returnsAudioRouteItems() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo a2dpZoneConfig = createZoneConfig(
                /* name= */ A2DP_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* deviceName= */ BT_A2DP_DEVICE_NAME,
                /* type= */ TYPE_BLUETOOTH_A2DP,
                /* isActive= */ true,
                /* isSelected= */ false);
        CarAudioZoneConfigInfo leBroadcastZoneConfig = createZoneConfig(
                /* name= */ LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_BROADCAST_ADDRESS,
                /* deviceName= */ BT_LE_BROADCAST_DEVICE_NAME,
                /* type= */ TYPE_BLE_BROADCAST,
                /* isActive= */ true,
                /* isSelected= */ false);
        // This one overlaps A2DP_AUDIO_ZONE_CONFIG_NAME
        CachedBluetoothDevice a2dpBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_A2DP_DEVICE_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* device= */ null,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */false,
                /* isActiveA2dp= */ true,
                /* isActiveLeAudio= */ false);
        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ true,
                /* isActiveLeAudio= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig, a2dpZoneConfig, leBroadcastZoneConfig),
                /* cachedDevices= */ List.of(a2dpBluetoothDevice, leAudioBluetoothDevice)
        );
        setupLeBroadcast(BT_LE_BROADCAST_ADDRESS);
        setupBroadcastReceivingDevice(mReceivingBroadcastBluetoothDevice1);

        mAudioRoutesManager = createAudioRoutesManager();

        Map<String, AudioRouteItem> audioRouteItems = mAudioRoutesManager.getActiveRoutes();
        assertThat(audioRouteItems.size()).isEqualTo(4);

        // Audio device, active and selected.
        AudioRouteItem deviceAudioRoute = audioRouteItems.get(AUDIO_DEVICE_ADDRESS);
        assertThat(deviceAudioRoute.getAddress()).isEqualTo(AUDIO_DEVICE_ADDRESS);
        assertThat(deviceAudioRoute.getAudioRouteType()).isEqualTo(TYPE_BUILTIN_SPEAKER);
        assertThat(deviceAudioRoute.getBluetoothDevice()).isNull();
        assertThat(deviceAudioRoute.getAudioZoneConfigState().isActive()).isTrue();
        assertThat(deviceAudioRoute.getAudioZoneConfigState().isSelected()).isTrue();

        // A2DP BT device, active.
        AudioRouteItem a2dpAudioRoute = audioRouteItems.get(BT_A2DP_DEVICE_ADDRESS);
        assertThat(a2dpAudioRoute.getName()).isEqualTo(BT_A2DP_DEVICE_NAME);
        assertThat(a2dpAudioRoute.getAddress()).isEqualTo(BT_A2DP_DEVICE_ADDRESS);
        assertThat(a2dpAudioRoute.getAudioRouteType()).isEqualTo(TYPE_BLUETOOTH_A2DP);
        assertThat(a2dpAudioRoute.getBluetoothDevice()).isNotNull();
        assertThat(a2dpAudioRoute.getAudioZoneConfigState().isActive()).isTrue();
        assertThat(a2dpAudioRoute.getAudioZoneConfigState().isSelected()).isFalse();
        assertThat(a2dpAudioRoute.getBluetoothDeviceState().isActiveA2dp()).isTrue();
        assertThat(a2dpAudioRoute.getBluetoothDeviceState().isActiveLeAudio()).isFalse();
        assertThat(a2dpAudioRoute.getBluetoothDeviceState().isConnectedA2dp()).isTrue();
        assertThat(a2dpAudioRoute.getBluetoothDeviceState().isConnectedLeAudio()).isFalse();
        assertThat(a2dpAudioRoute.getBluetoothDeviceState().isReceivingBroadcast()).isFalse();
        assertThat(a2dpAudioRoute.getGlobalState().isAudioSharingEnabled()).isTrue();

        // LE Audio device, receiving broadcast.
        AudioRouteItem leAudioRoute = audioRouteItems.get(BT_LE_AUDIO_DEVICE_ADDRESS_1);
        assertThat(leAudioRoute.getName()).isEqualTo(BT_LE_AUDIO_DEVICE_NAME_1);
        assertThat(leAudioRoute.getAddress()).isEqualTo(BT_LE_AUDIO_DEVICE_ADDRESS_1);
        assertThat(leAudioRoute.getAudioRouteType()).isEqualTo(TYPE_BLE_HEADSET);
        assertThat(leAudioRoute.getBluetoothDevice()).isNotNull();
        assertThat(leAudioRoute.getAudioZoneConfigState().isActive()).isFalse();
        assertThat(leAudioRoute.getAudioZoneConfigState().isSelected()).isFalse();
        assertThat(leAudioRoute.getBluetoothDeviceState().isActiveA2dp()).isTrue();
        assertThat(leAudioRoute.getBluetoothDeviceState().isActiveLeAudio()).isTrue();
        assertThat(leAudioRoute.getBluetoothDeviceState().isConnectedA2dp()).isTrue();
        assertThat(leAudioRoute.getBluetoothDeviceState().isConnectedLeAudio()).isTrue();
        assertThat(leAudioRoute.getBluetoothDeviceState().isReceivingBroadcast()).isTrue();
        assertThat(leAudioRoute.getGlobalState().isAudioSharingEnabled()).isTrue();

        // Broadcast device.
        AudioRouteItem broadcastAudioRoute = audioRouteItems.get(BT_LE_BROADCAST_ADDRESS);
        assertThat(broadcastAudioRoute.getName()).isEqualTo(BT_LE_BROADCAST_DEVICE_NAME);
        assertThat(broadcastAudioRoute.getAddress()).isEqualTo(BT_LE_BROADCAST_ADDRESS);
        assertThat(broadcastAudioRoute.getAudioRouteType()).isEqualTo(TYPE_BLE_BROADCAST);
        assertThat(broadcastAudioRoute.getAudioZoneConfigState().isActive()).isTrue();
        assertThat(broadcastAudioRoute.getAudioZoneConfigState().isSelected()).isFalse();
    }

    @Test
    public void createAudioRoutes_usesCarAudioVolume_forSelectedDevice() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig),
                /* cachedDevices= */ List.of()
        );
        when(mCarAudioManager.getVolumeGroupIdForUsage(TEST_ZONE_ID, USAGE)).thenReturn(1);
        when(mCarAudioManager.getGroupMaxVolume(1)).thenReturn(100);
        when(mCarAudioManager.getGroupMinVolume(1)).thenReturn(0);
        when(mCarAudioManager.getGroupVolume(1)).thenReturn(50);

        mAudioRoutesManager = createAudioRoutesManager();
        Map<String, AudioRouteItem> audioRouteItems = mAudioRoutesManager.getActiveRoutes();
        AudioRouteItem deviceAudioRoute = audioRouteItems.get(AUDIO_DEVICE_ADDRESS);

        assertThat(deviceAudioRoute.getVolumeState().getMaxVolume()).isEqualTo(100);
        assertThat(deviceAudioRoute.getVolumeState().getMinVolume()).isEqualTo(0);
        assertThat(deviceAudioRoute.getVolumeState().getCurrentVolume()).isEqualTo(50);
        assertThat(deviceAudioRoute.getVolumeState().useVolumeControlProfile()).isFalse();
    }

    @Test
    public void createAudioRoutes_usesCarAudioVolume_forNonBluetoothRoutes() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig),
                /* cachedDevices= */ List.of()
        );
        when(mCarAudioManager.getVolumeGroupIdForUsage(TEST_ZONE_ID, USAGE)).thenReturn(1);
        when(mCarAudioManager.getGroupMaxVolume(1)).thenReturn(100);
        when(mCarAudioManager.getGroupMinVolume(1)).thenReturn(0);
        // Initial volume from CarAudioManager
        when(mCarAudioManager.getGroupVolume(1)).thenReturn(50);

        mAudioRoutesManager = createAudioRoutesManager();
        Map<String, AudioRouteItem> audioRouteItems = mAudioRoutesManager.getActiveRoutes();
        AudioRouteItem deviceAudioRoute = audioRouteItems.get(AUDIO_DEVICE_ADDRESS);

        assertThat(deviceAudioRoute.getVolumeState().getMaxVolume()).isEqualTo(100);
        assertThat(deviceAudioRoute.getVolumeState().getMinVolume()).isEqualTo(0);
        assertThat(deviceAudioRoute.getVolumeState().getCurrentVolume()).isEqualTo(50);
        assertThat(deviceAudioRoute.getVolumeState().useVolumeControlProfile()).isFalse();
    }

    @Test
    public void createAudioRoutes_usesCachedGroupVolume_forSelectedDevice() {
        CarAudioZoneConfigInfo a2dpZoneConfig = createZoneConfig(
                /* name= */ A2DP_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* deviceName= */ BT_A2DP_DEVICE_NAME,
                /* type= */ TYPE_BLUETOOTH_A2DP,
                /* isActive= */ true,
                /* isSelected= */ true);
        CachedBluetoothDevice a2dpBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_A2DP_DEVICE_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* device= */ null,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */false,
                /* isActiveA2dp= */ true,
                /* isActiveLeAudio= */ false);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(a2dpZoneConfig),
                /* cachedDevices= */ List.of(a2dpBluetoothDevice)
        );
        when(mCarAudioManager.getVolumeGroupIdForUsage(TEST_ZONE_ID, USAGE)).thenReturn(1);
        when(mCarAudioManager.getGroupMaxVolume(1)).thenReturn(100);
        when(mCarAudioManager.getGroupMinVolume(1)).thenReturn(0);
        // Initial volume 60
        when(mCarAudioManager.getGroupVolume(1)).thenReturn(60);
        mAudioRoutesManager = createAudioRoutesManager();
        // Capture callback to trigger volume change and populate cache
        verify(mCarAudioManager).registerCarVolumeCallback(mCarVolumeCallbackCaptor.capture());
        CarAudioManager.CarVolumeCallback callback = mCarVolumeCallbackCaptor.getValue();

        when(mCarAudioManager.getGroupVolume(1)).thenReturn(50);
        // Trigger callback. This should set cache to 50.
        callback.onGroupVolumeChanged(TEST_ZONE_ID, 1, 0);

        AudioRouteItem a2dpRoute = mAudioRoutesManager.getActiveRoutes().get(
                BT_A2DP_DEVICE_ADDRESS);
        assertThat(a2dpRoute.getVolumeState().getCurrentVolume()).isEqualTo(50);
    }

    @Test
    public void createAudioRoutes_usesCarAudioVolume_forLeAudioFallbackDevice() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);

        // Multicast LE Device is the unicast fallback => Use Car Audio volume.
        CarAudioZoneConfigInfo leAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ false);
        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ false,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig, leAudioZoneConfig),
                /* cachedDevices= */ List.of(leAudioBluetoothDevice)
        );
        setupLeBroadcast(BT_LE_BROADCAST_ADDRESS);
        setupBroadcastReceivingDevice(mReceivingBroadcastBluetoothDevice1);

        // Fallback match for Device 1
        when(leAudioBluetoothDevice.getGroupId()).thenReturn(10);
        when(mLeAudioProfile.getBroadcastToUnicastFallbackGroup()).thenReturn(10);
        when(mVolumeControlProfile.getConnectionStatus(mReceivingBroadcastBluetoothDevice1))
                .thenReturn(BluetoothProfile.STATE_CONNECTED);

        when(mCarAudioManager.getVolumeGroupIdForUsage(TEST_ZONE_ID, USAGE)).thenReturn(1);
        when(mCarAudioManager.getGroupMaxVolume(1)).thenReturn(100);
        when(mCarAudioManager.getGroupMinVolume(1)).thenReturn(0);
        when(mCarAudioManager.getGroupVolume(1)).thenReturn(50);

        mAudioRoutesManager = createAudioRoutesManager();
        Map<String, AudioRouteItem> audioRouteItems = mAudioRoutesManager.getActiveRoutes();

        // Check Scenario (Fallback)
        AudioRouteItem leAudioRoute = audioRouteItems.get(BT_LE_AUDIO_DEVICE_ADDRESS_1);
        assertThat(leAudioRoute.getVolumeState().getMaxVolume()).isEqualTo(100);
        assertThat(leAudioRoute.getVolumeState().getMinVolume()).isEqualTo(0);
        assertThat(leAudioRoute.getVolumeState().getCurrentVolume()).isEqualTo(50);
        assertThat(leAudioRoute.getVolumeState().useVolumeControlProfile()).isFalse();
    }

    @Test
    public void createAudioRoutes_usesVcpVolume_forLeAudioDevice() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo leAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ false);
        // Multicast LE Device is NOT the unicast fallback => Use VCP.
        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_2,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_2,
                /* device= */ mReceivingBroadcastBluetoothDevice2,
                /* isConnectedA2dp= */ false,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig, leAudioZoneConfig),
                /* cachedDevices= */ List.of(leAudioBluetoothDevice)
        );
        setupLeBroadcast(BT_LE_BROADCAST_ADDRESS);
        setupBroadcastReceivingDevice(mReceivingBroadcastBluetoothDevice2);
        // No fallback match for Device, VCP supported.
        when(leAudioBluetoothDevice.getGroupId()).thenReturn(20);
        when(mLeAudioProfile.getBroadcastToUnicastFallbackGroup()).thenReturn(10);
        when(mVolumeControlProfile.getConnectionStatus(mReceivingBroadcastBluetoothDevice2))
                .thenReturn(BluetoothProfile.STATE_CONNECTED);
        when(mCarAudioManager.getVolumeGroupIdForUsage(TEST_ZONE_ID, USAGE)).thenReturn(1);
        when(mCarAudioManager.getGroupMaxVolume(1)).thenReturn(100);
        when(mCarAudioManager.getGroupMinVolume(1)).thenReturn(0);
        when(mCarAudioManager.getGroupVolume(1)).thenReturn(50);
        when(mReceivingBroadcastBluetoothDevice2.getAddress())
                .thenReturn(BT_LE_AUDIO_DEVICE_ADDRESS_2);

        mAudioRoutesManager = createAudioRoutesManager();
        // Trigger volume change via VCP callback
        verify(mVolumeControlProfile).registerCallback(any(),
                mVolumeControlCallbackCaptor.capture());
        BluetoothVolumeControl.Callback callback = mVolumeControlCallbackCaptor.getValue();
        // 191 scales to 75 in range 0-100 from 0-255
        callback.onDeviceVolumeChanged(mReceivingBroadcastBluetoothDevice2, 191);

        Map<String, AudioRouteItem> audioRouteItems = mAudioRoutesManager.getActiveRoutes();

        // Check Scenario (Non-fallback, VCP)
        AudioRouteItem leAudioRoute = audioRouteItems.get(BT_LE_AUDIO_DEVICE_ADDRESS_2);
        assertThat(leAudioRoute.getVolumeState().getMaxVolume()).isEqualTo(100);
        assertThat(leAudioRoute.getVolumeState().getMinVolume()).isEqualTo(0);
        assertThat(leAudioRoute.getVolumeState().getCurrentVolume()).isEqualTo(75);
        assertThat(leAudioRoute.getVolumeState().useVolumeControlProfile()).isTrue();
    }

    @Test
    public void createAudioRoutes_usesCarAudioVolume_forLeAudioNonVcpDevice() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo leAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ false);
        // Multicast LE Device is NOT the unicast fallback and VCP NOT supported => Use Car Audio.
        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_3,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_3,
                /* device= */ mReceivingBroadcastBluetoothDevice3,
                /* isConnectedA2dp= */ false,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig, leAudioZoneConfig),
                /* cachedDevices= */ List.of(leAudioBluetoothDevice)
        );
        setupLeBroadcast(BT_LE_BROADCAST_ADDRESS);
        setupBroadcastReceivingDevice(mReceivingBroadcastBluetoothDevice3);
        // No fallback match for Device, VCP NOT supported.
        when(leAudioBluetoothDevice.getGroupId()).thenReturn(30);
        when(mLeAudioProfile.getBroadcastToUnicastFallbackGroup()).thenReturn(10);
        when(mVolumeControlProfile.getConnectionStatus(mReceivingBroadcastBluetoothDevice3))
                .thenReturn(BluetoothProfile.STATE_DISCONNECTED);
        when(mCarAudioManager.getVolumeGroupIdForUsage(TEST_ZONE_ID, USAGE)).thenReturn(1);
        when(mCarAudioManager.getGroupMaxVolume(1)).thenReturn(100);
        when(mCarAudioManager.getGroupMinVolume(1)).thenReturn(0);
        when(mCarAudioManager.getGroupVolume(1)).thenReturn(50);

        mAudioRoutesManager = createAudioRoutesManager();
        Map<String, AudioRouteItem> audioRouteItems = mAudioRoutesManager.getActiveRoutes();

        // Check Scenario (Non-fallback, Non-VCP)
        AudioRouteItem leAudioRoute = audioRouteItems.get(BT_LE_AUDIO_DEVICE_ADDRESS_3);
        assertThat(leAudioRoute.getVolumeState().getMaxVolume()).isEqualTo(100);
        assertThat(leAudioRoute.getVolumeState().getMinVolume()).isEqualTo(0);
        assertThat(leAudioRoute.getVolumeState().getCurrentVolume()).isEqualTo(50);
        assertThat(leAudioRoute.getVolumeState().useVolumeControlProfile()).isFalse();
    }

    @Test
    public void createAudioRoutes_copiesPreviousState() {
        // Set up initial cached routes with a specific state
        AudioRouteItem.State initialState = AudioRouteItem.State.UNICAST_READY;
        AudioDeviceAttributes audioDeviceAttributes = mock(AudioDeviceAttributes.class);
        AudioRouteItem initialAudioRoute = new AudioRouteItem.Builder(audioDeviceAttributes)
                .setState(initialState)
                .build();
        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.getActiveRoutes().put(AUDIO_DEVICE_ADDRESS, initialAudioRoute);

        // Trigger update
        Map<String, AudioRouteItem> audioRouteItems = mAudioRoutesManager.getActiveRoutes();

        // Verify that the state is copied
        AudioRouteItem deviceAudioRoute = audioRouteItems.get(AUDIO_DEVICE_ADDRESS);
        assertThat(deviceAudioRoute.getState()).isEqualTo(initialState);
    }

    @Test
    public void createAudioRoutes_choosesSelectedConfigIfDuplicatedAddress() {
        CarAudioZoneConfigInfo unselectedConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ false);
        CarAudioZoneConfigInfo selectedConfig = createZoneConfig(
                /* name= */ "another_config_name",
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);
        when(mCarAudioManager.getAudioZoneConfigInfos(TEST_ZONE_ID))
                .thenReturn(List.of(unselectedConfig, selectedConfig));
        mAudioRoutesManager = createAudioRoutesManager();

        Map<String, AudioRouteItem> audioRouteItems = mAudioRoutesManager.getActiveRoutes();

        // Verify that only one route exists (deduplicated by address) and it's the selected one
        assertThat(audioRouteItems).hasSize(1);
        AudioRouteItem deviceAudioRoute = audioRouteItems.get(AUDIO_DEVICE_ADDRESS);
        assertThat(deviceAudioRoute.getAudioZoneConfigState().isSelected()).isTrue();
    }

    @Test
    public void getDeviceName_returnsCorrectName() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo leBroadcastZoneConfig = createZoneConfig(
                /* name= */ LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_BROADCAST_ADDRESS,
                /* deviceName= */ BT_LE_BROADCAST_DEVICE_NAME,
                /* type= */ TYPE_BLE_BROADCAST,
                /* isActive= */ true,
                /* isSelected= */ false);
        when(mCarAudioManager.getAudioZoneConfigInfos(TEST_ZONE_ID))
                .thenReturn(List.of(deviceZoneConfig, leBroadcastZoneConfig));
        mAudioRoutesManager = createAudioRoutesManager();

        assertThat(mAudioRoutesManager.getDeviceName(AUDIO_DEVICE_ADDRESS)).isEqualTo(
                AUDIO_DEVICE_NAME);
        assertThat(mAudioRoutesManager.getDeviceName(BT_LE_BROADCAST_ADDRESS)).isEqualTo(
                "ble audio broadcast");
        assertThat(mAudioRoutesManager.getDeviceName("invalid_address")).isNull();
    }

    @Test
    public void getDeviceName_removesSpecialCharacters() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ "audio%device",
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ false);
        when(mCarAudioManager.getAudioZoneConfigInfos(TEST_ZONE_ID))
                .thenReturn(List.of(deviceZoneConfig));
        mAudioRoutesManager = createAudioRoutesManager();

        assertThat(mAudioRoutesManager.getDeviceName(AUDIO_DEVICE_ADDRESS)).isEqualTo(
                "audiodevice");
    }

    @Test
    public void isAudioRoutingEnabled_trueWhenFeatureEnabled() {
        when(mCarAudioManager.isAudioFeatureEnabled(AUDIO_FEATURE_DYNAMIC_ROUTING)).thenReturn(
                true);
        mAudioRoutesManager = createAudioRoutesManager();

        assertThat(mAudioRoutesManager.isAudioRoutingEnabled()).isTrue();
    }

    @Test
    public void isAudioRoutingEnabled_falseWhenFeatureDisabled() {
        when(mCarAudioManager.isAudioFeatureEnabled(AUDIO_FEATURE_DYNAMIC_ROUTING)).thenReturn(
                false);
        mAudioRoutesManager = createAudioRoutesManager();

        assertThat(mAudioRoutesManager.isAudioRoutingEnabled()).isFalse();
    }

    @Test
    public void leBroadcastMethods_returnCorrectly() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo leBroadcastZoneConfig = createZoneConfig(
                /* name= */ LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_BROADCAST_ADDRESS,
                /* deviceName= */ BT_LE_BROADCAST_DEVICE_NAME,
                /* type= */ TYPE_BLE_BROADCAST,
                /* isActive= */ true,
                /* isSelected= */ false);
        when(mCarAudioManager.getAudioZoneConfigInfos(TEST_ZONE_ID))
                .thenReturn(List.of(deviceZoneConfig, leBroadcastZoneConfig));
        mAudioRoutesManager = createAudioRoutesManager();

        assertThat(mAudioRoutesManager.isLeBroadcast(BT_LE_BROADCAST_ADDRESS)).isTrue();
        assertThat(mAudioRoutesManager.isLeBroadcast(AUDIO_DEVICE_ADDRESS)).isFalse();
    }

    @Test
    public void setUnicast_switchesAudioRoute() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo a2dpZoneConfig = createZoneConfig(
                /* name= */ A2DP_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* deviceName= */ BT_A2DP_DEVICE_NAME,
                /* type= */ TYPE_BLUETOOTH_A2DP,
                /* isActive= */ false,
                /* isSelected= */ false);
        // This one overlaps A2DP_AUDIO_ZONE_CONFIG_NAME
        CachedBluetoothDevice a2dpBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_A2DP_DEVICE_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* device= */ null,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */false,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ false);
        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ false);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig, a2dpZoneConfig),
                /* cachedDevices= */ List.of(a2dpBluetoothDevice, leAudioBluetoothDevice)
        );

        // Initial state.
        mAudioRoutesManager = createAudioRoutesManager();
        // State change notification 1.
        // AUDIO_DEVICE: UNICAST_ACTIVE
        // BT_A2DP_DEVICE: UNICAST_READY
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        // setUnicast: AUDIO_DEVICE_ADDRESS -> BT_A2DP_DEVICE_ADDRESS
        // State change notification 2.
        // AUDIO_DEVICE: UNICAST_ACTIVE
        // BT_A2DP_DEVICE: STARTING_UNICAST
        mAudioRoutesManager.setUnicast(BT_A2DP_DEVICE_ADDRESS);

        // Simulate audio zone config for BT_A2DP_DEVICE is activated.
        when(a2dpZoneConfig.isActive()).thenReturn(true);
        // This does not invoke the callback because the state is still STARTING_UNICAST until
        // the BT device is selected.
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        // Simulate audio zone config for BT_A2DP_DEVICE is selected.
        when(deviceZoneConfig.isSelected()).thenReturn(false);
        when(a2dpZoneConfig.isSelected()).thenReturn(true);
        // State change notification 3.
        // AUDIO_DEVICE: UNICAST_READY
        // BT_A2DP_DEVICE: UNICAST_ACTIVE
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        // Verify the callback were invoked three times for the state changes.
        verify(mListener, times(3)).onAudioRoutesUpdated(mAudioRoutesCaptor.capture());
        List<List<AudioRouteItem>> allCapturedRoutes = mAudioRoutesCaptor.getAllValues();
        verifyAudioRoutesState(allCapturedRoutes.get(0),
                Map.of(AUDIO_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_ACTIVE,
                        BT_A2DP_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_READY,
                        BT_LE_AUDIO_DEVICE_ADDRESS_1, AudioRouteItem.State.UNICAST_READY));
        verifyAudioRoutesState(allCapturedRoutes.get(1),
                Map.of(AUDIO_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_ACTIVE,
                        BT_A2DP_DEVICE_ADDRESS, AudioRouteItem.State.STARTING_UNICAST,
                        BT_LE_AUDIO_DEVICE_ADDRESS_1, AudioRouteItem.State.UNICAST_READY));
        verifyAudioRoutesState(allCapturedRoutes.get(2),
                Map.of(AUDIO_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_READY,
                        BT_A2DP_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_ACTIVE,
                        BT_LE_AUDIO_DEVICE_ADDRESS_1, AudioRouteItem.State.UNICAST_READY));
        verify(mCarAudioManager).switchAudioZoneToConfig(eq(a2dpZoneConfig), any(), any());
    }

    @Test
    public void setUnicast_switchesWhatCarAudioSelected_insteadOfPreviousOne_ifFailed() {
        setAudioSharing(false);
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ false);
        CarAudioZoneConfigInfo a2dpZoneConfig = createZoneConfig(
                /* name= */ A2DP_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* deviceName= */ BT_A2DP_DEVICE_NAME,
                /* type= */ TYPE_BLUETOOTH_A2DP,
                /* isActive= */ true,
                /* isSelected= */ true);
        // This one overlaps A2DP_AUDIO_ZONE_CONFIG_NAME
        CachedBluetoothDevice a2dpBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_A2DP_DEVICE_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* device= */ null,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */true,
                /* isActiveA2dp= */ true,
                /* isActiveLeAudio= */ true);
        CarAudioZoneConfigInfo leAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ false,
                /* isSelected= */ false);
        // This one overlaps LE_AUDIO_ZONE_CONFIG_NAME
        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ null,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ false);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig, a2dpZoneConfig, leAudioZoneConfig),
                /* cachedDevices= */ List.of(a2dpBluetoothDevice, leAudioBluetoothDevice)
        );

        // Initial state.
        mAudioRoutesManager = createAudioRoutesManager();
        // State change notification 1.
        // AUDIO_DEVICE: UNICAST_READY
        // BT_A2DP_DEVICE: UNICAST_ACTIVE
        // BT_LE_AUDIO_DEVICE: UNICAST_READY
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        // setUnicast: BT_A2DP_DEVICE -> BT_LE_AUDIO_DEVICE_ADDRESS_1
        // State change notification 2.
        // AUDIO_DEVICE: UNICAST_READY
        // BT_A2DP_DEVICE: UNICAST_ACTIVE
        // BT_LE_AUDIO_DEVICE: STARTING_UNICAST
        mAudioRoutesManager.setUnicast(BT_LE_AUDIO_DEVICE_ADDRESS_1);

        // cancelStartingUnicast (BT_LE_AUDIO_DEVICE_ADDRESS_1)
        // State change notification 3.
        // AUDIO_DEVICE: UNICAST_ACTIVE (Car Audio indicates this is the new selected audio route).
        // BT_A2DP_DEVICE: UNICAST_READY (Previous one but not selected)
        // BT_LE_AUDIO_DEVICE: UNICAST_READY
        when(deviceZoneConfig.isSelected()).thenReturn(true);
        when(a2dpZoneConfig.isSelected()).thenReturn(false);
        when(leAudioZoneConfig.isSelected()).thenReturn(false);
        mAudioRoutesManager.cancelStartingUnicast();

        assertShowingToast(mContext.getString(R.string.audio_route_preference_connecting_failed,
                BT_LE_AUDIO_DEVICE_NAME_1));
        // Verify the callback were invoked three times for the state changes.
        verify(mListener, times(3)).onAudioRoutesUpdated(mAudioRoutesCaptor.capture());
        List<List<AudioRouteItem>> allCapturedRoutes = mAudioRoutesCaptor.getAllValues();
        verifyAudioRoutesState(allCapturedRoutes.get(0),
                Map.of(AUDIO_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_READY,
                        BT_A2DP_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_ACTIVE,
                        BT_LE_AUDIO_DEVICE_ADDRESS_1, AudioRouteItem.State.UNICAST_READY));
        verifyAudioRoutesState(allCapturedRoutes.get(1),
                Map.of(AUDIO_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_READY,
                        BT_A2DP_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_ACTIVE,
                        BT_LE_AUDIO_DEVICE_ADDRESS_1, AudioRouteItem.State.STARTING_UNICAST));
        verifyAudioRoutesState(allCapturedRoutes.get(2),
                Map.of(AUDIO_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_ACTIVE,
                        BT_A2DP_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_READY,
                        BT_LE_AUDIO_DEVICE_ADDRESS_1, AudioRouteItem.State.UNICAST_READY));
    }

    @Test
    public void joinBroadcast_joinsBroadcast() {
        CarAudioZoneConfigInfo a2dpZoneConfig = createZoneConfig(
                /* name= */ A2DP_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* deviceName= */ BT_A2DP_DEVICE_NAME,
                /* type= */ TYPE_BLUETOOTH_A2DP,
                /* isActive= */ true,
                /* isSelected= */ false);
        CarAudioZoneConfigInfo leAudioZoneConfig1 = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ true);
        CachedBluetoothDevice a2dpBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_A2DP_DEVICE_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* device= */ null,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */false,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ false);
        CarAudioZoneConfigInfo leBroadcastZoneConfig = createZoneConfig(
                /* name= */ LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_BROADCAST_ADDRESS,
                /* deviceName= */ BT_LE_BROADCAST_DEVICE_NAME,
                /* type= */ TYPE_BLE_BROADCAST,
                /* isActive= */ true,
                /* isSelected= */ false);
        CachedBluetoothDevice leAudioBluetoothDevice1 = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ true,
                /* isActiveLeAudio= */ true);
        CachedBluetoothDevice leAudioBluetoothDevice2 = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_2,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_2,
                /* device= */ mReceivingBroadcastBluetoothDevice2,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ true,
                /* isActiveLeAudio= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */List.of(a2dpZoneConfig, leAudioZoneConfig1, leBroadcastZoneConfig),
                /* cachedDevices= */
                List.of(a2dpBluetoothDevice, leAudioBluetoothDevice1, leAudioBluetoothDevice2)
        );
        setupLeBroadcast(BT_LE_BROADCAST_ADDRESS);

        // Initial state.
        mAudioRoutesManager = createAudioRoutesManager();
        // State change notification 1.
        // BT_LE_AUDIO_DEVICE_1: UNICAST_ACTIVE
        // BT_LE_AUDIO_DEVICE_2: MULTICAST_READY_UNICAST_READY
        // BT_LE_BROADCAST: BROADCAST_READY
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        // joinBroadcast: BT_LE_AUDIO_DEVICE_2
        // State change notification 2.
        // BT_LE_AUDIO_DEVICE_1: UNICAST_ACTIVE
        // BT_LE_AUDIO_DEVICE_2: STARTING_BROADCAST
        // BT_LE_BROADCAST: BROADCAST_READY
        mAudioRoutesManager.joinBroadcast(BT_LE_AUDIO_DEVICE_ADDRESS_2);

        // Simulate audio zone config for BT_LE_BROADCAST is selected.
        when(leBroadcastZoneConfig.isActive()).thenReturn(true);
        when(leBroadcastZoneConfig.isSelected()).thenReturn(true);
        // State change notification 3.
        // BT_LE_AUDIO_DEVICE_1: JOINING_BROADCAST
        // BT_LE_AUDIO_DEVICE_2: JOINING_BROADCAST
        // BT_LE_BROADCAST: BROADCAST_ACTIVE
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        // Simulate BT_LE_AUDIO_DEVICE_1 joins the broadcast.
        setupBroadcastReceivingDevice(mReceivingBroadcastBluetoothDevice1);
        // State change notification 4.
        // BT_LE_AUDIO_DEVICE_1: MULTICAST_ACTIVE
        // BT_LE_AUDIO_DEVICE_2: JOINING_BROADCAST
        // BT_LE_BROADCAST: BROADCAST_ACTIVE
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        // Simulate BT_LE_AUDIO_DEVICE_2 joins the broadcast.
        setupBroadcastReceivingDevice(mReceivingBroadcastBluetoothDevice2);
        // State change notification 5.
        // BT_LE_AUDIO_DEVICE_1: MULTICAST_ACTIVE
        // BT_LE_AUDIO_DEVICE_2: MULTICAST_ACTIVE
        // BT_LE_BROADCAST: BROADCAST_ACTIVE
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        verify(mListener, times(5)).onAudioRoutesUpdated(mAudioRoutesCaptor.capture());
        List<List<AudioRouteItem>> allCapturedRoutes = mAudioRoutesCaptor.getAllValues();
        verifyAudioRoutesState(allCapturedRoutes.get(0),
                Map.of(BT_A2DP_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_READY,
                        BT_LE_AUDIO_DEVICE_ADDRESS_1, AudioRouteItem.State.UNICAST_ACTIVE,
                        BT_LE_AUDIO_DEVICE_ADDRESS_2,
                        AudioRouteItem.State.MULTICAST_READY_UNICAST_READY,
                        BT_LE_BROADCAST_ADDRESS, AudioRouteItem.State.BROADCAST_READY));
        verifyAudioRoutesState(allCapturedRoutes.get(1),
                Map.of(BT_A2DP_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_READY,
                        BT_LE_AUDIO_DEVICE_ADDRESS_1, AudioRouteItem.State.UNICAST_ACTIVE,
                        BT_LE_AUDIO_DEVICE_ADDRESS_2, AudioRouteItem.State.STARTING_BROADCAST,
                        BT_LE_BROADCAST_ADDRESS, AudioRouteItem.State.BROADCAST_READY));
        verifyAudioRoutesState(allCapturedRoutes.get(2),
                Map.of(BT_A2DP_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_READY,
                        BT_LE_AUDIO_DEVICE_ADDRESS_1, AudioRouteItem.State.JOINING_BROADCAST,
                        BT_LE_AUDIO_DEVICE_ADDRESS_2, AudioRouteItem.State.JOINING_BROADCAST,
                        BT_LE_BROADCAST_ADDRESS, AudioRouteItem.State.BROADCAST_ACTIVE));
        verifyAudioRoutesState(allCapturedRoutes.get(3),
                Map.of(BT_A2DP_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_READY,
                        BT_LE_AUDIO_DEVICE_ADDRESS_1, AudioRouteItem.State.MULTICAST_ACTIVE,
                        BT_LE_AUDIO_DEVICE_ADDRESS_2, AudioRouteItem.State.JOINING_BROADCAST,
                        BT_LE_BROADCAST_ADDRESS, AudioRouteItem.State.BROADCAST_ACTIVE));
        verifyAudioRoutesState(allCapturedRoutes.get(4),
                Map.of(BT_A2DP_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_READY,
                        BT_LE_AUDIO_DEVICE_ADDRESS_1, AudioRouteItem.State.MULTICAST_ACTIVE,
                        BT_LE_AUDIO_DEVICE_ADDRESS_2, AudioRouteItem.State.MULTICAST_ACTIVE,
                        BT_LE_BROADCAST_ADDRESS, AudioRouteItem.State.BROADCAST_ACTIVE));

        verify(mLocalBluetoothLeBroadcastAssistant).addSource(
                eq(mReceivingBroadcastBluetoothDevice1), any(), eq(true));
        verify(mLocalBluetoothLeBroadcastAssistant).addSource(
                eq(mReceivingBroadcastBluetoothDevice2), any(), eq(true));
        verify(mCarAudioManager).switchAudioZoneToConfig(eq(leBroadcastZoneConfig), any(), any());
    }

    @Test
    public void leaveBroadcast_leavesBroadcast() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ false);
        CarAudioZoneConfigInfo leAudioZoneConfig1 = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ false);
        CarAudioZoneConfigInfo leBroadcastZoneConfig = createZoneConfig(
                /* name= */ LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_BROADCAST_ADDRESS,
                /* deviceName= */ BT_LE_BROADCAST_DEVICE_NAME,
                /* type= */ TYPE_BLE_BROADCAST,
                /* isActive= */ true,
                /* isSelected= */ true);
        CachedBluetoothDevice leAudioBluetoothDevice1 = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ true,
                /* isActiveLeAudio= */ true);
        CachedBluetoothDevice leAudioBluetoothDevice2 = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_2,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_2,
                /* device= */ mReceivingBroadcastBluetoothDevice2,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ true,
                /* isActiveLeAudio= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */
                List.of(deviceZoneConfig, leAudioZoneConfig1, leBroadcastZoneConfig),
                /* cachedDevices= */ List.of(leAudioBluetoothDevice1, leAudioBluetoothDevice2)
        );
        setupLeBroadcast(BT_LE_BROADCAST_ADDRESS);
        setupBroadcastReceivingDevice(mReceivingBroadcastBluetoothDevice1);
        setupBroadcastReceivingDevice(mReceivingBroadcastBluetoothDevice2);

        // Initial state.
        mAudioRoutesManager = createAudioRoutesManager();
        // State change notification 1.
        // AUDIO_DEVICE: UNICAST_READY
        // BT_LE_AUDIO_DEVICE_1: MULTICAST_ACTIVE
        // BT_LE_AUDIO_DEVICE_2: MULTICAST_ACTIVE
        // BT_LE_BROADCAST: BROADCAST_ACTIVE
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        // leaveBroadcast: BT_LE_AUDIO_DEVICE_ADDRESS_1
        // State change notification 2.
        // AUDIO_DEVICE: UNICAST_READY
        // BT_LE_AUDIO_DEVICE_1: LEAVING_BROADCAST
        // BT_LE_AUDIO_DEVICE_2: MULTICAST_ACTIVE
        // BT_LE_BROADCAST: BROADCAST_ACTIVE
        mAudioRoutesManager.leaveBroadcast(BT_LE_AUDIO_DEVICE_ADDRESS_1);

        // Simulate BT_LE_AUDIO_DEVICE_1 leaves broadcast.
        clearBroadcastReceivingDevice(mReceivingBroadcastBluetoothDevice1);
        // State change notification 3.
        // AUDIO_DEVICE: UNICAST_READY
        // BT_LE_AUDIO_DEVICE_1: MULTICAST_READY_UNICAST_READY
        // BT_LE_AUDIO_DEVICE_2: MULTICAST_ACTIVE
        // BT_LE_BROADCAST: BROADCAST_ACTIVE
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        // leaveBroadcast: BT_LE_AUDIO_DEVICE_ADDRESS_2
        // State change notification 4.
        // AUDIO_DEVICE: UNICAST_READY
        // BT_LE_AUDIO_DEVICE_1: MULTICAST_READY_UNICAST_READY
        // BT_LE_AUDIO_DEVICE_2: LEAVING_BROADCAST
        // BT_LE_BROADCAST: BROADCAST_ACTIVE
        mAudioRoutesManager.leaveBroadcast(BT_LE_AUDIO_DEVICE_ADDRESS_2);

        // Simulate BT_LE_AUDIO_DEVICE_2 leaves broadcast.
        clearBroadcastReceivingDevice(mReceivingBroadcastBluetoothDevice2);
        // State change notification 5.
        // AUDIO_DEVICE: UNICAST_READY
        // BT_LE_AUDIO_DEVICE_1: MULTICAST_READY_UNICAST_READY
        // BT_LE_AUDIO_DEVICE_2: MULTICAST_READY_UNICAST_READY
        // BT_LE_BROADCAST: BROADCAST_ACTIVE
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        // Simulate BT_LE_BROADCAST closes broadcast.
        when(deviceZoneConfig.isSelected()).thenReturn(true);
        when(leBroadcastZoneConfig.isSelected()).thenReturn(false);
        // State change notification 6.
        // AUDIO_DEVICE: UNICAST_ACTIVE
        // BT_LE_AUDIO_DEVICE_1: UNICAST_READY
        // BT_LE_AUDIO_DEVICE_2: UNICAST_READY
        // BT_LE_BROADCAST: BROADCAST_READY
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        verify(mListener, times(6)).onAudioRoutesUpdated(mAudioRoutesCaptor.capture());
        List<List<AudioRouteItem>> allCapturedRoutes = mAudioRoutesCaptor.getAllValues();
        verifyAudioRoutesState(allCapturedRoutes.get(0),
                Map.of(AUDIO_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_READY,
                        BT_LE_AUDIO_DEVICE_ADDRESS_1, AudioRouteItem.State.MULTICAST_ACTIVE,
                        BT_LE_AUDIO_DEVICE_ADDRESS_2, AudioRouteItem.State.MULTICAST_ACTIVE,
                        BT_LE_BROADCAST_ADDRESS, AudioRouteItem.State.BROADCAST_ACTIVE));
        verifyAudioRoutesState(allCapturedRoutes.get(1),
                Map.of(AUDIO_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_READY,
                        BT_LE_AUDIO_DEVICE_ADDRESS_1, AudioRouteItem.State.LEAVING_BROADCAST,
                        BT_LE_AUDIO_DEVICE_ADDRESS_2, AudioRouteItem.State.MULTICAST_ACTIVE,
                        BT_LE_BROADCAST_ADDRESS, AudioRouteItem.State.BROADCAST_ACTIVE));
        verifyAudioRoutesState(allCapturedRoutes.get(2),
                Map.of(AUDIO_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_READY,
                        BT_LE_AUDIO_DEVICE_ADDRESS_1,
                        AudioRouteItem.State.MULTICAST_READY_UNICAST_READY,
                        BT_LE_AUDIO_DEVICE_ADDRESS_2, AudioRouteItem.State.MULTICAST_ACTIVE,
                        BT_LE_BROADCAST_ADDRESS, AudioRouteItem.State.BROADCAST_ACTIVE));
        verifyAudioRoutesState(allCapturedRoutes.get(3),
                Map.of(AUDIO_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_READY,
                        BT_LE_AUDIO_DEVICE_ADDRESS_1,
                        AudioRouteItem.State.MULTICAST_READY_UNICAST_READY,
                        BT_LE_AUDIO_DEVICE_ADDRESS_2, AudioRouteItem.State.LEAVING_BROADCAST,
                        BT_LE_BROADCAST_ADDRESS, AudioRouteItem.State.BROADCAST_ACTIVE));
        verifyAudioRoutesState(allCapturedRoutes.get(4),
                Map.of(AUDIO_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_READY,
                        BT_LE_AUDIO_DEVICE_ADDRESS_1,
                        AudioRouteItem.State.MULTICAST_READY_UNICAST_READY,
                        BT_LE_AUDIO_DEVICE_ADDRESS_2,
                        AudioRouteItem.State.MULTICAST_READY_UNICAST_READY,
                        BT_LE_BROADCAST_ADDRESS, AudioRouteItem.State.BROADCAST_ACTIVE));
        verifyAudioRoutesState(allCapturedRoutes.get(5),
                Map.of(AUDIO_DEVICE_ADDRESS, AudioRouteItem.State.UNICAST_ACTIVE,
                        BT_LE_AUDIO_DEVICE_ADDRESS_1, AudioRouteItem.State.UNICAST_READY,
                        BT_LE_AUDIO_DEVICE_ADDRESS_2, AudioRouteItem.State.UNICAST_READY,
                        BT_LE_BROADCAST_ADDRESS, AudioRouteItem.State.BROADCAST_READY));
    }

    @Test
    public void joinBroadcast_preventsDuplicateRequests() {
        CarAudioZoneConfigInfo leAudioZoneConfig1 = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo leBroadcastZoneConfig = createZoneConfig(
                /* name= */ LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_BROADCAST_ADDRESS,
                /* deviceName= */ BT_LE_BROADCAST_DEVICE_NAME,
                /* type= */ TYPE_BLE_BROADCAST,
                /* isActive= */ true,
                /* isSelected= */ false);
        CachedBluetoothDevice leAudioBluetoothDevice1 = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ true,
                /* isActiveLeAudio= */ true);
        setupMockAudioRoutes(
                List.of(leAudioZoneConfig1, leBroadcastZoneConfig),
                List.of(leAudioBluetoothDevice1)
        );
        setupLeBroadcast(BT_LE_BROADCAST_ADDRESS);

        // Initial state.
        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        // Simulate audio zone config for BT_LE_BROADCAST is selected.
        when(leBroadcastZoneConfig.isActive()).thenReturn(true);
        when(leBroadcastZoneConfig.isSelected()).thenReturn(true);

        // Transition to JOINING_BROADCAST.
        // This triggers the first addSource call.
        mAudioRoutesManager.joinBroadcast(BT_LE_AUDIO_DEVICE_ADDRESS_1);
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        // Simulate multiple updates while in JOINING_BROADCAST state.
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        verify(mLocalBluetoothLeBroadcastAssistant, times(1)).addSource(
                eq(mReceivingBroadcastBluetoothDevice1), any(), eq(true));
    }

    @Test
    public void leaveBroadcast_preventsDuplicateRequests() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ false);
        CarAudioZoneConfigInfo leAudioZoneConfig1 = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ false);
        CarAudioZoneConfigInfo leBroadcastZoneConfig = createZoneConfig(
                /* name= */ LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_BROADCAST_ADDRESS,
                /* deviceName= */ BT_LE_BROADCAST_DEVICE_NAME,
                /* type= */ TYPE_BLE_BROADCAST,
                /* isActive= */ true,
                /* isSelected= */ true);
        CachedBluetoothDevice leAudioBluetoothDevice1 = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ true,
                /* isActiveLeAudio= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */
                List.of(deviceZoneConfig, leAudioZoneConfig1, leBroadcastZoneConfig),
                /* cachedDevices= */ List.of(leAudioBluetoothDevice1)
        );
        setupLeBroadcast(BT_LE_BROADCAST_ADDRESS);
        setupBroadcastReceivingDevice(mReceivingBroadcastBluetoothDevice1);

        // Initial state.
        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        // Transition to LEAVING_BROADCAST.
        // This triggers the first removeSource call.
        mAudioRoutesManager.leaveBroadcast(BT_LE_AUDIO_DEVICE_ADDRESS_1);
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        // Simulate multiple updates while in LEAVING_BROADCAST state.
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        verify(mLocalBluetoothLeBroadcastAssistant, times(1)).removeSource(
                eq(mReceivingBroadcastBluetoothDevice1), anyInt());
    }

    @Test
    public void startBroadcast_rollbacksIfStartingBroadcastFailed() {
        setAudioSharing(true);
        // Setup initial state: Broadcast ready (inactive).
        CarAudioZoneConfigInfo leAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo leBroadcastZoneConfig = createZoneConfig(
                /* name= */ LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_BROADCAST_ADDRESS,
                /* deviceName= */ BT_LE_BROADCAST_DEVICE_NAME,
                /* type= */ TYPE_BLE_BROADCAST,
                /* isActive= */ false, // Broadcast hasn't started, so is not active.
                /* isSelected= */ false);

        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ false,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ true);

        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(leAudioZoneConfig, leBroadcastZoneConfig),
                /* cachedDevices= */ List.of(leAudioBluetoothDevice));
        setupLeBroadcast(BT_LE_BROADCAST_ADDRESS);
        when(mLocalBluetoothLeBroadcast.getAllBroadcastMetadata()).thenReturn(List.of());

        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        // 1. Act. Trigger Join Broadcast (Start Broadcast).
        mAudioRoutesManager.joinBroadcast(BT_LE_AUDIO_DEVICE_ADDRESS_1);

        // 2. Verify initial state: STARTING_BROADCAST
        assertThat(mAudioRoutesManager.getActiveRoutes().get(
                BT_LE_AUDIO_DEVICE_ADDRESS_1).getState()).isEqualTo(
                AudioRouteItem.State.STARTING_BROADCAST);

        // 3. Act. Simulate Broadcast Start Failure.
        ArgumentCaptor<BluetoothLeBroadcast.Callback> broadcastCallbackCaptor =
                ArgumentCaptor.forClass(BluetoothLeBroadcast.Callback.class);
        verify(mLocalBluetoothLeBroadcast).registerServiceCallBack(any(),
                broadcastCallbackCaptor.capture());
        BluetoothLeBroadcast.Callback broadcastCallback = broadcastCallbackCaptor.getValue();
        broadcastCallback.onBroadcastStartFailed(2);

        // 4. Verify fallback to UNICAST_ACTIVE.
        assertThat(mAudioRoutesManager.getActiveRoutes().get(
                BT_LE_AUDIO_DEVICE_ADDRESS_1).getState()).isEqualTo(
                AudioRouteItem.State.UNICAST_ACTIVE);
        assertShowingToast(mContext.getString(
                R.string.audio_route_preference_starting_broadcast_failed));

        // 5. Retry Join Broadcast.
        mAudioRoutesManager.joinBroadcast(BT_LE_AUDIO_DEVICE_ADDRESS_1);

        // 6. Verify startBroadcast() called again this time for retrying.
        verify(mLocalBluetoothLeBroadcast, times(2)).startBroadcast(any(), any());
    }

    @Test
    public void joinBroadcast_preventsStartBroadcastCalls() {
        setAudioSharing(true);
        CarAudioZoneConfigInfo leAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo leBroadcastZoneConfig = createZoneConfig(
                /* name= */ LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_BROADCAST_ADDRESS,
                /* deviceName= */ BT_LE_BROADCAST_DEVICE_NAME,
                /* type= */ TYPE_BLE_BROADCAST,
                /* isActive= */ false,
                /* isSelected= */ false);

        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ false,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ true);

        // Initial state: LE Audio device connected. Broadcast ready (not started).
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(leAudioZoneConfig, leBroadcastZoneConfig),
                /* cachedDevices= */ List.of(leAudioBluetoothDevice));
        setupLeBroadcast(BT_LE_BROADCAST_ADDRESS);
        when(mLocalBluetoothLeBroadcast.getAllBroadcastMetadata()).thenReturn(List.of());

        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        // Act 1: Trigger Join Broadcast (Start Broadcast).
        mAudioRoutesManager.joinBroadcast(BT_LE_AUDIO_DEVICE_ADDRESS_1);

        // Act 2: Simulate duplicate request (e.g. from UI or another event).
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        // Verify: startBroadcast() called only once.
        verify(mLocalBluetoothLeBroadcast, times(1)).startBroadcast(any(), any());
    }

    @Test
    public void joinBroadcast_reusesExistingBroadcast_whenBroadcastIsAlreadyActive() {
        setAudioSharing(true);
        CarAudioZoneConfigInfo leAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo leBroadcastZoneConfig = createZoneConfig(
                /* name= */ LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_BROADCAST_ADDRESS,
                /* deviceName= */ BT_LE_BROADCAST_DEVICE_NAME,
                /* type= */ TYPE_BLE_BROADCAST,
                /* isActive= */ true,
                /* isSelected= */ false);

        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ false,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ true);

        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(leAudioZoneConfig, leBroadcastZoneConfig),
                /* cachedDevices= */ List.of(leAudioBluetoothDevice));
        setupLeBroadcast(BT_LE_BROADCAST_ADDRESS);

        // Configure valid broadcast metadata with ID > 0 and non-empty subgroups
        when(mBluetoothLeBroadcastMetadata.getBroadcastId()).thenReturn(13327076);
        when(mBluetoothLeBroadcastMetadata.getSubgroups()).thenReturn(
                List.of(mBluetoothLeBroadcastSubgroup));
        when(mBluetoothLeBroadcastMetadata.getBroadcastName()).thenReturn("Sharing audio");

        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        // Act: Trigger Join Broadcast
        mAudioRoutesManager.joinBroadcast(BT_LE_AUDIO_DEVICE_ADDRESS_1);

        // Verify: startBroadcast() was NOT called because broadcast is already active in CarAudio
        verify(mLocalBluetoothLeBroadcast, never()).startBroadcast(any(), any());
        verify(mCarAudioManager, times(1)).switchAudioZoneToConfig(
                eq(leBroadcastZoneConfig), any(), any());
    }

    @Test
    public void joinBroadcast_stopsInactiveBroadcast_whenBroadcastInactive() {
        setAudioSharing(true);
        CarAudioZoneConfigInfo leAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo leBroadcastZoneConfig = createZoneConfig(
                /* name= */ LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_BROADCAST_ADDRESS,
                /* deviceName= */ BT_LE_BROADCAST_DEVICE_NAME,
                /* type= */ TYPE_BLE_BROADCAST,
                /* isActive= */ false,
                /* isSelected= */ false);

        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ false,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ true);

        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(leAudioZoneConfig, leBroadcastZoneConfig),
                /* cachedDevices= */ List.of(leAudioBluetoothDevice));
        setupLeBroadcast(BT_LE_BROADCAST_ADDRESS);

        // Configure valid inactive broadcast metadata
        when(mBluetoothLeBroadcastMetadata.getBroadcastId()).thenReturn(13327076);
        when(mBluetoothLeBroadcastMetadata.getSubgroups()).thenReturn(
                List.of(mBluetoothLeBroadcastSubgroup));
        when(mBluetoothLeBroadcastMetadata.getBroadcastName()).thenReturn("Sharing audio");

        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        ArgumentCaptor<BluetoothLeBroadcast.Callback> broadcastCallbackCaptor =
                ArgumentCaptor.forClass(BluetoothLeBroadcast.Callback.class);
        verify(mLocalBluetoothLeBroadcast).registerServiceCallBack(any(),
                broadcastCallbackCaptor.capture());
        BluetoothLeBroadcast.Callback broadcastCallback = broadcastCallbackCaptor.getValue();

        // Act: Trigger Join Broadcast
        mAudioRoutesManager.joinBroadcast(BT_LE_AUDIO_DEVICE_ADDRESS_1);

        // Verify: stopLatestBroadcast() IS called to tear down the inactive broadcast first
        verify(mLocalBluetoothLeBroadcast, times(1)).stopLatestBroadcast();
        verify(mLocalBluetoothLeBroadcast, never()).startBroadcast(any(), any());

        // Simulate broadcast stopped in Bluetooth stack
        when(mLocalBluetoothLeBroadcast.getAllBroadcastMetadata()).thenReturn(List.of());
        broadcastCallback.onBroadcastStopped(/* reason= */ 0, /* broadcastId= */ 13327076);

        // Verify: startBroadcast() IS now called cleanly after inactive broadcast is destroyed
        verify(mLocalBluetoothLeBroadcast, times(1)).startBroadcast(any(), any());
    }

    @Test
    public void joinBroadcast_preventsDuplicateRequestRouteSwitchInternalCalls() {
        setAudioSharing(true);
        CarAudioZoneConfigInfo leAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo leBroadcastZoneConfig = createZoneConfig(
                /* name= */ LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_BROADCAST_ADDRESS,
                /* deviceName= */ BT_LE_BROADCAST_DEVICE_NAME,
                /* type= */ TYPE_BLE_BROADCAST,
                /* isActive= */ true,
                /* isSelected= */ false);

        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ false,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ true);

        // Initial state: LE Audio device connected.
        // Mock that broadcast IS started (Step 1 complete), but route not switched yet.
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(leAudioZoneConfig, leBroadcastZoneConfig),
                /* cachedDevices= */ List.of(leAudioBluetoothDevice));
        setupLeBroadcast(BT_LE_BROADCAST_ADDRESS);

        // Mock isBroadcastReady = true (Step 1 skipped).
        when(mLocalBluetoothLeBroadcast.getAllBroadcastMetadata()).thenReturn(
                List.of(mBluetoothLeBroadcastMetadata));
        when(mBluetoothLeBroadcastMetadata.getSourceDevice()).thenReturn(mBroadcastBluetoothDevice);
        // Mock isBroadcasting = false (Step 3 skipped, we stay in STARTING_BROADCAST).
        when(mLocalBluetoothLeBroadcastAssistant.getAllSources(any())).thenReturn(List.of());

        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        // Act 1: Trigger Join Broadcast (skips Step 1, goes to Step 2).
        mAudioRoutesManager.joinBroadcast(BT_LE_AUDIO_DEVICE_ADDRESS_1);
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        // Act 2: Simulate subsequent update.
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        // Verify: requestRouteSwitchInternal called only once.
        verify(mCarAudioManager, times(1)).switchAudioZoneToConfig(eq(leBroadcastZoneConfig), any(),
                any());
    }

    @Test
    public void joinBroadcast_rollbacksIfSourceAddFailed() {
        CarAudioZoneConfigInfo leBroadcastZoneConfig = createZoneConfig(
                /* name= */ LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_BROADCAST_ADDRESS,
                /* deviceName= */ BT_LE_BROADCAST_DEVICE_NAME,
                /* type= */ TYPE_BLE_BROADCAST,
                /* isActive= */ true,
                /* isSelected= */ false); // Initially false (Broadcast stopped)
        CarAudioZoneConfigInfo leAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ true); // Initially true (Unicast Active)

        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ true,
                /* isActiveLeAudio= */ true);

        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(leAudioZoneConfig, leBroadcastZoneConfig),
                /* cachedDevices= */ List.of(leAudioBluetoothDevice));
        setupLeBroadcast(BT_LE_BROADCAST_ADDRESS);

        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        // Capture callback.
        ArgumentCaptor<BluetoothLeBroadcastAssistant.Callback> callbackCaptor =
                ArgumentCaptor.forClass(BluetoothLeBroadcastAssistant.Callback.class);
        verify(mLocalBluetoothLeBroadcastAssistant).registerServiceCallBack(any(),
                callbackCaptor.capture());
        BluetoothLeBroadcastAssistant.Callback callback = callbackCaptor.getValue();

        when(leBroadcastZoneConfig.isSelected()).thenReturn(true);
        when(leAudioZoneConfig.isSelected()).thenReturn(false);

        // 1. Trigger Join Broadcast.
        mAudioRoutesManager.joinBroadcast(BT_LE_AUDIO_DEVICE_ADDRESS_1);

        // 2. Verify state is JOINING_BROADCAST
        assertThat(mAudioRoutesManager.getActiveRoutes().get(
                BT_LE_AUDIO_DEVICE_ADDRESS_1).getState()).isEqualTo(
                AudioRouteItem.State.JOINING_BROADCAST);

        // 3. Simulate Callback Failure.
        callback.onSourceAddFailed(mReceivingBroadcastBluetoothDevice1,
                mBluetoothLeBroadcastMetadata, 1);

        // 4. Verify Toast.
        assertShowingToast(
                mContext.getString(R.string.audio_route_preference_joining_broadcast_failed,
                        BT_LE_AUDIO_DEVICE_NAME_1));

        // 5. Verify state is reset.
        assertThat(mAudioRoutesManager.getActiveRoutes().get(
                BT_LE_AUDIO_DEVICE_ADDRESS_1).getState()).isEqualTo(
                AudioRouteItem.State.UNICAST_READY);
    }

    @Test
    public void leaveBroadcast_rollbacksIfSourceRemoveFailed() {
        CarAudioZoneConfigInfo leBroadcastZoneConfig = createZoneConfig(
                /* name= */ LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_BROADCAST_ADDRESS,
                /* deviceName= */ BT_LE_BROADCAST_DEVICE_NAME,
                /* type= */ TYPE_BLE_BROADCAST,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo leAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ false);

        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ true,
                /* isActiveLeAudio= */ true);

        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(leAudioZoneConfig, leBroadcastZoneConfig),
                /* cachedDevices= */ List.of(leAudioBluetoothDevice));
        setupLeBroadcast(BT_LE_BROADCAST_ADDRESS);
        setupBroadcastReceivingDevice(mReceivingBroadcastBluetoothDevice1);

        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        // Capture callback.
        ArgumentCaptor<BluetoothLeBroadcastAssistant.Callback> callbackCaptor =
                ArgumentCaptor.forClass(BluetoothLeBroadcastAssistant.Callback.class);
        verify(mLocalBluetoothLeBroadcastAssistant).registerServiceCallBack(any(),
                callbackCaptor.capture());
        BluetoothLeBroadcastAssistant.Callback callback = callbackCaptor.getValue();

        // 1. Trigger Leave Broadcast.
        mAudioRoutesManager.leaveBroadcast(BT_LE_AUDIO_DEVICE_ADDRESS_1);

        // 2. Verify state is reset (Back to MULTICAST_ACTIVE).
        assertThat(mAudioRoutesManager.getActiveRoutes().get(
                BT_LE_AUDIO_DEVICE_ADDRESS_1).getState()).isEqualTo(
                AudioRouteItem.State.LEAVING_BROADCAST);

        // 3. Simulate Callback Failure.
        callback.onSourceRemoveFailed(mReceivingBroadcastBluetoothDevice1, 1, 1);

        // 4. Verify Toast.
        assertShowingToast(
                mContext.getString(R.string.audio_route_preference_leaving_broadcast_failed,
                        BT_LE_AUDIO_DEVICE_NAME_1));

        // 5. Verify state is reset (Back to MULTICAST_ACTIVE).
        assertThat(mAudioRoutesManager.getActiveRoutes().get(
                BT_LE_AUDIO_DEVICE_ADDRESS_1).getState()).isEqualTo(
                AudioRouteItem.State.MULTICAST_ACTIVE);
    }

    @Test
    public void setVolume_usesVolumeControlProfile_withScaledValue() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig),
                /* cachedDevices= */ List.of()
        );
        mAudioRoutesManager = createAudioRoutesManager();
        AudioRouteItem item = mAudioRoutesManager.getActiveRoutes().get(AUDIO_DEVICE_ADDRESS);
        AudioRouteItem.VolumeState volumeState = mock(AudioRouteItem.VolumeState.class);
        when(volumeState.useVolumeControlProfile()).thenReturn(true);
        BluetoothDevice bluetoothDevice = mock(BluetoothDevice.class);
        CachedBluetoothDevice cachedBluetoothDevice = mock(CachedBluetoothDevice.class);
        when(cachedBluetoothDevice.getDevice()).thenReturn(bluetoothDevice);
        item = new AudioRouteItem.Builder(mAudioDeviceAttributes)
                .setName(item.getName())
                .setState(item.getState())
                .setVolumeState(volumeState)
                .setBluetoothDevice(cachedBluetoothDevice)
                .setAudioZoneConfigState(item.getAudioZoneConfigState())
                .setBluetoothDeviceState(item.getBluetoothDeviceState())
                .setGlobalState(item.getGlobalState())
                .build();
        mAudioRoutesManager.getActiveRoutes().put(AUDIO_DEVICE_ADDRESS, item);
        when(mCarAudioManager.getVolumeGroupIdForUsage(TEST_ZONE_ID, USAGE)).thenReturn(1);
        when(mCarAudioManager.getGroupMaxVolume(1)).thenReturn(100);
        when(mCarAudioManager.getGroupMinVolume(1)).thenReturn(0);

        mAudioRoutesManager.setVolume(AUDIO_DEVICE_ADDRESS, 50);

        verify(mVolumeControlProfile).setDeviceVolume(eq(bluetoothDevice), eq(128), eq(true));
    }

    @Test
    public void setVolume_usesCarAudioManager() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig),
                /* cachedDevices= */ List.of()
        );
        when(mCarAudioManager.getVolumeGroupIdForUsage(TEST_ZONE_ID, USAGE)).thenReturn(1);
        mAudioRoutesManager = createAudioRoutesManager();
        AudioRouteItem item = mAudioRoutesManager.getActiveRoutes().get(AUDIO_DEVICE_ADDRESS);
        AudioRouteItem.VolumeState volumeState = mock(AudioRouteItem.VolumeState.class);
        when(volumeState.useVolumeControlProfile()).thenReturn(false);
        item = new AudioRouteItem.Builder(mAudioDeviceAttributes)
                .setName(item.getName())
                .setState(item.getState())
                .setVolumeState(volumeState)
                .setBluetoothDevice(item.getBluetoothDevice())
                .setAudioZoneConfigState(item.getAudioZoneConfigState())
                .setBluetoothDeviceState(item.getBluetoothDeviceState())
                .setGlobalState(item.getGlobalState())
                .build();
        mAudioRoutesManager.getActiveRoutes().put(AUDIO_DEVICE_ADDRESS, item);

        mAudioRoutesManager.setVolume(AUDIO_DEVICE_ADDRESS, 50);

        verify(mCarAudioManager).setGroupVolume(eq(TEST_ZONE_ID), eq(1), eq(50), anyInt());
    }

    @Test
    public void onDeviceVolumeChanged_updatesCacheAndNotifies() {
        CarAudioZoneConfigInfo leAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ false);
        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ false,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(leAudioZoneConfig),
                /* cachedDevices= */ List.of(leAudioBluetoothDevice)
        );
        setupLeBroadcast(BT_LE_BROADCAST_ADDRESS);
        setupBroadcastReceivingDevice(mReceivingBroadcastBluetoothDevice1);
        when(mReceivingBroadcastBluetoothDevice1.getAddress()).thenReturn(
                BT_LE_AUDIO_DEVICE_ADDRESS_1);
        setupVolumeControlConnectionStatus(mReceivingBroadcastBluetoothDevice1,
                BluetoothProfile.STATE_CONNECTED);
        when(leAudioBluetoothDevice.getGroupId()).thenReturn(10);
        when(mLeAudioProfile.getBroadcastToUnicastFallbackGroup()).thenReturn(20);
        when(mCarAudioManager.getVolumeGroupIdForUsage(TEST_ZONE_ID, USAGE)).thenReturn(1);
        when(mCarAudioManager.getGroupMaxVolume(1)).thenReturn(100);
        when(mCarAudioManager.getGroupMinVolume(1)).thenReturn(0);
        // Initial volume
        when(mCarAudioManager.getGroupVolume(1)).thenReturn(50);
        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);
        // Capture the callback
        verify(mVolumeControlProfile).registerCallback(any(),
                mVolumeControlCallbackCaptor.capture());
        BluetoothVolumeControl.Callback callback = mVolumeControlCallbackCaptor.getValue();

        // Trigger volume change
        // Volume 200 (scaled from 0-255) to 0-100 -> ~78
        // Scale logic: (200 - 0) * (100 - 0) / (255 - 0) + 0 = 78.43 -> 78
        callback.onDeviceVolumeChanged(mReceivingBroadcastBluetoothDevice1, 200);

        verify(mListener, times(2)).onAudioRoutesUpdated(mAudioRoutesCaptor.capture());
        List<AudioRouteItem> routes = mAudioRoutesCaptor.getValue();
        AudioRouteItem item = routes.stream().filter(
                i -> i.getAddress().equals(BT_LE_AUDIO_DEVICE_ADDRESS_1)).findFirst().get();
        // The volume state in the item should be the SCALED volume.
        assertThat(item.getVolumeState().getMaxVolume()).isEqualTo(100);
        assertThat(item.getVolumeState().getMinVolume()).isEqualTo(0);
        assertThat(item.getVolumeState().getCurrentVolume()).isEqualTo(78);
    }

    @Test
    public void onGroupVolumeChanged_updatesCacheAndNotifies() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig),
                /* cachedDevices= */ List.of()
        );
        when(mCarAudioManager.getVolumeGroupIdForUsage(TEST_ZONE_ID, USAGE)).thenReturn(1);
        when(mCarAudioManager.getGroupMaxVolume(1)).thenReturn(100);
        when(mCarAudioManager.getGroupMinVolume(1)).thenReturn(0);
        when(mCarAudioManager.getGroupVolume(1)).thenReturn(50);
        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);
        // Capture the callback
        verify(mCarAudioManager).registerCarVolumeCallback(mCarVolumeCallbackCaptor.capture());
        CarAudioManager.CarVolumeCallback callback = mCarVolumeCallbackCaptor.getValue();

        // Trigger volume change
        when(mCarAudioManager.getGroupVolume(1)).thenReturn(60);
        callback.onGroupVolumeChanged(TEST_ZONE_ID, 1, 0);

        verify(mListener, times(2)).onAudioRoutesUpdated(mAudioRoutesCaptor.capture());
        List<AudioRouteItem> routes = mAudioRoutesCaptor.getValue();
        AudioRouteItem item = routes.stream().filter(
                i -> i.getAddress().equals(AUDIO_DEVICE_ADDRESS)).findFirst().get();
        assertThat(item.getVolumeState().getMaxVolume()).isEqualTo(100);
        assertThat(item.getVolumeState().getMinVolume()).isEqualTo(0);
        assertThat(item.getVolumeState().getCurrentVolume()).isEqualTo(60);
    }

    @Test
    public void testCreatedStateTransitions_toUnicastReady() {
        CarAudioZoneConfigInfo a2dpZoneConfig = createZoneConfig(
                /* name= */ A2DP_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* deviceName= */ BT_A2DP_DEVICE_NAME,
                /* type= */ TYPE_BLUETOOTH_A2DP,
                /* isActive= */ false,
                /* isSelected= */ false);
        CachedBluetoothDevice a2dpBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_A2DP_DEVICE_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* device= */ null,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */ false,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ false);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(a2dpZoneConfig),
                /* cachedDevices= */ List.of(a2dpBluetoothDevice)
        );
        mAudioRoutesManager = createAudioRoutesManager();

        Map<String, AudioRouteItem> audioRouteItems = mAudioRoutesManager.getActiveRoutes();

        assertThat(audioRouteItems.get(BT_A2DP_DEVICE_ADDRESS).getState()).isEqualTo(
                AudioRouteItem.State.UNICAST_READY);
    }

    @Test
    public void testCreatedStateTransitions_toBroadcastReady() {
        CarAudioZoneConfigInfo leBroadcastZoneConfig = createZoneConfig(
                /* name= */ LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_BROADCAST_ADDRESS,
                /* deviceName= */ BT_LE_BROADCAST_DEVICE_NAME,
                /* type= */ TYPE_BLE_BROADCAST,
                /* isActive= */ true,
                /* isSelected= */ false);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(leBroadcastZoneConfig),
                /* cachedDevices= */ List.of());
        mAudioRoutesManager = createAudioRoutesManager();

        Map<String, AudioRouteItem> audioRouteItems = mAudioRoutesManager.getActiveRoutes();

        assertThat(audioRouteItems.get(BT_LE_BROADCAST_ADDRESS).getState()).isEqualTo(
                AudioRouteItem.State.BROADCAST_READY);
    }

    @Test
    public void testCreatedStateTransitions_toBroadcastActive() {
        CarAudioZoneConfigInfo leBroadcastZoneConfig = createZoneConfig(
                /* name= */ LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_BROADCAST_ADDRESS,
                /* deviceName= */ BT_LE_BROADCAST_DEVICE_NAME,
                /* type= */ TYPE_BLE_BROADCAST,
                /* isActive= */ true,
                /* isSelected= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(leBroadcastZoneConfig),
                /* cachedDevices= */ List.of());
        mAudioRoutesManager = createAudioRoutesManager();

        Map<String, AudioRouteItem> audioRouteItems = mAudioRoutesManager.getActiveRoutes();

        assertThat(audioRouteItems.get(BT_LE_BROADCAST_ADDRESS).getState()).isEqualTo(
                AudioRouteItem.State.BROADCAST_ACTIVE);
    }

    @Test
    public void testCreatedStateTransitions_toMulticastActive() {
        CarAudioZoneConfigInfo leAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ false);
        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ false,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(leAudioZoneConfig),
                /* cachedDevices= */ List.of(leAudioBluetoothDevice));
        setupLeBroadcast(BT_LE_BROADCAST_ADDRESS);
        setupBroadcastReceivingDevice(mReceivingBroadcastBluetoothDevice1);
        mAudioRoutesManager = createAudioRoutesManager();

        Map<String, AudioRouteItem> audioRouteItems = mAudioRoutesManager.getActiveRoutes();

        assertThat(audioRouteItems.get(BT_LE_AUDIO_DEVICE_ADDRESS_1).getState()).isEqualTo(
                AudioRouteItem.State.MULTICAST_ACTIVE);
    }

    @Test
    public void testCreatedStateTransitions_toUnicastActive() {
        CarAudioZoneConfigInfo a2dpZoneConfig = createZoneConfig(
                /* name= */ A2DP_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* deviceName= */ BT_A2DP_DEVICE_NAME,
                /* type= */ TYPE_BLUETOOTH_A2DP,
                /* isActive= */ true,
                /* isSelected= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(a2dpZoneConfig),
                /* cachedDevices= */ List.of());
        mAudioRoutesManager = createAudioRoutesManager();

        Map<String, AudioRouteItem> audioRouteItems = mAudioRoutesManager.getActiveRoutes();

        assertThat(audioRouteItems.get(BT_A2DP_DEVICE_ADDRESS).getState()).isEqualTo(
                AudioRouteItem.State.UNICAST_ACTIVE);
    }

    @Test
    public void testCreatedStateTransitions_toMulticastReadyUnicastActive() {
        CarAudioZoneConfigInfo leAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo leBroadcastZoneConfig = createZoneConfig(
                /* name= */ LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_BROADCAST_ADDRESS,
                /* deviceName= */ BT_LE_BROADCAST_DEVICE_NAME,
                /* type= */ TYPE_BLE_BROADCAST,
                /* isActive= */ true,
                /* isSelected= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(leAudioZoneConfig, leBroadcastZoneConfig),
                /* cachedDevices= */ List.of());
        mAudioRoutesManager = createAudioRoutesManager();

        Map<String, AudioRouteItem> audioRouteItems = mAudioRoutesManager.getActiveRoutes();

        assertThat(audioRouteItems.get(BT_LE_AUDIO_DEVICE_ADDRESS_1).getState()).isEqualTo(
                AudioRouteItem.State.MULTICAST_READY_UNICAST_ACTIVE);
    }

    @Test
    public void testStateTransitions_toMulticastReadyUnicastReady_whenAlreadyBroadcasting() {
        setAudioSharing(true);
        CarAudioZoneConfigInfo leAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ false,
                /* isSelected= */ false);
        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ false,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ true);
        CarAudioZoneConfigInfo selectedLeAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_2,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_2,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ true);
        CachedBluetoothDevice selectedLeAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_2,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_2,
                /* device= */ mReceivingBroadcastBluetoothDevice2,
                /* isConnectedA2dp= */ false,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(leAudioZoneConfig, selectedLeAudioZoneConfig),
                /* cachedDevices= */
                List.of(leAudioBluetoothDevice, selectedLeAudioBluetoothDevice));
        setupLeBroadcast(BT_LE_BROADCAST_ADDRESS);
        clearBroadcastReceivingDevice(mReceivingBroadcastBluetoothDevice1);
        setupBroadcastReceivingDevice(mReceivingBroadcastBluetoothDevice2);

        mAudioRoutesManager = createAudioRoutesManager();

        Map<String, AudioRouteItem> audioRouteItems = mAudioRoutesManager.getActiveRoutes();

        assertThat(audioRouteItems.get(BT_LE_AUDIO_DEVICE_ADDRESS_1).getState()).isEqualTo(
                AudioRouteItem.State.MULTICAST_READY_UNICAST_READY);
        assertThat(audioRouteItems.get(BT_LE_AUDIO_DEVICE_ADDRESS_2).getState()).isEqualTo(
                AudioRouteItem.State.MULTICAST_ACTIVE);
    }

    @Test
    public void testStateTransitions_toMulticastReadyUnicastReady_whenAnyUnicastFound() {
        setAudioSharing(true);
        CarAudioZoneConfigInfo leAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ false,
                /* isSelected= */ false);
        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ false,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ true);
        CarAudioZoneConfigInfo selectedLeAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_2,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_2,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ true);
        CachedBluetoothDevice selectedLeAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_2,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_2,
                /* device= */ mReceivingBroadcastBluetoothDevice2,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ true,
                /* isActiveLeAudio= */ true);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(leAudioZoneConfig, selectedLeAudioZoneConfig),
                /* cachedDevices= */
                List.of(leAudioBluetoothDevice, selectedLeAudioBluetoothDevice));

        mAudioRoutesManager = createAudioRoutesManager();

        Map<String, AudioRouteItem> audioRouteItems = mAudioRoutesManager.getActiveRoutes();

        assertThat(audioRouteItems.get(BT_LE_AUDIO_DEVICE_ADDRESS_1).getState()).isEqualTo(
                AudioRouteItem.State.MULTICAST_READY_UNICAST_READY);
        assertThat(audioRouteItems.get(BT_LE_AUDIO_DEVICE_ADDRESS_2).getState()).isEqualTo(
                AudioRouteItem.State.UNICAST_ACTIVE);
    }

    @Test
    public void bluetoothCallback_onDeviceAdded_updatesAudioRoutes() {
        CachedBluetoothDevice device = createCachedBluetoothDevice(
                "device", "address", null, true, false, true, false);
        setupMockAudioRoutes(List.of(), List.of());
        mAudioRoutesManager = createAudioRoutesManager();
        verify(mBluetoothEventManager).registerCallback(mBluetoothCallbackCaptor.capture());
        BluetoothCallback callback = mBluetoothCallbackCaptor.getValue();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        when(mCachedBluetoothDeviceManager.getCachedDevicesCopy()).thenReturn(List.of(device));
        callback.onDeviceAdded(device);

        verify(mListener, times(2)).onAudioRoutesUpdated(any());
    }

    @Test
    public void bluetoothCallback_onDeviceDeleted_updatesAudioRoutes() {
        CachedBluetoothDevice device = createCachedBluetoothDevice(
                "device", "address", null, true, false, true, false);
        setupMockAudioRoutes(List.of(), List.of(device));
        mAudioRoutesManager = createAudioRoutesManager();
        verify(mBluetoothEventManager).registerCallback(mBluetoothCallbackCaptor.capture());
        BluetoothCallback callback = mBluetoothCallbackCaptor.getValue();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        when(mCachedBluetoothDeviceManager.getCachedDevicesCopy()).thenReturn(List.of());
        callback.onDeviceDeleted(device);

        verify(mListener, times(2)).onAudioRoutesUpdated(any());
    }

    @Test
    public void bluetoothCallback_onConnectionStateChanged_updatesAudioRoutes() {
        CachedBluetoothDevice device = createCachedBluetoothDevice(
                "device", "address", null, true, false, true, false);
        setupMockAudioRoutes(List.of(), List.of(device));
        mAudioRoutesManager = createAudioRoutesManager();
        verify(mBluetoothEventManager).registerCallback(mBluetoothCallbackCaptor.capture());
        BluetoothCallback callback = mBluetoothCallbackCaptor.getValue();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        when(device.isConnectedA2dpDevice()).thenReturn(false);
        callback.onConnectionStateChanged(device, BluetoothProfile.STATE_DISCONNECTED);

        verify(mListener, times(2)).onAudioRoutesUpdated(any());
    }

    @Test
    public void bluetoothCallback_onProfileConnectionStateChanged_updatesAudioRoutes() {
        CachedBluetoothDevice device = createCachedBluetoothDevice(
                "device", "address", null, true, false, true, false);
        setupMockAudioRoutes(List.of(), List.of(device));
        mAudioRoutesManager = createAudioRoutesManager();
        verify(mBluetoothEventManager).registerCallback(mBluetoothCallbackCaptor.capture());
        BluetoothCallback callback = mBluetoothCallbackCaptor.getValue();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        when(device.isConnectedA2dpDevice()).thenReturn(false);
        callback.onProfileConnectionStateChanged(device, BluetoothProfile.STATE_DISCONNECTED,
                BluetoothProfile.A2DP);

        verify(mListener, times(2)).onAudioRoutesUpdated(any());
    }

    private void setupMockAudioRoutes(List<CarAudioZoneConfigInfo> zoneInfos,
            List<CachedBluetoothDevice> cachedDevices) {
        when(mCarAudioManager.getAudioZoneConfigInfos(TEST_ZONE_ID))
                .thenReturn(zoneInfos);
        when(mCachedBluetoothDeviceManager.getCachedDevicesCopy())
                .thenReturn(cachedDevices);
    }

    private void setupLeBroadcast(String leBroadcastAddress) {
        // LE Broadcast profile
        when(mLocalBluetoothLeBroadcast.getAllBroadcastMetadata()).thenReturn(
                List.of(mBluetoothLeBroadcastMetadata));
        when(mBluetoothLeBroadcastMetadata.getBroadcastId()).thenReturn(1);
        when(mBluetoothLeBroadcastMetadata.getSubgroups()).thenReturn(
                List.of(mBluetoothLeBroadcastSubgroup));
        when(mBluetoothLeBroadcastMetadata.getSourceDevice()).thenReturn(mBroadcastBluetoothDevice);
        when(mBroadcastBluetoothDevice.getAddress()).thenReturn(leBroadcastAddress);
        when(mLocalBluetoothLeBroadcastAssistant.getAllSources(any())).thenReturn(List.of());
    }

    private void setupBroadcastReceivingDevice(BluetoothDevice leDevice) {
        when(mLocalBluetoothLeBroadcastAssistant.getAllSources(leDevice)).thenReturn(
                List.of(mBluetoothLeBroadcastReceiveState));
        when(mBluetoothLeBroadcastReceiveState.getSourceDevice()).thenReturn(
                mBroadcastBluetoothDevice);
        when(mBluetoothLeBroadcastReceiveState.getBroadcastId()).thenReturn(1);
    }

    private void clearBroadcastReceivingDevice(BluetoothDevice leDevice) {
        when(mLocalBluetoothLeBroadcastAssistant.getAllSources(leDevice)).thenReturn(List.of());
    }

    private void setupVolumeControlConnectionStatus(BluetoothDevice device, int connectionStatus) {
        when(mVolumeControlProfile.getConnectionStatus(device)).thenReturn(connectionStatus);
    }

    private void verifyAudioRoutesState(List<AudioRouteItem> routes,
            Map<String, AudioRouteItem.State> expectedStates) {
        for (Map.Entry<String, AudioRouteItem.State> entry : expectedStates.entrySet()) {
            assertAudioRouteState(routes, entry.getKey(), entry.getValue());
        }
    }

    private void assertAudioRouteState(List<AudioRouteItem> routes, String address,
            AudioRouteItem.State expectedState) {
        if (routes == null) {
            return;
        }
        AudioRouteItem route = routes.stream()
                .filter(item -> item.getAddress().equals(address))
                .findFirst()
                .orElseThrow(
                        () -> new AssertionError("AudioRoute not found for address: " + address));
        assertThat(route.getState()).isEqualTo(expectedState);
    }

    private void initMocks() {
        mSession = ExtendedMockito.mockitoSession()
                .mockStatic(LocalBluetoothManager.class)
                .mockStatic(Toast.class)
                .mockStatic(AudioZoneConfigObservableFactory.class)
                .strictness(Strictness.LENIENT)
                .startMocking();
        when(LocalBluetoothManager.getInstance(any(), any())).thenReturn(mBluetoothManager);
        when(mBluetoothManager.getEventManager()).thenReturn(mBluetoothEventManager);
        when(mBluetoothManager.getProfileManager()).thenReturn(mLocalBluetoothProfileManager);
        when(mLocalBluetoothProfileManager.getLeAudioBroadcastProfile())
                .thenReturn(mLocalBluetoothLeBroadcast);
        when(mLocalBluetoothProfileManager.getLeAudioBroadcastAssistantProfile())
                .thenReturn(mLocalBluetoothLeBroadcastAssistant);
        when(mLocalBluetoothProfileManager.getVolumeControlProfile())
                .thenReturn(mVolumeControlProfile);
        when(mVolumeControlProfile.isProfileReady()).thenReturn(true);
        when(mLocalBluetoothProfileManager.getLeAudioProfile())
                .thenReturn(mLeAudioProfile);
        when(mBluetoothManager.getCachedDeviceManager()).thenReturn(mCachedBluetoothDeviceManager);

        doAnswer(invocation -> {
            ((Runnable) invocation.getArgument(0)).run();
            return null;
        }).when(mMockExecutor).execute(any(Runnable.class));
        doAnswer(invocation -> {
            ((Runnable) invocation.getArgument(0)).run();
            return mock(ScheduledFuture.class);
        }).when(mMockExecutor).schedule(any(Runnable.class), anyLong(), any(TimeUnit.class));

        when(mContext.getApplicationContext()).thenReturn(mCarSettingsApplication);
        when(mContext.getMainExecutor()).thenReturn(mMockExecutor);
        when(mContext.getSystemService(AudioManager.class)).thenReturn(mAudioManager);
        when(mContext.getSystemService(Context.AUDIO_SERVICE)).thenReturn(mAudioManager);
        when(mAudioManager.requestAudioFocus(any(AudioFocusRequest.class)))
                .thenReturn(AudioManager.AUDIOFOCUS_REQUEST_GRANTED);
        when(mCarSettingsApplication.getCarAudioManager()).thenReturn(mCarAudioManager);
        when(mCarSettingsApplication.getMyAudioZoneId()).thenReturn(TEST_ZONE_ID);
        when(mCarAudioManager.isAudioFeatureEnabled(AUDIO_FEATURE_DYNAMIC_ROUTING))
                .thenReturn(true);

        when(mAudioAttributes.getUsage()).thenReturn(USAGE);
        when(mCarAudioManager.getOutputDeviceForUsage(TEST_ZONE_ID, USAGE))
                .thenReturn(mAudioDeviceInfo);
        when(mAudioDeviceInfo.getAddress()).thenReturn(AUDIO_DEVICE_ADDRESS);

        when(mLocalBluetoothLeBroadcast.getAllBroadcastMetadata()).thenReturn(List.of());

        when(mReceivingBroadcastBluetoothDevice1.getAddress()).thenReturn(
                BT_LE_AUDIO_DEVICE_ADDRESS_1);
        when(mReceivingBroadcastBluetoothDevice2.getAddress()).thenReturn(
                BT_LE_AUDIO_DEVICE_ADDRESS_2);
        when(mReceivingBroadcastBluetoothDevice3.getAddress()).thenReturn(
                BT_LE_AUDIO_DEVICE_ADDRESS_3);

        setAudioSharing(true);

        when(Toast.makeText(any(), anyString(), anyInt())).thenReturn(mMockToast);
    }

    private void setAudioSharing(boolean enable) {
        SharedPreferences sharedPrefs = mContext.getSharedPreferences(
                BaseAudioSharingPreferenceController.USER_ENABLE_AUDIO_SHARING_KEY,
                Context.MODE_PRIVATE);
        sharedPrefs.edit().putBoolean(
                BaseAudioSharingPreferenceController.USER_ENABLE_AUDIO_SHARING_KEY,
                enable).commit();
    }

    private AudioRoutesManager createAudioRoutesManager() {
        AudioRoutesManager audioRoutesManager = new AudioRoutesManager(mContext, USAGE,
                mMockExecutor);
        audioRoutesManager.setUseTimeout(false);
        return audioRoutesManager;
    }

    @Test
    public void createAudioRoutes_withCoordinatedSet_deduplicatesRoutes() {
        // Main device (Buds3 Pro main, e.g. Left bud/Classic address)
        String mainAddress = "5C:DC:49:35:D6:90";
        CachedBluetoothDevice mainDevice = createCachedBluetoothDevice(
                "Galaxy Buds3 (D690)", mainAddress, null,
                /* isConnectedA2dp= */ true, /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false, /* isActiveLeAudio= */ true);

        // Member device (Buds3 Pro member, e.g. Right bud/LE address)
        String memberAddress = "5C:DC:49:35:D7:81";
        CachedBluetoothDevice memberDevice = createCachedBluetoothDevice(
                "Galaxy Buds3 (D690)", memberAddress, null,
                /* isConnectedA2dp= */ false, /* isConnectedLeAudio= */ false,
                /* isActiveA2dp= */ false, /* isActiveLeAudio= */ false);

        // Set up the coordinated set relationship
        when(mainDevice.getMemberDevice()).thenReturn(Set.of(memberDevice));

        // Mock the Car Audio state: there is an active audio zone config for the LE member address
        CarAudioZoneConfigInfo activeMemberZoneConfig = createZoneConfig(
                "zone_config_bluetooth_le_audio", memberAddress, "Galaxy Buds3 (D690)",
                TYPE_BLE_HEADSET, /* isActive= */ true, /* isSelected= */ true);

        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(activeMemberZoneConfig),
                /* cachedDevices= */ List.of(mainDevice)
        );

        // Initial state and listener setup
        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        // Trigger AudioRoutesManager updates
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        // Assert that the routes are deduplicated
        verify(mListener).onAudioRoutesUpdated(mAudioRoutesCaptor.capture());
        List<AudioRouteItem> routes = mAudioRoutesCaptor.getValue();

        // There should be only one entry for Galaxy Buds3, which belongs to the main address D6:90
        List<AudioRouteItem> budsRoutes = routes.stream()
                .filter(item -> item.getName().equals("Galaxy Buds3 (D690)"))
                .toList();

        assertThat(budsRoutes).hasSize(1);
        AudioRouteItem unifiedRoute = budsRoutes.get(0);
        assertThat(unifiedRoute.getAddress()).isEqualTo(mainAddress);
        // The active state from the member zone config should have been mapped to the main device
        assertThat(unifiedRoute.getAudioZoneConfigState().isActive()).isTrue();
        assertThat(unifiedRoute.getAudioZoneConfigState().isSelected()).isTrue();
    }

    /**
     * Tests that createAudioRoutes includes the main CSIP route when only its member device is
     * connected via LE Audio and the primary device is not directly connected.
     */
    @Test
    public void createAudioRoutes_withCoordinatedSet_memberConnectedOnly_includesRoute() {
        // Main device (Buds3 Pro main/Classic address, not directly connected on LeAudio)
        String mainAddress = "5C:DC:49:35:D6:90";
        CachedBluetoothDevice mainDevice = createCachedBluetoothDevice(
                "Galaxy Buds3 (D690)", mainAddress, null,
                /* isConnectedA2dp= */ false, /* isConnectedLeAudio= */ false,
                /* isActiveA2dp= */ false, /* isActiveLeAudio= */ false);

        // Member device (Buds3 Pro member/LE address, connected)
        String memberAddress = "5C:DC:49:35:D7:81";
        CachedBluetoothDevice memberDevice = createCachedBluetoothDevice(
                "Galaxy Buds3 (D690)", memberAddress, null,
                /* isConnectedA2dp= */ false, /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false, /* isActiveLeAudio= */ false);

        // Set up the coordinated set relationship
        when(mainDevice.getMemberDevice()).thenReturn(Set.of(memberDevice));
        when(mainDevice.hasConnectedLeAudioMemberDevice()).thenReturn(true);
        when(mCachedBluetoothDeviceManager.isSubDevice(memberDevice.getDevice())).thenReturn(true);

        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(),
                /* cachedDevices= */ List.of(mainDevice, memberDevice)
        );

        // Initial state and listener setup
        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        // Trigger AudioRoutesManager updates
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        verify(mListener).onAudioRoutesUpdated(mAudioRoutesCaptor.capture());
        List<AudioRouteItem> routes = mAudioRoutesCaptor.getValue();

        List<AudioRouteItem> budsRoutes = routes.stream()
                .filter(item -> item.getName().equals("Galaxy Buds3 (D690)"))
                .toList();

        assertThat(budsRoutes).hasSize(1);
        AudioRouteItem unifiedRoute = budsRoutes.get(0);
        assertThat(unifiedRoute.getAddress()).isEqualTo(mainAddress);
        assertThat(unifiedRoute.getAudioRouteType()).isEqualTo(TYPE_BLE_HEADSET);
        assertThat(unifiedRoute.getBluetoothDeviceState().isConnectedLeAudio()).isTrue();
    }

    @Test
    public void setUnicast_withCoordinatedSet_switchesToMemberAddress() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);

        // Main device
        String mainAddress = "5C:DC:49:35:D6:90";
        CachedBluetoothDevice mainDevice = createCachedBluetoothDevice(
                "Galaxy Buds3 (D690)", mainAddress, null,
                /* isConnectedA2dp= */ true, /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false, /* isActiveLeAudio= */ false);

        // Member device
        String memberAddress = "5C:DC:49:35:D7:81";
        CachedBluetoothDevice memberDevice = createCachedBluetoothDevice(
                "Galaxy Buds3 (D690)", memberAddress, null,
                /* isConnectedA2dp= */ false, /* isConnectedLeAudio= */ false,
                /* isActiveA2dp= */ false, /* isActiveLeAudio= */ false);

        // Set up the coordinated set relationship
        when(mainDevice.getMemberDevice()).thenReturn(Set.of(memberDevice));

        // Mock Car Audio state: inactive audio zone config for LE member address
        CarAudioZoneConfigInfo inactiveMemberZoneConfig = createZoneConfig(
                "zone_config_bluetooth_le_audio", memberAddress, "Galaxy Buds3 (D690)",
                TYPE_BLE_HEADSET, /* isActive= */ true, /* isSelected= */ false);

        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig, inactiveMemberZoneConfig),
                /* cachedDevices= */ List.of(mainDevice)
        );

        // Initial state
        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        // Tapping on the main device (D6:90) in the UI calls setUnicast(mainAddress)
        mAudioRoutesManager.setUnicast(mainAddress);

        // Verify that switchAudioZoneToConfig is called for inactiveMemberZoneConfig!
        verify(mCarAudioManager).switchAudioZoneToConfig(
                eq(inactiveMemberZoneConfig), any(), any());
    }

    @Test
    public void setUnicast_setsBroadcastToUnicastFallbackGroup_forLeAudioDevice() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo leAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ false,
                /* isSelected= */ false);

        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ false,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ false);
        when(leAudioBluetoothDevice.getGroupId()).thenReturn(42);

        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig, leAudioZoneConfig),
                /* cachedDevices= */ List.of(leAudioBluetoothDevice));

        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        mAudioRoutesManager.setUnicast(BT_LE_AUDIO_DEVICE_ADDRESS_1);

        verify(mLeAudioProfile).setBroadcastToUnicastFallbackGroup(42);
    }

    @Test
    public void setUnicast_clearsBroadcastToUnicastFallbackGroup_forNonBluetoothRoute() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ false);
        CarAudioZoneConfigInfo leAudioZoneConfig = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ true);

        CachedBluetoothDevice leAudioBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ false,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ true);

        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig, leAudioZoneConfig),
                /* cachedDevices= */ List.of(leAudioBluetoothDevice));

        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        mAudioRoutesManager.setUnicast(AUDIO_DEVICE_ADDRESS);

        verify(mLeAudioProfile).setBroadcastToUnicastFallbackGroup(
                BluetoothCsipSetCoordinator.GROUP_ID_INVALID);
    }

    private CarAudioZoneConfigInfo createZoneConfig(String name, String address,
            String deviceName, int type, boolean isActive, boolean isSelected) {
        AudioDeviceAttributes mockAttributes = mock(AudioDeviceAttributes.class);
        when(mockAttributes.getAddress()).thenReturn(address);
        when(mockAttributes.getName()).thenReturn(deviceName);
        when(mockAttributes.getType()).thenReturn(type);

        CarVolumeGroupInfo mockVolumeInfo = mock(CarVolumeGroupInfo.class);
        when(mockVolumeInfo.getAudioAttributes())
                .thenReturn(new ArrayList<>(Collections.singleton(mAudioAttributes)));
        when(mockVolumeInfo.getAudioDeviceAttributes())
                .thenReturn(new ArrayList<>(Collections.singleton(mockAttributes)));

        CarAudioZoneConfigInfo mockZoneInfo = mock(CarAudioZoneConfigInfo.class);
        when(mockZoneInfo.getName()).thenReturn(name);
        when(mockZoneInfo.isActive()).thenReturn(isActive);
        when(mockZoneInfo.isSelected()).thenReturn(isSelected);
        when(mockZoneInfo.getZoneId()).thenReturn(TEST_ZONE_ID);
        when(mockZoneInfo.getConfigVolumeGroups())
                .thenReturn(new ArrayList<>(Collections.singleton(mockVolumeInfo)));
        return mockZoneInfo;
    }

    @Test
    public void createAudioRoutes_subDevice_isFilteredOut() {
        String mainAddress = "5C:DC:49:35:D6:90";
        CachedBluetoothDevice mainDevice = createCachedBluetoothDevice(
                "Galaxy Buds3 (D690)", mainAddress, null,
                /* isConnectedA2dp= */ true, /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false, /* isActiveLeAudio= */ false);

        String subAddress = "5C:DC:49:35:D7:81";
        CachedBluetoothDevice subDevice = createCachedBluetoothDevice(
                "Galaxy Buds3 (D690)", subAddress, null,
                /* isConnectedA2dp= */ true, /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false, /* isActiveLeAudio= */ false);

        when(mCachedBluetoothDeviceManager.isSubDevice(subDevice.getDevice())).thenReturn(true);

        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(),
                /* cachedDevices= */ List.of(mainDevice, subDevice)
        );

        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        verify(mListener).onAudioRoutesUpdated(mAudioRoutesCaptor.capture());
        List<AudioRouteItem> routes = mAudioRoutesCaptor.getValue();

        List<AudioRouteItem> budsRoutes = routes.stream()
                .filter(item -> item.getName().equals("Galaxy Buds3 (D690)"))
                .toList();
        assertThat(budsRoutes).hasSize(1);
        assertThat(budsRoutes.get(0).getAddress()).isEqualTo(mainAddress);
    }

    @Test
    public void createAudioRoutes_duplicateCsipGroupDevice_isFilteredOut() {
        String address1 = "5C:DC:49:35:D6:90";
        CachedBluetoothDevice device1 = createCachedBluetoothDevice(
                "Galaxy Buds3 (D690)", address1, null,
                /* isConnectedA2dp= */ true, /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false, /* isActiveLeAudio= */ false);

        String address2 = "5C:DC:49:35:D7:81";
        CachedBluetoothDevice device2 = createCachedBluetoothDevice(
                "Galaxy Buds3 (D690)", address2, null,
                /* isConnectedA2dp= */ true, /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false, /* isActiveLeAudio= */ false);

        when(device1.getGroupId()).thenReturn(5);
        when(device2.getGroupId()).thenReturn(5);

        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(),
                /* cachedDevices= */ List.of(device1, device2)
        );

        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        verify(mListener).onAudioRoutesUpdated(mAudioRoutesCaptor.capture());
        List<AudioRouteItem> routes = mAudioRoutesCaptor.getValue();

        List<AudioRouteItem> budsRoutes = routes.stream()
                .filter(item -> item.getName().equals("Galaxy Buds3 (D690)"))
                .toList();
        assertThat(budsRoutes).hasSize(1);
        assertThat(budsRoutes.get(0).getAddress()).isEqualTo(address1);
    }

    private CachedBluetoothDevice createCachedBluetoothDevice(String name, String address,
            BluetoothDevice device, boolean isConnectedA2dp, boolean isConnectedLeAudio,
            boolean isActiveA2dp, boolean isActiveLeAudio) {
        CachedBluetoothDevice mockDevice = mock(CachedBluetoothDevice.class);
        when(mockDevice.getName()).thenReturn(name);
        when(mockDevice.getAddress()).thenReturn(address);
        when(mockDevice.isConnectedA2dpDevice()).thenReturn(isConnectedA2dp);
        when(mockDevice.isConnectedLeAudioDevice()).thenReturn(isConnectedLeAudio);
        when(mockDevice.isActiveDevice(BluetoothProfile.A2DP)).thenReturn(isActiveA2dp);
        when(mockDevice.isActiveDevice(BluetoothProfile.LE_AUDIO)).thenReturn(isActiveLeAudio);
        when(mockDevice.getGroupId()).thenReturn(BluetoothCsipSetCoordinator.GROUP_ID_INVALID);
        if (device != null) {
            when(mockDevice.getDevice()).thenReturn(device);
        } else {
            BluetoothDevice mockBluetoothDevice = mock(BluetoothDevice.class);
            when(mockBluetoothDevice.getAddress()).thenReturn(address);
            when(mockBluetoothDevice.getAnonymizedAddress()).thenReturn(address);
            when(mockDevice.getDevice()).thenReturn(mockBluetoothDevice);
        }
        return mockDevice;
    }

    private void assertShowingToast(String message) {
        ExtendedMockito.verify(
                () -> Toast.makeText(any(), eq(message), anyInt()));
        verify(mMockToast).show();
    }

    @Test
    public void init_volumeControlProfileNotReady_doesNotRegisterCallbackOnInit() {
        when(mVolumeControlProfile.isProfileReady()).thenReturn(false);

        mAudioRoutesManager = createAudioRoutesManager();

        verify(mVolumeControlProfile, never()).registerCallback(any(), any());
        verify(mLocalBluetoothProfileManager).addServiceListener(any());
    }

    @Test
    public void onServiceConnected_volumeControlProfileBecomesReady_registersCallback() {
        when(mVolumeControlProfile.isProfileReady()).thenReturn(false);

        mAudioRoutesManager = createAudioRoutesManager();
        verify(mVolumeControlProfile, never()).registerCallback(any(), any());
        verify(mLocalBluetoothProfileManager).addServiceListener(mServiceListenerCaptor.capture());

        when(mVolumeControlProfile.isProfileReady()).thenReturn(true);
        mServiceListenerCaptor.getValue().onServiceConnected();

        verify(mVolumeControlProfile).registerCallback(any(), any());
    }

    @Test
    public void tearDown_volumeControlProfileNotReady_doesNotUnregisterCallback() {
        when(mVolumeControlProfile.isProfileReady()).thenReturn(false);

        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.tearDown();

        verify(mVolumeControlProfile, never()).unregisterCallback(any());
        verify(mLocalBluetoothProfileManager).removeServiceListener(any());
    }

    @Test
    public void tearDown_volumeControlProfileReady_unregistersCallback() {
        when(mVolumeControlProfile.isProfileReady()).thenReturn(true);

        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.tearDown();

        verify(mVolumeControlProfile).unregisterCallback(any());
        verify(mLocalBluetoothProfileManager).removeServiceListener(any());
    }

    @Test
    public void tearDown_volumeControlProfileUnregisterThrows_caughtSafely() {
        when(mVolumeControlProfile.isProfileReady()).thenReturn(true);
        doThrow(new IllegalArgumentException("This callback has not been registered"))
                .when(mVolumeControlProfile).unregisterCallback(any());

        mAudioRoutesManager = createAudioRoutesManager();
        // Should not throw exception
        mAudioRoutesManager.tearDown();
    }

    @Test
    public void onServiceConnected_calledMultipleTimes_registersCallbackOnlyOnce() {
        when(mVolumeControlProfile.isProfileReady()).thenReturn(false);

        mAudioRoutesManager = createAudioRoutesManager();
        verify(mVolumeControlProfile, never()).registerCallback(any(), any());
        verify(mLocalBluetoothProfileManager).addServiceListener(mServiceListenerCaptor.capture());

        when(mVolumeControlProfile.isProfileReady()).thenReturn(true);
        mServiceListenerCaptor.getValue().onServiceConnected();
        mServiceListenerCaptor.getValue().onServiceConnected();

        verify(mVolumeControlProfile, times(1)).registerCallback(any(), any());
    }

    @Test
    public void onServiceConnected_profileReadyAtInit_doesNotRegisterAgain() {
        when(mVolumeControlProfile.isProfileReady()).thenReturn(true);

        mAudioRoutesManager = createAudioRoutesManager();
        verify(mLocalBluetoothProfileManager).addServiceListener(mServiceListenerCaptor.capture());
        verify(mVolumeControlProfile, times(1)).registerCallback(any(), any());

        mServiceListenerCaptor.getValue().onServiceConnected();

        verify(mVolumeControlProfile, times(1)).registerCallback(any(), any());
    }

    @Test
    public void onServiceDisconnected_profileNotReady_resetsRegistrationFlag() {
        when(mVolumeControlProfile.isProfileReady()).thenReturn(true);

        mAudioRoutesManager = createAudioRoutesManager();
        verify(mLocalBluetoothProfileManager).addServiceListener(mServiceListenerCaptor.capture());
        verify(mVolumeControlProfile, times(1)).registerCallback(any(), any());

        when(mVolumeControlProfile.isProfileReady()).thenReturn(false);
        mServiceListenerCaptor.getValue().onServiceDisconnected();

        when(mVolumeControlProfile.isProfileReady()).thenReturn(true);
        mServiceListenerCaptor.getValue().onServiceConnected();

        verify(mVolumeControlProfile, times(2)).registerCallback(any(), any());
    }

    @Test
    public void onServiceDisconnected_profileStillReady_keepsRegistrationFlag() {
        when(mVolumeControlProfile.isProfileReady()).thenReturn(true);

        mAudioRoutesManager = createAudioRoutesManager();
        verify(mLocalBluetoothProfileManager).addServiceListener(mServiceListenerCaptor.capture());
        verify(mVolumeControlProfile, times(1)).registerCallback(any(), any());

        when(mVolumeControlProfile.isProfileReady()).thenReturn(true);
        mServiceListenerCaptor.getValue().onServiceDisconnected();
        mServiceListenerCaptor.getValue().onServiceConnected();

        verify(mVolumeControlProfile, times(1)).registerCallback(any(), any());
    }

    @Test
    public void init_volumeControlProfileRegisterThrows_caughtSafely() {
        when(mVolumeControlProfile.isProfileReady()).thenReturn(true);
        doThrow(new IllegalArgumentException("This callback has already been registered"))
                .when(mVolumeControlProfile).registerCallback(any(), any());

        mAudioRoutesManager = createAudioRoutesManager();
        // Should not throw exception
    }

    @Test
    public void setUnicast_requestsTransientExclusiveAudioFocus() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo a2dpZoneConfig = createZoneConfig(
                /* name= */ A2DP_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* deviceName= */ BT_A2DP_DEVICE_NAME,
                /* type= */ TYPE_BLUETOOTH_A2DP,
                /* isActive= */ false,
                /* isSelected= */ false);
        CachedBluetoothDevice a2dpBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_A2DP_DEVICE_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* device= */ null,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */ false,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ false);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig, a2dpZoneConfig),
                /* cachedDevices= */ List.of(a2dpBluetoothDevice));

        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        mAudioRoutesManager.setUnicast(BT_A2DP_DEVICE_ADDRESS);

        ArgumentCaptor<AudioFocusRequest> captor = ArgumentCaptor.forClass(AudioFocusRequest.class);
        verify(mAudioManager).requestAudioFocus(captor.capture());
        AudioFocusRequest request = captor.getValue();
        assertThat(request.getFocusGain())
                .isEqualTo(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE);
        assertThat(request.getAudioAttributes().getUsage()).isEqualTo(AudioAttributes.USAGE_MEDIA);
        assertThat(request.getAudioAttributes().getContentType())
                .isEqualTo(AudioAttributes.CONTENT_TYPE_MUSIC);
        assertThat(request.willPauseWhenDucked()).isTrue();
        assertThat(request.acceptsDelayedFocusGain()).isFalse();
    }

    @Test
    public void setUnicast_abandonsAudioFocus_whenSwitchCompletes() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo a2dpZoneConfig = createZoneConfig(
                /* name= */ A2DP_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* deviceName= */ BT_A2DP_DEVICE_NAME,
                /* type= */ TYPE_BLUETOOTH_A2DP,
                /* isActive= */ false,
                /* isSelected= */ false);
        CachedBluetoothDevice a2dpBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_A2DP_DEVICE_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* device= */ null,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */ false,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ false);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig, a2dpZoneConfig),
                /* cachedDevices= */ List.of(a2dpBluetoothDevice));

        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        mAudioRoutesManager.setUnicast(BT_A2DP_DEVICE_ADDRESS);

        ArgumentCaptor<AudioFocusRequest> captor = ArgumentCaptor.forClass(AudioFocusRequest.class);
        verify(mAudioManager).requestAudioFocus(captor.capture());
        AudioFocusRequest request = captor.getValue();

        // Simulate BT A2DP device activated and selected
        when(a2dpZoneConfig.isActive()).thenReturn(true);
        when(deviceZoneConfig.isSelected()).thenReturn(false);
        when(a2dpZoneConfig.isSelected()).thenReturn(true);
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        verify(mAudioManager).abandonAudioFocusRequest(eq(request));
    }

    @Test
    public void setUnicast_abandonsAudioFocus_whenSwitchCancelled() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo a2dpZoneConfig = createZoneConfig(
                /* name= */ A2DP_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* deviceName= */ BT_A2DP_DEVICE_NAME,
                /* type= */ TYPE_BLUETOOTH_A2DP,
                /* isActive= */ false,
                /* isSelected= */ false);
        CachedBluetoothDevice a2dpBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_A2DP_DEVICE_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* device= */ null,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */ false,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ false);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig, a2dpZoneConfig),
                /* cachedDevices= */ List.of(a2dpBluetoothDevice));

        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        mAudioRoutesManager.setUnicast(BT_A2DP_DEVICE_ADDRESS);

        ArgumentCaptor<AudioFocusRequest> captor = ArgumentCaptor.forClass(AudioFocusRequest.class);
        verify(mAudioManager).requestAudioFocus(captor.capture());
        AudioFocusRequest request = captor.getValue();

        mAudioRoutesManager.cancelStartingUnicast();

        verify(mAudioManager).abandonAudioFocusRequest(eq(request));
    }

    @Test
    public void tearDown_abandonsAudioFocus_ifSwitchInProgress() {
        CarAudioZoneConfigInfo deviceZoneConfig = createZoneConfig(
                /* name= */ DEVICE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ AUDIO_DEVICE_ADDRESS,
                /* deviceName= */ AUDIO_DEVICE_NAME,
                /* type= */ TYPE_BUILTIN_SPEAKER,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo a2dpZoneConfig = createZoneConfig(
                /* name= */ A2DP_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* deviceName= */ BT_A2DP_DEVICE_NAME,
                /* type= */ TYPE_BLUETOOTH_A2DP,
                /* isActive= */ false,
                /* isSelected= */ false);
        CachedBluetoothDevice a2dpBluetoothDevice = createCachedBluetoothDevice(
                /* name= */ BT_A2DP_DEVICE_NAME,
                /* address= */ BT_A2DP_DEVICE_ADDRESS,
                /* device= */ null,
                /* isConnectedA2dp= */ true,
                /* isConnectedLeAudio= */ false,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ false);
        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(deviceZoneConfig, a2dpZoneConfig),
                /* cachedDevices= */ List.of(a2dpBluetoothDevice));

        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        mAudioRoutesManager.setUnicast(BT_A2DP_DEVICE_ADDRESS);

        ArgumentCaptor<AudioFocusRequest> captor = ArgumentCaptor.forClass(AudioFocusRequest.class);
        verify(mAudioManager).requestAudioFocus(captor.capture());
        AudioFocusRequest request = captor.getValue();

        mAudioRoutesManager.tearDown();

        verify(mAudioManager).abandonAudioFocusRequest(eq(request));
    }

    @Test
    public void joinBroadcast_requestsAndAbandonsAudioFocus_whenJoined() {
        CarAudioZoneConfigInfo leAudioZoneConfig1 = createZoneConfig(
                /* name= */ LE_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* deviceName= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* type= */ TYPE_BLE_HEADSET,
                /* isActive= */ true,
                /* isSelected= */ true);
        CarAudioZoneConfigInfo leBroadcastZoneConfig = createZoneConfig(
                /* name= */ LE_BROADCAST_AUDIO_ZONE_CONFIG_NAME,
                /* address= */ BT_LE_BROADCAST_ADDRESS,
                /* deviceName= */ BT_LE_BROADCAST_DEVICE_NAME,
                /* type= */ TYPE_BLE_BROADCAST,
                /* isActive= */ true,
                /* isSelected= */ false);

        CachedBluetoothDevice leAudioBluetoothDevice1 = createCachedBluetoothDevice(
                /* name= */ BT_LE_AUDIO_DEVICE_NAME_1,
                /* address= */ BT_LE_AUDIO_DEVICE_ADDRESS_1,
                /* device= */ mReceivingBroadcastBluetoothDevice1,
                /* isConnectedA2dp= */ false,
                /* isConnectedLeAudio= */ true,
                /* isActiveA2dp= */ false,
                /* isActiveLeAudio= */ true);

        setupMockAudioRoutes(
                /* zoneInfos= */ List.of(leAudioZoneConfig1, leBroadcastZoneConfig),
                /* cachedDevices= */ List.of(leAudioBluetoothDevice1)
        );
        setupLeBroadcast(BT_LE_BROADCAST_ADDRESS);

        mAudioRoutesManager = createAudioRoutesManager();
        mAudioRoutesManager.setAudioRoutesUpdateListener(mListener);

        mAudioRoutesManager.joinBroadcast(BT_LE_AUDIO_DEVICE_ADDRESS_1);

        ArgumentCaptor<AudioFocusRequest> captor = ArgumentCaptor.forClass(AudioFocusRequest.class);
        verify(mAudioManager).requestAudioFocus(captor.capture());
        AudioFocusRequest request = captor.getValue();
        assertThat(request.getFocusGain())
                .isEqualTo(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE);

        // Simulate broadcast active & selected
        when(leBroadcastZoneConfig.isActive()).thenReturn(true);
        when(leBroadcastZoneConfig.isSelected()).thenReturn(true);
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        // Simulate device joined broadcast
        setupBroadcastReceivingDevice(mReceivingBroadcastBluetoothDevice1);
        mAudioRoutesManager.updateAndNotifyAudioRouteItemsIfChanged();

        verify(mAudioManager).abandonAudioFocusRequest(eq(request));
    }
}
