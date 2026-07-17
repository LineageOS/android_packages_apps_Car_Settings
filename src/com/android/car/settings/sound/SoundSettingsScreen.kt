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
import com.android.car.settings.CarSettingsApplication
import com.android.car.settings.R
import com.android.car.settings.preferenceservice.preferencescreen.PreferenceScreen
import com.android.car.settings.preferenceservice.preferencescreen.ScreenCategory
import com.android.car.settings.trampoline.SettingsLaunchpadActivity

/**
 * PreferenceScreen implementation for Sound Settings.
 */
class SoundSettingsScreen(context: Context) : PreferenceScreen(context) {

    private val key: String = context.getString(R.string.psk_sound_settings)

    init {
        val carSettingsApp = context.applicationContext as? CarSettingsApplication
        val carAudioManager = carSettingsApp?.carAudioManager
        val zoneId = carSettingsApp?.myAudioZoneId ?: 0

        if (carAudioManager != null) {
            val volumeGroupCount = carAudioManager.getVolumeGroupCount(zoneId)
            val volumeItems = VolumeItemParser.loadAudioUsageItems(context, R.xml.car_volume_items)
            val store = VolumeStore(context)

            for (groupId in 0 until volumeGroupCount) {
                val usages = carAudioManager.getUsagesForVolumeGroupId(zoneId, groupId)
                val volumeItem = VolumeItemParser.getVolumeItemForUsages(volumeItems, usages)
                if (volumeItem != null) {
                    registerPreference(VolumePreference(context, volumeItem, store))
                }
            }
        }
        registerPreference(RingtoneExportedPreference(context))
    }

    override fun getFragmentClass(): Class<*>? = SoundSettingsFragment::class.java

    override fun getIntentUri(): String? = SettingsLaunchpadActivity.createIntentUri(screenKey)

    override fun getScreenKey(): String {
        return key
    }

    override fun getTitleResId(): Int {
        return R.string.sound_settings
    }

    override fun getScreenCategory(): ScreenCategory = ScreenCategory.SOUND
}
