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
class MobileDataStoreTest {

    private lateinit var context: Context
    private lateinit var store: MobileDataStore

    @Mock
    private lateinit var mockTelephonyManager: TelephonyManager

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        context = mock(Context::class.java)

        `when`(context.getSystemService(TelephonyManager::class.java))
            .thenReturn(mockTelephonyManager)
        `when`(mockTelephonyManager.createForSubscriptionId(1)).thenReturn(mockTelephonyManager)

        store = MobileDataStore(context)
        store.subId = 1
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
     * Return false to indicate that mobile data is not available. This test should be updated if
     * we decide to raise Exception later instead.
     */
    @Test
    fun getValue_telephonyManagerNull_returnsFalse() {
        val mockContext = mock(Context::class.java)
        `when`(mockContext.getSystemService(TelephonyManager::class.java)).thenReturn(null)
        val mobileStore = MobileDataStore(mockContext)
        mobileStore.subId = 1

        val value = mobileStore.getValue(
            MobileDataStore.KEY,
            java.lang.Boolean::class.java
        ) as Boolean?
        assertThat(value).isFalse()
    }

    /** Core functionality of data store. When ENABLED the store should return true */
    @Test
    fun getValue_mobileDataEnabled_returnsTrue() {
        `when`(mockTelephonyManager.isDataEnabled).thenReturn(true)

        val value = store.getValue(MobileDataStore.KEY, java.lang.Boolean::class.java) as Boolean?
        assertThat(value).isTrue()
    }

    /** Core functionality of data store. When DISABLED the store should return false */
    @Test
    fun getValue_mobileDataDisabled_returnsFalse() {
        `when`(mockTelephonyManager.isDataEnabled).thenReturn(false)

        val value = store.getValue(MobileDataStore.KEY, java.lang.Boolean::class.java) as Boolean?
        assertThat(value).isFalse()
    }

    /**
     * TODO (b/513009288): Investigate using BaseKeyValueStoreTest.
     * Invalid key should return null instead of raising exception.
     */
    @Test
    fun setValue_invalidKey_doesNotInteract() {
        store.setValue(
            "invalid_key",
            java.lang.Boolean::class.java,
            true as Any as java.lang.Boolean
        )
        verify(mockTelephonyManager, never()).setDataEnabled(true)
    }

    /**
     * TODO (b/513009288): Investigate using BaseKeyValueStoreTest.
     * Invalid type on SET should raise Exceptions.
     */
    @Test
    fun setValue_invalidType_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException::class.java) {
            store.setValue(MobileDataStore.KEY, String::class.java, "not a boolean")
        }
    }

    /** Edge case where TelephonyManager is null. Set should not raise exceptions. */
    @Test
    fun setValue_telephonyManagerNull_returnsSafely() {
        val mockContext = mock(Context::class.java)
        `when`(mockContext.getSystemService(TelephonyManager::class.java)).thenReturn(null)
        val mobileStore = MobileDataStore(mockContext)
        mobileStore.subId = 1

        mobileStore.setValue(
            MobileDataStore.KEY,
            java.lang.Boolean::class.java,
            true as Any as java.lang.Boolean
        )
    }

    /** Core functionality of data store. When set true is called, enable mobile data. */
    @Test
    fun setValue_enableTrue_enablesMobileData() {
        store.setValue(
            MobileDataStore.KEY,
            java.lang.Boolean::class.java,
            true as Any as java.lang.Boolean
        )
        verify(mockTelephonyManager).setDataEnabled(true)
    }

    /** Core functionality of data store. When set false is called, disable mobile data. */
    @Test
    fun setValue_enableFalse_disablesMobileData() {
        store.setValue(
            MobileDataStore.KEY,
            java.lang.Boolean::class.java,
            false as Any as java.lang.Boolean
        )
        verify(mockTelephonyManager).setDataEnabled(false)
    }

    /** Tests that contains returns true on predefined key */
    @Test
    fun contains_validKey_returnsTrue() {
        assertThat(store.contains(MobileDataStore.KEY)).isTrue()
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
