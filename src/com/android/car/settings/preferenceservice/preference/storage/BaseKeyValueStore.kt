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
import androidx.annotation.CallSuper
import androidx.annotation.StringRes
import com.android.car.settings.common.Logger
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.KeyValueStore

/**
 * Base [com.android.settingslib.datastore.KeyValueStore] implementation for preference stores in Car Settings.
 */
abstract class BaseKeyValueStore<V : Any>(
    protected val context: Context,
    @StringRes val preferenceKey: Int,
    val valueClass: Class<V>
) : AbstractKeyedDataObservable<String>(), KeyValueStore {

    init {
        require(supportedPreferenceKeys.contains(preferenceKey)) {
            val resName = context.resources.getResourceName(preferenceKey)
            "Invalid preferenceKey $preferenceKey ($resName). " +
                    "Supported keys: $supportedPreferenceKeys"
        }
    }

    protected val logger = Logger(javaClass)

    /**
     * List of string @StringRes resource ID corresponding to supported preference keys.
     * This is to add soft enforcement that the store should only be created by the preferences
     * containing these keys, or helper and container classes of those preferences.
     */
    @get:StringRes
    abstract val supportedPreferenceKeys: List<Int>

    /**
     * The primary preference that is associated with this store.
     */
    val key: String get() = context.getString(preferenceKey)

    /**
     * Checks that this key value store contains the given key.
     *
     * In the default base implementation, it simply checks that the input key is the same as the
     * key that instantiated the class.
     */
    override fun contains(key: String): Boolean = key == this.key

    /**
     * Validates input arguments for getValue().
     * Subclasses that override this should always @CallSuper. If the checks are too strict for that
     * store's use case, then the inheritance structure for this class.
     */
    @CallSuper
    open fun validateGet(key: String, valueType: Class<*>) {
        if (!contains(key)) {
            throw IllegalArgumentException("Unsupported key: $key. Expected: ${this.key}")
        }
        if (!valueClass.isAssignableFrom(valueType)) {
            throw IllegalArgumentException(
                "Invalid value type: ${valueType.name}. Expected ${valueClass.name}."
            )
        }
    }

    /**
     * Validates input arguments for setValue().
     * Subclasses that override this should always @CallSuper. If the checks are too strict for that
     * store's use case, then the inheritance structure for this class.
     */
    @CallSuper
    open fun validateSet(key: String, valueType: Class<*>, value: Any?) {
        if (!contains(key)) {
            throw IllegalArgumentException("Unsupported key: $key. Expected: ${this.key}")
        }
        if (value == null) {
            throw IllegalArgumentException("Value cannot be null")
        }
        if (!valueClass.isInstance(value)) {
            throw IllegalArgumentException(
                "Invalid value type: ${valueType.name}. Expected ${valueClass.name}."
            )
        }
    }

    /**
     * Marked `final` to guarantee validateGet() is called. Subclasses should implement
     * getValueInternal().
     */
    final override fun <T : Any> getValue(key: String, valueType: Class<T>): T? {
        validateGet(key, valueType)
        return getValueInternal(key, valueType)
    }

    /**
     * Marked `final` to guarantee validateSet() is called. Subclasses should implement
     * setValueInternal().
     */
    final override fun <T : Any> setValue(key: String, valueType: Class<T>, value: T?) {
        validateSet(key, valueType, value)
        setValueInternal(key, valueType, value)
    }

    /**
     * Fulfillment contract for getValue().
     */
    protected abstract fun <T : Any> getValueInternal(key: String, valueType: Class<T>): T?

    /**
     * Fulfillment contract for setValue().
     */
    protected abstract fun <T : Any> setValueInternal(key: String, valueType: Class<T>, value: T?)
}
