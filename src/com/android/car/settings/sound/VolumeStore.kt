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

import android.car.media.CarAudioManager
import android.car.media.CarVolumeGroupEvent
import android.car.media.CarVolumeGroupEventCallback
import android.content.Context
import com.android.car.settings.CarSettingsApplication
import com.android.car.settings.R
import com.android.car.settings.common.Logger
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.metadata.PreferenceChangeReason

/**
 * KeyValueStore implementation for volume settings.
 */
class VolumeStore(private val context: Context) :
    AbstractKeyedDataObservable<String>(), KeyValueStore {

    companion object {
        const val KEY_VOLUME_CONFIG_CHANGED = "volume_config_changed"
    }

    private val logger = Logger(VolumeStore::class.java)
    private val carAudioManager: CarAudioManager? by lazy {
        (context.applicationContext as? CarSettingsApplication)?.carAudioManager
    }
    private val zoneId: Int by lazy {
        (context.applicationContext as? CarSettingsApplication)?.myAudioZoneId ?: 0
    }

    private val allUsages: List<Int> by lazy {
        val items = VolumeItemParser.loadAudioUsageItems(context, R.xml.car_volume_items)
        val list = mutableListOf<Int>()
        for (i in 0 until items.size()) {
            list.add(items.valueAt(i).usage)
        }
        list
    }

    private val volumeGroupEventCallback = CarVolumeGroupEventCallback { events ->
        logger.d("onVolumeGroupEvent events=$events")
        val configChanged = events.any {
            (it.eventTypes and CarVolumeGroupEvent.EVENT_TYPE_ZONE_CONFIGURATION_CHANGED) != 0
        }
        if (configChanged) {
            notifyChange(KEY_VOLUME_CONFIG_CHANGED, PreferenceChangeReason.VALUE)
        }
        notifyAllUsagesChanged()
    }

    private val volumeChangeCallback = object : CarAudioManager.CarVolumeCallback() {
        override fun onGroupVolumeChanged(zId: Int, groupId: Int, flags: Int) {
            if (zId != zoneId) return
            logger.d("onGroupVolumeChanged zoneId=$zId, groupId=$groupId")
            notifyAllUsagesChanged()
        }

        override fun onGroupMuteChanged(zId: Int, groupId: Int, flags: Int) {
            if (zId != zoneId) return
            logger.d("onGroupMuteChanged zoneId=$zId, groupId=$groupId")
            notifyAllUsagesChanged()
        }
    }

    private fun notifyAllUsagesChanged() {
        for (usage in allUsages) {
            val usageStr = VolumeUsageMapper.getUsageString(usage) ?: usage.toString()
            notifyChange("volume_$usageStr", PreferenceChangeReason.VALUE)
        }
    }

    override fun <T : Any> getValue(key: String, valueType: Class<T>): T? {
        if (!key.startsWith("volume_")) return null
        val usageStr = key.substring("volume_".length)
        val usage = VolumeUsageMapper.getUsageInt(usageStr) ?: usageStr.toIntOrNull() ?: return null

        val am = carAudioManager ?: return null
        val groupId = getGroupIdForUsage(am, usage) ?: return null

        val volume = am.getGroupVolume(zoneId, groupId)
        return volume as? T
    }

    override fun <T : Any> setValue(key: String, valueType: Class<T>, value: T?) {
        if (!key.startsWith("volume_")) return
        val usageStr = key.substring("volume_".length)
        val usage = VolumeUsageMapper.getUsageInt(usageStr) ?: usageStr.toIntOrNull() ?: return

        val am = carAudioManager ?: return
        val groupId = getGroupIdForUsage(am, usage) ?: return

        if (value is Int) {
            am.setGroupVolume(zoneId, groupId, value, 0)
            notifyChange(key, PreferenceChangeReason.VALUE)
        }
    }

    override fun contains(key: String): Boolean {
        return key.startsWith("volume_")
    }

    private fun getGroupIdForUsage(am: CarAudioManager, usage: Int): Int? {
        val count = am.getVolumeGroupCount(zoneId)
        for (i in 0 until count) {
            val usages = am.getUsagesForVolumeGroupId(zoneId, i)
            if (usages.contains(usage)) {
                return i
            }
        }
        return null
    }

    override fun onFirstObserverAdded() {
        val am = carAudioManager ?: return
        if (am.isAudioFeatureEnabled(CarAudioManager.AUDIO_FEATURE_VOLUME_GROUP_EVENTS)) {
            am.registerCarVolumeGroupEventCallback(context.mainExecutor, volumeGroupEventCallback)
        } else {
            am.registerCarVolumeCallback(volumeChangeCallback)
        }
    }

    override fun onLastObserverRemoved() {
        val am = carAudioManager ?: return
        if (am.isAudioFeatureEnabled(CarAudioManager.AUDIO_FEATURE_VOLUME_GROUP_EVENTS)) {
            am.unregisterCarVolumeGroupEventCallback(volumeGroupEventCallback)
        } else {
            am.unregisterCarVolumeCallback(volumeChangeCallback)
        }
    }
}
