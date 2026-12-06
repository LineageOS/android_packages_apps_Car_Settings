/*
 * Copyright (C) 2024 The Android Open Source Project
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

package com.android.car.settings.common;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import android.app.Activity;
import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.content.Intent;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.preference.Preference;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.rule.ActivityTestRule;

import com.android.car.settings.activityembedding.ActivityEmbeddingUtils;
import com.android.car.settings.deeplink.DeepLinkHomepageActivity;
import com.android.car.settings.testutils.BaseTestSettingsFragment;
import com.android.car.settings.testutils.SkipOnRobolectric;
import com.android.car.settings.testutils.TestSubSettingsActivity;
import com.android.car.ui.toolbar.NavButtonMode;
import com.android.car.ui.toolbar.ToolbarController;
import com.android.dx.mockito.inline.extended.ExtendedMockito;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockitoSession;

import java.util.concurrent.atomic.AtomicReference;

@RunWith(AndroidJUnit4.class)
@SkipOnRobolectric(
        reason = SkipOnRobolectric.Reason.NOT_MIGRATED,
        details = "Unable to resolve TestSubSettingsActivity")
public class DualPaneSubSettingsActivityTest {
    Context mContext = ApplicationProvider.getApplicationContext();
    TestSubSettingsActivity mActivity;
    FragmentManager mFragmentManager;
    private MockitoSession mSession;

    @Rule
    public ActivityTestRule<TestSubSettingsActivity> mActivityTestRule =
            new ActivityTestRule<TestSubSettingsActivity>(TestSubSettingsActivity.class) {
                @Override
                protected Intent getActivityIntent() {
                    Intent intent = new Intent(ApplicationProvider.getApplicationContext(),
                            TestSubSettingsActivity.class);
                    intent.putExtra(SubSettingsActivity.KEY_SUB_SETTINGS_FRAGMENT,
                            BaseTestSettingsFragment.class.getName());
                    return intent;
                }
            };

    @Before
    public void setUp() throws Throwable {
        mActivity = mActivityTestRule.getActivity();
        mFragmentManager = mActivity.getSupportFragmentManager();

        mSession = ExtendedMockito.mockitoSession()
                .mockStatic(ActivityEmbeddingUtils.class)
                .startMocking();

        ExtendedMockito.when(ActivityEmbeddingUtils.isEmbeddingSplitActivated(any(Activity.class)))
                .thenReturn(true);
    }

    @After
    public void tearDown() {
        if (mSession != null) {
            mSession.finishMocking();
        }
    }

    @Test
    public void onPreferenceStartFragment_updateFragmentContainer() throws Throwable {
        Preference pref = new Preference(mContext);
        pref.setFragment(BaseTestSettingsFragment.class.getName());

        SubSettingsActivity spiedActivity = spy(mActivity);
        verify(spiedActivity, never()).updateFragmentContainer(any(Fragment.class));

        mActivityTestRule.runOnUiThread(() ->
                spiedActivity.onPreferenceStartFragment(/* caller= */ null, pref));
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();

        verify(spiedActivity).updateFragmentContainer(any(Fragment.class));
    }

    @Test
    public void onUxRestrictionsChanged_topFragmentInBackStackHasUpdatedUxRestrictions()
            throws Throwable {
        CarUxRestrictions oldUxRestrictions = new CarUxRestrictions.Builder(
                /* reqOpt= */ true,
                CarUxRestrictions.UX_RESTRICTIONS_BASELINE,
                /* timestamp= */ 0
        ).build();

        CarUxRestrictions newUxRestrictions = new CarUxRestrictions.Builder(
                /* reqOpt= */ true,
                CarUxRestrictions.UX_RESTRICTIONS_NO_SETUP,
                /* timestamp= */ 0
        ).build();

        AtomicReference<BaseTestSettingsFragment> fragmentA = new AtomicReference<>();
        AtomicReference<BaseTestSettingsFragment> fragmentB = new AtomicReference<>();

        mActivityTestRule.runOnUiThread(() -> {
            fragmentA.set(new BaseTestSettingsFragment());
            fragmentB.set(new BaseTestSettingsFragment());
            mActivity.launchFragment(fragmentA.get());
            mActivity.onUxRestrictionsChanged(oldUxRestrictions);
            mActivity.launchFragment(fragmentB.get());
            mActivity.onUxRestrictionsChanged(newUxRestrictions);
        });
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();

        assertThat(
                fragmentB.get().getUxRestrictions().isSameRestrictions(newUxRestrictions)).isTrue();
    }

    @Test
    public void onBackStackChanged_uxRestrictionsChanged_currentFragmentHasUpdatedUxRestrictions()
            throws Throwable {
        CarUxRestrictions oldUxRestrictions = new CarUxRestrictions.Builder(
                /* reqOpt= */ true,
                CarUxRestrictions.UX_RESTRICTIONS_BASELINE,
                /* timestamp= */ 0
        ).build();

        CarUxRestrictions newUxRestrictions = new CarUxRestrictions.Builder(
                /* reqOpt= */ true,
                CarUxRestrictions.UX_RESTRICTIONS_NO_SETUP,
                /* timestamp= */ 0
        ).build();

        AtomicReference<BaseTestSettingsFragment> fragmentA = new AtomicReference<>();
        AtomicReference<BaseTestSettingsFragment> fragmentB = new AtomicReference<>();

        mActivityTestRule.runOnUiThread(() -> {
            fragmentA.set(new BaseTestSettingsFragment());
            fragmentB.set(new BaseTestSettingsFragment());
            mActivity.launchFragment(fragmentA.get());
            mActivity.onUxRestrictionsChanged(oldUxRestrictions);
            mActivity.launchFragment(fragmentB.get());
            mActivity.onUxRestrictionsChanged(newUxRestrictions);
            mActivity.goBack();
        });
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();

        assertThat(
                fragmentA.get().getUxRestrictions().isSameRestrictions(newUxRestrictions)).isTrue();
    }

    /**
     * When applications start a SubSettingsActivity directly (in dual pane mode), it should
     * have no back button in the toolbar because it is at the top level of the settings hierarchy.
     *
     * For example: clicking on "Settings" -> "Sound" should show no back button.
     */
    @Test
    public void startActivity_defaultBehavior_hasNoBackButton() {
        Intent intent = new Intent(ApplicationProvider.getApplicationContext(),
                TestSubSettingsActivity.class);
        intent.putExtra(SubSettingsActivity.KEY_SUB_SETTINGS_FRAGMENT,
                BaseTestSettingsFragment.class.getName());

        try (ActivityScenario<TestSubSettingsActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(activity -> {
                ToolbarController toolbar = activity.getToolbar();
                assertThat(toolbar.getNavButtonMode()).isEqualTo(NavButtonMode.DISABLED);
            });
        }
    }

    /**
     * When CarSettings or another embedded Activity starts a SubSettingsActivity directly through
     * deep link (in dual pane mode), it should contain the
     * {@link DeepLinkHomepageActivity#EXTRA_TARGET_SECONDARY_CONTAINER}. This should show a back
     * button in the toolbar.
     *
     * For example: "Settings" -> "OEM System Update" (injected by another app) ->
     * "Software version" (back to CarSettings with
     * {@link DeepLinkHomepageActivity#EXTRA_TARGET_SECONDARY_CONTAINER}), there should be a back
     * button in the toolbar.
     */
    @Test
    public void startActivity_hasExtraTargetSecondaryContainer_hasBackButton() throws Throwable {
        Intent intent = new Intent(ApplicationProvider.getApplicationContext(),
                TestSubSettingsActivity.class);
        intent.putExtra(SubSettingsActivity.KEY_SUB_SETTINGS_FRAGMENT,
                BaseTestSettingsFragment.class.getName());
        intent.putExtra(DeepLinkHomepageActivity.EXTRA_TARGET_SECONDARY_CONTAINER, true);

        try (ActivityScenario<TestSubSettingsActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(activity -> {
                BaseTestSettingsFragment fragment = new BaseTestSettingsFragment();
                activity.updateFragmentContainer(fragment);
                activity.getSupportFragmentManager().executePendingTransactions();

                ToolbarController toolbar = activity.getToolbar();
                assertThat(toolbar.getNavButtonMode()).isEqualTo(NavButtonMode.BACK);
            });
        }
    }
}
