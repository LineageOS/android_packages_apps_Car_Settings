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
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.car.drivingstate.CarUxRestrictions;
import android.companion.virtual.VirtualDeviceManager;
import android.companion.virtual.computercontrol.ComputerControlConsentManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.platform.test.flag.junit.SetFlagsRule;

import androidx.lifecycle.LifecycleOwner;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.settings.Flags;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.PreferenceControllerTestUtil;
import com.android.car.settings.testutils.TestLifecycleOwner;
import com.android.car.ui.preference.CarUiRadioButtonPreference;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

@RunWith(AndroidJUnit4.class)
public class ComputerControlConsentDetailsPreferenceControllerTest {

    @Rule
    public final SetFlagsRule mSetFlagsRule = new SetFlagsRule();

    private static final String AGENT_PACKAGE = "com.example.agent";
    private static final String TARGET_PACKAGE = "com.example.target";
    private static final int AGENT_UID = 10001;

    private Context mContext;
    private LifecycleOwner mLifecycleOwner;
    private PreferenceGroup mPreferenceGroup;
    private ComputerControlConsentDetailsPreferenceController mPreferenceController;
    private CarUxRestrictions mCarUxRestrictions;

    @Mock
    private FragmentController mMockFragmentController;
    @Mock
    private VirtualDeviceManager mMockVirtualDeviceManager;
    @Mock
    private ComputerControlConsentManager mMockConsentManager;
    @Mock
    private PackageManager mMockPackageManager;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.initMocks(this);
        mLifecycleOwner = new TestLifecycleOwner();
        mSetFlagsRule.enableFlags(Flags.FLAG_COMPUTER_CONTROL_PERMISSIONS);

        mContext = spy(ApplicationProvider.getApplicationContext());
        doReturn(mContext).when(mContext).createContextAsUser(any(), anyInt());
        doReturn(mMockVirtualDeviceManager).when(mContext)
                .getSystemService(VirtualDeviceManager.class);
        doReturn(mMockPackageManager).when(mContext).getPackageManager();
        when(mMockVirtualDeviceManager.getComputerControlConsentManager())
                .thenReturn(mMockConsentManager);

        ApplicationInfo appInfo = new ApplicationInfo();
        appInfo.packageName = AGENT_PACKAGE;
        appInfo.uid = AGENT_UID;
        when(mMockPackageManager.getApplicationInfo(eq(AGENT_PACKAGE), eq(0)))
                .thenReturn(appInfo);

        mCarUxRestrictions = new CarUxRestrictions.Builder(
                /* reqOpt= */ true, CarUxRestrictions.UX_RESTRICTIONS_FULLY_RESTRICTED,
                /* timestamp= */ 0).build();

        PreferenceManager preferenceManager = new PreferenceManager(mContext);
        PreferenceScreen screen = preferenceManager.createPreferenceScreen(mContext);
        mPreferenceGroup = new PreferenceCategory(mContext);
        screen.addPreference(mPreferenceGroup);
    }

    @Test
    public void getAvailabilityStatus_vdmNull_returnsConditionallyUnavailable() {
        mPreferenceController = new ComputerControlConsentDetailsPreferenceController(
                mContext, "key", mMockFragmentController, mCarUxRestrictions, null);
        mPreferenceController.setAgentPackageName(AGENT_PACKAGE);
        mPreferenceController.setTargetPackageName(TARGET_PACKAGE);
        mPreferenceController.setUserId(0);

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(
                CONDITIONALLY_UNAVAILABLE);
    }

    @Test
    public void getAvailabilityStatus_missingArgs_returnsConditionallyUnavailable() {
        mPreferenceController = new ComputerControlConsentDetailsPreferenceController(
                mContext, "key", mMockFragmentController, mCarUxRestrictions);
        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(
                CONDITIONALLY_UNAVAILABLE);
    }

    @Test
    public void getAvailabilityStatus_validArgs_returnsAvailable() {
        mPreferenceController = new ComputerControlConsentDetailsPreferenceController(
                mContext, "key", mMockFragmentController, mCarUxRestrictions);
        mPreferenceController.setAgentPackageName(AGENT_PACKAGE);
        mPreferenceController.setTargetPackageName(TARGET_PACKAGE);
        mPreferenceController.setUserId(0);

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(AVAILABLE);
    }

    @Test
    public void updateState_allowedConsent_alwaysAllowChecked() {
        when(mMockConsentManager.getUserConsent(
                eq(AGENT_UID), eq(AGENT_PACKAGE), eq(TARGET_PACKAGE)))
                .thenReturn(ComputerControlConsentManager.ALLOWED);

        setUpPreferenceController();
        mPreferenceController.setAgentPackageName(AGENT_PACKAGE);
        mPreferenceController.setTargetPackageName(TARGET_PACKAGE);
        mPreferenceController.setUserId(0);

        mPreferenceController.updateState(mPreferenceGroup);

        assertThat(mPreferenceGroup.getPreferenceCount()).isEqualTo(3);
        CarUiRadioButtonPreference alwaysAllow =
                (CarUiRadioButtonPreference) mPreferenceGroup.getPreference(0);
        assertThat(alwaysAllow.isChecked()).isTrue();
    }

    @Test
    public void radioButtonClicked_updatesConsentManager() {
        when(mMockConsentManager.getUserConsent(
                eq(AGENT_UID), eq(AGENT_PACKAGE), eq(TARGET_PACKAGE)))
                .thenReturn(ComputerControlConsentManager.DEFAULT);

        setUpPreferenceController();
        mPreferenceController.setAgentPackageName(AGENT_PACKAGE);
        mPreferenceController.setTargetPackageName(TARGET_PACKAGE);
        mPreferenceController.setUserId(0);

        mPreferenceController.updateState(mPreferenceGroup);

        CarUiRadioButtonPreference dontAllow =
                (CarUiRadioButtonPreference) mPreferenceGroup.getPreference(2);
        dontAllow.performClick();

        verify(mMockConsentManager).setUserConsent(
                eq(AGENT_UID), eq(AGENT_PACKAGE), eq(TARGET_PACKAGE),
                eq(ComputerControlConsentManager.NOT_ALLOWED));
        assertThat(dontAllow.isChecked()).isTrue();
    }

    private void setUpPreferenceController() {
        mPreferenceController = new ComputerControlConsentDetailsPreferenceController(mContext,
                /* preferenceKey= */ "key", mMockFragmentController,
                mCarUxRestrictions, mMockVirtualDeviceManager);

        PreferenceControllerTestUtil.assignPreference(mPreferenceController, mPreferenceGroup);
        mPreferenceController.onCreate(mLifecycleOwner);
    }
}
