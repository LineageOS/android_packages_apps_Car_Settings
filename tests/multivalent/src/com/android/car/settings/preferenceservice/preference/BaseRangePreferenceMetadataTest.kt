/*
 * Copyright 2026 The Android Open Source Project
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
class BaseRangePreferenceMetadataTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun getPossibleValues_returnsValidJsonRange() {
        val metadata = object : BaseRangePreferenceMetadata {
            override val context: Context = this@BaseRangePreferenceMetadataTest.context
            override val keyIdRes: Int = 0
            override val keyStringRes: Int = 0
            override val key: String = "test_key"
            override val title: Int = 0
            override val purpose: Int = 0
            override val min: Int = 10
            override val max: Int = 50
            override val step: Int = 5
        }

        val possibleValues = metadata.possibleValues
        assertThat(possibleValues).isNotNull()

        val json = JSONObject(possibleValues!!)
        assertThat(json.getString("type")).isEqualTo("Range")
        assertThat(json.getString("valueType")).isEqualTo("INTEGER")
        assertThat(json.getInt("start")).isEqualTo(10)
        assertThat(json.getInt("end")).isEqualTo(50)
        assertThat(json.getInt("step")).isEqualTo(5)
    }
}
