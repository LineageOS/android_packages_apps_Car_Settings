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

package com.android.car.settings.privacy.microphone

import android.content.Context
import android.hardware.SensorPrivacyManager
import com.android.car.settings.common.Logger
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.metadata.PreferenceChangeReason

/**
 * KeyValueStore implementation for Microphone State (on/off).
 */
class MicrophoneStateStore(private val context: Context) :
    AbstractKeyedDataObservable<String>(), KeyValueStore {

    private val logger = Logger(MicrophoneStateStore::class.java)
    private val sensorPrivacyManager: SensorPrivacyManager? by lazy {
        context.getSystemService(SensorPrivacyManager::class.java)
    }

    private val listener = SensorPrivacyManager.OnSensorPrivacyChangedListener { _, _ ->
        logger.d("Microphone privacy changed")
        notifyChange(KEY, PreferenceChangeReason.VALUE)
    }

    override fun <T : Any> getValue(key: String, valueType: Class<T>): T? {
        if (KEY != key) return null
        val spm = sensorPrivacyManager ?: return java.lang.Boolean.FALSE as? T
        val isEnabled = !spm.isSensorPrivacyEnabled(
            SensorPrivacyManager.Sensors.MICROPHONE
        )
        return java.lang.Boolean.valueOf(isEnabled) as? T
    }

    override fun contains(key: String): Boolean = KEY == key

    override fun <T : Any> setValue(key: String, valueType: Class<T>, value: T?) {
        if (KEY != key) {
            throw IllegalArgumentException("Invalid key: $key. Expected: $KEY")
        }
        if (value == null) {
            throw IllegalArgumentException("Value cannot be null")
        }
        if (value !is Boolean) {
            throw IllegalArgumentException(
                "Invalid value type: ${valueType.name}. Expected Boolean."
            )
        }
        logger.d("MicrophoneStateStore setValue: $value")
        val spm = sensorPrivacyManager ?: return
        val isMuted = !value
        spm.setSensorPrivacyForProfileGroup(
            SensorPrivacyManager.Sources.SETTINGS,
            SensorPrivacyManager.Sensors.MICROPHONE,
            isMuted
        )
    }

    override fun onFirstObserverAdded() {
        sensorPrivacyManager?.addSensorPrivacyListener(
            SensorPrivacyManager.Sensors.MICROPHONE,
            listener
        )
    }

    override fun onLastObserverRemoved() {
        sensorPrivacyManager?.removeSensorPrivacyListener(
            SensorPrivacyManager.Sensors.MICROPHONE,
            listener
        )
    }

    companion object {
        const val KEY = "microphone_infotainment_apps_switch"
    }
}
