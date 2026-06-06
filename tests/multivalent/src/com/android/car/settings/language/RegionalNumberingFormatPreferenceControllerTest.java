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

package com.android.car.settings.language;

import static com.android.car.settings.common.PreferenceController.AVAILABLE;
import static com.android.car.settings.common.PreferenceController.DISABLED_FOR_PROFILE;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import android.car.drivingstate.CarUxRestrictions;
import android.content.Context;
import android.content.res.Resources;

import androidx.lifecycle.LifecycleOwner;
import androidx.preference.ListPreference;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;
import androidx.test.annotation.UiThreadTest;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.settings.R;
import com.android.car.settings.common.FragmentController;
import com.android.car.settings.common.PreferenceControllerTestUtil;
import com.android.car.settings.testutils.SkipOnRobolectric;
import com.android.car.settings.testutils.TestLifecycleOwner;
import com.android.dx.mockito.inline.extended.ExtendedMockito;
import com.android.internal.app.LocalePicker;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoSession;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;
import org.mockito.quality.Strictness;

import java.util.Locale;

@RunWith(AndroidJUnit4.class)
@SkipOnRobolectric(
        reason = SkipOnRobolectric.Reason.MOCK_INCOMPATIBILITY,
        details = "InvalidUseOfMatchersException in setUp")
public class RegionalNumberingFormatPreferenceControllerTest {

    private Context mContext = spy(ApplicationProvider.getApplicationContext());
    private LifecycleOwner mLifecycleOwner;
    private ListPreference mPreference;
    private CarUxRestrictions mCarUxRestrictions;
    private RegionalNumberingFormatPreferenceController mController;
    private MockitoSession mSession;

    @Mock
    private FragmentController mFragmentController;

    @Rule
    public final MockitoRule rule = MockitoJUnit.rule();

    @Before
    @UiThreadTest
    public void setUp() {
        mSession = ExtendedMockito.mockitoSession()
                .initMocks(this)
                .mockStatic(LocalePicker.class)
                .strictness(Strictness.LENIENT)
                .startMocking();

        mLifecycleOwner = new TestLifecycleOwner();

        mCarUxRestrictions = new CarUxRestrictions.Builder(/* reqOpt= */ true,
                CarUxRestrictions.UX_RESTRICTIONS_BASELINE, /* timestamp= */ 0).build();

        PreferenceManager preferenceManager = new PreferenceManager(mContext);
        PreferenceScreen screen = preferenceManager.createPreferenceScreen(mContext);
        mPreference = new ListPreference(mContext);
        screen.addPreference(mPreference);

        mController = new RegionalNumberingFormatPreferenceController(mContext,
                /* preferenceKey= */ "key", mFragmentController, mCarUxRestrictions) {
            @Override
            Locale getConfiguredLocale() {
                return new Locale.Builder().setLanguage("ar").build();
            }
        };

        PreferenceControllerTestUtil.assignPreference(mController, mPreference);
    }

    @After
    @UiThreadTest
    public void tearDown() {
        if (mSession != null) {
            mSession.finishMocking();
        }
    }

    @Test
    public void updateState_noKeyword_setsDefault() {
        mController = new RegionalNumberingFormatPreferenceController(mContext,
                /* preferenceKey= */ "key", mFragmentController, mCarUxRestrictions) {
            @Override
            Locale getConfiguredLocale() {
                return new Locale.Builder().setLanguage("ar").build();
            }
        };
        PreferenceControllerTestUtil.assignPreference(mController, mPreference);

        mController.onCreate(mLifecycleOwner);

        assertThat(mPreference.getValue()).isEqualTo("default");
    }

    @Test
    public void updateState_hasKeyword_setsKeywordValue() {
        mController = new RegionalNumberingFormatPreferenceController(mContext,
                /* preferenceKey= */ "key", mFragmentController, mCarUxRestrictions) {
            @Override
            Locale getConfiguredLocale() {
                return new Locale.Builder()
                        .setLocale(new Locale("ar"))
                        .setUnicodeLocaleKeyword("nu", "latn")
                        .build();
            }
        };
        PreferenceControllerTestUtil.assignPreference(mController, mPreference);

        mController.onCreate(mLifecycleOwner);

        assertThat(mPreference.getValue()).isEqualTo("latn");
    }

    @Test
    public void handlePreferenceChanged_toDefault_removesKeyword() {
        mController = new RegionalNumberingFormatPreferenceController(mContext,
                /* preferenceKey= */ "key", mFragmentController, mCarUxRestrictions) {
            @Override
            Locale getConfiguredLocale() {
                return new Locale.Builder()
                        .setLocale(new Locale("ar"))
                        .setUnicodeLocaleKeyword("nu", "latn")
                        .build();
            }
        };
        PreferenceControllerTestUtil.assignPreference(mController, mPreference);

        mController.handlePreferenceChanged(mPreference, "default");

        ArgumentCaptor<Locale> localeCaptor = ArgumentCaptor.forClass(Locale.class);
        ExtendedMockito.verify(() -> LocalePicker.updateLocale(localeCaptor.capture()), times(1));

        Locale newLocale = localeCaptor.getValue();
        assertThat(newLocale.getUnicodeLocaleKeys()).isEmpty();
    }

    @Test
    public void handlePreferenceChanged_toKeyword_setsKeyword() {
        mController = new RegionalNumberingFormatPreferenceController(mContext,
                /* preferenceKey= */ "key", mFragmentController, mCarUxRestrictions) {
            @Override
            Locale getConfiguredLocale() {
                return new Locale.Builder().setLanguage("ar").build();
            }
        };
        PreferenceControllerTestUtil.assignPreference(mController, mPreference);

        mController.handlePreferenceChanged(mPreference, "arab");

        ArgumentCaptor<Locale> localeCaptor = ArgumentCaptor.forClass(Locale.class);
        ExtendedMockito.verify(() -> LocalePicker.updateLocale(localeCaptor.capture()), times(1));

        Locale newLocale = localeCaptor.getValue();
        assertThat(newLocale.getUnicodeLocaleType("nu")).isEqualTo("arab");
    }

    @Test
    public void getAvailabilityStatus_languageSupported_available() {
        mController = new RegionalNumberingFormatPreferenceController(mContext,
                /* preferenceKey= */ "key", mFragmentController, mCarUxRestrictions) {
            @Override
            Locale getConfiguredLocale() {
                return new Locale.Builder().setLanguage("ar").build();
            }
        };

        assertThat(mController.getDefaultAvailabilityStatus()).isEqualTo(AVAILABLE);
    }

    @Test
    public void getAvailabilityStatus_languageNotSupported_disabledForProfile() {
        mController = new RegionalNumberingFormatPreferenceController(mContext,
                /* preferenceKey= */ "key", mFragmentController, mCarUxRestrictions) {
            @Override
            Locale getConfiguredLocale() {
                return new Locale.Builder().setLanguage("en").build();
            }
        };

        assertThat(mController.getDefaultAvailabilityStatus()).isEqualTo(DISABLED_FOR_PROFILE);
    }
}
