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

package com.android.car.settings.applications.specialaccess.computercontrol;

import static com.android.car.settings.common.PreferenceController.AVAILABLE;
import static com.android.car.settings.common.PreferenceController.CONDITIONALLY_UNAVAILABLE;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

import android.car.drivingstate.CarUxRestrictions;
import android.companion.virtual.VirtualDeviceManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.UserHandle;
import android.platform.test.flag.junit.SetFlagsRule;

import androidx.lifecycle.LifecycleOwner;
import androidx.preference.Preference;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.settings.Flags;
import com.android.car.settings.R;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.PreferenceControllerTestUtil;
import com.android.car.settings.testutils.TestLifecycleOwner;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.List;

@RunWith(AndroidJUnit4.class)
public class ComputerControlSpecialAccessPreferenceControllerTest {

    @Rule
    public final SetFlagsRule mSetFlagsRule = new SetFlagsRule();

    private Context mContext = spy(ApplicationProvider.getApplicationContext());
    private LifecycleOwner mLifecycleOwner;
    private Preference mPreference;
    private ComputerControlSpecialAccessPreferenceController mPreferenceController;
    private CarUxRestrictions mCarUxRestrictions;

    @Mock
    private FragmentController mMockFragmentController;
    @Mock
    private PackageManager mMockPackageManager;
    @Mock
    private VirtualDeviceManager mMockVirtualDeviceManager;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mSetFlagsRule.enableFlags(Flags.FLAG_COMPUTER_CONTROL_PERMISSIONS);
        mLifecycleOwner = new TestLifecycleOwner();
        when(mContext.getPackageManager()).thenReturn(mMockPackageManager);

        mCarUxRestrictions = new CarUxRestrictions.Builder(
                /* reqOpt= */ true,
                CarUxRestrictions.UX_RESTRICTIONS_BASELINE,
                /* timestamp= */ 0).build();
    }

    @Test
    public void getAvailabilityStatus_vdmNull_returnsConditionallyUnavailable() {
        mPreferenceController = new ComputerControlSpecialAccessPreferenceController(mContext,
                /* preferenceKey= */ "key", mMockFragmentController,
                mCarUxRestrictions, /* virtualDeviceManager= */ null);

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(
                CONDITIONALLY_UNAVAILABLE);
    }

    @Test
    public void getAvailabilityStatus_noApps_returnsConditionallyUnavailable() {
        when(mMockPackageManager.getPackagesHoldingPermissions(any(), anyInt()))
                .thenReturn(new ArrayList<>());
        setUpPreferenceController();

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(
                CONDITIONALLY_UNAVAILABLE);
    }

    @Test
    public void getAvailabilityStatus_hasAgentApproved_returnsAvailable() {
        List<PackageInfo> packages = new ArrayList<>();
        PackageInfo packageInfo = new PackageInfo();
        packageInfo.packageName = "agent.package";
        packageInfo.applicationInfo = new ApplicationInfo();
        packageInfo.applicationInfo.packageName = "agent.package";
        packageInfo.applicationInfo.uid = UserHandle.getUid(UserHandle.myUserId(), 12345);
        packages.add(packageInfo);

        when(mMockPackageManager.getPackagesHoldingPermissions(any(), anyInt()))
                .thenReturn(packages);
        when(mMockVirtualDeviceManager.isPackageApprovedToRunComputerControlAutomation(
                eq(packageInfo.packageName), anyInt())).thenReturn(true);

        setUpPreferenceController();

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(AVAILABLE);
    }

    @Test
    public void getAvailabilityStatus_hasAgentNotPermission_returnsConditionallyUnavailable() {
        when(mMockPackageManager.getPackagesHoldingPermissions(any(), anyInt()))
                .thenReturn(new ArrayList<>());
        setUpPreferenceController();

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(
                CONDITIONALLY_UNAVAILABLE);
    }

    @Test
    public void getAvailabilityStatus_hasAgentNotApproved_returnsConditionallyUnavailable() {
        List<PackageInfo> packages = new ArrayList<>();
        PackageInfo packageInfo = new PackageInfo();
        packageInfo.packageName = "agent.package";
        packageInfo.applicationInfo = new ApplicationInfo();
        packageInfo.applicationInfo.packageName = "agent.package";
        packageInfo.applicationInfo.uid = UserHandle.getUid(UserHandle.myUserId(), 12345);
        packages.add(packageInfo);

        when(mMockPackageManager.getPackagesHoldingPermissions(any(), anyInt()))
                .thenReturn(packages);
        when(mMockVirtualDeviceManager.isPackageApprovedToRunComputerControlAutomation(
                eq(packageInfo.packageName), anyInt())).thenReturn(false);

        setUpPreferenceController();

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(
                CONDITIONALLY_UNAVAILABLE);
    }

    @Test
    public void getAvailabilityStatus_flagDisabled_returnsConditionallyUnavailable() {
        mSetFlagsRule.disableFlags(Flags.FLAG_COMPUTER_CONTROL_PERMISSIONS);
        List<PackageInfo> packages = new ArrayList<>();
        PackageInfo packageInfo = new PackageInfo();
        packageInfo.packageName = "agent.package";
        packageInfo.applicationInfo = new ApplicationInfo();
        packageInfo.applicationInfo.packageName = "agent.package";
        packageInfo.applicationInfo.uid = UserHandle.getUid(UserHandle.myUserId(), 12345);
        packages.add(packageInfo);

        when(mMockPackageManager.getPackagesHoldingPermissions(any(), anyInt()))
                .thenReturn(packages);
        when(mMockVirtualDeviceManager.isPackageApprovedToRunComputerControlAutomation(
                eq(packageInfo.packageName), anyInt())).thenReturn(true);

        setUpPreferenceController();

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(
                CONDITIONALLY_UNAVAILABLE);
    }

    @Test
    public void updateState_setsSummary() {
        setUpPreferenceController();
        mPreferenceController.updateState(mPreference);
        assertThat(mPreference.getSummary()).isEqualTo(
                mContext.getString(R.string.computer_control_automation_page_summary));
    }

    private void setUpPreferenceController() {
        mPreferenceController = new ComputerControlSpecialAccessPreferenceController(mContext,
                /* preferenceKey= */ "key", mMockFragmentController,
                mCarUxRestrictions, mMockVirtualDeviceManager);

        mPreference = new Preference(mContext);
        PreferenceControllerTestUtil.assignPreference(mPreferenceController, mPreference);
        mPreferenceController.onCreate(mLifecycleOwner);
    }
}
