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

package com.android.car.settings.bluetooth.togglestate

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations

@RunWith(AndroidJUnit4::class)
class BluetoothStateStoreTest {

    private lateinit var context: Context
    private lateinit var store: BluetoothStateStore

    @Mock
    private lateinit var mockBluetoothManager: BluetoothManager
    @Mock
    private lateinit var mockBluetoothAdapter: BluetoothAdapter

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        context = mock(Context::class.java)

        `when`(
            context.getSystemService(BluetoothManager::class.java)
        ).thenReturn(mockBluetoothManager)
        `when`(mockBluetoothManager.adapter).thenReturn(mockBluetoothAdapter)
        `when`(context.mainExecutor).thenReturn(Runnable::run)

        store = BluetoothStateStore(context)
    }

    /**
     * TODO (b/513009288): Investigate using BaseKeyValueStoreTest.
     * Invalid key should return null instead of raising exception.
     */
    @Test
    fun getValue_invalidKey_returnsNull() {
        val value = store.getValue("invalid_key", java.lang.Boolean::class.java)
        assertThat(value).isNull()
    }

    /**
     * Return false to indicate that Bluetooth is not available. This test should be updated if
     * we decide to raise Exception later instead.
     */
    @Test
    fun getValue_bluetoothManagerNull_returnsFalse() {
        val mockContext = mock(Context::class.java)
        `when`(mockContext.getSystemService(BluetoothManager::class.java)).thenReturn(null)
        val bluetoothStore = BluetoothStateStore(mockContext)

        val value = bluetoothStore.getValue(
            BluetoothStateStore.KEY,
            java.lang.Boolean::class.java
        ) as Boolean?
        assertThat(value).isFalse()
    }

    /**
     * Return false to indicate that Bluetooth is not available. This test should be updated if
     * we decide to raise Exception later instead.
     */
    @Test
    fun getValue_bluetoothAdapterNull_returnsFalse() {
        val mockContext = mock(Context::class.java)
        val mockManager = mock(BluetoothManager::class.java)
        `when`(mockContext.getSystemService(BluetoothManager::class.java)).thenReturn(mockManager)
        `when`(mockManager.adapter).thenReturn(null)
        val bluetoothStore = BluetoothStateStore(mockContext)

        val value = bluetoothStore.getValue(
            BluetoothStateStore.KEY,
            java.lang.Boolean::class.java
        ) as Boolean?
        assertThat(value).isFalse()
    }

    /** Core functionality of data store. When ENABLED the store should return true */
    @Test
    fun getValue_bluetoothEnabled_returnsTrue() {
        `when`(mockBluetoothAdapter.state).thenReturn(BluetoothAdapter.STATE_ON)

        val value = store.getValue(
            BluetoothStateStore.KEY,
            java.lang.Boolean::class.java
        ) as Boolean?
        assertThat(value).isTrue()
    }

    /**
     * Special case for transition state. The current behavior is to report {@code true} to user
     * so that any UI components listening shall toggles flip to "enabled".
     */
    @Test
    fun getValue_bluetoothEnabling_returnsTrue() {
        `when`(mockBluetoothAdapter.state).thenReturn(BluetoothAdapter.STATE_TURNING_ON)

        val value = store.getValue(
            BluetoothStateStore.KEY,
            java.lang.Boolean::class.java
        ) as Boolean?
        assertThat(value).isTrue()
    }

    /** Core functionality of data store. When DISABLED the store should return false */
    @Test
    fun getValue_bluetoothDisabled_returnsFalse() {
        `when`(mockBluetoothAdapter.state).thenReturn(BluetoothAdapter.STATE_OFF)

        val value = store.getValue(
            BluetoothStateStore.KEY,
            java.lang.Boolean::class.java
        ) as Boolean?
        assertThat(value).isFalse()
    }

    /**
     * TODO (b/513009288): Investigate using BaseKeyValueStoreTest.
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
     * TODO (b/513009288): Investigate using BaseKeyValueStoreTest.
     * Invalid type on SET should raise Exceptions.
     */
    @Test
    fun setValue_invalidType_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException::class.java) {
            store.setValue(BluetoothStateStore.KEY, String::class.java, "not a boolean")
        }
    }

    /** Edge case where Bluetooth adapter is null. Set should raise IllegalStateException. */
    @Test
    fun setValue_bluetoothAdapterNull_throwsIllegalStateException() {
        val mockContext = mock(Context::class.java)
        val mockManager = mock(BluetoothManager::class.java)
        `when`(mockContext.getSystemService(BluetoothManager::class.java)).thenReturn(mockManager)
        `when`(mockManager.adapter).thenReturn(null)
        val bluetoothStore = BluetoothStateStore(mockContext)

        assertThrows(IllegalStateException::class.java) {
            bluetoothStore.setValue(
                BluetoothStateStore.KEY,
                java.lang.Boolean::class.java,
                true as Any as java.lang.Boolean
            )
        }
    }

    /** Test that setting value to true enables Bluetooth. */
    @Test
    @Suppress("DEPRECATION")
    fun setValue_enableTrue_enablesBluetooth() {
        store.setValue(
            BluetoothStateStore.KEY,
            java.lang.Boolean::class.java,
            true as Any as java.lang.Boolean
        )
        verify(mockBluetoothAdapter).enable()
    }

    /** Test that setting value to false disables Bluetooth. */
    @Test
    @Suppress("DEPRECATION")
    fun setValue_enableFalse_disablesBluetooth() {
        store.setValue(
            BluetoothStateStore.KEY,
            java.lang.Boolean::class.java,
            false as Any as java.lang.Boolean
        )
        verify(mockBluetoothAdapter).disable()
    }

    /** Test that contains returns true for valid key. */
    @Test
    fun contains_validKey_returnsTrue() {
        assertThat(store.contains(BluetoothStateStore.KEY)).isTrue()
    }

    /** Test that contains returns false for invalid key. */
    @Test
    fun contains_invalidKey_returnsFalse() {
        assertThat(store.contains("invalid_key")).isFalse()
    }
}
