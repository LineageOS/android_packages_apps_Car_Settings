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

/**
 * Unit tests for [BaseSelectionPreferenceMetadata].
 */
@RunWith(AndroidJUnit4::class)
class BaseSelectionPreferenceMetadataTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun getPossibleValues_returnsValidJsonEnum() {
        val metadata = object : BaseSelectionPreferenceMetadata<Int> {
            override val context: Context = this@BaseSelectionPreferenceMetadataTest.context
            override val keyIdRes: Int = 0
            override val keyStringRes: Int = 0
            override val key: String = "test_key"
            override val title: Int = 0
            override val purpose: Int = 0

            override fun getPossibleValueList(): List<Int> {
                return listOf(0, 1, 2)
            }

            override val hint: Int = 0
        }

        val possibleValues = metadata.possibleValues
        assertThat(possibleValues).isNotNull()

        val json = JSONObject(possibleValues!!)
        assertThat(json.getString("type")).isEqualTo("Enum")

        val valuesArray = json.getJSONArray("values")
        assertThat(valuesArray.length()).isEqualTo(3)
        assertThat(valuesArray.getInt(0)).isEqualTo(0)
        assertThat(valuesArray.getInt(1)).isEqualTo(1)
        assertThat(valuesArray.getInt(2)).isEqualTo(2)
    }

    @Test
    fun getPossibleValues_withStringGenericType_returnsValidJsonEnum() {
        val metadata = object : BaseSelectionPreferenceMetadata<String> {
            override val context: Context = this@BaseSelectionPreferenceMetadataTest.context
            override val keyIdRes: Int = 0
            override val keyStringRes: Int = 0
            override val key: String = "test_key_str"
            override val title: Int = 0
            override val purpose: Int = 0

            override fun getPossibleValueList(): List<String> {
                return listOf("Auto", "Day", "Night")
            }

            override val hint: Int = 0
        }

        val possibleValues = metadata.possibleValues
        assertThat(possibleValues).isNotNull()

        val json = JSONObject(possibleValues!!)
        assertThat(json.getString("type")).isEqualTo("Enum")

        val valuesArray = json.getJSONArray("values")
        assertThat(valuesArray.length()).isEqualTo(3)
        assertThat(valuesArray.getString(0)).isEqualTo("Auto")
        assertThat(valuesArray.getString(1)).isEqualTo("Day")
        assertThat(valuesArray.getString(2)).isEqualTo("Night")
    }
}
