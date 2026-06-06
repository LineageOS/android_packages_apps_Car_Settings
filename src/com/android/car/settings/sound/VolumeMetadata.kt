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
import com.android.car.settings.preferenceservice.preference.BasePreferenceMetadata
import com.android.car.settings.sound.VolumeItemParser.VolumeItem

/**
 * Metadata for a volume preference, identified by its audio usage.
 */
class VolumeMetadata(
    private val context: Context,
    val volumeItem: VolumeItem
) : BasePreferenceMetadata {

    override val key: String
        get() {
            val usageStr = VolumeUsageMapper.getUsageString(volumeItem.usage)
                ?: volumeItem.usage.toString()
            return "volume_$usageStr"
        }

    override val title: Int
        get() = volumeItem.title

    // TODO: explore if a new field is needed that has a more descriptive purpose
    override val purpose: Int
        get() = volumeItem.title

    override fun getValueType(): Class<*> {
        return Int::class.javaObjectType // Volume is an integer
    }
}
