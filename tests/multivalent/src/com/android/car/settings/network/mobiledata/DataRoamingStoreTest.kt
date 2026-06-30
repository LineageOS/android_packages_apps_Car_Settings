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

package com.android.car.settings.network.mobiledata

import android.content.Context
import android.telephony.TelephonyManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations

@RunWith(AndroidJUnit4::class)
class DataRoamingStoreTest {

    private lateinit var context: Context
    private lateinit var store: DataRoamingStore

    @Mock
    private lateinit var mockTelephonyManager: TelephonyManager

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        context = mock(Context::class.java)

        `when`(context.getSystemService(TelephonyManager::class.java))
            .thenReturn(mockTelephonyManager)
        `when`(mockTelephonyManager.createForSubscriptionId(1)).thenReturn(mockTelephonyManager)

        store = DataRoamingStore(context)
        store.subId = 1
    }

    @Test
    fun getValue_invalidKey_returnsNull() {
        val value = store.getValue("invalid_key", java.lang.Boolean::class.java)
        assertThat(value).isNull()
    }

    @Test
    fun getValue_telephonyManagerNull_returnsFalse() {
        val mockContext = mock(Context::class.java)
        `when`(mockContext.getSystemService(TelephonyManager::class.java)).thenReturn(null)
        val roamingStore = DataRoamingStore(mockContext)
        roamingStore.subId = 1

        val value = roamingStore.getValue(
            DataRoamingStore.KEY,
            java.lang.Boolean::class.java
        ) as Boolean?
        assertThat(value).isFalse()
    }

    @Test
    fun getValue_roamingEnabled_returnsTrue() {
        `when`(mockTelephonyManager.isDataRoamingEnabled).thenReturn(true)

        val value = store.getValue(DataRoamingStore.KEY, java.lang.Boolean::class.java) as Boolean?
        assertThat(value).isTrue()
    }

    @Test
    fun getValue_roamingDisabled_returnsFalse() {
        `when`(mockTelephonyManager.isDataRoamingEnabled).thenReturn(false)

        val value = store.getValue(DataRoamingStore.KEY, java.lang.Boolean::class.java) as Boolean?
        assertThat(value).isFalse()
    }

    @Test
    fun setValue_invalidKey_doesNotInteract() {
        store.setValue(
            "invalid_key",
            java.lang.Boolean::class.java,
            true as Any as java.lang.Boolean
        )
        verify(mockTelephonyManager, never()).setDataRoamingEnabled(true)
    }

    @Test
    fun setValue_invalidType_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException::class.java) {
            store.setValue(DataRoamingStore.KEY, String::class.java, "not a boolean")
        }
    }

    @Test
    fun setValue_telephonyManagerNull_returnsSafely() {
        val mockContext = mock(Context::class.java)
        `when`(mockContext.getSystemService(TelephonyManager::class.java)).thenReturn(null)
        val roamingStore = DataRoamingStore(mockContext)
        roamingStore.subId = 1

        roamingStore.setValue(
            DataRoamingStore.KEY,
            java.lang.Boolean::class.java,
            true as Any as java.lang.Boolean
        )
    }

    @Test
    fun setValue_enableTrue_enablesRoaming() {
        store.setValue(
            DataRoamingStore.KEY,
            java.lang.Boolean::class.java,
            true as Any as java.lang.Boolean
        )
        verify(mockTelephonyManager).setDataRoamingEnabled(true)
    }

    @Test
    fun setValue_enableFalse_disablesRoaming() {
        store.setValue(
            DataRoamingStore.KEY,
            java.lang.Boolean::class.java,
            false as Any as java.lang.Boolean
        )
        verify(mockTelephonyManager).setDataRoamingEnabled(false)
    }

    @Test
    fun contains_validKey_returnsTrue() {
        assertThat(store.contains(DataRoamingStore.KEY)).isTrue()
    }

    @Test
    fun contains_invalidKey_returnsFalse() {
        assertThat(store.contains("invalid_key")).isFalse()
    }
}
