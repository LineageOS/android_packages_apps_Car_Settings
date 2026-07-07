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

import static org.junit.Assume.assumeTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.SystemProperties;
import android.os.UserManager;
import android.widget.Toast;

import androidx.lifecycle.LifecycleOwner;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;
import androidx.test.annotation.UiThreadTest;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.android.car.settings.R;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.LogicalPreferenceGroup;
import com.android.car.settings.common.PreferenceControllerTestUtil;
import com.android.car.settings.testutils.BluetoothTestUtils;
import com.android.car.settings.testutils.SkipOnRobolectric;
import com.android.car.settings.testutils.TestLifecycleOwner;
import com.android.dx.mockito.inline.extended.ExtendedMockito;
import com.android.settingslib.bluetooth.A2dpProfile;
import com.android.settingslib.bluetooth.CachedBluetoothDevice;
import com.android.settingslib.bluetooth.LeAudioProfile;
import com.android.settingslib.bluetooth.LocalBluetoothLeBroadcastAssistant;
import com.android.settingslib.bluetooth.LocalBluetoothManager;
import com.android.settingslib.bluetooth.LocalBluetoothProfile;
import com.android.settingslib.bluetooth.LocalBluetoothProfileManager;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoSession;
import org.mockito.quality.Strictness;

import java.util.Arrays;
import java.util.Collections;

@RunWith(AndroidJUnit4.class)
@SkipOnRobolectric(
        reason = SkipOnRobolectric.Reason.MOCK_INCOMPATIBILITY,
        details = "InvalidUseOfMatchersException in setUp")
public class BluetoothDeviceProfilesPreferenceControllerTest {

    private static final String ENABLE_DUAL_MODE_AUDIO = "persist.bluetooth.enable_dual_mode_audio";

    private LifecycleOwner mLifecycleOwner;
    private Context mContext = spy(ApplicationProvider.getApplicationContext());
    private PreferenceGroup mPreferenceGroup;
    private BluetoothDeviceProfilesPreferenceController mPreferenceController;
    private CarUxRestrictions mCarUxRestrictions;
    private LocalBluetoothManager mLocalBluetoothManager;
    private MockitoSession mSession;

    @Mock
    private FragmentController mFragmentController;
    @Mock
    private CachedBluetoothDevice mBondedCachedDevice;
    @Mock
    private BluetoothDevice mBondedDevice;
    @Mock
    private UserManager mUserManager;
    @Mock
    private Toast mMockToast;
    @Mock
    private LocalBluetoothProfileManager mProfileManager;
    @Mock
    private A2dpProfile mA2dpProfile;
    @Mock
    private LeAudioProfile mLeAudioProfile;
    @Mock
    private LocalBluetoothLeBroadcastAssistant mBroadcastAssistantProfile;

    @Before
    @UiThreadTest
    public void setUp() {
        mSession = ExtendedMockito.mockitoSession()
                .initMocks(this)
                .mockStatic(Toast.class)
                .mockStatic(SystemProperties.class)
                .strictness(Strictness.LENIENT)
                .startMocking();
        ExtendedMockito.when(Toast.makeText(any(), anyString(), anyInt())).thenReturn(mMockToast);
        doReturn(mUserManager).when(mContext).getSystemService(UserManager.class);

        mLifecycleOwner = new TestLifecycleOwner();
        mCarUxRestrictions = new CarUxRestrictions.Builder(/* reqOpt= */ true,
                CarUxRestrictions.UX_RESTRICTIONS_BASELINE, /* timestamp= */ 0).build();
        mLocalBluetoothManager = spy(BluetoothUtils.getLocalBtManager(mContext));

        when(mLocalBluetoothManager.getProfileManager()).thenReturn(mProfileManager);
        when(mProfileManager.getA2dpProfile()).thenReturn(mA2dpProfile);
        when(mProfileManager.getLeAudioProfile()).thenReturn(mLeAudioProfile);
        when(mProfileManager.getLeAudioBroadcastAssistantProfile())
                .thenReturn(mBroadcastAssistantProfile);

        // Ensure bluetooth is available and enabled.
        assumeTrue(mContext.getPackageManager().hasSystemFeature(PackageManager.FEATURE_BLUETOOTH));
        BluetoothTestUtils.setBluetoothState(mContext, /* enable= */ true);

        PreferenceManager preferenceManager = new PreferenceManager(mContext);
        PreferenceScreen screen = preferenceManager.createPreferenceScreen(mContext);
        mPreferenceGroup = new LogicalPreferenceGroup(mContext);
        screen.addPreference(mPreferenceGroup);
        mPreferenceController = new BluetoothDeviceProfilesPreferenceController(mContext,
                /* preferenceKey= */ "key", mFragmentController, mCarUxRestrictions,
                mLocalBluetoothManager, mUserManager);

        when(mBondedDevice.getBondState()).thenReturn(BluetoothDevice.BOND_BONDED);
        when(mBondedCachedDevice.getDevice()).thenReturn(mBondedDevice);
        mPreferenceController.setCachedDevice(mBondedCachedDevice);

        PreferenceControllerTestUtil.assignPreference(mPreferenceController, mPreferenceGroup);

        mPreferenceController.onCreate(mLifecycleOwner);
        mPreferenceController.onStart(mLifecycleOwner);

        BluetoothAdapter mockBluetoothAdapter = mock(BluetoothAdapter.class);
        when(mockBluetoothAdapter.isEnabled()).thenReturn(true);
        BluetoothManager mockBluetoothManager = mock(BluetoothManager.class);
        when(mockBluetoothManager.getAdapter()).thenReturn(mockBluetoothAdapter);
        doReturn(mockBluetoothManager).when(mContext).getSystemService(BluetoothManager.class);
    }

    @After
    @UiThreadTest
    public void tearDown() {
        if (mSession != null) {
            mSession.finishMocking();
        }
    }

    @Test
    public void refreshUi_addsNewProfiles() {
        LocalBluetoothProfile profile1 = mockLocalBluetoothProfile(R.string.bt_profile_name, true);
        when(mBondedCachedDevice.getProfiles()).thenReturn(Collections.singletonList(profile1));

        mPreferenceController.refreshUi();

        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(1);

        LocalBluetoothProfile profile2 = mockLocalBluetoothProfile(R.string.bt_profile_name, true);
        when(mBondedCachedDevice.getProfiles()).thenReturn(Arrays.asList(profile1, profile2));

        mPreferenceController.refreshUi();

        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(2);
        BluetoothDeviceProfilePreference profilePreference =
                (BluetoothDeviceProfilePreference) mPreferenceGroup.getPreference(1);
        assertThat(profilePreference.getProfile()).isEqualTo(profile2);
    }

    @Test
    public void refreshUi_removesRemovedProfiles() {
        LocalBluetoothProfile profile1 = mockLocalBluetoothProfile(R.string.bt_profile_name, true);
        LocalBluetoothProfile profile2 = mockLocalBluetoothProfile(R.string.bt_profile_name, true);
        when(mBondedCachedDevice.getProfiles()).thenReturn(Arrays.asList(profile1, profile2));

        mPreferenceController.refreshUi();

        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(2);

        when(mBondedCachedDevice.getProfiles()).thenReturn(Collections.singletonList(profile2));
        when(mBondedCachedDevice.getRemovedProfiles())
                .thenReturn(Collections.singletonList(profile1));

        mPreferenceController.refreshUi();

        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(1);
        BluetoothDeviceProfilePreference profilePreference =
                (BluetoothDeviceProfilePreference) mPreferenceGroup.getPreference(0);
        assertThat(profilePreference.getProfile()).isEqualTo(profile2);
    }

    @Test
    public void refreshUi_profiles_showsPreference() {
        LocalBluetoothProfile profile = mockLocalBluetoothProfile(R.string.bt_profile_name, true);
        when(mBondedCachedDevice.getProfiles()).thenReturn(Collections.singletonList(profile));

        mPreferenceController.refreshUi();

        assertThat(mPreferenceGroup.isVisible()).isTrue();
    }

    @Test
    public void refreshUi_noProfiles_hidesPreference() {
        when(mBondedCachedDevice.getProfiles()).thenReturn(Collections.emptyList());

        mPreferenceController.refreshUi();

        assertThat(mPreferenceGroup.isVisible()).isFalse();
    }

    @Test
    public void profileChecked_setsProfilePreferred() {
        LocalBluetoothProfile profile = mockLocalBluetoothProfile(R.string.bt_profile_name, false);
        when(mBondedCachedDevice.getProfiles()).thenReturn(Collections.singletonList(profile));
        mPreferenceController.refreshUi();

        BluetoothDeviceProfilePreference profilePreference =
                (BluetoothDeviceProfilePreference) mPreferenceGroup.getPreference(0);
        profilePreference.refreshUi();

        assertThat(profilePreference.isChecked()).isFalse();
        profilePreference.performClick();

        verify(profile).setEnabled(mBondedDevice, true);
    }

    @Test
    public void profileChecked_connectsToProfile() {
        LocalBluetoothProfile profile = mockLocalBluetoothProfile(R.string.bt_profile_name, false);
        when(mBondedCachedDevice.getProfiles()).thenReturn(Collections.singletonList(profile));
        mPreferenceController.refreshUi();

        BluetoothDeviceProfilePreference profilePreference =
                (BluetoothDeviceProfilePreference) mPreferenceGroup.getPreference(0);
        profilePreference.refreshUi();

        assertThat(profilePreference.isChecked()).isFalse();
        profilePreference.performClick();

        verify(profile).setEnabled(mBondedDevice, true);
    }

    @Test
    public void profileUnchecked_setsProfileNotPreferred() {
        LocalBluetoothProfile profile = mockLocalBluetoothProfile(R.string.bt_profile_name, true);
        when(mBondedCachedDevice.getProfiles()).thenReturn(Collections.singletonList(profile));
        mPreferenceController.refreshUi();

        BluetoothDeviceProfilePreference profilePreference =
                (BluetoothDeviceProfilePreference) mPreferenceGroup.getPreference(0);
        profilePreference.refreshUi();

        assertThat(profilePreference.isChecked()).isTrue();
        profilePreference.performClick();

        verify(profile).setEnabled(mBondedDevice, false);
    }

    @Test
    public void profileUnchecked_disconnectsFromProfile() {
        LocalBluetoothProfile profile = mockLocalBluetoothProfile(R.string.bt_profile_name, true);
        when(mBondedCachedDevice.getProfiles()).thenReturn(Collections.singletonList(profile));
        mPreferenceController.refreshUi();

        BluetoothDeviceProfilePreference profilePreference =
                (BluetoothDeviceProfilePreference) mPreferenceGroup.getPreference(0);
        profilePreference.refreshUi();

        assertThat(profilePreference.isChecked()).isTrue();
        profilePreference.performClick();

        verify(profile).setEnabled(mBondedDevice, false);
    }

    @Test
    public void profileDisabled_showsDialog() {
        when(mUserManager.hasUserRestriction(UserManager.DISALLOW_CONFIG_BLUETOOTH))
                .thenReturn(true);
        when(mBondedCachedDevice.isBusy()).thenReturn(true);
        LocalBluetoothProfile profile = mockLocalBluetoothProfile(R.string.bt_profile_name, true);
        when(mBondedCachedDevice.getProfiles()).thenReturn(Collections.singletonList(profile));
        mPreferenceController.refreshUi();

        CarUxRestrictions restrictions = new CarUxRestrictions.Builder(
                true, CarUxRestrictions.UX_RESTRICTIONS_NO_SETUP, 0).build();
        mPreferenceController.onUxRestrictionsChanged(restrictions);

        InstrumentationRegistry.getInstrumentation().waitForIdleSync();

        BluetoothDeviceProfilePreference profilePreference =
                (BluetoothDeviceProfilePreference) mPreferenceGroup.getPreference(0);
        profilePreference.refreshUi();
        profilePreference.performClick();

        verify(mFragmentController).showDialog(any(), any());
    }

    @Test
    public void leAudioProfileChecked_dualModeDisabled_disablesA2dpAndEnablesAssistant() {
        ExtendedMockito.when(SystemProperties.getBoolean(
                eq(ENABLE_DUAL_MODE_AUDIO), anyBoolean())).thenReturn(false);
        setupMockProfile(mLeAudioProfile, R.string.bt_profile_name, false);
        when(mBondedCachedDevice.getProfiles()).thenReturn(
                Collections.singletonList(mLeAudioProfile));
        mPreferenceController.refreshUi();

        BluetoothDeviceProfilePreference profilePreference =
                (BluetoothDeviceProfilePreference) mPreferenceGroup.getPreference(0);
        profilePreference.refreshUi();

        assertThat(profilePreference.isChecked()).isFalse();
        profilePreference.performClick();

        verify(mA2dpProfile).setEnabled(mBondedDevice, false);
        verify(mBroadcastAssistantProfile).setEnabled(mBondedDevice, true);
        verify(mLeAudioProfile).setEnabled(mBondedDevice, true);
    }

    @Test
    public void leAudioProfileChecked_dualModeEnabled_doesNotDisableA2dp() {
        ExtendedMockito.when(SystemProperties.getBoolean(
                eq(ENABLE_DUAL_MODE_AUDIO), anyBoolean())).thenReturn(true);
        setupMockProfile(mLeAudioProfile, R.string.bt_profile_name, false);
        when(mBondedCachedDevice.getProfiles()).thenReturn(
                Collections.singletonList(mLeAudioProfile));
        mPreferenceController.refreshUi();

        BluetoothDeviceProfilePreference profilePreference =
                (BluetoothDeviceProfilePreference) mPreferenceGroup.getPreference(0);
        profilePreference.refreshUi();

        assertThat(profilePreference.isChecked()).isFalse();
        profilePreference.performClick();

        verify(mA2dpProfile, never()).setEnabled(any(), anyBoolean());
        verify(mBroadcastAssistantProfile).setEnabled(mBondedDevice, true);
        verify(mLeAudioProfile).setEnabled(mBondedDevice, true);
    }

    @Test
    public void leAudioProfileUnchecked_disablesBroadcastAssistant() {
        setupMockProfile(mLeAudioProfile, R.string.bt_profile_name, true);
        when(mBondedCachedDevice.getProfiles()).thenReturn(
                Collections.singletonList(mLeAudioProfile));
        mPreferenceController.refreshUi();

        BluetoothDeviceProfilePreference profilePreference =
                (BluetoothDeviceProfilePreference) mPreferenceGroup.getPreference(0);
        profilePreference.refreshUi();

        assertThat(profilePreference.isChecked()).isTrue();
        profilePreference.performClick();

        verify(mA2dpProfile, never()).setEnabled(any(), anyBoolean());
        verify(mBroadcastAssistantProfile).setEnabled(mBondedDevice, false);
        verify(mLeAudioProfile).setEnabled(mBondedDevice, false);
    }

    @Test
    public void a2dpProfileChecked_dualModeDisabled_disablesLeAudioAndBroadcastAssistant() {
        ExtendedMockito.when(SystemProperties.getBoolean(
                eq(ENABLE_DUAL_MODE_AUDIO), anyBoolean())).thenReturn(false);
        setupMockProfile(mA2dpProfile, R.string.bt_profile_name, false);
        when(mBondedCachedDevice.getProfiles()).thenReturn(
                Collections.singletonList(mA2dpProfile));
        mPreferenceController.refreshUi();

        BluetoothDeviceProfilePreference profilePreference =
                (BluetoothDeviceProfilePreference) mPreferenceGroup.getPreference(0);
        profilePreference.refreshUi();

        assertThat(profilePreference.isChecked()).isFalse();
        profilePreference.performClick();

        verify(mLeAudioProfile).setEnabled(mBondedDevice, false);
        verify(mBroadcastAssistantProfile).setEnabled(mBondedDevice, false);
        verify(mA2dpProfile).setEnabled(mBondedDevice, true);
    }

    @Test
    public void a2dpProfileChecked_dualModeEnabled_doesNotDisableLeAudioOrBroadcastAssistant() {
        ExtendedMockito.when(SystemProperties.getBoolean(
                eq(ENABLE_DUAL_MODE_AUDIO), anyBoolean())).thenReturn(true);
        setupMockProfile(mA2dpProfile, R.string.bt_profile_name, false);
        when(mBondedCachedDevice.getProfiles()).thenReturn(
                Collections.singletonList(mA2dpProfile));
        mPreferenceController.refreshUi();

        BluetoothDeviceProfilePreference profilePreference =
                (BluetoothDeviceProfilePreference) mPreferenceGroup.getPreference(0);
        profilePreference.refreshUi();

        assertThat(profilePreference.isChecked()).isFalse();
        profilePreference.performClick();

        verify(mLeAudioProfile, never()).setEnabled(any(), anyBoolean());
        verify(mBroadcastAssistantProfile, never()).setEnabled(any(), anyBoolean());
        verify(mA2dpProfile).setEnabled(mBondedDevice, true);
    }

    // --------------------------------------------------------------------------------------------
    // Utilities
    // --------------------------------------------------------------------------------------------

    private <T extends LocalBluetoothProfile> T setupMockProfile(T profile, int name,
            boolean enabled) {
        when(profile.getNameResource(mBondedDevice)).thenReturn(name);
        when(profile.isEnabled(mBondedDevice)).thenReturn(enabled);
        when(profile.accessProfileEnabled()).thenReturn(true);
        return profile;
    }

    private LocalBluetoothProfile mockLocalBluetoothProfile(int name, boolean enabled) {
        return setupMockProfile(mock(LocalBluetoothProfile.class), name, enabled);
    }
}
