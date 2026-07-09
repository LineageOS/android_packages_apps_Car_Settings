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
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.app.role.RoleManager;
import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.UserHandle;
import android.os.UserManager;
import android.provider.Settings;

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

import java.util.Collections;

@RunWith(AndroidJUnit4.class)
public class ComputerControlAgentAssistantWarningPreferenceControllerTest {

    private static final String APP_PACKAGE = "agent.package";
    private static final String APP_LABEL = "Agent App";

    private Context mContext = spy(ApplicationProvider.getApplicationContext());
    private LifecycleOwner mLifecycleOwner;
    private Preference mPreference;
    private ComputerControlAgentAssistantWarningPreferenceController mPreferenceController;
    private CarUxRestrictions mCarUxRestrictions;
    private ApplicationInfo mAppInfo;

    @Mock
    private FragmentController mMockFragmentController;
    @Mock
    private RoleManager mMockRoleManager;
    @Mock
    private UserManager mMockUserManager;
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
        mAppInfo.uid = UserHandle.getUid(UserHandle.myUserId(), 12345);
        mAppInfo.nonLocalizedLabel = APP_LABEL;

        mPreference = new Preference(mContext);
    }

    @Test
    public void getAvailabilityStatus_appInfoNull_returnsConditionallyUnavailable() {
        mPreferenceController =
                new ComputerControlAgentAssistantWarningPreferenceController(
                        mContext, "key", mMockFragmentController, mCarUxRestrictions,
                        mMockRoleManager, mMockUserManager, mMockPackageManager);
        mPreferenceController.setApplicationInfo(null);

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(
                CONDITIONALLY_UNAVAILABLE);
    }

    @Test
    public void getAvailabilityStatus_isDefaultAssistant_returnsConditionallyUnavailable() {
        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);

        UserHandle user = UserHandle.getUserHandleForUid(mAppInfo.uid);
        when(mMockUserManager.getProfileParent(user)).thenReturn(user);
        when(mMockRoleManager.getRoleHoldersAsUser(eq(RoleManager.ROLE_ASSISTANT), eq(user)))
                .thenReturn(Collections.singletonList(APP_PACKAGE));

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(
                CONDITIONALLY_UNAVAILABLE);
    }

    @Test
    public void getAvailabilityStatus_isNotDefaultAssistant_returnsAvailable() {
        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);

        UserHandle user = UserHandle.getUserHandleForUid(mAppInfo.uid);
        when(mMockUserManager.getProfileParent(user)).thenReturn(user);
        when(mMockRoleManager.getRoleHoldersAsUser(eq(RoleManager.ROLE_ASSISTANT), eq(user)))
                .thenReturn(Collections.emptyList());

        assertThat(mPreferenceController.getAvailabilityStatus()).isEqualTo(AVAILABLE);
    }

    @Test
    public void updateState_setsCorrectTitleAndSummary() {
        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);

        mPreferenceController.updateState(mPreference);

        String expectedTitle = mContext.getString(
                R.string.computer_control_automation_banner_to_change_assistant_title, APP_LABEL);
        String expectedSummary = mContext.getString(
                R.string.computer_control_automation_banner_to_change_assistant_text, APP_LABEL);

        assertThat(mPreference.getTitle().toString()).isEqualTo(expectedTitle);
        assertThat(mPreference.getSummary().toString()).isEqualTo(expectedSummary);
    }

    @Test
    public void handlePreferenceClicked_startsVoiceInputSettingsActivity() {
        setUpPreferenceController();
        mPreferenceController.setApplicationInfo(mAppInfo);

        UserHandle user = UserHandle.getUserHandleForUid(mAppInfo.uid);
        when(mMockUserManager.getProfileParent(user)).thenReturn(user);
        doNothing().when(mContext).startActivityAsUser(any(Intent.class), any(UserHandle.class));

        mPreference.performClick();

        verify(mContext).startActivityAsUser(
                argThat(intent -> Settings.ACTION_VOICE_INPUT_SETTINGS.equals(intent.getAction())),
                eq(user));
    }

    private void setUpPreferenceController() {
        mPreferenceController =
                new ComputerControlAgentAssistantWarningPreferenceController(
                        mContext, "key", mMockFragmentController, mCarUxRestrictions,
                        mMockRoleManager, mMockUserManager, mMockPackageManager);
        PreferenceControllerTestUtil.assignPreference(mPreferenceController, mPreference);
        mPreferenceController.onCreate(mLifecycleOwner);
    }
}
