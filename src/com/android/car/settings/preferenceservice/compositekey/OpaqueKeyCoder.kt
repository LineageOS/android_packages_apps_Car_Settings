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

package com.android.car.settings.preferenceservice.compositekey

import android.net.Uri
import com.android.car.settings.preferenceservice.preference.BasePreferenceMetadata
import com.android.settingslib.metadata.KeyParametersSchema
import com.android.settingslib.metadata.ValidatedKeyParameters

/**
 * Utility and instance coder to encode and decode opaque keys for parameterized settings.
 * Uses URI format: setting:/<baseKey>?<param1>=<value1>&<param2>=<value2>...
 */
class OpaqueKeyCoder(
    private val baseKey: String,
    private val schema: KeyParametersSchema
) {

    /** Encodes raw itemization strings into a validated Opaque URI. */
    fun encode(itemizationKeys: List<String>): String {
        val paramNames = schema.getParameters().keys.toList()
        if (paramNames.size != itemizationKeys.size) return baseKey
        val rawMap = paramNames.zip(itemizationKeys).toMap()
        val validatedParams = schema.prepare(rawMap)
        return Companion.encode(baseKey, validatedParams)
    }

    /** Decodes an Opaque URI into validated schema parameters. */
    fun decode(key: String): ValidatedKeyParameters? {
        val parsed = Companion.decode(key) ?: return null
        if (parsed.baseKey != baseKey) return null
        return try {
            schema.prepare(parsed.params)
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    companion object {
        private const val SCHEME = "setting"

        /**
         * Encodes a base key and parameters into an opaque key string.
         */
        fun encode(baseKey: String, params: ValidatedKeyParameters): String {
            val normalizedPath = if (baseKey.startsWith("/")) baseKey else "/$baseKey"
            val builder = Uri.Builder()
                .scheme(SCHEME)
                .path(normalizedPath)

            for ((key, value) in params.values) {
                builder.appendQueryParameter(key, value)
            }
            return builder.build().toString()
        }

        /**
         * Decodes an opaque key string into a base key and a map of parameters.
         * Returns null if the key is not a valid encoded key (e.g. doesn't have the correct scheme).
         */
        fun decode(opaqueKey: String): ParsedKey? {
            val uri = Uri.parse(opaqueKey)
            if (uri.scheme != SCHEME) {
                return null
            }
            val path = uri.path ?: return null
            val baseKey = path.removePrefix("/")

            val params = mutableMapOf<String, String>()
            for (queryParamName in uri.queryParameterNames) {
                val value = uri.getQueryParameter(queryParamName)
                if (value != null) {
                    params[queryParamName] = value
                }
            }
            return ParsedKey(baseKey, params)
        }

        /**
         * Represents a parsed opaque key.
         */
        data class ParsedKey(val baseKey: String, val params: Map<String, String>)

        /**
         * Prepares validated key parameters from metadata and raw itemization keys.
         */
        fun createValidatedKeyParameters(
            meta: BasePreferenceMetadata,
            itemizationKeys: List<String>?
        ): ValidatedKeyParameters {
            if (itemizationKeys.isNullOrEmpty()) return ValidatedKeyParameters.EMPTY
            val schema = meta.keyParametersSchema ?: return ValidatedKeyParameters.EMPTY
            val paramNames = schema.getParameters().keys.toList()
            if (paramNames.size != itemizationKeys.size) return ValidatedKeyParameters.EMPTY
            val rawMap = paramNames.zip(itemizationKeys).toMap()
            return schema.prepare(rawMap)
        }
    }
}
