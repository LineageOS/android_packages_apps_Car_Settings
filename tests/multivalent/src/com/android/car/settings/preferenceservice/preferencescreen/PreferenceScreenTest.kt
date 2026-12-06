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

package com.android.car.settings.preferenceservice.preferencescreen

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.settings.R
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PreferenceScreenTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun constructor_invalidPrefixResource_throwsIllegalArgumentException() {
        // R.string.display_settings does not follow the pk_/psk_ naming convention (Check 1)
        val exception = assertThrows(IllegalArgumentException::class.java) {
            object : PreferenceScreen(context) {
                override fun getFragmentClass(): Class<*>? = null
                override fun getScreenKeyIdRes(): Int = R.id.psk_display_settings
                override fun getScreenKeyStringRes(): Int = R.string.display_settings
                override fun getTitleStringRes(): Int = R.string.display_settings
            }
        }
        assertThat(exception).hasMessageThat().contains("does not follow pattern")
    }

    @Test
    fun constructor_mismatchedKeyResources_throwsIllegalArgumentException() {
        val exception = assertThrows(IllegalArgumentException::class.java) {
            object : PreferenceScreen(context) {
                override fun getFragmentClass(): Class<*>? = null
                override fun getScreenKeyIdRes(): Int = R.id.psk_display_settings
                override fun getScreenKeyStringRes(): Int = R.string.psk_wifi_tether
                override fun getTitleStringRes(): Int = R.string.display_settings
            }
        }
        assertThat(exception).hasMessageThat().contains("Resource name mismatch")
    }

    @Test
    fun constructor_matchingValidKeyResources_succeeds() {
        val screen = object : PreferenceScreen(context) {
            override fun getFragmentClass(): Class<*>? = null
            override fun getScreenKeyIdRes(): Int = R.id.psk_display_settings
            override fun getScreenKeyStringRes(): Int = R.string.psk_display_settings
            override fun getTitleStringRes(): Int = R.string.display_settings
        }
        assertThat(screen.screenKey).isEqualTo("display_settings_screen")
    }
}
