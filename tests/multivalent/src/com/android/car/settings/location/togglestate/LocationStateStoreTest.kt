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
import com.android.car.settings.R
import com.android.car.settings.preferenceservice.preference.storage.BaseKeyValueStoreTestCase
import com.google.common.truth.Truth.assertThat
import java.util.concurrent.Executor
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.MockitoSession
import org.mockito.quality.Strictness

@RunWith(AndroidJUnit4::class)
class LocationStateStoreTest : BaseKeyValueStoreTestCase<Boolean, LocationStateStore>() {

    override lateinit var context: Context
    override lateinit var store: LocationStateStore
    override val sampleValue: Boolean = true
    override val unsupportedKey: Int = R.string.pk_show_captions_switch
    override val mismatchedValueType: Class<*> = String::class.java
    override val mismatchedSampleValue: Any = "not a valid type"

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
     * Return false to indicate that location is not available. This test should be updated if
     * we decide to raise Exception later instead.
     */
    @Test
    fun getValue_locationManagerNull_returnsFalse() {
        val nullLmContext = object : ContextWrapper(ApplicationProvider.getApplicationContext()) {
            override fun getSystemService(name: String): Any? {
                if (Context.LOCATION_SERVICE == name) return null
                return super.getSystemService(name)
            }
        }
        val locationStore = LocationStateStore(nullLmContext)

        val value = locationStore.getValue(
            locationStore.key,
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
            store.key,
            java.lang.Boolean::class.java
        ) as Boolean?
        assertThat(value).isTrue()
    }

    /** Core functionality of data store. When DISABLED the store should return false */
    @Test
    fun getValue_locationDisabled_returnsFalse() {
        `when`(mockLocationManager.isLocationEnabled).thenReturn(false)

        val value = store.getValue(
            store.key,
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
            store.key,
            java.lang.Boolean::class.java
        ) as Boolean?
        assertThat(value).isFalse()
    }

    /** Core functionality of data store. When set true is called, enable location. */
    @Test
    fun setValue_enableTrue_enablesLocation() {
        store.setValue(
            store.key,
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
            store.key,
            java.lang.Boolean::class.java,
            false as Any as java.lang.Boolean
        )
        verify(mockLocationManager).setLocationEnabledForUser(
            false,
            UserHandle.of(UserHandle.myUserId())
        )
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
