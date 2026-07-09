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
import static org.mockito.Mockito.when;

import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.platform.test.flag.junit.SetFlagsRule;

import androidx.lifecycle.LifecycleOwner;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.settings.Flags;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.PreferenceControllerTestUtil;
import com.android.car.settings.testutils.TestLifecycleOwner;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

@RunWith(AndroidJUnit4.class)
public class ComputerControlConsentDetailsHeaderPreferenceControllerTest {

    @Rule
    public final SetFlagsRule mSetFlagsRule = new SetFlagsRule();

    private static final String AGENT_PACKAGE = "com.example.agent";
    private static final String TARGET_PACKAGE = "com.example.target";

    private Context mContext;
    private LifecycleOwner mLifecycleOwner;
    private ComputerControlConsentDetailsHeaderPreference mPreference;
    private ComputerControlConsentDetailsHeaderPreferenceController mPreferenceController;
    private CarUxRestrictions mCarUxRestrictions;

    @Mock
    private FragmentController mMockFragmentController;
    @Mock
    private PackageManager mMockPackageManager;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.initMocks(this);
        mLifecycleOwner = new TestLifecycleOwner();
        mSetFlagsRule.enableFlags(Flags.FLAG_COMPUTER_CONTROL_PERMISSIONS);

        mContext = spy(ApplicationProvider.getApplicationContext());
        doReturn(mContext).when(mContext).createContextAsUser(any(), anyInt());
        doReturn(mMockPackageManager).when(mContext).getPackageManager();

        ApplicationInfo agentInfo = new ApplicationInfo();
        agentInfo.packageName = AGENT_PACKAGE;
        agentInfo.nonLocalizedLabel = "Agent Label";
        when(mMockPackageManager.getApplicationInfo(eq(AGENT_PACKAGE), eq(0)))
                .thenReturn(agentInfo);
        when(mMockPackageManager.getApplicationLabel(eq(agentInfo)))
                .thenReturn("Agent Label");

        ApplicationInfo targetInfo = new ApplicationInfo();
        targetInfo.packageName = TARGET_PACKAGE;
        targetInfo.nonLocalizedLabel = "Target Label";
        when(mMockPackageManager.getApplicationInfo(eq(TARGET_PACKAGE), eq(0)))
                .thenReturn(targetInfo);
        when(mMockPackageManager.getApplicationLabel(eq(targetInfo)))
                .thenReturn("Target Label");

        mCarUxRestrictions = new CarUxRestrictions.Builder(
                /* reqOpt= */ true, CarUxRestrictions.UX_RESTRICTIONS_FULLY_RESTRICTED,
                /* timestamp= */ 0).build();

        PreferenceManager preferenceManager = new PreferenceManager(mContext);
        PreferenceScreen screen = preferenceManager.createPreferenceScreen(mContext);
        mPreference = new ComputerControlConsentDetailsHeaderPreference(mContext);
        screen.addPreference(mPreference);
    }

    @Test
    public void getAvailabilityStatus_missingArgs_returnsConditionallyUnavailable() {
        mPreferenceController = new ComputerControlConsentDetailsHeaderPreferenceController(
                mContext, "key", mMockFragmentController, mCarUxRestrictions);
        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(
                CONDITIONALLY_UNAVAILABLE);
    }

    @Test
    public void getAvailabilityStatus_validArgs_returnsAvailable() {
        mPreferenceController = new ComputerControlConsentDetailsHeaderPreferenceController(
                mContext, "key", mMockFragmentController, mCarUxRestrictions);
        mPreferenceController.setAgentPackageName(AGENT_PACKAGE);
        mPreferenceController.setTargetPackageName(TARGET_PACKAGE);
        mPreferenceController.setUserId(0);

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(AVAILABLE);
    }

    @Test
    public void updateState_setsHeadingsAndAgentLabel() {
        setUpPreferenceController();
        mPreferenceController.setAgentPackageName(AGENT_PACKAGE);
        mPreferenceController.setTargetPackageName(TARGET_PACKAGE);
        mPreferenceController.setUserId(0);

        mPreferenceController.updateState(mPreference);

        assertThat(mPreference.getAgentLabel().toString()).isEqualTo("Agent Label");
        assertThat(mPreference.getSubHeading().toString())
                .isEqualTo("Using screen automation on Target Label");
        assertThat(mPreference.getContentHeading().toString())
                .isEqualTo("Allow Agent Label to see and interact with Target Label");
    }

    private void setUpPreferenceController() {
        mPreferenceController = new ComputerControlConsentDetailsHeaderPreferenceController(
                mContext, /* preferenceKey= */ "key", mMockFragmentController, mCarUxRestrictions);

        PreferenceControllerTestUtil.assignPreference(mPreferenceController, mPreference);
        mPreferenceController.onCreate(mLifecycleOwner);
    }
}
