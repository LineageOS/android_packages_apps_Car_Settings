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

package com.android.car.settings.display;

import static com.android.settingslib.display.BrightnessUtils.GAMMA_SPACE_MAX;
import static com.android.settingslib.display.BrightnessUtils.convertLinearToGamma;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import android.content.Context;
import android.provider.Settings;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.android.settingslib.datastore.KeyedObserver;
import com.android.settingslib.metadata.PreferenceChangeReason;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockitoAnnotations;

@RunWith(AndroidJUnit4.class)
public class DisplayBrightnessStoreTest {

    private Context mContext;
    private TestDisplayBrightnessStore mStore;
    private String mKey;
    private int mMin;
    private int mMax;
    private int mMid;
    private int mOriginalBrightness;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mContext = ApplicationProvider.getApplicationContext();
        mStore = new TestDisplayBrightnessStore(mContext);
        mKey = mContext.getString(
                com.android.car.settings.R.string.display_settings_screen_brightness_key);
        mMin = mStore.mMinimumBacklight;
        mMax = mStore.mMaximumBacklight;
        mMid = (mMax + mMin) / 2;

        try {
            mOriginalBrightness = Settings.System.getInt(mContext.getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS);
        } catch (Settings.SettingNotFoundException e) {
            mOriginalBrightness = mMid;
        }
    }

    @After
    public void tearDown() {
        Settings.System.putInt(mContext.getContentResolver(),
                Settings.System.SCREEN_BRIGHTNESS, mOriginalBrightness);
    }

    /** Test that observers are notified when brightness changes in Settings.System. */
    @Test
    public void testObserverNotification_onBrightnessChange() throws Exception {
        KeyedObserver<String> observer = mock(KeyedObserver.class);
        try {
            // Register observer. This should trigger onFirstObserverAdded and register
            // ContentObserver.
            mStore.addObserver(mKey, observer, Runnable::run);

            // Change brightness in Settings.System directly.
            Settings.System.putInt(mContext.getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, mMid);

            // Idle the main looper to allow ContentObserver's handler to process the change event
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();

            // Verify that our observer was notified of the change.
            verify(observer, timeout(5000))
                    .onKeyChanged(eq(mKey), eq(PreferenceChangeReason.VALUE));
        } finally {
            // Clean up
            mStore.removeObserver(mKey, observer);
        }
    }

    /** Test getValue returns 0% for minimum backlight. */
    @Test
    public void testGetValue_minValue() {
        mStore.saveScreenBrightnessLinearValue(mMin);
        Integer value = mStore.getValue(mKey, Integer.class);
        assertThat(value).isEqualTo(0);
    }

    /** Test getValue returns 100% for maximum backlight. */
    @Test
    public void testGetValue_maxValue() {
        mStore.saveScreenBrightnessLinearValue(mMax);
        Integer value = mStore.getValue(mKey, Integer.class);
        assertThat(value).isEqualTo(100);
    }

    /** Test getValue returns correct percentage for mid backlight. */
    @Test
    public void testGetValue_midValue() {
        mStore.saveScreenBrightnessLinearValue(mMid);
        Integer value = mStore.getValue(mKey, Integer.class);

        int expectedGamma = convertLinearToGamma(mMid, mMin, mMax);
        int expectedPercentage = (int) Math.round((double) expectedGamma * 100.0 / GAMMA_SPACE_MAX);

        assertThat(value).isEqualTo(expectedPercentage);
    }

    /** Test setValue sets minimum backlight for 0%. */
    @Test
    public void testSetValue_minValue() {
        mStore.setValue(mKey, Integer.class, 0);
        assertThat(mStore.getScreenBrightnessLinearValue()).isEqualTo(mMin);
    }

    /** Test setValue sets maximum backlight for 100%. */
    @Test
    public void testSetValue_maxValue() {
        mStore.setValue(mKey, Integer.class, 100);
        assertThat(mStore.getScreenBrightnessLinearValue()).isEqualTo(mMax);
    }

    /** Test setValue sets correct backlight for 50%. */
    @Test
    public void testSetValue_midValue() {
        mStore.setValue(mKey, Integer.class, 50);

        int expectedGamma = (int) Math.round(50.0 * GAMMA_SPACE_MAX / 100.0);
        int expectedLinear = com.android.settingslib.display.BrightnessUtils.convertGammaToLinear(
                expectedGamma, mMin, mMax);

        assertThat(mStore.getScreenBrightnessLinearValue()).isEqualTo(expectedLinear);
    }

    private static class TestDisplayBrightnessStore extends DisplayBrightnessStore {
        private int mScreenBrightnessLinearValue;

        TestDisplayBrightnessStore(Context context) {
            super(context);
        }

        @Override
        int getScreenBrightnessLinearValue() {
            return mScreenBrightnessLinearValue;
        }

        @Override
        void saveScreenBrightnessLinearValue(int linear) {
            mScreenBrightnessLinearValue = linear;
        }
    }
}
