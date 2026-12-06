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

package com.android.car.settings.privacy.camera

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.hardware.SensorPrivacyManager
import android.os.Process
import com.android.car.settings.preferenceservice.ItemizableStore
import com.android.car.settings.preferenceservice.compositekey.OpaqueKeyCoder
import com.android.car.settings.preferenceservice.compositekey.PackageOpaqueKeyCoder
import com.android.car.settings.privacy.PermissionUtils
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.KeyValueStore
import org.json.JSONArray
import org.json.JSONObject

/**
 * KeyValueStore & ItemizableStore implementation for Camera Infotainment Apps list (read-only).
 */
class CameraInfotainmentAppsStore @JvmOverloads constructor(
    private val context: Context,
    private val packageManager: PackageManager = context.packageManager,
    private val sensorPrivacyManager: SensorPrivacyManager? =
        context.getSystemService(SensorPrivacyManager::class.java),
    private val baseKey: String = KEY
) : AbstractKeyedDataObservable<String>(), KeyValueStore, ItemizableStore {

    private val packageCoder = PackageOpaqueKeyCoder(baseKey)

    override fun getKeyCoder(): OpaqueKeyCoder = packageCoder.rawCoder

    override fun getItems(): Map<String, List<ItemizableStore.Item>> {
        val userHandle = Process.myUserHandle()
        val packagesWithPermissions: List<PackageInfo> =
            PermissionUtils.getPackagesWithPermissionGroup(
                context,
                Manifest.permission_group.CAMERA,
                userHandle,
                false
            )
        val allowlist = sensorPrivacyManager?.cameraPrivacyAllowlist ?: emptyList()
        val items = mutableListOf<ItemizableStore.Item>()
        for (pkg in packagesWithPermissions) {
            if (allowlist.contains(pkg.packageName)) continue
            val appInfo = try {
                packageManager.getApplicationInfoAsUser(
                    pkg.packageName,
                    PackageManager.GET_META_DATA,
                    userHandle.identifier
                )
            } catch (e: PackageManager.NameNotFoundException) {
                null
            }
            if (appInfo == null || !appInfo.enabled) continue
            val label = packageManager.getApplicationLabel(appInfo).toString()
            items.add(ItemizableStore.Item(pkg.packageName, label))
        }
        return mapOf("application" to items)
    }

    override fun <T : Any> getValue(key: String, valueType: Class<T>): T? {
        val targetPackage = packageCoder.decodePackageName(key)
        val parsedKey = OpaqueKeyCoder.decode(key)
        val isBaseKey = (key == baseKey) ||
            (parsedKey?.baseKey == baseKey && parsedKey.params.isEmpty())

        if (targetPackage == null && !isBaseKey) {
            return null
        }

        return try {
            val userHandle = Process.myUserHandle()
            val packagesWithPermissions: List<PackageInfo> =
                PermissionUtils.getPackagesWithPermissionGroup(
                    context,
                    Manifest.permission_group.CAMERA,
                    userHandle,
                    false
                )
            val allowlist = sensorPrivacyManager?.cameraPrivacyAllowlist ?: emptyList()
            val showSummary = sensorPrivacyManager?.let { spm ->
                val sensorPrivacyState = spm.getSensorPrivacyState(
                    SensorPrivacyManager.TOGGLE_TYPE_SOFTWARE,
                    SensorPrivacyManager.Sensors.CAMERA
                )
                sensorPrivacyState == SensorPrivacyManager.StateTypes.DISABLED
            } ?: true

            val jsonArray = JSONArray()
            for (packageInfo in packagesWithPermissions) {
                if (allowlist.contains(packageInfo.packageName)) {
                    continue
                }
                if (targetPackage != null && packageInfo.packageName != targetPackage) {
                    continue
                }

                val appInfo = try {
                    packageManager.getApplicationInfoAsUser(
                        packageInfo.packageName,
                        PackageManager.GET_META_DATA,
                        userHandle.identifier
                    )
                } catch (e: PackageManager.NameNotFoundException) {
                    null
                }
                if (appInfo == null || !appInfo.enabled) {
                    continue
                }

                val appLabel = packageManager.getApplicationLabel(appInfo)
                val badgedTitle =
                    packageManager.getUserBadgedLabel(appLabel, userHandle).toString()

                val subtitle = if (showSummary) {
                    val grantStatus = PermissionUtils.getPermissionGroupGrantStatus(
                        context,
                        packageInfo,
                        Manifest.permission_group.CAMERA,
                        userHandle
                    )
                    if (grantStatus != 0) context.getString(grantStatus) else ""
                } else {
                    ""
                }

                val intent = Intent(Intent.ACTION_MANAGE_APP_PERMISSION).apply {
                    putExtra(
                        Intent.EXTRA_PERMISSION_GROUP_NAME,
                        Manifest.permission_group.CAMERA
                    )
                    putExtra(Intent.EXTRA_PACKAGE_NAME, packageInfo.packageName)
                    putExtra(Intent.EXTRA_USER_ID, userHandle.identifier)
                }
                val intentUri = intent.toUri(0)

                val itemJson = JSONObject().apply {
                    put("title", badgedTitle)
                    put("subtitle", subtitle)
                    put("intentUri", intentUri)
                }
                if (targetPackage != null) {
                    val resultStr = itemJson.toString()
                    @Suppress("UNCHECKED_CAST")
                    return if (valueType.isInstance(resultStr)) resultStr as T else null
                }
                jsonArray.put(itemJson)
            }

            if (targetPackage != null) {
                return null
            }
            val resultStr = jsonArray.toString()
            @Suppress("UNCHECKED_CAST")
            if (valueType.isInstance(resultStr)) resultStr as T else null
        } catch (e: Exception) {
            val fallbackStr = if (targetPackage != null) "" else "[]"
            @Suppress("UNCHECKED_CAST")
            if (valueType.isInstance(fallbackStr)) fallbackStr as T else null
        }
    }

    override fun contains(key: String): Boolean {
        if (key == baseKey) return true
        val parsed = OpaqueKeyCoder.decode(key)
        return parsed?.baseKey == baseKey
    }

    override fun <T : Any> setValue(key: String, valueType: Class<T>, value: T?) {
        // Read-only: set operation does nothing
    }

    override fun onFirstObserverAdded() {}

    override fun onLastObserverRemoved() {}

    companion object {
        const val KEY = "camera_infotainment_apps_list"
    }
}
