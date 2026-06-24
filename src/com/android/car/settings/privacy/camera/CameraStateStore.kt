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

package com.android.car.settings.privacy.camera

import android.content.Context
import android.hardware.SensorPrivacyManager
import com.android.car.settings.common.Logger
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.metadata.PreferenceChangeReason

/**
 * KeyValueStore implementation for Camera State (on/off).
 */
class CameraStateStore(private val context: Context) :
    AbstractKeyedDataObservable<String>(), KeyValueStore {

    private val logger = Logger(CameraStateStore::class.java)
    private val sensorPrivacyManager: SensorPrivacyManager? by lazy {
        context.getSystemService(SensorPrivacyManager::class.java)
    }

    private val hasCameraPrivacyAllowlist: Boolean by lazy {
        val allowlist = sensorPrivacyManager?.getCameraPrivacyAllowlist()
        allowlist != null && !allowlist.isEmpty()
    }

    private val listener = object : SensorPrivacyManager.OnSensorPrivacyChangedListener {
        override fun onSensorPrivacyChanged(sensor: Int, enabled: Boolean) {
            if (sensor == SensorPrivacyManager.Sensors.CAMERA) {
                logger.d("Camera privacy changed: sensor=$sensor, enabled=$enabled")
                notifyChange(KEY, PreferenceChangeReason.VALUE)
            }
        }

        override fun onSensorPrivacyChanged(
            params: SensorPrivacyManager.OnSensorPrivacyChangedListener.SensorPrivacyChangedParams
        ) {
            logger.d("Camera privacy changed via params")
            notifyChange(KEY, PreferenceChangeReason.VALUE)
        }
    }

    override fun <T : Any> getValue(key: String, valueType: Class<T>): T? {
        if (KEY != key) return null
        val spm = sensorPrivacyManager ?: return false as? T
        val state = spm.getSensorPrivacyState(
            SensorPrivacyManager.TOGGLE_TYPE_SOFTWARE,
            SensorPrivacyManager.Sensors.CAMERA
        )
        val isEnabled = (state == SensorPrivacyManager.StateTypes.DISABLED)
        return isEnabled as? T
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
        logger.d("CameraStateStore setValue: $value")
        val spm = sensorPrivacyManager ?: return
        val newState = if (value) {
            SensorPrivacyManager.StateTypes.DISABLED
        } else {
            if (hasCameraPrivacyAllowlist) {
                SensorPrivacyManager.StateTypes.ENABLED_EXCEPT_ALLOWLISTED_APPS
            } else {
                SensorPrivacyManager.StateTypes.ENABLED
            }
        }
        spm.setSensorPrivacyStateForProfileGroup(
            SensorPrivacyManager.Sources.SETTINGS,
            SensorPrivacyManager.Sensors.CAMERA,
            newState
        )
    }

    override fun onFirstObserverAdded() {
        sensorPrivacyManager?.addSensorPrivacyListener(
            SensorPrivacyManager.Sensors.CAMERA,
            listener
        )
    }

    override fun onLastObserverRemoved() {
        sensorPrivacyManager?.removeSensorPrivacyListener(
            SensorPrivacyManager.Sensors.CAMERA,
            listener
        )
    }

    companion object {
        const val KEY = "camera_infotainment_apps_switch"
    }
}
