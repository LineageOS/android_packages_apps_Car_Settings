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

import android.media.AudioAttributes

/**
 * Maps between descriptive string keys and integer usages for volume settings.
 */
object VolumeUsageMapper {
    private val USAGE_STRING_TO_INT = mapOf(
        "media" to AudioAttributes.USAGE_MEDIA,
        "voice_communication" to AudioAttributes.USAGE_VOICE_COMMUNICATION,
        "voice_communication_signalling" to AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING,
        "alarm" to AudioAttributes.USAGE_ALARM,
        "notification" to AudioAttributes.USAGE_NOTIFICATION,
        "notification_ringtone" to AudioAttributes.USAGE_NOTIFICATION_RINGTONE,
        "assistance_navigation_guidance" to AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE,
        "assistant" to AudioAttributes.USAGE_ASSISTANT,
        "game" to AudioAttributes.USAGE_GAME
    )

    private val USAGE_INT_TO_STRING = USAGE_STRING_TO_INT.entries.associate { it.value to it.key }

    fun getUsageInt(usageStr: String): Int? = USAGE_STRING_TO_INT[usageStr]

    fun getUsageString(usageInt: Int): String? = USAGE_INT_TO_STRING[usageInt]
}
