/*
 * Copyright 2018 The Android Open Source Project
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

import static android.content.pm.PackageManager.FEATURE_BLUETOOTH;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothCsipSetCoordinator;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;

import androidx.lifecycle.Lifecycle;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroup;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.AndroidJUnit4;

import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.PreferenceControllerTestHelper;
import com.android.car.settings.testutils.ShadowBluetoothAdapter;
import com.android.settingslib.bluetooth.BluetoothDeviceFilter;
import com.android.settingslib.bluetooth.CachedBluetoothDevice;
import com.android.settingslib.bluetooth.CachedBluetoothDeviceManager;
import com.android.settingslib.bluetooth.LocalBluetoothManager;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.Shadows;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.util.ReflectionHelpers;

import java.util.Arrays;
import java.util.Collections;

/** Unit test for {@link BluetoothDevicesGroupPreferenceController}. */
@RunWith(AndroidJUnit4.class)
public class BluetoothDevicesGroupPreferenceControllerTest {

    @Mock
    private BluetoothDeviceFilter.Filter mFilter;
    @Mock
    private CachedBluetoothDevice mCachedDevice1;
    @Mock
    private CachedBluetoothDevice mCachedDevice2;
    @Mock
    private CachedBluetoothDeviceManager mCachedDeviceManager;
    private CachedBluetoothDeviceManager mSaveRealCachedDeviceManager;
    private LocalBluetoothManager mLocalBluetoothManager;
    private BluetoothDevice mDevice1;
    private BluetoothDevice mDevice2;
    private PreferenceGroup mPreferenceGroup;
    private TestBluetoothDevicesGroupPreferenceController mController;
    private Context mContext;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mContext = InstrumentationRegistry.getInstrumentation().getContext();

        mLocalBluetoothManager = LocalBluetoothManager.getInstance(mContext, /* onInitCallback= */
                null);
        mSaveRealCachedDeviceManager = mLocalBluetoothManager.getCachedDeviceManager();
        ReflectionHelpers.setField(mLocalBluetoothManager, "mCachedDeviceManager",
                mCachedDeviceManager);

        // Make sure controller is available.
        Shadows.shadowOf(mContext.getPackageManager()).setSystemFeature(
                FEATURE_BLUETOOTH, /* supported= */ true);
        mContext.getSystemService(BluetoothManager.class).getAdapter().enable();
        getShadowBluetoothAdapter().setState(BluetoothAdapter.STATE_ON);

        mDevice1 = mContext.getSystemService(
                BluetoothManager.class).getAdapter().getRemoteDevice("00:11:22:33:AA:BB");
        when(mCachedDevice1.getDevice()).thenReturn(mDevice1);
        when(mCachedDevice1.getGroupId()).thenReturn(BluetoothCsipSetCoordinator.GROUP_ID_INVALID);
        mDevice2 = mContext.getSystemService(
                BluetoothManager.class).getAdapter().getRemoteDevice(
                "BB:AA:33:22:11:00");
        when(mCachedDevice2.getDevice()).thenReturn(mDevice2);
        when(mCachedDevice2.getGroupId()).thenReturn(BluetoothCsipSetCoordinator.GROUP_ID_INVALID);

        mPreferenceGroup = new PreferenceCategory(mContext);
        PreferenceControllerTestHelper<TestBluetoothDevicesGroupPreferenceController>
                controllerHelper = new PreferenceControllerTestHelper<>(mContext,
                TestBluetoothDevicesGroupPreferenceController.class);
        mController = controllerHelper.getController();
        mController.setDeviceFilter(mFilter);
        controllerHelper.setPreference(mPreferenceGroup);
        controllerHelper.markState(Lifecycle.State.STARTED);
    }

    @After
    public void tearDown() {
        ShadowBluetoothAdapter.reset();
        ReflectionHelpers.setField(mLocalBluetoothManager, "mCachedDeviceManager",
                mSaveRealCachedDeviceManager);
    }

    @Test
    public void refreshUi_filterMatch_addsToGroup() {
        when(mCachedDeviceManager.getCachedDevicesCopy()).thenReturn(
                Collections.singletonList(mCachedDevice1));
        when(mFilter.matches(mDevice1)).thenReturn(true);

        mController.refreshUi();

        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(1);
        BluetoothDevicePreference devicePreference =
                (BluetoothDevicePreference) mPreferenceGroup.getPreference(0);
        assertThat(devicePreference.getCachedDevice()).isEqualTo(mCachedDevice1);
    }

    @Test
    public void refreshUi_filterMatch_addsToPreferenceMap() {
        when(mCachedDeviceManager.getCachedDevicesCopy()).thenReturn(
                Collections.singletonList(mCachedDevice1));
        when(mFilter.matches(mDevice1)).thenReturn(true);

        mController.refreshUi();

        BluetoothDevicePreference devicePreference =
                (BluetoothDevicePreference) mPreferenceGroup.getPreference(0);
        assertThat(mController.getPreferenceMap()).containsEntry(devicePreference.getCachedDevice(),
                devicePreference);
    }

    @Test
    public void refreshUi_filterMismatch_removesFromGroup() {
        when(mCachedDeviceManager.getCachedDevicesCopy()).thenReturn(
                Collections.singletonList(mCachedDevice1));
        when(mFilter.matches(mDevice1)).thenReturn(true);
        mController.refreshUi();
        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(1);
        BluetoothDevicePreference devicePreference =
                (BluetoothDevicePreference) mPreferenceGroup.getPreference(0);
        assertThat(devicePreference.getCachedDevice()).isEqualTo(mCachedDevice1);

        when(mFilter.matches(mDevice1)).thenReturn(false);
        mController.refreshUi();

        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(0);
    }

    @Test
    public void refreshUi_filterMismatch_removesFromPreferenceMap() {
        when(mCachedDeviceManager.getCachedDevicesCopy()).thenReturn(
                Collections.singletonList(mCachedDevice1));
        when(mFilter.matches(mDevice1)).thenReturn(true);
        mController.refreshUi();
        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(1);
        BluetoothDevicePreference devicePreference =
                (BluetoothDevicePreference) mPreferenceGroup.getPreference(0);
        assertThat(devicePreference.getCachedDevice()).isEqualTo(mCachedDevice1);

        when(mFilter.matches(mDevice1)).thenReturn(false);
        mController.refreshUi();

        assertThat(mController.getPreferenceMap()).doesNotContainKey(mCachedDevice1);
    }

    @Test
    public void refreshUi_noDevices_hidesGroup() {
        mController.refreshUi();

        assertThat(mPreferenceGroup.isVisible()).isFalse();
    }

    @Test
    public void refreshUi_devices_showsGroup() {
        when(mCachedDeviceManager.getCachedDevicesCopy()).thenReturn(
                Collections.singletonList(mCachedDevice1));
        when(mFilter.matches(mDevice1)).thenReturn(true);

        mController.refreshUi();

        assertThat(mPreferenceGroup.isVisible()).isTrue();
    }

    @Test
    public void onBluetoothStateChanged_turningOff_clearsPreferences() {
        when(mCachedDeviceManager.getCachedDevicesCopy()).thenReturn(
                Collections.singletonList(mCachedDevice1));
        when(mFilter.matches(mDevice1)).thenReturn(true);
        mController.refreshUi();
        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(1);

        mController.onBluetoothStateChanged(BluetoothAdapter.STATE_TURNING_OFF);

        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(0);
        assertThat(mController.getPreferenceMap()).isEmpty();
    }

    @Test
    public void onDeviceAdded_refreshesUi() {
        when(mCachedDeviceManager.getCachedDevicesCopy()).thenReturn(
                Collections.singletonList(mCachedDevice1));
        when(mFilter.matches(mDevice1)).thenReturn(true);

        mController.onDeviceAdded(mCachedDevice1);

        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(1);
        BluetoothDevicePreference devicePreference =
                (BluetoothDevicePreference) mPreferenceGroup.getPreference(0);
        assertThat(devicePreference.getCachedDevice()).isEqualTo(mCachedDevice1);
    }

    @Test
    public void onDeviceDeleted_refreshesUi() {
        when(mCachedDeviceManager.getCachedDevicesCopy()).thenReturn(
                Arrays.asList(mCachedDevice1, mCachedDevice2));
        when(mFilter.matches(any(BluetoothDevice.class))).thenReturn(true);
        mController.refreshUi();
        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(2);

        when(mCachedDeviceManager.getCachedDevicesCopy()).thenReturn(
                Collections.singletonList(mCachedDevice2));
        mController.onDeviceDeleted(mCachedDevice1);

        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(1);
        BluetoothDevicePreference devicePreference =
                (BluetoothDevicePreference) mPreferenceGroup.getPreference(0);
        assertThat(devicePreference.getCachedDevice()).isEqualTo(mCachedDevice2);
    }

    @Test
    public void onDeviceDeleted_lastDevice_hidesGroup() {
        when(mCachedDeviceManager.getCachedDevicesCopy()).thenReturn(
                Collections.singletonList(mCachedDevice1));
        when(mFilter.matches(any(BluetoothDevice.class))).thenReturn(true);
        mController.refreshUi();

        when(mCachedDeviceManager.getCachedDevicesCopy()).thenReturn(Collections.emptyList());
        mController.onDeviceDeleted(mCachedDevice1);

        assertThat(mPreferenceGroup.isVisible()).isFalse();
    }

    @Test
    public void preferenceClicked_callsOnDeviceClicked() {
        when(mCachedDeviceManager.getCachedDevicesCopy()).thenReturn(
                Arrays.asList(mCachedDevice1, mCachedDevice2));
        when(mFilter.matches(any(BluetoothDevice.class))).thenReturn(true);
        mController.refreshUi();
        BluetoothDevicePreference devicePreference =
                (BluetoothDevicePreference) mPreferenceGroup.getPreference(1);

        devicePreference.performClick();

        assertThat(mController.getClickedDevice()).isEqualTo(devicePreference.getCachedDevice());
    }

    @Test
    public void preferenceClicked_handled() {
        when(mCachedDeviceManager.getCachedDevicesCopy()).thenReturn(
                Arrays.asList(mCachedDevice1, mCachedDevice2));
        when(mFilter.matches(any(BluetoothDevice.class))).thenReturn(true);
        mController.refreshUi();
        BluetoothDevicePreference devicePreference =
                (BluetoothDevicePreference) mPreferenceGroup.getPreference(1);

        assertThat(devicePreference.getOnPreferenceClickListener().onPreferenceClick(
                devicePreference)).isTrue();
    }

    @Test
    public void refreshUi_subDevice_isFilteredOut() {
        when(mCachedDeviceManager.getCachedDevicesCopy()).thenReturn(
                Arrays.asList(mCachedDevice1, mCachedDevice2));
        when(mFilter.matches(any(BluetoothDevice.class))).thenReturn(true);
        when(mCachedDeviceManager.isSubDevice(mDevice2)).thenReturn(true);

        mController.refreshUi();

        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(1);
        BluetoothDevicePreference devicePreference =
                (BluetoothDevicePreference) mPreferenceGroup.getPreference(0);
        assertThat(devicePreference.getCachedDevice()).isEqualTo(mCachedDevice1);
    }

    @Test
    public void refreshUi_duplicateCsipGroupDevice_isFilteredOut() {
        when(mCachedDeviceManager.getCachedDevicesCopy()).thenReturn(
                Arrays.asList(mCachedDevice1, mCachedDevice2));
        when(mFilter.matches(any(BluetoothDevice.class))).thenReturn(true);
        when(mCachedDevice1.getGroupId()).thenReturn(10);
        when(mCachedDevice2.getGroupId()).thenReturn(10);

        mController.refreshUi();

        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(1);
        BluetoothDevicePreference devicePreference =
                (BluetoothDevicePreference) mPreferenceGroup.getPreference(0);
        assertThat(devicePreference.getCachedDevice()).isEqualTo(mCachedDevice1);
    }

    private ShadowBluetoothAdapter getShadowBluetoothAdapter() {
        return (ShadowBluetoothAdapter) Shadow.extract(
                mContext.getSystemService(
                        BluetoothManager.class).getAdapter());
    }

    /** Concrete impl of {@link BluetoothDevicesGroupPreferenceController} for testing. */
    private static class TestBluetoothDevicesGroupPreferenceController extends
            BluetoothDevicesGroupPreferenceController {

        private BluetoothDeviceFilter.Filter mFilter;
        private CachedBluetoothDevice mClickedDevice;

        TestBluetoothDevicesGroupPreferenceController(Context context, String preferenceKey,
                FragmentController fragmentController, CarUxRestrictions uxRestrictions) {
            super(context, preferenceKey, fragmentController, uxRestrictions);
        }

        @Override
        protected BluetoothDeviceFilter.Filter getDeviceFilter() {
            return mFilter;
        }

        void setDeviceFilter(BluetoothDeviceFilter.Filter filter) {
            mFilter = filter;
        }

        @Override
        protected void onDeviceClicked(CachedBluetoothDevice cachedDevice) {
            mClickedDevice = cachedDevice;
        }

        CachedBluetoothDevice getClickedDevice() {
            return mClickedDevice;
        }
    }
}
