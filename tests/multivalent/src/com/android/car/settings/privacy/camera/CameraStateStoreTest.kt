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

package com.android.car.settings.privacy.camera

import android.content.Context
import android.hardware.SensorPrivacyManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.After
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
class CameraStateStoreTest {

    private lateinit var context: Context
    private lateinit var store: CameraStateStore
    private lateinit var mockitoCloseable: AutoCloseable

    @Mock
    private lateinit var mockSensorPrivacyManager: SensorPrivacyManager

    @Before
    fun setUp() {
        mockitoCloseable = MockitoAnnotations.openMocks(this)
        context = mock(Context::class.java)

        `when`(context.getSystemService(SensorPrivacyManager::class.java))
            .thenReturn(mockSensorPrivacyManager)
        `when`(context.mainExecutor).thenReturn(Runnable::run)
    }

    @After
    fun tearDown() {
        mockitoCloseable.close()
    }

    /**
     * Invalid key should return null instead of raising exception.
     */
    @Test
    fun getValue_invalidKey_returnsNull() {
        `when`(mockSensorPrivacyManager.getCameraPrivacyAllowlist()).thenReturn(emptyList())
        store = CameraStateStore(context)

        val value = store.getValue("invalid_key", java.lang.Boolean::class.java)
        assertThat(value).isNull()
    }

    /**
     * Core functionality of data store. When SensorPrivacy state is DISABLED (camera is active /
     * enabled), the store should return true.
     */
    @Test
    fun getValue_cameraEnabled_returnsTrue() {
        `when`(mockSensorPrivacyManager.getCameraPrivacyAllowlist()).thenReturn(emptyList())
        store = CameraStateStore(context)

        `when`(mockSensorPrivacyManager.getSensorPrivacyState(
            eq(SensorPrivacyManager.TOGGLE_TYPE_SOFTWARE),
            eq(SensorPrivacyManager.Sensors.CAMERA)
        )).thenReturn(SensorPrivacyManager.StateTypes.DISABLED)

        val value = store.getValue(
            CameraStateStore.KEY,
            java.lang.Boolean::class.java
        ) as Boolean?
        assertThat(value).isTrue()
    }

    /**
     * Core functionality of data store. When SensorPrivacy state is ENABLED (camera is muted /
     * disabled), the store should return false.
     */
    @Test
    fun getValue_cameraDisabled_returnsFalse() {
        `when`(mockSensorPrivacyManager.getCameraPrivacyAllowlist()).thenReturn(emptyList())
        store = CameraStateStore(context)

        `when`(mockSensorPrivacyManager.getSensorPrivacyState(
            eq(SensorPrivacyManager.TOGGLE_TYPE_SOFTWARE),
            eq(SensorPrivacyManager.Sensors.CAMERA)
        )).thenReturn(SensorPrivacyManager.StateTypes.ENABLED)

        val value = store.getValue(
            CameraStateStore.KEY,
            java.lang.Boolean::class.java
        ) as Boolean?
        assertThat(value).isFalse()
    }

    /**
     * Invalid key on SET should raise Exceptions.
     */
    @Test
    fun setValue_invalidKey_throwsIllegalArgumentException() {
        `when`(mockSensorPrivacyManager.getCameraPrivacyAllowlist()).thenReturn(emptyList())
        store = CameraStateStore(context)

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
        `when`(mockSensorPrivacyManager.getCameraPrivacyAllowlist()).thenReturn(emptyList())
        store = CameraStateStore(context)

        assertThrows(IllegalArgumentException::class.java) {
            store.setValue(CameraStateStore.KEY, String::class.java, "not a boolean")
        }
    }

    /**
     * Core functionality of data store. When set true is called, disable sensor privacy (enables
     * camera).
     */
    @Test
    fun setValue_enableTrue_enablesCamera() {
        `when`(mockSensorPrivacyManager.getCameraPrivacyAllowlist()).thenReturn(emptyList())
        store = CameraStateStore(context)

        store.setValue(
            CameraStateStore.KEY,
            java.lang.Boolean::class.java,
            true as Any as java.lang.Boolean
        )
        verify(mockSensorPrivacyManager).setSensorPrivacyStateForProfileGroup(
            eq(SensorPrivacyManager.Sources.SETTINGS),
            eq(SensorPrivacyManager.Sensors.CAMERA),
            eq(SensorPrivacyManager.StateTypes.DISABLED)
        )
    }

    /**
     * Core functionality of data store. When set false is called and there is NO camera privacy
     * allowlist, enable full sensor privacy (disables camera completely).
     */
    @Test
    fun setValue_enableFalse_disablesCamera_noAllowlist() {
        `when`(mockSensorPrivacyManager.getCameraPrivacyAllowlist()).thenReturn(emptyList())
        store = CameraStateStore(context)

        store.setValue(
            CameraStateStore.KEY,
            java.lang.Boolean::class.java,
            false as Any as java.lang.Boolean
        )
        verify(mockSensorPrivacyManager).setSensorPrivacyStateForProfileGroup(
            eq(SensorPrivacyManager.Sources.SETTINGS),
            eq(SensorPrivacyManager.Sensors.CAMERA),
            eq(SensorPrivacyManager.StateTypes.ENABLED)
        )
    }

    /**
     * Core functionality of data store. When set false is called and there IS a camera privacy
     * allowlist, enable sensor privacy with allowlisted apps exception (disables camera for
     * non-allowlisted infotainment apps).
     */
    @Test
    fun setValue_enableFalse_disablesCamera_withAllowlist() {
        `when`(mockSensorPrivacyManager.getCameraPrivacyAllowlist())
            .thenReturn(listOf("com.example.allowlisted"))
        store = CameraStateStore(context)

        store.setValue(
            CameraStateStore.KEY,
            java.lang.Boolean::class.java,
            false as Any as java.lang.Boolean
        )
        verify(mockSensorPrivacyManager).setSensorPrivacyStateForProfileGroup(
            eq(SensorPrivacyManager.Sources.SETTINGS),
            eq(SensorPrivacyManager.Sensors.CAMERA),
            eq(SensorPrivacyManager.StateTypes.ENABLED_EXCEPT_ALLOWLISTED_APPS)
        )
    }

    /**
     * Tests that contains returns true on predefined key.
     */
    @Test
    fun contains_validKey_returnsTrue() {
        `when`(mockSensorPrivacyManager.getCameraPrivacyAllowlist()).thenReturn(emptyList())
        store = CameraStateStore(context)

        assertThat(store.contains(CameraStateStore.KEY)).isTrue()
    }

    /**
     * Invalid key should return false instead of raising exception.
     */
    @Test
    fun contains_invalidKey_returnsFalse() {
        `when`(mockSensorPrivacyManager.getCameraPrivacyAllowlist()).thenReturn(emptyList())
        store = CameraStateStore(context)

        assertThat(store.contains("invalid_key")).isFalse()
    }
}
