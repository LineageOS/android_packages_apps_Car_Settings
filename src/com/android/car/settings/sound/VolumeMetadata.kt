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
import android.media.AudioAttributes
import com.android.car.settings.CarSettingsApplication
import com.android.car.settings.R
import com.android.car.settings.preferenceservice.preference.BaseRangePreferenceMetadata
import com.android.car.settings.sound.VolumeItemParser.VolumeItem

/**
 * Metadata for a volume preference, identified by its audio usage.
 */
class VolumeMetadata(
    override val context: Context,
    val volumeItem: VolumeItem
) : BaseRangePreferenceMetadata {

    private val carAudioManager by lazy {
        (context.applicationContext as? CarSettingsApplication)?.carAudioManager
    }

    private val zoneId by lazy {
        (context.applicationContext as? CarSettingsApplication)?.myAudioZoneId ?: 0
    }

    private val groupId: Int? by lazy {
        val am = carAudioManager ?: return@lazy null
        val count = am.getVolumeGroupCount(zoneId)
        for (i in 0 until count) {
            val usages = am.getUsagesForVolumeGroupId(zoneId, i)
            if (usages.contains(volumeItem.usage)) {
                return@lazy i
            }
        }
        null
    }

    private val usageStr: String get() {
        return VolumeUsageMapper.getUsageString(volumeItem.usage)
            ?: volumeItem.usage.toString()
    }

    override val keyIdRes: Int
        get() = R.id.pk_volume_settings

    override val keyStringRes: Int
        get() = R.string.pk_volume_settings

    /**
     * Preference key string of this preference. Dynamically since [usageStr] is different across
     * devices.
     */
    override val key: String
        get() {
            return "${super.key}_$usageStr"
        }

    /**
     * Key id of this preference, used for tagging in UI. Dynamically generated since [usageStr] is
     * different across devices.
     */
    override val keyIdEntryName: String
        get() {
            return "${super.keyIdEntryName}_$usageStr"
        }

    override val title: Int
        get() = volumeItem.title

    override val purpose: Int
        get() = when (volumeItem.usage) {
            AudioAttributes.USAGE_MEDIA -> R.string.volume_media_purpose
            AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE ->
                R.string.volume_assistance_navigation_guidance_purpose
            AudioAttributes.USAGE_VOICE_COMMUNICATION ->
                R.string.volume_voice_communication_purpose
            AudioAttributes.USAGE_ALARM -> R.string.volume_alarm_purpose
            else -> volumeItem.title
        }

    override val hint: Int
        get() = R.string.volume_slider_hint

    /**
     * Minimum volume index. If the CarAudioManager is not connected or available, defaults to 0.
     */
    override val min: Int
        get() {
            val am = carAudioManager ?: return 0
            val gid = groupId ?: return 0
            return am.getGroupMinVolume(zoneId, gid)
        }

    /**
     * Maximum volume index. If the CarAudioManager is not connected or available, defaults to 100,
     * which is intentionally above typical values like 38 or 50 to rely on service clamping.
     */
    override val max: Int
        get() {
            val am = carAudioManager ?: return 100
            val gid = groupId ?: return 100
            return am.getGroupMaxVolume(zoneId, gid)
        }

    override val step: Int
        get() = 1
}
