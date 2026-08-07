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

package com.android.car.settings.preferenceservice;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.content.res.Resources;
import android.net.TetheringManager;
import android.net.wifi.WifiManager;
import android.platform.test.flag.junit.SetFlagsRule;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.settings.preferenceservice.preference.ExportedPreference;
import com.android.car.settings.preferenceservice.preferencescreen.PreferenceScreen;
import com.android.car.settings.preferenceservice.preferencescreen.ScreenCategory;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

@RunWith(AndroidJUnit4.class)
public class PreferenceScreenRegistryTest {

    @Rule
    public final SetFlagsRule mSetFlagsRule = new SetFlagsRule();

    private Context mContext;
    private PreferenceScreenRegistry mRegistry;

    @Mock
    private WifiManager mMockWifiManager;
    @Mock
    private TetheringManager mMockTetheringManager;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mContext = spy(ApplicationProvider.getApplicationContext());

        // Stub out system managers to prevent null validation exceptions during screen creation
        when(mContext.getSystemService(WifiManager.class)).thenReturn(mMockWifiManager);
        when(mContext.getSystemService(TetheringManager.class)).thenReturn(mMockTetheringManager);

        mRegistry = PreferenceScreenRegistry.getInstance(mContext);
    }

    /** Preference registry is a singleton design to all accesses point to the same data source. */
    @Test
    public void getInstance_returnsValidSingleton() {
        PreferenceScreenRegistry secondInstance = PreferenceScreenRegistry.getInstance(mContext);
        assertThat(mRegistry).isNotNull();
        assertThat(mRegistry).isSameInstanceAs(secondInstance);
    }

    /** Invalid preference keys should return null instead of throwing error */
    @Test
    public void getExportedScreen_invalidKey_returnsNull() {
        PreferenceScreen screen = mRegistry.getExportedScreen("invalid_screen_key");
        assertThat(screen).isNull();
    }

    /** Invalid preference screen keys should return null instead of throwing error */
    @Test
    public void getExportedPreference_invalidKey_returnsNull() {
        ExportedPreference preference = mRegistry.getExportedPreference("invalid_preference_key");
        assertThat(preference).isNull();
    }

    @Test(expected = IllegalArgumentException.class)
    public void registerPreferenceScreen_mismatchedCategory_throwsIllegalArgumentException() {
        PreferenceScreen mockScreen = new PreferenceScreen(mContext) {
            @Override
            public Class<?> getFragmentClass() {
                return null;
            }

            @Override
            public int getScreenKeyIdRes() {
                return Resources.ID_NULL;
            }

            @Override
            public int getScreenKeyStringRes() {
                // Returning a ID_NULL resource since it is not requested in this test
                return Resources.ID_NULL;
            }

            @Override
            public int getTitleStringRes() {
                return Resources.ID_NULL;
            }

            @Override
            public ScreenCategory getScreenCategory() {
                return ScreenCategory.DISPLAY;
            }
        };

        mRegistry.registerPreferenceScreen(mockScreen, ScreenCategory.NETWORK);
    }
}
