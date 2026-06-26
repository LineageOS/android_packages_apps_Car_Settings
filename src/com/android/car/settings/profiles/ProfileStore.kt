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

package com.android.car.settings.profiles

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.UserManager
import com.android.car.settings.common.Logger
import com.android.car.settings.preferenceservice.ItemizableStore
import com.android.car.settings.preferenceservice.compositekey.OpaqueKeyCoder
import com.android.car.settings.preferenceservice.compositekey.ProfileOpaqueKeyCoder
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.metadata.PreferenceChangeReason

/**
 * KeyValueStore implementation that manages profile selection (switching), renaming, and creation.
 */
class ProfileStore @JvmOverloads constructor(
    private val context: Context,
    private val baseKey: String = KEY_PROFILE_SELECTION
) : AbstractKeyedDataObservable<String>(), KeyValueStore, ItemizableStore {

    private val logger = Logger(ProfileStore::class.java)
    private val userManager: UserManager by lazy {
        context.getSystemService(Context.USER_SERVICE) as UserManager
    }

    private val keyCoder = ProfileOpaqueKeyCoder(baseKey)

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action
            logger.d("onReceive action=$action")
            if (Intent.ACTION_USER_INFO_CHANGED == action ||
                Intent.ACTION_USER_ADDED == action ||
                Intent.ACTION_USER_REMOVED == action
            ) {
                if (baseKey == KEY_PROFILE_SELECTION) {
                    notifyChange(PreferenceChangeReason.VALUE)
                }
            }
        }
    }

    override fun getKeyCoder(): OpaqueKeyCoder = keyCoder.rawCoder

    override fun getItems(): Map<String, List<ItemizableStore.Item>> {
        val helper = ProfileHelper.getInstance(context)
        val profiles = helper.getAllLivingProfiles(null)
        val items = profiles.map {
            ItemizableStore.Item(key = it.id.toString(), name = it.name ?: it.id.toString())
        }
        return mapOf("profile" to items)
    }

    private fun isParked(): Boolean {
        // Fake the driving state for now: assume always parked
        // TODO(b/529227769): Integrate with VHAL.
        return true
    }

    override fun <T : Any> getValue(key: String, valueType: Class<T>): T? {
        if (baseKey == KEY_PROFILE_ADD) {
            return null
        }

        val profileId = keyCoder.decodeProfileId(key) ?: return null

        if (baseKey == KEY_PROFILE_SELECTION) {
            if (valueType != Boolean::class.java && valueType != Boolean::class.javaObjectType) {
                return null
            }
            val helper = ProfileHelper.getInstance(context)
            val userInfo = userManager.getUserInfo(profileId)
            val isCurrent = userInfo?.let { helper.isCurrentProcessUser(it) } ?: false
            logger.d("getValue key=$key, profileId=$profileId, isCurrent=$isCurrent")
            @Suppress("UNCHECKED_CAST")
            return isCurrent as? T
        }

        if (baseKey == KEY_PROFILE_RENAME) {
            return null
        }

        return null
    }

    override fun contains(key: String): Boolean {
        if (baseKey == KEY_PROFILE_ADD) {
            return key == KEY_PROFILE_ADD
        }
        return keyCoder.decodeProfileId(key) != null
    }

    override fun <T : Any> setValue(key: String, valueType: Class<T>, value: T?) {
        if (!isParked()) {
            throw IllegalStateException("Cannot modify profile management while driving")
        }
        if (value == null) {
            throw IllegalArgumentException("Value cannot be null")
        }

        if (baseKey == KEY_PROFILE_ADD) {
            throw UnsupportedOperationException("Profile creation is read-only")
        }

        val profileId = keyCoder.decodeProfileId(key)
            ?: throw IllegalArgumentException("Invalid key: $key")

        if (baseKey == KEY_PROFILE_SELECTION) {
            if (value !is Boolean) {
                throw IllegalArgumentException("Expected Boolean value for profile selection")
            }
            if (value) {
                logger.d("setValue key=$key, switching to profileId=$profileId")
                val helper = ProfileHelper.getInstance(context)
                val success = helper.switchProfile(profileId)
                if (!success) {
                    logger.e("Failed to switch to profile $profileId")
                }
            }
            return
        }

        if (baseKey == KEY_PROFILE_RENAME) {
            throw UnsupportedOperationException("Profile renaming is read-only")
        }
    }

    override fun onFirstObserverAdded() {
        if (baseKey == KEY_PROFILE_SELECTION) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_USER_INFO_CHANGED)
                addAction(Intent.ACTION_USER_ADDED)
                addAction(Intent.ACTION_USER_REMOVED)
            }
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            logger.d("Receiver registered for ProfileStore baseKey=$baseKey")
        }
    }

    override fun onLastObserverRemoved() {
        if (baseKey == KEY_PROFILE_SELECTION) {
            context.unregisterReceiver(receiver)
            logger.d("Receiver unregistered for ProfileStore baseKey=$baseKey")
        }
    }

    companion object {
        const val KEY_PROFILE_SELECTION = "profile_selection"
        const val KEY_PROFILE_RENAME = "profile_rename"
        const val KEY_PROFILE_ADD = "profile_add"
    }
}
