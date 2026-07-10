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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.car.drivingstate.CarUxRestrictions;
import android.companion.virtual.VirtualDeviceManager;
import android.companion.virtual.computercontrol.ComputerControlConsentManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.UserHandle;

import androidx.lifecycle.LifecycleOwner;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.settings.R;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.PreferenceControllerTestUtil;
import com.android.car.settings.testutils.TestLifecycleOwner;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@RunWith(AndroidJUnit4.class)
public class ComputerControlAgentListPreferenceControllerTest {

    private static final String AGENT_PACKAGE = "agent.package";
    private static final String TARGET_PACKAGE_1 = "target.package.1";
    private static final String TARGET_PACKAGE_2 = "target.package.2";

    private Context mContext = spy(ApplicationProvider.getApplicationContext());
    private LifecycleOwner mLifecycleOwner;
    private PreferenceCategory mPreferenceGroup;
    private ComputerControlAgentListPreferenceController mPreferenceController;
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

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.initMocks(this);
        mLifecycleOwner = new TestLifecycleOwner();

        mCarUxRestrictions = new CarUxRestrictions.Builder(
                /* reqOpt= */ true,
                CarUxRestrictions.UX_RESTRICTIONS_BASELINE,
                /* timestamp= */ 0).build();

        mAppInfo = new ApplicationInfo();
        mAppInfo.packageName = AGENT_PACKAGE;
        mAppInfo.uid = UserHandle.getUid(UserHandle.myUserId(), 12345);

        when(mMockVirtualDeviceManager.getComputerControlConsentManager())
                .thenReturn(mMockConsentManager);

        PreferenceManager preferenceManager = new PreferenceManager(mContext);
        PreferenceScreen screen = preferenceManager.createPreferenceScreen(mContext);
        mPreferenceGroup = new PreferenceCategory(mContext);
        screen.addPreference(mPreferenceGroup);
    }

    @Test
    public void getAvailabilityStatus_vdmNull_returnsConditionallyUnavailable() {
        mPreferenceController = new ComputerControlAgentListPreferenceController(mContext,
                /* preferenceKey= */ "key", mMockFragmentController,
                mCarUxRestrictions, /* virtualDeviceManager= */ null, mMockPackageManager);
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
        Map<String, Integer> consents = new HashMap<>();
        consents.put(TARGET_PACKAGE_1, ComputerControlConsentManager.ALLOWED);
        consents.put(TARGET_PACKAGE_2, ComputerControlConsentManager.NOT_ALLOWED);
        when(mMockConsentManager.getUserConsents(eq(mAppInfo.uid), eq(AGENT_PACKAGE)))
                .thenReturn(consents);

        ApplicationInfo targetAppInfo1 = new ApplicationInfo();
        targetAppInfo1.packageName = TARGET_PACKAGE_1;
        ApplicationInfo targetAppInfo2 = new ApplicationInfo();
        targetAppInfo2.packageName = TARGET_PACKAGE_2;

        when(mMockPackageManager.getApplicationInfoAsUser(
                eq(TARGET_PACKAGE_1), anyInt(), any(UserHandle.class)))
                .thenReturn(targetAppInfo1);
        when(mMockPackageManager.getApplicationInfoAsUser(
                eq(TARGET_PACKAGE_2), anyInt(), any(UserHandle.class)))
                .thenReturn(targetAppInfo2);

        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);
        mPreferenceController.updateState(mPreferenceGroup);

        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(2);

        Preference pref1 = mPreferenceGroup.getPreference(0);
        assertThat(pref1.getSummary().toString()).isEqualTo(
                mContext.getString(R.string.computer_control_consent_allowed));

        Preference pref2 = mPreferenceGroup.getPreference(1);
        assertThat(pref2.getSummary().toString()).isEqualTo(
                mContext.getString(R.string.computer_control_consent_not_allowed));
    }

    @Test
    public void updateState_includesDefaultConsent() throws Exception {
        Map<String, Integer> consents = new HashMap<>();
        consents.put(TARGET_PACKAGE_1, ComputerControlConsentManager.DEFAULT);
        when(mMockConsentManager.getUserConsents(eq(mAppInfo.uid), eq(AGENT_PACKAGE)))
                .thenReturn(consents);

        ApplicationInfo targetAppInfo1 = new ApplicationInfo();
        targetAppInfo1.packageName = TARGET_PACKAGE_1;
        when(mMockPackageManager.getApplicationInfoAsUser(
                eq(TARGET_PACKAGE_1), anyInt(), any(UserHandle.class)))
                .thenReturn(targetAppInfo1);

        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);
        mPreferenceController.updateState(mPreferenceGroup);

        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(1);
        Preference pref = mPreferenceGroup.getPreference(0);
        assertThat(pref.getSummary().toString()).isEqualTo(
                mContext.getString(R.string.computer_control_consent_ask));
    }

    @Test
    public void updateState_emptyConsents_showsEmptyPreference() throws Exception {
        when(mMockConsentManager.getUserConsents(eq(mAppInfo.uid), eq(AGENT_PACKAGE)))
                .thenReturn(Collections.emptyMap());

        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);
        mPreferenceController.updateState(mPreferenceGroup);

        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(1);
        Preference pref = mPreferenceGroup.getPreference(0);
        assertThat(pref.getTitle().toString()).isEqualTo(
                mContext.getString(
                        R.string.computer_control_automation_target_list_of_agent_empty_title,
                        "agent.package"));
    }
    @Test
    public void preferenceClicked_launchesConsentDetailsFragment() throws Exception {
        Map<String, Integer> consents = new HashMap<>();
        consents.put(TARGET_PACKAGE_1, ComputerControlConsentManager.ALLOWED);
        when(mMockConsentManager.getUserConsents(eq(mAppInfo.uid), eq(AGENT_PACKAGE)))
                .thenReturn(consents);

        ApplicationInfo targetAppInfo1 = new ApplicationInfo();
        targetAppInfo1.packageName = TARGET_PACKAGE_1;
        when(mMockPackageManager.getApplicationInfoAsUser(
                eq(TARGET_PACKAGE_1), anyInt(), any(UserHandle.class)))
                .thenReturn(targetAppInfo1);

        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);
        mPreferenceController.updateState(mPreferenceGroup);

        Preference pref = mPreferenceGroup.getPreference(0);
        assertThat(pref.isSelectable()).isTrue();
        pref.performClick();

        verify(mMockFragmentController).launchFragment(
                any(ComputerControlConsentDetailsFragment.class));
    }

    private void setUpPreferenceController() {
        mPreferenceController = new ComputerControlAgentListPreferenceController(mContext,
                /* preferenceKey= */ "key", mMockFragmentController,
                mCarUxRestrictions, mMockVirtualDeviceManager, mMockPackageManager);

        PreferenceControllerTestUtil.assignPreference(mPreferenceController, mPreferenceGroup);
        mPreferenceController.onCreate(mLifecycleOwner);
    }
}
