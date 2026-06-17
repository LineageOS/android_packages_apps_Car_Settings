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

package com.android.car.settings.trampoline

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Tests for [SettingsLaunchpadActivity] static utility methods.
 */
@RunWith(AndroidJUnit4::class)
class SettingsLaunchpadActivityTest {

    @Test
    fun testCreateIntentUri_validScreenKey_returnsCorrectlyFormattedUri() {
        val screenKey = "wifi_tether_screen"
        val expectedUri =
            "intent:#Intent;action=" +
                "com.android.car.settings.action.LAUNCH_SETTINGS_PAGES;" +
                "S.screen_key=$screenKey;end"

        val generatedUri = SettingsLaunchpadActivity.createIntentUri(screenKey)

        assertThat(generatedUri).isEqualTo(expectedUri)
    }

    @Test
    fun testCreateIntentUri_canBeParsedBackToIdenticalIntent() {
        val originalScreenKey = "bluetooth_settings_screen"
        val generatedUri = SettingsLaunchpadActivity.createIntentUri(originalScreenKey)

        val parsedIntent = Intent.parseUri(generatedUri, Intent.URI_INTENT_SCHEME)

        assertThat(parsedIntent.action)
            .isEqualTo(SettingsLaunchpadActivity.ACTION_LAUNCH_SETTINGS_PAGES)
        assertThat(
            parsedIntent.getStringExtra(SettingsLaunchpadActivity.EXTRA_SCREEN_KEY)
        ).isEqualTo(originalScreenKey)
    }
}
