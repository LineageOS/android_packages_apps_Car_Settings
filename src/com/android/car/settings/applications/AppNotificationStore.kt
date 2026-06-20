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

package com.android.car.settings.applications

import android.app.INotificationManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.ServiceManager
import com.android.car.settings.common.Logger
import com.android.car.settings.preferenceservice.ItemizableStore
import com.android.car.settings.preferenceservice.OpaqueKeyCoder
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.metadata.PreferenceChangeReason

/**
 * KeyValueStore implementation that manages notification toggle state for applications.
 * Packages are encoded within parameter keys, which consumers obtain via OpaqueKeyCoder.
 */
class AppNotificationStore @JvmOverloads constructor(
    private val context: Context,
    private val baseKey: String = BASE_KEY,
    private val notificationManager: INotificationManager = INotificationManager.Stub.asInterface(
        ServiceManager.getService(Context.NOTIFICATION_SERVICE)
    )
) : AbstractKeyedDataObservable<String>(), KeyValueStore, ItemizableStore {

    private val logger = Logger(AppNotificationStore::class.java)

    private val keyCoder =
        OpaqueKeyCoder(baseKey, AppNotificationMetadata.KEY_PARAMETERS_SCHEMA)

    override fun getKeyCoder(): OpaqueKeyCoder = keyCoder

    private fun getUidForPackage(packageName: String): Int {
        return try {
            context.packageManager.getPackageUid(packageName, 0)
        } catch (e: PackageManager.NameNotFoundException) {
            android.os.Process.INVALID_UID
        }
    }

    override fun <T : Any> getValue(key: String, valueType: Class<T>): T? {
        if (valueType != Boolean::class.java && valueType != Boolean::class.javaObjectType) {
            return null
        }
        val validatedParams = keyCoder.decode(key) ?: return null
        val packageName = validatedParams.getRequired("package_name")
        val uid = getUidForPackage(packageName)
        if (uid == android.os.Process.INVALID_UID) {
            @Suppress("UNCHECKED_CAST")
            return false as T
        }
        val isEnabled = try {
            notificationManager.areNotificationsEnabledForPackage(packageName, uid)
        } catch (e: Exception) {
            logger.e("Error checking notification settings for $packageName", e)
            false
        }
        logger.d("getValue key=$key, package=$packageName, isEnabled=$isEnabled")
        @Suppress("UNCHECKED_CAST")
        return isEnabled as T
    }

    override fun onFirstObserverAdded() {}

    override fun onLastObserverRemoved() {}

    override fun contains(key: String): Boolean {
        return keyCoder.decode(key) != null
    }

    override fun <T : Any> setValue(key: String, valueType: Class<T>, value: T?) {
        if (value == null) {
            throw IllegalArgumentException("Value cannot be null")
        }
        if (value !is Boolean) {
            throw IllegalArgumentException(
                "Invalid value type: ${valueType.name}. Expected Boolean."
            )
        }
        val validatedParams = keyCoder.decode(key)
            ?: throw IllegalArgumentException("Invalid key or parameters in setValue: $key")
        val packageName = validatedParams.getRequired("package_name")
        val uid = getUidForPackage(packageName)
        if (uid == android.os.Process.INVALID_UID) {
            throw IllegalStateException("Package not found: $packageName")
        }
        logger.d("setValue key=$key, package=$packageName, value=$value")

        try {
            if (notificationManager.onlyHasDefaultChannel(packageName, uid)) {
                val defaultChannel = notificationManager.getNotificationChannelForPackage(
                    packageName,
                    uid,
                    NotificationChannel.DEFAULT_CHANNEL_ID,
                    /* conversationId= */
                    null,
                    /* includeDeleted= */
                    true
                )
                if (defaultChannel != null) {
                    defaultChannel.importance = if (value) {
                        NotificationManager.IMPORTANCE_UNSPECIFIED
                    } else {
                        NotificationManager.IMPORTANCE_NONE
                    }
                    notificationManager.updateNotificationChannelForPackage(
                        packageName,
                        uid,
                        defaultChannel
                    )
                }
            }
            notificationManager.setNotificationsEnabledForPackage(packageName, uid, value)
            notifyChange(key, PreferenceChangeReason.VALUE)
        } catch (e: Exception) {
            logger.e("Error setting notification settings for $packageName", e)
            throw IllegalStateException("Failed to toggle notification setting for $packageName", e)
        }
    }

    override fun getItems(): Map<String, List<ItemizableStore.Item>> {
        val pm = context.packageManager
        val packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        val items = mutableListOf<ItemizableStore.Item>()
        for (pkg in packages) {
            val appInfo = pkg.applicationInfo ?: continue
            val packageName = pkg.packageName
            val requestsPermission = pkg.requestedPermissions?.contains(
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == true
            val isLegacy = appInfo.targetSdkVersion < android.os.Build.VERSION_CODES.TIRAMISU
            if (requestsPermission || isLegacy) {
                val label = pm.getApplicationLabel(appInfo).toString()
                items.add(ItemizableStore.Item(packageName, label))
            }
        }
        return mapOf("application" to items)
    }

    companion object {
        const val BASE_KEY = "application_details_notifications"

        @JvmStatic
        fun getKeyForPackage(packageName: String): String {
            return getKeyForPackage(BASE_KEY, packageName)
        }

        @JvmStatic
        fun getKeyForPackage(baseKey: String, packageName: String): String {
            return OpaqueKeyCoder(baseKey, AppNotificationMetadata.KEY_PARAMETERS_SCHEMA)
                .encode(listOf(packageName))
        }
    }
}
