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

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.settingslib.bluetooth.CachedBluetoothDevice
import com.android.settingslib.bluetooth.CachedBluetoothDeviceManager
import com.android.settingslib.bluetooth.LocalBluetoothManager
import com.android.settingslib.bluetooth.LocalBluetoothProfile
import com.google.common.truth.Truth.assertThat
import java.lang.AutoCloseable
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations

@RunWith(AndroidJUnit4::class)
class BluetoothProfileStoreTest {

    private lateinit var mockitoCloseable: AutoCloseable
    private lateinit var context: Context
    private lateinit var store: BluetoothProfileStore

    @Mock
    private lateinit var mockLocalBluetoothManager: LocalBluetoothManager
    @Mock
    private lateinit var mockDevice: BluetoothDevice
    @Mock
    private lateinit var mockCachedDevice: CachedBluetoothDevice

    @Before
    fun setUp() {
        mockitoCloseable = MockitoAnnotations.openMocks(this)
        context = mock(Context::class.java)

        // Inject mockLocalBluetoothManager into LocalBluetoothManager.sInstance using reflection
        // to avoid static mocking issues.
        val field = LocalBluetoothManager::class.java.getDeclaredField("sInstance")
        field.isAccessible = true
        field.set(null, mockLocalBluetoothManager)

        // Default baseKey to KEY_PHONE_CALLS (profileId = HEADSET_CLIENT)
        store = BluetoothProfileStore(context, BluetoothProfileStore.KEY_PHONE_CALLS)
    }

    @After
    fun tearDown() {
        mockitoCloseable.close()
        // Reset the singleton instance to avoid leaking mocks
        val field = LocalBluetoothManager::class.java.getDeclaredField("sInstance")
        field.isAccessible = true
        field.set(null, null)
    }

    @Test
    fun getItems_deviceSupportsProfile_returnsDevice() {
        val cachedDeviceManager = mock(CachedBluetoothDeviceManager::class.java)
        `when`(mockLocalBluetoothManager.cachedDeviceManager).thenReturn(cachedDeviceManager)
        `when`(cachedDeviceManager.cachedDevicesCopy).thenReturn(listOf(mockCachedDevice))

        `when`(mockCachedDevice.device).thenReturn(mockDevice)
        `when`(mockDevice.bondState).thenReturn(BluetoothDevice.BOND_BONDED)
        `when`(mockCachedDevice.address).thenReturn("00:11:22:33:44:55")
        `when`(mockCachedDevice.name).thenReturn("Test Device")

        // Mock profile list on device containing HEADSET_CLIENT
        val mockProfile = mock(LocalBluetoothProfile::class.java)
        `when`(mockProfile.profileId).thenReturn(BluetoothProfile.HEADSET_CLIENT)
        `when`(mockCachedDevice.profiles).thenReturn(listOf(mockProfile))

        val items = store.getItems()
        val devices = items["bluetooth_device"]
        assertThat(devices).isNotNull()
        assertThat(devices).hasSize(1)
        assertThat(devices!![0].key).isEqualTo("00:11:22:33:44:55")
        assertThat(devices[0].name).isEqualTo("Test Device")
    }

    @Test
    fun getItems_deviceDoesNotSupportProfile_filtersOutDevice() {
        val cachedDeviceManager = mock(CachedBluetoothDeviceManager::class.java)
        `when`(mockLocalBluetoothManager.cachedDeviceManager).thenReturn(cachedDeviceManager)
        `when`(cachedDeviceManager.cachedDevicesCopy).thenReturn(listOf(mockCachedDevice))

        `when`(mockCachedDevice.device).thenReturn(mockDevice)
        `when`(mockDevice.bondState).thenReturn(BluetoothDevice.BOND_BONDED)
        `when`(mockCachedDevice.address).thenReturn("00:11:22:33:44:55")

        // Mock profile list on device containing different profile (e.g. A2DP)
        val mockProfile = mock(LocalBluetoothProfile::class.java)
        `when`(mockProfile.profileId).thenReturn(BluetoothProfile.A2DP)
        `when`(mockCachedDevice.profiles).thenReturn(listOf(mockProfile))

        val items = store.getItems()
        val devices = items["bluetooth_device"]
        assertThat(devices).isNotNull()
        assertThat(devices).isEmpty()
    }
}
