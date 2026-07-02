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

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.settings.bluetooth.togglestate.BluetoothConnectionMetadata
import com.android.settingslib.metadata.ValidatedKeyParameters
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

@RunWith(AndroidJUnit4::class)
class OpaqueKeyCoderTest {

    @Test
    fun encode_normalizesBaseKeyAndAppendsParams() {
        val params = mock(ValidatedKeyParameters::class.java)
        `when`(params.values).thenReturn(mapOf("param1" to "value1", "param2" to "value 2"))

        val encoded = OpaqueKeyCoder.encode("my_setting", params)

        assertThat(encoded).isEqualTo("setting:/my_setting?param1=value1&param2=value%202")
    }

    @Test
    fun decode_validUri_returnsParsedKey() {
        val opaqueKey = "setting:/my_setting?param1=value1&param2=value%202"
        val decoded = OpaqueKeyCoder.decode(opaqueKey)

        assertThat(decoded).isNotNull()
        assertThat(decoded?.baseKey).isEqualTo("my_setting")
        assertThat(decoded?.params).containsExactly("param1", "value1", "param2", "value 2")
    }

    @Test
    fun decode_invalidScheme_returnsNull() {
        val opaqueKey = "content:/my_setting?param1=value1"
        val decoded = OpaqueKeyCoder.decode(opaqueKey)

        assertThat(decoded).isNull()
    }

    @Test
    fun decode_noPath_returnsNull() {
        val opaqueKey = "setting:?param1=value1"
        val decoded = OpaqueKeyCoder.decode(opaqueKey)

        assertThat(decoded).isNull()
    }

    @Test
    fun instance_encode_validItemizationKeys_returnsOpaqueUri() {
        val schema = BluetoothConnectionMetadata.KEY_PARAMETERS_SCHEMA
        val coder = OpaqueKeyCoder("bt_conn", schema)
        val encoded = coder.encode(listOf("00:11:22:33:44:55"))

        assertThat(encoded).isEqualTo("setting:/bt_conn?device_address=00%3A11%3A22%3A33%3A44%3A55")
    }

    @Test
    fun instance_decode_validOpaqueUri_returnsValidatedParams() {
        val schema = BluetoothConnectionMetadata.KEY_PARAMETERS_SCHEMA
        val coder = OpaqueKeyCoder("bt_conn", schema)
        val decoded = coder.decode("setting:/bt_conn?device_address=00:11:22:33:44:55")

        assertThat(decoded).isNotNull()
        assertThat(decoded?.getRequired("device_address")).isEqualTo("00:11:22:33:44:55")
    }
}
