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

package com.android.car.settings.accessibility

import android.content.Context
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.android.car.settings.R
import com.android.settingslib.datastore.KeyedObserver
import com.android.settingslib.metadata.PreferenceChangeReason
import com.google.common.truth.Truth.assertThat
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.doAnswer
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify

/** Unit tests for [CaptionsStateStore]. */
@RunWith(AndroidJUnit4::class)
class CaptionsStateStoreTest {

    private lateinit var context: Context
    private lateinit var store: CaptionsStateStore
    private lateinit var key: String

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        store = CaptionsStateStore(context)
        key = context.getString(R.string.pk_show_captions_switch)
    }

    /**
     * TODO (b/513009288): Investigate using BaseKeyValueStoreTest. Invalid key should return null
     * instead of raising exception.
     */
    @Test
    fun getValue_invalidKey_returnsNull() {
        val value = store.getValue("invalid_key", Boolean::class.javaObjectType)
        assertThat(value).isNull()
    }

    /**
     * Core functionality of data store. When ENABLED in secure settings, the store should return
     * true
     */
    @Test
    fun getValue_captioningEnabled_returnsTrue() {
        Settings.Secure.putInt(
            context.contentResolver,
            Settings.Secure.ACCESSIBILITY_CAPTIONING_ENABLED,
            1,
        )

        val value = store.getValue(key, Boolean::class.javaObjectType)
        assertThat(value).isTrue()
    }

    /**
     * Core functionality of data store. When DISABLED in secure settings, the store should return
     * false
     */
    @Test
    fun getValue_captioningDisabled_returnsFalse() {
        Settings.Secure.putInt(
            context.contentResolver,
            Settings.Secure.ACCESSIBILITY_CAPTIONING_ENABLED,
            0,
        )

        val value = store.getValue(key, Boolean::class.javaObjectType)
        assertThat(value).isFalse()
    }

    /**
     * TODO (b/513009288): Investigate using BaseKeyValueStoreTest. Invalid key on SET should raise
     * Exceptions.
     */
    @Test
    fun setValue_invalidKey_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException::class.java) {
            store.setValue("invalid_key", Boolean::class.javaObjectType, true)
        }
    }

    /**
     * TODO (b/513009288): Investigate using BaseKeyValueStoreTest. Invalid type on SET should raise
     * Exceptions.
     */
    @Test
    fun setValue_invalidType_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException::class.java) {
            store.setValue(key, String::class.java, "not a boolean")
        }
    }

    /** Setting a null value on SET should raise Exceptions. */
    @Test
    fun setValue_nullValue_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException::class.java) {
            store.setValue(key, Boolean::class.javaObjectType, null)
        }
    }

    /**
     * Core functionality of data store. When set true is called, enable captioning in secure
     * settings.
     */
    @Test
    fun setValue_enableTrue_updatesSecureSettings() {
        store.setValue(key, Boolean::class.javaObjectType, true)

        val enabled =
            Settings.Secure.getInt(
                context.contentResolver,
                Settings.Secure.ACCESSIBILITY_CAPTIONING_ENABLED,
                0,
            )
        assertThat(enabled).isEqualTo(1)
    }

    /**
     * Core functionality of data store. When set false is called, disable captioning in secure
     * settings.
     */
    @Test
    fun setValue_enableFalse_updatesSecureSettings() {
        store.setValue(key, Boolean::class.javaObjectType, false)

        val enabled =
            Settings.Secure.getInt(
                context.contentResolver,
                Settings.Secure.ACCESSIBILITY_CAPTIONING_ENABLED,
                1,
            )
        assertThat(enabled).isEqualTo(0)
    }

    /** Tests that contains returns true on predefined key */
    @Test
    fun contains_validKey_returnsTrue() {
        assertThat(store.contains(key)).isTrue()
    }

    /**
     * TODO (b/513009288): Investigate using BaseKeyValueStoreTest. Invalid key should return null
     * instead of raising exception.
     */
    @Test
    fun contains_invalidKey_returnsFalse() {
        assertThat(store.contains("invalid_key")).isFalse()
    }

    /** Test that observers are notified when captions setting changes in Settings.Secure. */
    @Test
    fun testObserverNotification_onCaptionsChange() {
        val latch = CountDownLatch(1)
        @Suppress("UNCHECKED_CAST")
        val observer = mock(KeyedObserver::class.java) as KeyedObserver<String>

        doAnswer {
            latch.countDown()
            null
        }.`when`(observer).onKeyChanged(key, PreferenceChangeReason.VALUE)

        store.addObserver(key, observer, Runnable::run)

        // Read current value and write the opposite to ensure a change event is triggered
        val currentValue = Settings.Secure.getInt(
            context.contentResolver,
            Settings.Secure.ACCESSIBILITY_CAPTIONING_ENABLED,
            0
        )
        val newValue = if (currentValue == 1) 0 else 1

        // Trigger setting change externally
        Settings.Secure.putInt(
            context.contentResolver,
            Settings.Secure.ACCESSIBILITY_CAPTIONING_ENABLED,
            newValue,
        )

        // Pump the looper (crucial for Robolectric)
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()

        // Wait for the latch with a timeout
        val called = latch.await(5, TimeUnit.SECONDS)
        assertThat(called).isTrue()

        // Verify notification
        verify(observer).onKeyChanged(key, PreferenceChangeReason.VALUE)

        store.removeObserver(key, observer)
    }
}
