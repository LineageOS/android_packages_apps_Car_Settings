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

package com.android.car.settings.sound

import android.content.Context
import android.media.Ringtone
import android.media.RingtoneManager
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.KeyValueStore

/**
 * KeyValueStore implementation for Ringtone (read-only).
 */
class RingtoneStore @JvmOverloads constructor(
    private val context: Context,
    private val ringtoneType: Int = RingtoneManager.TYPE_RINGTONE
) : AbstractKeyedDataObservable<String>(), KeyValueStore {

    override fun <T : Any> getValue(key: String, valueType: Class<T>): T? {
        if (key != context.getString(com.android.car.settings.R.string.pk_default_ringtone)) {
            return null
        }
        val ringtoneUri = RingtoneManager.getActualDefaultRingtoneUri(context, ringtoneType)
        val title = Ringtone.getTitle(
            context,
            ringtoneUri,
            false,
            true
        )
        return title as? T
    }

    override fun contains(key: String): Boolean {
        return key == context.getString(com.android.car.settings.R.string.pk_default_ringtone)
    }

    override fun <T : Any> setValue(key: String, valueType: Class<T>, value: T?) {
        throw IllegalArgumentException("Setting $key is read-only and cannot be modified")
    }

    override fun onFirstObserverAdded() {
        // No-op for read-only store
    }

    override fun onLastObserverRemoved() {
        // No-op for read-only store
    }
}
