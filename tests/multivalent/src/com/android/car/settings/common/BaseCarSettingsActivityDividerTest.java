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

package com.android.car.settings.common;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.Mockito.mock;

import android.view.View;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.settings.R;
import com.android.car.ui.baselayout.InsetsChangedListener;
import com.android.car.ui.toolbar.ToolbarController;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class BaseCarSettingsActivityDividerTest {

    public static class DummyFragment extends Fragment {
    }

    public static class TestDividerVisibleActivity extends BaseCarSettingsActivity {
        @Override
        protected boolean shouldShowPaneDivider() {
            return true;
        }

        @Override
        protected ToolbarController installBaseLayoutAround(
                View contentView, InsetsChangedListener listener, boolean hasToolbar) {
            return mock(ToolbarController.class);
        }

        @Nullable
        @Override
        protected Fragment getInitialFragment() {
            return new DummyFragment();
        }
    }

    public static class TestDividerHiddenActivity extends BaseCarSettingsActivity {
        @Override
        protected boolean shouldShowPaneDivider() {
            return false;
        }

        @Override
        protected ToolbarController installBaseLayoutAround(
                View contentView, InsetsChangedListener listener, boolean hasToolbar) {
            return mock(ToolbarController.class);
        }

        @Nullable
        @Override
        protected Fragment getInitialFragment() {
            return new DummyFragment();
        }
    }

    @Test
    public void shouldShowPaneDivider_returnsFalse_dividerIsGone() {
        try (ActivityScenario<TestDividerHiddenActivity> scenario =
                ActivityScenario.launch(TestDividerHiddenActivity.class)) {
            scenario.onActivity(activity -> {
                assertThat(activity.shouldShowPaneDivider()).isFalse();
                View divider = activity.findViewById(R.id.top_level_divider);
                assertThat(divider).isNotNull();
                assertThat(divider.getVisibility()).isEqualTo(View.GONE);
            });
        }
    }

    @Test
    public void shouldShowPaneDivider_returnsTrue_dividerIsVisible() {
        try (ActivityScenario<TestDividerVisibleActivity> scenario =
                ActivityScenario.launch(TestDividerVisibleActivity.class)) {
            scenario.onActivity(activity -> {
                assertThat(activity.shouldShowPaneDivider()).isTrue();
                View divider = activity.findViewById(R.id.top_level_divider);
                assertThat(divider).isNotNull();
                assertThat(divider.getVisibility()).isEqualTo(View.VISIBLE);
            });
        }
    }
}
