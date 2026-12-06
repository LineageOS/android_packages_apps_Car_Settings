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

package com.android.car.settings.privacy.microphone

import android.content.Context
import android.hardware.SensorPrivacyManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.eq
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations

@RunWith(AndroidJUnit4::class)
class MicrophoneStateStoreTest {

    private lateinit var context: Context
    private lateinit var store: MicrophoneStateStore

    @Mock
    private lateinit var mockSensorPrivacyManager: SensorPrivacyManager

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)
        context = mock(Context::class.java)

        `when`(context.getSystemService(SensorPrivacyManager::class.java))
            .thenReturn(mockSensorPrivacyManager)
        `when`(context.mainExecutor).thenReturn(Runnable::run)

        store = MicrophoneStateStore(context)
    }

    /**
     * Invalid key should return null instead of raising exception.
     */
    @Test
    fun getValue_invalidKey_returnsNull() {
        val value = store.getValue("invalid_key", java.lang.Boolean::class.java)
        assertThat(value).isNull()
    }

    /**
     * Core functionality of data store. When SensorPrivacy is DISABLED (microphone is unmuted /
     * enabled), the store should return true.
     */
    @Test
    fun getValue_microphoneEnabled_returnsTrue() {
        `when`(mockSensorPrivacyManager.isSensorPrivacyEnabled(
            eq(SensorPrivacyManager.Sensors.MICROPHONE)
        )).thenReturn(false)

        val value = store.getValue(
            MicrophoneStateStore.KEY,
            java.lang.Boolean::class.java
        ) as Boolean?
        assertThat(value).isTrue()
    }

    /**
     * Core functionality of data store. When SensorPrivacy is ENABLED (microphone is muted /
     * disabled), the store should return false.
     */
    @Test
    fun getValue_microphoneDisabled_returnsFalse() {
        `when`(mockSensorPrivacyManager.isSensorPrivacyEnabled(
            eq(SensorPrivacyManager.Sensors.MICROPHONE)
        )).thenReturn(true)

        val value = store.getValue(
            MicrophoneStateStore.KEY,
            java.lang.Boolean::class.java
        ) as Boolean?
        assertThat(value).isFalse()
    }

    /**
     * Invalid key on SET should raise Exceptions.
     */
    @Test
    fun setValue_invalidKey_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException::class.java) {
            store.setValue(
                "invalid_key",
                java.lang.Boolean::class.java,
                true as Any as java.lang.Boolean
            )
        }
    }

    /**
     * Invalid type on SET should raise Exceptions.
     */
    @Test
    fun setValue_invalidType_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException::class.java) {
            store.setValue(MicrophoneStateStore.KEY, String::class.java, "not a boolean")
        }
    }

    /**
     * Core functionality of data store. When set true is called, disable sensor privacy (enables
     * microphone).
     */
    @Test
    fun setValue_enableTrue_enablesMicrophone() {
        store.setValue(
            MicrophoneStateStore.KEY,
            java.lang.Boolean::class.java,
            true as Any as java.lang.Boolean
        )
        verify(mockSensorPrivacyManager).setSensorPrivacyForProfileGroup(
            eq(SensorPrivacyManager.Sources.SETTINGS),
            eq(SensorPrivacyManager.Sensors.MICROPHONE),
            eq(false)
        )
    }

    /**
     * Core functionality of data store. When set false is called, enable sensor privacy (disables
     * microphone).
     */
    @Test
    fun setValue_enableFalse_disablesMicrophone() {
        store.setValue(
            MicrophoneStateStore.KEY,
            java.lang.Boolean::class.java,
            false as Any as java.lang.Boolean
        )
        verify(mockSensorPrivacyManager).setSensorPrivacyForProfileGroup(
            eq(SensorPrivacyManager.Sources.SETTINGS),
            eq(SensorPrivacyManager.Sensors.MICROPHONE),
            eq(true)
        )
    }

    /**
     * Tests that contains returns true on predefined key.
     */
    @Test
    fun contains_validKey_returnsTrue() {
        assertThat(store.contains(MicrophoneStateStore.KEY)).isTrue()
    }

    /**
     * Invalid key should return false instead of raising exception.
     */
    @Test
    fun contains_invalidKey_returnsFalse() {
        assertThat(store.contains("invalid_key")).isFalse()
    }
}
