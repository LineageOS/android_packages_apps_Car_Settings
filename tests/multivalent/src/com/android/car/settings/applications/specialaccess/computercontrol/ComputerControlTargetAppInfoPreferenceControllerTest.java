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
import android.companion.virtual.computercontrol.ComputerControlConsentManager;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RunWith(AndroidJUnit4.class)
public class ComputerControlTargetAppInfoPreferenceControllerTest {

    @Rule
    public final SetFlagsRule mSetFlagsRule = new SetFlagsRule();

    private static final String PACKAGE_NAME = "target.package";

    private Context mContext = spy(ApplicationProvider.getApplicationContext());
    private LifecycleOwner mLifecycleOwner;
    private Preference mPreference;
    private ComputerControlTargetAppInfoPreferenceController mPreferenceController;
    private CarUxRestrictions mCarUxRestrictions;
    private ApplicationInfo mAppInfo;

    @Mock
    private FragmentController mMockFragmentController;
    @Mock
    private VirtualDeviceManager mMockVirtualDeviceManager;
    @Mock
    private ComputerControlConsentManager mMockConsentManager;
    @Mock
    private PackageManager mMockPackageManager;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mSetFlagsRule.enableFlags(Flags.FLAG_COMPUTER_CONTROL_PERMISSIONS);
        mLifecycleOwner = new TestLifecycleOwner();

        mCarUxRestrictions = new CarUxRestrictions.Builder(
                /* reqOpt= */ true,
                CarUxRestrictions.UX_RESTRICTIONS_BASELINE,
                /* timestamp= */ 0).build();

        mAppInfo = new ApplicationInfo();
        mAppInfo.packageName = PACKAGE_NAME;
        mAppInfo.uid = UserHandle.getUid(UserHandle.myUserId(), 12345);

        when(mMockVirtualDeviceManager.getComputerControlConsentManager())
                .thenReturn(mMockConsentManager);
    }

    @Test
    public void getAvailabilityStatus_targetable_returnsAvailable() {
        when(mMockVirtualDeviceManager.isPackageTargetableForComputerControlAutomation(
                eq(PACKAGE_NAME), anyInt())).thenReturn(true);

        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(AVAILABLE);
    }

    @Test
    public void getAvailabilityStatus_notTargetable_returnsConditionallyUnavailable() {
        when(mMockVirtualDeviceManager.isPackageTargetableForComputerControlAutomation(
                eq(PACKAGE_NAME), anyInt())).thenReturn(false);

        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(
                CONDITIONALLY_UNAVAILABLE);
    }

    @Test
    public void getAvailabilityStatus_notTargetableButHasConsent_returnsAvailable() {
        when(mMockVirtualDeviceManager.isPackageTargetableForComputerControlAutomation(
                eq(PACKAGE_NAME), anyInt())).thenReturn(false);

        List<PackageInfo> holdingPackages = new ArrayList<>();
        PackageInfo agentApp = new PackageInfo();
        agentApp.packageName = "agent.package";
        agentApp.applicationInfo = new ApplicationInfo();
        agentApp.applicationInfo.packageName = "agent.package";
        agentApp.applicationInfo.uid = 10001;
        holdingPackages.add(agentApp);

        when(mMockPackageManager.getPackagesHoldingPermissions(any(), anyInt()))
                .thenReturn(holdingPackages);

        Map<String, Integer> consents = new HashMap<>();
        consents.put(PACKAGE_NAME, ComputerControlConsentManager.ALLOWED);
        when(mMockConsentManager.getUserConsents(eq(agentApp.applicationInfo.uid),
                eq("agent.package"))).thenReturn(consents);

        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(AVAILABLE);
    }

    @Test
    public void getAvailabilityStatus_notTargetableAndNoConsent_returnsConditionallyUnavailable() {
        when(mMockVirtualDeviceManager.isPackageTargetableForComputerControlAutomation(
                eq(PACKAGE_NAME), anyInt())).thenReturn(false);

        List<PackageInfo> holdingPackages = new ArrayList<>();
        PackageInfo agentApp = new PackageInfo();
        agentApp.packageName = "agent.package";
        agentApp.applicationInfo = new ApplicationInfo();
        agentApp.applicationInfo.packageName = "agent.package";
        agentApp.applicationInfo.uid = 10001;
        holdingPackages.add(agentApp);

        when(mMockPackageManager.getPackagesHoldingPermissions(any(), anyInt()))
                .thenReturn(holdingPackages);

        Map<String, Integer> consents = new HashMap<>();
        // No consent for PACKAGE_NAME
        when(mMockConsentManager.getUserConsents(eq(agentApp.applicationInfo.uid),
                eq("agent.package"))).thenReturn(consents);

        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(
                CONDITIONALLY_UNAVAILABLE);
    }

    @Test
    public void updateState_noAllowed_setsFallbackSummary() {
        when(mMockPackageManager.getPackagesHoldingPermissions(any(), anyInt()))
                .thenReturn(new ArrayList<>());

        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);
        mPreferenceController.updateState(mPreference);

        assertThat(mPreference.getSummary()).isEqualTo(
                mContext.getString(R.string.computer_control_automation_no_agents_allowed));
    }

    @Test
    public void updateState_hasAllowed_setsPluralSummary() {
        List<PackageInfo> holdingPackages = new ArrayList<>();
        PackageInfo agentApp = new PackageInfo();
        agentApp.packageName = "agent.package";
        agentApp.applicationInfo = new ApplicationInfo();
        agentApp.applicationInfo.packageName = "agent.package";
        agentApp.applicationInfo.uid = 10001;
        holdingPackages.add(agentApp);

        when(mMockPackageManager.getPackagesHoldingPermissions(any(), anyInt()))
                .thenReturn(holdingPackages);

        Map<String, Integer> consents = new HashMap<>();
        consents.put(PACKAGE_NAME, ComputerControlConsentManager.ALLOWED);
        when(mMockConsentManager.getUserConsents(eq(agentApp.applicationInfo.uid),
                eq("agent.package"))).thenReturn(consents);

        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);
        mPreferenceController.updateState(mPreference);

        assertThat(mPreference.getSummary()).isNotNull();
        assertThat(mPreference.getSummary().toString()).contains("assistant");
    }

    @Test
    public void updateState_hasDefaultConsent_setsPluralSummary() {
        List<PackageInfo> holdingPackages = new ArrayList<>();
        PackageInfo agentApp = new PackageInfo();
        agentApp.packageName = "agent.package";
        agentApp.applicationInfo = new ApplicationInfo();
        agentApp.applicationInfo.packageName = "agent.package";
        agentApp.applicationInfo.uid = 10001;
        holdingPackages.add(agentApp);

        when(mMockPackageManager.getPackagesHoldingPermissions(any(), anyInt()))
                .thenReturn(holdingPackages);

        Map<String, Integer> consents = new HashMap<>();
        consents.put(PACKAGE_NAME, ComputerControlConsentManager.DEFAULT);
        when(mMockConsentManager.getUserConsents(eq(agentApp.applicationInfo.uid),
                eq("agent.package"))).thenReturn(consents);

        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);
        mPreferenceController.updateState(mPreference);

        assertThat(mPreference.getSummary()).isNotNull();
        assertThat(mPreference.getSummary().toString()).contains("assistant");
    }

    @Test
    public void updateState_hasNotAllowedConsent_setsPluralSummary() {
        List<PackageInfo> holdingPackages = new ArrayList<>();
        PackageInfo agentApp = new PackageInfo();
        agentApp.packageName = "agent.package";
        agentApp.applicationInfo = new ApplicationInfo();
        agentApp.applicationInfo.packageName = "agent.package";
        agentApp.applicationInfo.uid = 10001;
        holdingPackages.add(agentApp);

        when(mMockPackageManager.getPackagesHoldingPermissions(any(), anyInt()))
                .thenReturn(holdingPackages);

        Map<String, Integer> consents = new HashMap<>();
        consents.put(PACKAGE_NAME, ComputerControlConsentManager.NOT_ALLOWED);
        when(mMockConsentManager.getUserConsents(eq(agentApp.applicationInfo.uid),
                eq("agent.package"))).thenReturn(consents);

        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);
        mPreferenceController.updateState(mPreference);

        assertThat(mPreference.getSummary()).isNotNull();
        assertThat(mPreference.getSummary().toString()).contains("assistant");
    }

    private void setUpPreferenceController() {
        mPreferenceController = new ComputerControlTargetAppInfoPreferenceController(mContext,
                /* preferenceKey= */ "key", mMockFragmentController,
                mCarUxRestrictions, mMockVirtualDeviceManager, mMockPackageManager);

        mPreference = new Preference(mContext);
        PreferenceControllerTestUtil.assignPreference(mPreferenceController, mPreference);
        mPreferenceController.onCreate(mLifecycleOwner);
    }
}
