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

package com.android.car.settings.display

import android.car.settings.CarSettings
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.android.car.settings.common.Logger
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.metadata.PreferenceChangeReason

/**
 * KeyValueStore implementation for Theme Toggle (Day/Night/Auto) state.
 */
class ThemeToggleStore(private val context: Context) :
    AbstractKeyedDataObservable<String>(), KeyValueStore {

    private val handler = Handler(Looper.getMainLooper())
    private val contentObserver = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            super.onChange(selfChange, uri)
            logger.d("ContentObserver.onChange, uri=$uri")
            notifyChange(KEY, PreferenceChangeReason.VALUE)
        }
    }

    private var isObserving = false
    private val THEME_MODE_URI = Settings.Global.getUriFor(CarSettings.Global.FORCED_DAY_NIGHT_MODE)

    override fun <T : Any> getValue(key: String, valueType: Class<T>): T? {
        if (key != KEY) return null
        if (!valueType.isAssignableFrom(Integer::class.javaObjectType) &&
            !valueType.isAssignableFrom(Int::class.javaObjectType)
        ) {
            logger.e("Invalid valueType: ${valueType.name}. Expected Int.")
            return null
        }
        val mode = Settings.Global.getInt(
            context.contentResolver,
            CarSettings.Global.FORCED_DAY_NIGHT_MODE,
            0 // FORCED_SENSOR_MODE
        )
        return valueType.cast(mode)
    }

    override fun contains(key: String): Boolean = key == KEY

    override fun <T : Any> setValue(key: String, valueType: Class<T>, value: T?) {
        if (key != KEY) {
            logger.e("invalid key! key=$key")
            return
        }
        if (value == null) {
            throw IllegalArgumentException("Value cannot be null")
        }
        // TODO(b/513009288): Investigate using BaseKeyValueStoreTest for generic type matching.
        if (value !is Int) {
            throw IllegalArgumentException(
                "Invalid value type: ${valueType.name}. Expected Int."
            )
        }
        Settings.Global.putInt(
            context.contentResolver,
            CarSettings.Global.FORCED_DAY_NIGHT_MODE,
            value
        )
        notifyChange(KEY, PreferenceChangeReason.VALUE)
    }

    override fun onFirstObserverAdded() {
        isObserving = true
        context.contentResolver.registerContentObserver(
            THEME_MODE_URI,
            false,
            contentObserver
        )
    }

    override fun onLastObserverRemoved() {
        isObserving = false
        context.contentResolver.unregisterContentObserver(contentObserver)
    }

    companion object {
        private val logger = Logger(ThemeToggleStore::class.java)
        const val KEY = "theme_toggle"
    }
}
