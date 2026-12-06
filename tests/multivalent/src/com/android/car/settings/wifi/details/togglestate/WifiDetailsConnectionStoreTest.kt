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

package com.android.car.settings.wifi.details.togglestate

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.ScanResult
import android.net.wifi.WifiConfiguration
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.net.wifi.WifiSsid
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.Mock
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations

/**
 * Multivalent Robolectric unit tests for the [WifiDetailsConnectionStore] class.
 */
@RunWith(AndroidJUnit4::class)
class WifiDetailsConnectionStoreTest {

    private lateinit var context: Context
    private lateinit var store: WifiDetailsConnectionStore

    @Mock
    private lateinit var mockWifiManager: WifiManager
    @Mock
    private lateinit var mockWifiInfo: WifiInfo
    @Mock
    private lateinit var mockConnectivityManager: ConnectivityManager
    @Mock
    private lateinit var mockNetwork: Network
    @Mock
    private lateinit var mockNetworkCapabilities: NetworkCapabilities

    @Suppress("DEPRECATION")
    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        context = mock(Context::class.java)
        `when`(context.getSystemService(WifiManager::class.java)).thenReturn(mockWifiManager)
        `when`(mockWifiManager.connectionInfo).thenReturn(mockWifiInfo)
        `when`(context.getSystemService(ConnectivityManager::class.java))
            .thenReturn(mockConnectivityManager)
        `when`(mockConnectivityManager.activeNetwork).thenReturn(mockNetwork)
        `when`(mockConnectivityManager.getNetworkCapabilities(mockNetwork))
            .thenReturn(mockNetworkCapabilities)
        `when`(mockNetworkCapabilities.transportInfo).thenReturn(mockWifiInfo)
        store = WifiDetailsConnectionStore(context)
    }

    /**
     * Verifies that [WifiDetailsConnectionStore.getValue] returns null when queried with an
     * invalid preference key format.
     */
    @Test
    fun getValue_invalidKey_returnsNull() {
        val value = store.getValue("invalid_key", java.lang.Boolean::class.java)
        assertThat(value).isNull()
    }

    /**
     * Verifies that the store returns false when the Wi-Fi entry is not currently connected.
     */
    @Test
    fun getValue_wifiDisconnected_returnsFalse() {
        `when`(mockWifiInfo.ssid).thenReturn("\"OtherWifi\"")

        val key = WifiDetailsConnectionStore.getKeyForWifiEntry("MyWifi")
        val value = store.getValue(key, java.lang.Boolean::class.java) as Boolean?
        assertThat(value).isFalse()
    }

    /**
     * Verifies that the store returns true when the Wi-Fi entry is currently connected.
     */
    @Test
    fun getValue_wifiConnected_returnsTrue() {
        `when`(mockWifiInfo.ssid).thenReturn("\"MyWifi\"")

        val key = WifiDetailsConnectionStore.getKeyForWifiEntry("MyWifi")
        val value = store.getValue(key, java.lang.Boolean::class.java) as Boolean?
        assertThat(value).isTrue()
    }

    /**
     * Verifies that [WifiDetailsConnectionStore.setValue] with an invalid key throws [IllegalArgumentException].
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
        verify(mockWifiManager, never()).connect(
            anyInt(),
            any(WifiManager.ActionListener::class.java),
        )
    }

    /**
     * Verifies that [WifiDetailsConnectionStore.setValue] with an invalid type throws an exception.
     */
    @Test
    fun setValue_invalidType_throwsIllegalArgumentException() {
        val key = WifiDetailsConnectionStore.getKeyForWifiEntry("MyWifi")
        assertThrows(IllegalArgumentException::class.java) {
            store.setValue(key, String::class.java, "not a boolean")
        }
    }

    /**
     * Verifies that setting the connection state of a saved network to true triggers a connection
     * request via [WifiManager].
     */
    @Test
    fun setValue_enableTrue_connectsToSavedNetwork() {
        val config = WifiConfiguration().apply {
            SSID = "\"MyWifi\""
            networkId = 123
        }
        `when`(mockWifiManager.privilegedConfiguredNetworks).thenReturn(listOf(config))

        val key = WifiDetailsConnectionStore.getKeyForWifiEntry("MyWifi")
        store.setValue(key, java.lang.Boolean::class.java, true as Any as java.lang.Boolean)

        verify(mockWifiManager).connect(eq(123), any(WifiManager.ActionListener::class.java))
    }

    /**
     * Verifies that setting the connection state of the active network to false triggers a
     * disconnection request via [WifiManager].
     */
    @Suppress("DEPRECATION")
    @Test
    fun setValue_enableFalse_disconnectsFromActiveNetwork() {
        `when`(mockWifiInfo.ssid).thenReturn("\"MyWifi\"")

        val key = WifiDetailsConnectionStore.getKeyForWifiEntry("MyWifi")
        store.setValue(key, java.lang.Boolean::class.java, false as Any as java.lang.Boolean)

        verify(mockWifiManager).disconnect()
    }

    /**
     * Verifies that [WifiDetailsConnectionStore.contains] returns true for valid parameterized keys.
     */
    @Test
    fun contains_validKey_returnsTrue() {
        val key = WifiDetailsConnectionStore.getKeyForWifiEntry("MyWifi")
        assertThat(store.contains(key)).isTrue()
    }

    /**
     * Verifies that [WifiDetailsConnectionStore.contains] returns false for invalid keys.
     */
    @Test
    fun contains_invalidKey_returnsFalse() {
        assertThat(store.contains("invalid_key")).isFalse()
    }

    /**
     * Verifies that [WifiDetailsConnectionStore.getItems] successfully aggregates saved networks
     * and open scan results, filtering out secure scan results.
     */
    @Test
    fun getItems_returnsSavedAndOpenNetworks() {
        val savedConfig = WifiConfiguration().apply {
            SSID = "\"SavedWifi\""
        }
        `when`(mockWifiManager.privilegedConfiguredNetworks).thenReturn(listOf(savedConfig))

        val openScan = ScanResult().apply {
            setWifiSsid(WifiSsid.fromBytes("OpenWifi".toByteArray(StandardCharsets.UTF_8)))
            capabilities = "[ESS]"
        }
        val secureScan = ScanResult().apply {
            setWifiSsid(WifiSsid.fromBytes("SecureWifi".toByteArray(StandardCharsets.UTF_8)))
            capabilities = "[WPA2-PSK-CCMP][ESS]"
        }
        `when`(mockWifiManager.scanResults).thenReturn(listOf(openScan, secureScan))

        val itemsMap = store.getItems()
        val wifiNetworkItems = itemsMap["wifi_network"]

        assertThat(wifiNetworkItems).isNotNull()
        assertThat(wifiNetworkItems!!.map { it.name }).containsExactly("SavedWifi", "OpenWifi")
        assertThat(wifiNetworkItems.map { it.key }).containsExactly("SavedWifi", "OpenWifi")
    }

    // Helper extensions to work around Mockito generic typing in Kotlin
    private fun <T> any(type: Class<T>): T = org.mockito.Mockito.any(type)
    private fun <T> eq(value: T): T = org.mockito.Mockito.eq(value)
}
