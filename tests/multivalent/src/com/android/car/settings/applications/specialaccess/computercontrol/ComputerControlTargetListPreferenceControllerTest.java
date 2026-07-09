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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.app.role.RoleManager;
import android.car.drivingstate.CarUxRestrictions;
import android.companion.virtual.VirtualDeviceManager;
import android.companion.virtual.computercontrol.ComputerControlConsentManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.UserHandle;
import android.os.UserManager;

import androidx.lifecycle.LifecycleOwner;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.settings.R;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.LogicalPreferenceGroup;
import com.android.car.settings.common.PreferenceControllerTestUtil;
import com.android.car.settings.testutils.TestLifecycleOwner;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RunWith(AndroidJUnit4.class)
public class ComputerControlTargetListPreferenceControllerTest {

    private static final String TARGET_PACKAGE = "target.package";
    private static final String AGENT_PACKAGE_1 = "agent.package.1";
    private static final String AGENT_PACKAGE_2 = "agent.package.2";

    private Context mContext = spy(ApplicationProvider.getApplicationContext());
    private LifecycleOwner mLifecycleOwner;
    private LogicalPreferenceGroup mPreferenceGroup;
    private ComputerControlTargetListPreferenceController mPreferenceController;
    private CarUxRestrictions mCarUxRestrictions;
    private ApplicationInfo mAppInfo;

    @Mock
    private FragmentController mMockFragmentController;
    @Mock
    private PackageManager mMockPackageManager;
    @Mock
    private VirtualDeviceManager mMockVirtualDeviceManager;
    @Mock
    private ComputerControlConsentManager mMockConsentManager;
    @Mock
    private RoleManager mMockRoleManager;
    @Mock
    private UserManager mMockUserManager;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.initMocks(this);
        mLifecycleOwner = new TestLifecycleOwner();

        mCarUxRestrictions = new CarUxRestrictions.Builder(
                /* reqOpt= */ true,
                CarUxRestrictions.UX_RESTRICTIONS_BASELINE,
                /* timestamp= */ 0).build();

        mAppInfo = new ApplicationInfo();
        mAppInfo.packageName = TARGET_PACKAGE;
        mAppInfo.uid = UserHandle.getUid(UserHandle.myUserId(), 12345);

        when(mMockVirtualDeviceManager.getComputerControlConsentManager())
                .thenReturn(mMockConsentManager);

        PreferenceManager preferenceManager = new PreferenceManager(mContext);
        PreferenceScreen screen = preferenceManager.createPreferenceScreen(mContext);
        mPreferenceGroup = new LogicalPreferenceGroup(mContext);
        screen.addPreference(mPreferenceGroup);
    }

    @Test
    public void getAvailabilityStatus_vdmNull_returnsConditionallyUnavailable() {
        mPreferenceController = new ComputerControlTargetListPreferenceController(mContext,
                /* preferenceKey= */ "key", mMockFragmentController,
                mCarUxRestrictions, /* virtualDeviceManager= */ null, mMockPackageManager,
                mMockRoleManager, mMockUserManager);
        mPreferenceController.setApplicationInfo(mAppInfo);

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(
                CONDITIONALLY_UNAVAILABLE);
    }

    @Test
    public void getAvailabilityStatus_appInfoNull_returnsConditionallyUnavailable() {
        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(null);

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(
                CONDITIONALLY_UNAVAILABLE);
    }

    @Test
    public void getAvailabilityStatus_vdmAndAppInfoValid_returnsAvailable() {
        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(AVAILABLE);
    }

    @Test
    public void updateState_populatesPreferences() throws Exception {
        List<PackageInfo> packageInfos = new ArrayList<>();
        ApplicationInfo agentApp1 = new ApplicationInfo();
        agentApp1.packageName = AGENT_PACKAGE_1;
        agentApp1.uid = 10001;
        PackageInfo pkg1 = new PackageInfo();
        pkg1.packageName = AGENT_PACKAGE_1;
        pkg1.applicationInfo = agentApp1;

        ApplicationInfo agentApp2 = new ApplicationInfo();
        agentApp2.packageName = AGENT_PACKAGE_2;
        agentApp2.uid = 10002;
        PackageInfo pkg2 = new PackageInfo();
        pkg2.packageName = AGENT_PACKAGE_2;
        pkg2.applicationInfo = agentApp2;

        packageInfos.add(pkg1);
        packageInfos.add(pkg2);

        when(mMockPackageManager.getPackagesHoldingPermissions(
                any(String[].class), eq(0))).thenReturn(packageInfos);

        Map<String, Integer> agent1Consents = new HashMap<>();
        agent1Consents.put(TARGET_PACKAGE, ComputerControlConsentManager.ALLOWED);
        when(mMockConsentManager.getUserConsents(eq(agentApp1.uid), eq(AGENT_PACKAGE_1)))
                .thenReturn(agent1Consents);

        Map<String, Integer> agent2Consents = new HashMap<>();
        agent2Consents.put(TARGET_PACKAGE, ComputerControlConsentManager.NOT_ALLOWED);
        when(mMockConsentManager.getUserConsents(eq(agentApp2.uid), eq(AGENT_PACKAGE_2)))
                .thenReturn(agent2Consents);

        List<String> defaultAssistants = new ArrayList<>();
        defaultAssistants.add(AGENT_PACKAGE_1);
        when(mMockRoleManager.getRoleHoldersAsUser(
                eq(RoleManager.ROLE_ASSISTANT), any(UserHandle.class)))
                .thenReturn(defaultAssistants);

        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);
        mPreferenceController.updateState(mPreferenceGroup);

        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(3);

        Preference descriptionPref = mPreferenceGroup.getPreference(0);
        assertThat(descriptionPref.getSummary()).isEqualTo(
                mContext.getString(
                        R.string.computer_control_automation_target_list_header,
                        "target.package"));

        PreferenceCategory defaultCategory = (PreferenceCategory) mPreferenceGroup.getPreference(1);
        assertThat(defaultCategory.getTitle()).isEqualTo(
                mContext.getString(R.string.computer_control_automation_default_digital_assistant));
        assertThat(defaultCategory.getPreferenceCount()).isEqualTo(1);
        Preference pref1 = defaultCategory.getPreference(0);
        assertThat(pref1.getSummary()).isEqualTo(
                mContext.getString(R.string.computer_control_consent_allowed));

        PreferenceCategory otherCategory = (PreferenceCategory) mPreferenceGroup.getPreference(2);
        assertThat(otherCategory.getTitle()).isEqualTo(
                mContext.getString(R.string.computer_control_automation_other_digital_assistants));
        assertThat(otherCategory.getPreferenceCount()).isEqualTo(1);
        Preference pref2 = otherCategory.getPreference(0);
        assertThat(pref2.getSummary()).isEqualTo(
                mContext.getString(R.string.computer_control_consent_not_allowed));
    }

    @Test
    public void updateState_defaultConsent_showsEmptyPreference() throws Exception {
        List<PackageInfo> packageInfos = new ArrayList<>();
        ApplicationInfo agentApp1 = new ApplicationInfo();
        agentApp1.packageName = AGENT_PACKAGE_1;
        agentApp1.uid = 10001;
        PackageInfo pkg1 = new PackageInfo();
        pkg1.packageName = AGENT_PACKAGE_1;
        pkg1.applicationInfo = agentApp1;
        packageInfos.add(pkg1);

        when(mMockPackageManager.getPackagesHoldingPermissions(
                any(String[].class), eq(0))).thenReturn(packageInfos);
        when(mMockConsentManager.getUserConsents(eq(agentApp1.uid), eq(AGENT_PACKAGE_1)))
                .thenReturn(Collections.emptyMap());

        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);
        mPreferenceController.updateState(mPreferenceGroup);

        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(2);
        Preference pref = mPreferenceGroup.getPreference(1);
        assertThat(pref.getTitle()).isEqualTo(
                mContext.getString(
                        R.string.computer_control_automation_agent_list_of_target_empty_title,
                        "target.package"));
    }

    @Test
    public void updateState_emptyPackages_showsEmptyPreference() throws Exception {
        when(mMockPackageManager.getPackagesHoldingPermissions(
                any(String[].class), eq(0))).thenReturn(Collections.emptyList());

        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);
        mPreferenceController.updateState(mPreferenceGroup);

        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(2);
        Preference pref = mPreferenceGroup.getPreference(1);
        assertThat(pref.getTitle()).isEqualTo(
                mContext.getString(
                        R.string.computer_control_automation_agent_list_of_target_empty_title,
                        "target.package"));
    }

    @Test
    public void updateState_nullApplicationInfo_ignored() throws Exception {
        List<PackageInfo> packageInfos = new ArrayList<>();
        PackageInfo pkg1 = new PackageInfo();
        pkg1.packageName = AGENT_PACKAGE_1;
        pkg1.applicationInfo = null; // Null app info
        packageInfos.add(pkg1);

        when(mMockPackageManager.getPackagesHoldingPermissions(
                any(String[].class), eq(0))).thenReturn(packageInfos);

        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);
        mPreferenceController.updateState(mPreferenceGroup);

        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(2);
        Preference pref = mPreferenceGroup.getPreference(1);
        assertThat(pref.getTitle()).isEqualTo(
                mContext.getString(
                        R.string.computer_control_automation_agent_list_of_target_empty_title,
                        "target.package"));
    }

    @Test
    public void preferenceClicked_launchesConsentDetailsFragment() throws Exception {
        List<PackageInfo> packageInfos = new ArrayList<>();
        ApplicationInfo agentApp1 = new ApplicationInfo();
        agentApp1.packageName = AGENT_PACKAGE_1;
        agentApp1.uid = 10001;
        PackageInfo pkg1 = new PackageInfo();
        pkg1.packageName = AGENT_PACKAGE_1;
        pkg1.applicationInfo = agentApp1;
        packageInfos.add(pkg1);

        when(mMockPackageManager.getPackagesHoldingPermissions(
                any(String[].class), eq(0))).thenReturn(packageInfos);

        Map<String, Integer> agent1Consents = new HashMap<>();
        agent1Consents.put(TARGET_PACKAGE, ComputerControlConsentManager.ALLOWED);
        when(mMockConsentManager.getUserConsents(eq(agentApp1.uid), eq(AGENT_PACKAGE_1)))
                .thenReturn(agent1Consents);

        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);
        mPreferenceController.updateState(mPreferenceGroup);

        PreferenceCategory defaultCategory = (PreferenceCategory) mPreferenceGroup.getPreference(1);
        Preference pref = defaultCategory.getPreference(0);
        assertThat(pref.isSelectable()).isTrue();
        pref.performClick();

        verify(mMockFragmentController).launchFragment(
                any(ComputerControlConsentDetailsFragment.class));
    }


    private void setUpPreferenceController() {
        mPreferenceController = new ComputerControlTargetListPreferenceController(mContext,
                /* preferenceKey= */ "key", mMockFragmentController,
                mCarUxRestrictions, mMockVirtualDeviceManager, mMockPackageManager,
                mMockRoleManager, mMockUserManager);

        PreferenceControllerTestUtil.assignPreference(mPreferenceController, mPreferenceGroup);
        mPreferenceController.onCreate(mLifecycleOwner);
    }
}
