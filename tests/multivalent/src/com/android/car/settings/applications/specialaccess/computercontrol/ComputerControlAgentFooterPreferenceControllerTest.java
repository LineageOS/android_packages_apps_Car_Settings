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

import static org.mockito.Mockito.spy;

import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import androidx.lifecycle.LifecycleOwner;
import androidx.preference.Preference;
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

@RunWith(AndroidJUnit4.class)
public class ComputerControlAgentFooterPreferenceControllerTest {

    private static final String APP_PACKAGE = "agent.package";
    private static final String APP_LABEL = "Agent App";

    private Context mContext = spy(ApplicationProvider.getApplicationContext());
    private LifecycleOwner mLifecycleOwner;
    private Preference mPreference;
    private ComputerControlAgentFooterPreferenceController mPreferenceController;
    private CarUxRestrictions mCarUxRestrictions;
    private ApplicationInfo mAppInfo;

    @Mock
    private FragmentController mMockFragmentController;
    @Mock
    private PackageManager mMockPackageManager;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mLifecycleOwner = new TestLifecycleOwner();

        mCarUxRestrictions = new CarUxRestrictions.Builder(
                /* reqOpt= */ true,
                CarUxRestrictions.UX_RESTRICTIONS_BASELINE,
                /* timestamp= */ 0).build();

        mAppInfo = new ApplicationInfo();
        mAppInfo.packageName = APP_PACKAGE;
        mAppInfo.uid = 12345;
        mAppInfo.nonLocalizedLabel = APP_LABEL;

        mPreference = new Preference(mContext);
    }

    @Test
    public void getAvailabilityStatus_appInfoNull_returnsConditionallyUnavailable() {
        mPreferenceController = new ComputerControlAgentFooterPreferenceController(mContext,
                "key", mMockFragmentController, mCarUxRestrictions, mMockPackageManager);
        mPreferenceController.setApplicationInfo(null);

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(
                CONDITIONALLY_UNAVAILABLE);
    }

    @Test
    public void getAvailabilityStatus_appInfoValid_returnsAvailable() {
        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(AVAILABLE);
    }

    @Test
    public void updateState_setsCorrectSummary() {
        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);

        mPreferenceController.updateState(mPreference);

        String expectedSummary = mContext.getString(
                R.string.computer_control_automation_footer_summary, APP_LABEL);
        String expectedRequirement = mContext.getString(
                R.string.computer_control_automation_footer_requirement);
        String expectedCombined = expectedSummary + "\n\n" + expectedRequirement;

        assertThat(mPreference.getSummary().toString()).isEqualTo(expectedCombined);
    }

    private void setUpPreferenceController() {
        mPreferenceController = new ComputerControlAgentFooterPreferenceController(mContext,
                "key", mMockFragmentController, mCarUxRestrictions, mMockPackageManager);
        PreferenceControllerTestUtil.assignPreference(mPreferenceController, mPreference);
        mPreferenceController.onCreate(mLifecycleOwner);
    }
}
