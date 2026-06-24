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

package com.android.car.settings.location.togglestate

import android.content.Context
import android.content.ContextWrapper
import android.location.LocationManager
import android.os.UserHandle
import android.os.UserManager
import android.os.UserManager.DISALLOW_SHARE_LOCATION
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import java.util.concurrent.Executor
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.MockitoSession
import org.mockito.quality.Strictness

@RunWith(AndroidJUnit4::class)
class LocationStateStoreTest {

    private lateinit var context: Context
    private lateinit var store: LocationStateStore
    private var session: MockitoSession? = null

    @Mock
    private lateinit var mockLocationManager: LocationManager

    @Mock
    private lateinit var mockUserManager: UserManager

    @Before
    fun setUp() {
        session = Mockito.mockitoSession()
            .initMocks(this)
            .strictness(Strictness.LENIENT)
            .startMocking()

        context = TestContext(ApplicationProvider.getApplicationContext())

        store = LocationStateStore(context)
    }

    @After
    fun tearDown() {
        session?.finishMocking()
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
     * Return false to indicate that location is not available. This test should be updated if
     * we decide to raise Exception later instead.
     */
    @Test
    fun getValue_locationManagerNull_returnsFalse() {
        val mockContext = mock(Context::class.java)
        `when`(mockContext.getSystemService(LocationManager::class.java)).thenReturn(null)
        val locationStore = LocationStateStore(mockContext)

        val value = locationStore.getValue(
            LocationStateStore.KEY,
            java.lang.Boolean::class.java
        ) as Boolean?
        assertThat(value).isFalse()
    }

    /** Core functionality of data store. When ENABLED the store should return true */
    @Test
    fun getValue_locationEnabled_returnsTrue() {
        `when`(mockLocationManager.isLocationEnabled).thenReturn(true)
        `when`(mockUserManager.hasUserRestriction(DISALLOW_SHARE_LOCATION)).thenReturn(false)

        val value = store.getValue(
            LocationStateStore.KEY,
            java.lang.Boolean::class.java
        ) as Boolean?
        assertThat(value).isTrue()
    }

    /** Core functionality of data store. When DISABLED the store should return false */
    @Test
    fun getValue_locationDisabled_returnsFalse() {
        `when`(mockLocationManager.isLocationEnabled).thenReturn(false)

        val value = store.getValue(
            LocationStateStore.KEY,
            java.lang.Boolean::class.java
        ) as Boolean?
        assertThat(value).isFalse()
    }

    /**
     * When location sharing is disallowed by DPM user restriction, getValue should return false.
     */
    @Test
    fun getValue_disallowShareLocation_returnsFalse() {
        `when`(mockLocationManager.isLocationEnabled).thenReturn(true)
        `when`(mockUserManager.hasUserRestriction(DISALLOW_SHARE_LOCATION)).thenReturn(true)

        val value = store.getValue(
            LocationStateStore.KEY,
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
            store.setValue(LocationStateStore.KEY, String::class.java, "not a boolean")
        }
    }

    /** Core functionality of data store. When set true is called, enable location. */
    @Test
    fun setValue_enableTrue_enablesLocation() {
        store.setValue(
            LocationStateStore.KEY,
            java.lang.Boolean::class.java,
            true as Any as java.lang.Boolean
        )
        verify(mockLocationManager).setLocationEnabledForUser(
            true,
            UserHandle.of(UserHandle.myUserId())
        )
    }

    /** Core functionality of data store. When set false is called, disable location. */
    @Test
    fun setValue_enableFalse_disablesLocation() {
        store.setValue(
            LocationStateStore.KEY,
            java.lang.Boolean::class.java,
            false as Any as java.lang.Boolean
        )
        verify(mockLocationManager).setLocationEnabledForUser(
            false,
            UserHandle.of(UserHandle.myUserId())
        )
    }

    /** Tests that contains returns true on predefined key */
    @Test
    fun contains_validKey_returnsTrue() {
        assertThat(store.contains(LocationStateStore.KEY)).isTrue()
    }

    /**
     * TODO (b/513009288): Investigate using BaseKeyValueStoreTest.
     * Invalid key should return false instead of raising exception.
     */
    @Test
    fun contains_invalidKey_returnsFalse() {
        assertThat(store.contains("invalid_key")).isFalse()
    }

    private inner class TestContext(base: Context) : ContextWrapper(base) {
        override fun getSystemService(name: String): Any? {
            if (Context.LOCATION_SERVICE == name) {
                return mockLocationManager
            }
            if (Context.USER_SERVICE == name) {
                return mockUserManager
            }
            return super.getSystemService(name)
        }

        override fun getMainExecutor(): Executor {
            return Executor { it.run() }
        }
    }
}
