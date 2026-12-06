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

package com.android.car.settings.common

import android.content.Context
import android.view.View
import androidx.preference.Preference
import androidx.preference.PreferenceManager
import androidx.preference.PreferenceViewHolder
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.settings.preferenceservice.preference.BasePreferenceMetadata
import com.android.car.settings.preferenceservice.preference.ExportedPreference
import com.android.settingslib.datastore.KeyValueStore
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

@RunWith(AndroidJUnit4::class)
class HighlightablePreferenceGroupAdapterTest {

    private lateinit var context: Context
    private lateinit var adapter: HighlightablePreferenceGroupAdapter

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun onBindViewHolder_exportedPreference_setsResourceId() {
        val metadata = mock<BasePreferenceMetadata>()
        whenever(metadata.keyIdRes).thenReturn(12345)
        val screen = PreferenceManager(context).createPreferenceScreen(context).apply {
            addPreference(TestExportedPreference(context, metadata))
        }
        adapter = HighlightablePreferenceGroupAdapter(screen)

        val itemView = View(context)
        adapter.onBindViewHolder(PreferenceViewHolder.createInstanceForTests(itemView), 0)

        assertThat(itemView.id).isEqualTo(12345)
    }

    @Test
    fun onBindViewHolder_exportedPreference_zeroResourceId_throwsIllegalStateException() {
        val metadata = mock<BasePreferenceMetadata>()
        whenever(metadata.keyIdRes).thenReturn(0)
        val screen = PreferenceManager(context).createPreferenceScreen(context).apply {
            addPreference(TestExportedPreference(context, metadata))
        }
        adapter = HighlightablePreferenceGroupAdapter(screen)

        val holder = PreferenceViewHolder.createInstanceForTests(View(context))
        assertThrows(IllegalStateException::class.java) { adapter.onBindViewHolder(holder, 0) }
    }

    private class TestExportedPreference(
        context: Context,
        override val metadata: BasePreferenceMetadata,
        override val storage: KeyValueStore = mock<KeyValueStore>()
    ) : Preference(context), ExportedPreference
}
