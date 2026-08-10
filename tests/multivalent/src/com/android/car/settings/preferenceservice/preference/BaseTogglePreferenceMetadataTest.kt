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

package com.android.car.settings.preferenceservice.preference

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BaseTogglePreferenceMetadataTest {

    @Test
    fun getPossibleValues_returnsValidJsonEnumForToggles() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val metadata = object : BaseTogglePreferenceMetadata {
            override val context: Context = context
            override val keyIdRes = 0
            override val keyStringRes = 0
            override val key = "test_toggle_key"
            override val title = 0
            override val purpose = 0
        }

        val possibleValuesJson = metadata.possibleValues
        assertThat(possibleValuesJson).isNotNull()

        // Verify it parses as a valid JSON Object
        val jsonObject = JSONObject(possibleValuesJson!!)

        // Verify type and values array
        assertThat(jsonObject.getString("type")).isEqualTo("Enum")

        val valuesArray = jsonObject.getJSONArray("values")
        assertThat(valuesArray.length()).isEqualTo(2)
        assertThat(valuesArray.getString(0)).isEqualTo("true")
        assertThat(valuesArray.getString(1)).isEqualTo("false")
    }

    @Test
    fun getValueType_returnsBooleanClass() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val metadata = object : BaseTogglePreferenceMetadata {
            override val context: Context = context
            override val keyIdRes = 0
            override val keyStringRes = 0
            override val key = "test_toggle_key"
            override val title = 0
            override val purpose = 0
        }

        assertThat(metadata.valueType).isEqualTo(Boolean::class.javaObjectType)
    }
}
