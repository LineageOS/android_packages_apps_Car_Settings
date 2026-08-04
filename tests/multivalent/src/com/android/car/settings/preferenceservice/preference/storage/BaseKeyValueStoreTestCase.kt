/*
 * Copyright 2026 The Android Open Source Project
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

package com.android.car.settings.preferenceservice.preference.storage

import android.content.Context
import com.android.settingslib.datastore.KeyValueStore
import com.google.common.truth.Truth
import java.lang.reflect.InvocationTargetException
import org.junit.Assert
import org.junit.Test
import org.mockito.Mockito

/**
 * Base test suite enforcing generic [com.android.settingslib.datastore.KeyValueStore] contract tests for any [BaseKeyValueStore].
 *
 * The test subclasses should pass all cases, and write more rigorous test cases for subclass
 * specific behavior.
 *
 * If subclass overwrites behavior of the BaseKeyValueStore class and fails the base test suite,
 * they may call assumeFalse and skip that test case explaining that contract needs to be voided.
 */
abstract class BaseKeyValueStoreTestCase<V : Any, S : BaseKeyValueStore<V>> {

    protected abstract val context: Context
    protected abstract val store: S
    protected abstract val sampleValue: V
    protected abstract val unsupportedKey: Int
    protected abstract val mismatchedValueType: Class<*>
    protected abstract val mismatchedSampleValue: Any

    protected open fun createStore(context: Context, preferenceKey: Int): S {
        return store.javaClass.getConstructor(Context::class.java, Int::class.java)
            .newInstance(context, preferenceKey)
    }

    @Test
    fun constructor_unsupportedKey_throwsIllegalArgumentException() {
        Assert.assertThrows(IllegalArgumentException::class.java) {
            try {
                createStore(context, unsupportedKey)
            } catch (e: InvocationTargetException) {
                throw e.targetException
            }
        }
    }

    @Test
    fun getValue_unsupportedKey_throwsIllegalArgumentException() {
        val exception = Assert.assertThrows(IllegalArgumentException::class.java) {
            store.getValue(
                "unsupported_key",
                store.valueClass
            )
        }
        Truth.assertThat(exception).hasMessageThat().contains("Unsupported key")
    }

    /**
     * Contractually enforced by @CallSuper, and must be tested for subclasses.
     */
    @Test
    fun getValue_callsValidateGet() {
        val spiedStore = Mockito.spy(store)
        spiedStore.getValue(store.key, store.valueClass)
        Mockito.verify(spiedStore).validateGet(store.key, store.valueClass)
    }

    @Test
    fun validateGet_callsContains() {
        val spiedStore = Mockito.spy(store)
        spiedStore.validateGet(store.key, store.valueClass)
        Mockito.verify(spiedStore).contains(store.key)
    }

    @Test
    fun setValue_unsupportedKey_throwsIllegalArgumentException() {
        val exception = Assert.assertThrows(IllegalArgumentException::class.java) {
            store.setValue(
                "unsupported_key",
                store.valueClass,
                sampleValue
            )
        }
        Truth.assertThat(exception).hasMessageThat().contains("Unsupported key")
    }

    @Test
    fun getValue_mismatchedType_throwsIllegalArgumentException() {
        val exception = Assert.assertThrows(IllegalArgumentException::class.java) {
            @Suppress("UNCHECKED_CAST")
            (store as KeyValueStore).getValue(store.key, mismatchedValueType as Class<Any>)
        }
        Truth.assertThat(exception).hasMessageThat().contains("Invalid value type")
    }

    @Test
    fun setValue_mismatchedType_throwsIllegalArgumentException() {
        val exception = Assert.assertThrows(IllegalArgumentException::class.java) {
            @Suppress("UNCHECKED_CAST")
            (store as KeyValueStore).setValue(
                store.key,
                mismatchedValueType as Class<Any>,
                mismatchedSampleValue
            )
        }
        Truth.assertThat(exception).hasMessageThat().contains("Invalid value type")
    }

    @Test
    fun setValue_nullValue_throwsIllegalArgumentException() {
        val exception = Assert.assertThrows(IllegalArgumentException::class.java) {
            (store as KeyValueStore).setValue(store.key, store.valueClass, null)
        }
        Truth.assertThat(exception).hasMessageThat().contains("Value cannot be null")
    }

    /**
     * Contractually enforced by @CallSuper, and must be tested for subclasses.
     */
    @Test
    fun setValue_callsValidateSet() {
        val spiedStore = Mockito.spy(store)
        spiedStore.setValue(store.key, store.valueClass, sampleValue)
        Mockito.verify(spiedStore).validateSet(store.key, store.valueClass, sampleValue)
    }

    @Test
    fun validateSet_callsContains() {
        val spiedStore = Mockito.spy(store)
        spiedStore.validateSet(store.key, store.valueClass, sampleValue)
        Mockito.verify(spiedStore).contains(store.key)
    }

    @Test
    fun contains_validKey_returnsTrue() {
        Truth.assertThat(store.contains(store.key)).isTrue()
    }

    @Test
    fun contains_unsupportedKey_returnsFalse() {
        Truth.assertThat(store.contains("unsupported_key")).isFalse()
    }

    @Test
    fun contains_otherSupportedKey_returnsFalse() {
        val otherSupportedKey = store.supportedPreferenceKeys.firstOrNull {
            context.getString(it) != store.key
        } ?: return
        Truth.assertThat(store.contains(context.getString(otherSupportedKey))).isFalse()
    }
}
