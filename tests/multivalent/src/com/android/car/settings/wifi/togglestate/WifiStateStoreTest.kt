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

package com.android.car.settings.wifi.togglestate

import android.content.Context
import android.net.wifi.WifiManager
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
class WifiStateStoreTest {

    private lateinit var context: Context
    private lateinit var store: WifiStateStore

    @Mock
    private lateinit var mockWifiManager: WifiManager

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)
        context = mock(Context::class.java)

        `when`(context.getSystemService(WifiManager::class.java)).thenReturn(mockWifiManager)
        `when`(context.mainExecutor).thenReturn(Runnable::run)

        store = WifiStateStore(context)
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
     * Return false to indicate that WiFi is not available. This test should be updated if
     * we decide to raise Exception later instead.
     */
    @Test
    fun getValue_wifiManagerNull_returnsFalse() {
        val mockContext = mock(Context::class.java)
        `when`(mockContext.getSystemService(WifiManager::class.java)).thenReturn(null)
        val wifiStore = WifiStateStore(mockContext)

        val value = wifiStore.getValue(
            WifiStateStore.KEY,
            java.lang.Boolean::class.java
        ) as Boolean?
        assertThat(value).isFalse()
    }

    /** Core functionality of data store. When ENABLED the store should return true */
    @Test
    fun getValue_wifiEnabled_returnsTrue() {
        `when`(mockWifiManager.wifiState).thenReturn(WifiManager.WIFI_STATE_ENABLED)

        val value = store.getValue(WifiStateStore.KEY, java.lang.Boolean::class.java) as Boolean?
        assertThat(value).isTrue()
    }

    /**
     * Special case for transition state. The current behavior is to report {@code true} to user
     * so that any UI components listening shall toggles flip to "enabled".
     */
    @Test
    fun getValue_wifiEnabling_returnsTrue() {
        `when`(mockWifiManager.wifiState).thenReturn(WifiManager.WIFI_STATE_ENABLING)

        val value = store.getValue(WifiStateStore.KEY, java.lang.Boolean::class.java) as Boolean?
        assertThat(value).isTrue()
    }

    /** Core functionality of data store. When DISABLED the store should return false */
    @Test
    fun getValue_wifiDisabled_returnsFalse() {
        `when`(mockWifiManager.wifiState).thenReturn(WifiManager.WIFI_STATE_DISABLED)

        val value = store.getValue(WifiStateStore.KEY, java.lang.Boolean::class.java) as Boolean?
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
            store.setValue(WifiStateStore.KEY, String::class.java, "not a boolean")
        }
    }

    /** Edge case where Wi-Fi manager is null. Set should raise IllegalStateException. */
    @Test
    fun setValue_wifiManagerNull_throwsIllegalStateException() {
        val mockContext = mock(Context::class.java)
        `when`(mockContext.getSystemService(WifiManager::class.java)).thenReturn(null)
        val wifiStore = WifiStateStore(mockContext)

        assertThrows(IllegalStateException::class.java) {
            wifiStore.setValue(
                WifiStateStore.KEY,
                java.lang.Boolean::class.java,
                true as Any as java.lang.Boolean
            )
        }
    }

    /** Core functionality of data store. When set true is called, enable Wi-Fi. */
    @Test
    fun setValue_enableTrue_enablesWifi() {
        store.setValue(
            WifiStateStore.KEY,
            java.lang.Boolean::class.java,
            true as Any as java.lang.Boolean
        )
        verify(mockWifiManager).isWifiEnabled = true
    }

    /** Core functionality of data store. When set false is called, disable Wi-Fi. */
    @Test
    fun setValue_enableFalse_disablesWifi() {
        store.setValue(
            WifiStateStore.KEY,
            java.lang.Boolean::class.java,
            false as Any as java.lang.Boolean
        )
        verify(mockWifiManager).isWifiEnabled = false
    }

    /** Tests that contains returns true on predefined key */
    @Test
    fun contains_validKey_returnsTrue() {
        assertThat(store.contains(WifiStateStore.KEY)).isTrue()
    }

    /**
     * TODO (b/513009288): Investigate using BaseKeyValueStoreTest.
     * Invalid key should return null instead of raising exception.
     */
    @Test
    fun contains_invalidKey_returnsFalse() {
        assertThat(store.contains("invalid_key")).isFalse()
    }
}
