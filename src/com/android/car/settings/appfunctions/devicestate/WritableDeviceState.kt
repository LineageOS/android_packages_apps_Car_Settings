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
package com.android.car.settings.appfunctions.devicestate

import android.content.Context
import android.util.Log
import com.android.car.settings.preferenceservice.preference.BasePreferenceMetadata
import com.android.car.settings.preferenceservice.preferencescreen.ScreenCategory
import com.android.settingslib.datastore.KeyValueStore
import kotlin.math.roundToInt

/**
 * Base class for logic delegates that can both retrieve and modify device setting values.
 */
abstract class WritableDeviceState(
    category: ScreenCategory,
    context: Context
) : ReadableDeviceState(category, context) {

    override val isWritableByDefault: Boolean = true

    companion object {
        private const val TAG = "WritableDeviceState"
    }

    protected fun setValueToStore(
        store: KeyValueStore,
        meta: BasePreferenceMetadata,
        key: String,
        value: Any?,
        itemizationKeys: List<String>?
    ) {
        val valueType = meta.valueType ?: return
        val resolvedKey = resolveKey(store, key, itemizationKeys)
        // Safe cast to write value of unknown runtime type to generic KeyValueStore.
        @Suppress("UNCHECKED_CAST")
        store.setValue(resolvedKey, valueType as Class<Any>, value)
    }

    /**
     * Sets the setting with the given key to a specific value.
     */
    open suspend fun setToValue(
        key: String,
        value: String,
        itemizationKeys: List<String>?
    ): ActionSummary {
        val exportedPref = getExportedPreference(key)
            ?: return ActionSummary(id = key, result = "Setting $key to $value is not supported")
        try {
            val store = exportedPref.preferenceStorage
            val meta = exportedPref.metadata
            if (meta.isReadOnly()) {
                return ActionSummary(
                    id = key,
                    result = "Failed to set $key: Setting is read-only"
                )
            }
            val valueType = meta.valueType
            if (valueType == null) {
                return ActionSummary(
                    id = key,
                    result = "Failed to set $key: Setting has no value type"
                )
            }

            val typedValue = convertStringToType(value, valueType)
                ?: return ActionSummary(
                    id = key,
                    result = "Failed to set $key: Invalid value type"
                )

            setValueToStore(store, meta, key, typedValue, itemizationKeys)
            return ActionSummary(id = key, result = "Successfully set $key to $value")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set $key to $value", e)
            return ActionSummary(id = key, result = "Failed to set $key: ${e.message}")
        }
    }

    /**
     * Offsets the numeric setting with the given key by a specific amount.
     */
    open suspend fun offsetByValue(
        key: String,
        offset: Double,
        itemizationKeys: List<String>?
    ): ActionSummary {
        val exportedPref = getExportedPreference(key)
            ?: return ActionSummary(
                id = key,
                result = "Offsetting $key by $offset is not supported"
            )
        try {
            val store = exportedPref.preferenceStorage
            val meta = exportedPref.metadata
            if (meta.isReadOnly()) {
                return ActionSummary(
                    id = key,
                    result = "Failed to offset $key: Setting is read-only"
                )
            }
            val valueType = meta.valueType
            if (valueType == null) {
                return ActionSummary(
                    id = key,
                    result = "Failed to offset $key: Setting has no value type"
                )
            }

            val currentVal = getValueFromStore(store, meta, key, itemizationKeys)
            val currentDouble = convertToDouble(currentVal)
                ?: return ActionSummary(
                    id = key,
                    result = "Failed to offset $key: current value '$currentVal' is not numeric"
                )

            val newValueDouble = currentDouble + offset
            val typedValue = convertDoubleToType(newValueDouble, valueType)
                ?: return ActionSummary(
                    id = key,
                    result = "Failed to offset $key: Unsupported type"
                )

            setValueToStore(store, meta, key, typedValue, itemizationKeys)
            return ActionSummary(
                id = key,
                result = "Successfully offset $key by $offset (new value: $typedValue)"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to offset $key by $offset", e)
            return ActionSummary(id = key, result = "Failed to offset $key: ${e.message}")
        }
    }

    /**
     * Adjusts the numeric setting with the given key by a specified percentage.
     */
    open suspend fun adjustByPercentage(
        key: String,
        percentage: Int,
        itemizationKeys: List<String>?
    ): ActionSummary {
        val exportedPref = getExportedPreference(key)
            ?: return ActionSummary(
                id = key,
                result = "Adjusting $key by $percentage% is not supported"
            )
        try {
            val store = exportedPref.preferenceStorage
            val meta = exportedPref.metadata
            if (meta.isReadOnly()) {
                return ActionSummary(
                    id = key,
                    result = "Failed to adjust $key: Setting is read-only"
                )
            }
            val valueType = meta.valueType
            if (valueType == null) {
                return ActionSummary(
                    id = key,
                    result = "Failed to adjust $key: Setting has no value type"
                )
            }

            val currentVal = getValueFromStore(store, meta, key, itemizationKeys)
            val currentDouble = convertToDouble(currentVal)
                ?: return ActionSummary(
                    id = key,
                    result = "Failed to adjust $key: current value '$currentVal' is not numeric"
                )

            val newValueDouble = if (currentDouble == 0.0 && percentage > 0) {
                percentage.toDouble()
            } else {
                currentDouble * (1.0 + percentage.toDouble() / 100.0)
            }

            val typedValue = convertDoubleToType(newValueDouble, valueType)
                ?: return ActionSummary(
                    id = key,
                    result = "Failed to adjust $key: Unsupported type"
                )

            setValueToStore(store, meta, key, typedValue, itemizationKeys)
            return ActionSummary(
                id = key,
                result = "Successfully adjusted $key by $percentage% (new value: $typedValue)"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to adjust $key by $percentage%", e)
            return ActionSummary(id = key, result = "Failed to adjust $key: ${e.message}")
        }
    }

    private fun convertStringToType(value: String, type: Class<*>): Any? {
        return try {
            when (type) {
                String::class.java -> value
                java.lang.Boolean::class.java, Boolean::class.javaPrimitiveType -> {
                    value.toBooleanStrictOrNull()
                        ?: (value == "1" || value.equals("true", ignoreCase = true))
                }
                java.lang.Integer::class.java, Int::class.javaPrimitiveType -> {
                    value.toDoubleOrNull()?.toInt() ?: value.toInt()
                }
                java.lang.Double::class.java, Double::class.javaPrimitiveType -> {
                    value.toDouble()
                }
                java.lang.Float::class.java, Float::class.javaPrimitiveType -> {
                    value.toFloat()
                }
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun convertToDouble(value: Any?): Double? {
        return when (value) {
            is Number -> value.toDouble()
            is String -> value.toDoubleOrNull()
            is Boolean -> if (value) 1.0 else 0.0
            else -> null
        }
    }

    private fun convertDoubleToType(value: Double, type: Class<*>): Any? {
        return when (type) {
            java.lang.Integer::class.java, Int::class.javaPrimitiveType -> value.roundToInt()
            java.lang.Double::class.java, Double::class.javaPrimitiveType -> value
            java.lang.Float::class.java, Float::class.javaPrimitiveType -> value.toFloat()
            String::class.java -> value.toString()
            else -> null
        }
    }
}
