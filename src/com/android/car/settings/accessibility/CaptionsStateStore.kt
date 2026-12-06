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
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.android.car.settings.R
import com.android.car.settings.common.Logger
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.metadata.PreferenceChangeReason

/**
 * KeyValueStore implementation for Captions State (on/off).
 */
class CaptionsStateStore(private val context: Context) :
    AbstractKeyedDataObservable<String>(), KeyValueStore {

    private val logger = Logger(CaptionsStateStore::class.java)
    private val key = context.getString(R.string.pk_show_captions_switch)
    private val uri: Uri =
        Settings.Secure.getUriFor(Settings.Secure.ACCESSIBILITY_CAPTIONING_ENABLED)

    private val handler = Handler(Looper.getMainLooper())
    private val observer = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) {
            logger.d("Captions state changed externally, notifying observers")
            notifyChange(key, PreferenceChangeReason.VALUE)
        }
    }

    override fun <T : Any> getValue(key: String, valueType: Class<T>): T? {
        if (this.key != key) return null
        val enabled = Settings.Secure.getInt(
            context.contentResolver,
            Settings.Secure.ACCESSIBILITY_CAPTIONING_ENABLED,
            0
        ) != 0
        @Suppress("UNCHECKED_CAST")
        return enabled as? T
    }

    override fun contains(key: String): Boolean = this.key == key

    override fun <T : Any> setValue(key: String, valueType: Class<T>, value: T?) {
        if (this.key != key) {
            throw IllegalArgumentException("Invalid key: $key. Expected: ${this.key}")
        }
        if (value == null) {
            throw IllegalArgumentException("Value cannot be null")
        }
        if (value !is Boolean) {
            throw IllegalArgumentException(
                "Invalid value type: ${valueType.name}. Expected Boolean."
            )
        }
        logger.d("CaptionsStateStore setValue: $value")
        Settings.Secure.putInt(
            context.contentResolver,
            Settings.Secure.ACCESSIBILITY_CAPTIONING_ENABLED,
            if (value) 1 else 0
        )
    }

    override fun onFirstObserverAdded() {
        context.contentResolver.registerContentObserver(uri, false, observer)
    }

    override fun onLastObserverRemoved() {
        context.contentResolver.unregisterContentObserver(observer)
    }
}
