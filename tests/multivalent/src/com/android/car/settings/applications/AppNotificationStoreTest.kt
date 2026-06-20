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
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.settingslib.datastore.KeyedObserver
import com.android.settingslib.metadata.PreferenceChangeReason
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.any
import org.mockito.Mockito.anyInt
import org.mockito.Mockito.eq
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations

@RunWith(AndroidJUnit4::class)
class AppNotificationStoreTest {

    private lateinit var store: AppNotificationStore
    private lateinit var key: String

    @Mock
    private lateinit var mockContext: Context
    @Mock
    private lateinit var mockPackageManager: PackageManager
    @Mock
    private lateinit var mockNotificationManager: INotificationManager
    @Mock
    private lateinit var mockObserver: KeyedObserver<String?>

    private val packageName = "com.test.app"
    private val appUid = 12345

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        `when`(mockContext.packageManager).thenReturn(mockPackageManager)
        `when`(mockPackageManager.getPackageUid(eq(packageName), anyInt())).thenReturn(appUid)

        store = AppNotificationStore(
            mockContext,
            AppNotificationStore.BASE_KEY,
            mockNotificationManager
        )
        key = AppNotificationStore.getKeyForPackage(packageName)
        store.addObserver(mockObserver, Runnable::run)
    }

    @Test
    fun getValue_notificationsEnabled_returnsTrue() {
        `when`(mockNotificationManager.areNotificationsEnabledForPackage(packageName, appUid))
            .thenReturn(true)

        val value = store.getValue(key, Boolean::class.javaObjectType)
        assertThat(value).isTrue()
    }

    @Test
    fun getValue_notificationsDisabled_returnsFalse() {
        `when`(mockNotificationManager.areNotificationsEnabledForPackage(packageName, appUid))
            .thenReturn(false)

        val value = store.getValue(key, Boolean::class.javaObjectType)
        assertThat(value).isFalse()
    }

    @Test
    fun setValue_enablesNotifications() {
        `when`(mockNotificationManager.onlyHasDefaultChannel(packageName, appUid)).thenReturn(false)

        store.setValue(key, Boolean::class.javaObjectType, true)

        verify(mockNotificationManager).setNotificationsEnabledForPackage(packageName, appUid, true)
        verify(mockObserver).onKeyChanged(key, PreferenceChangeReason.VALUE)
    }

    @Test
    fun setValue_disablesNotifications() {
        `when`(mockNotificationManager.onlyHasDefaultChannel(packageName, appUid)).thenReturn(false)

        store.setValue(key, Boolean::class.javaObjectType, false)

        verify(
            mockNotificationManager
        ).setNotificationsEnabledForPackage(packageName, appUid, false)
        verify(mockObserver).onKeyChanged(key, PreferenceChangeReason.VALUE)
    }

    @Test
    fun getItems_returnsOnlyAppsRequestingNotificationsOrLegacy() {
        val legacyPkg = PackageInfo().apply {
            packageName = "com.legacy.app"
            applicationInfo = ApplicationInfo().apply {
                packageName = "com.legacy.app"
                targetSdkVersion = Build.VERSION_CODES.S
            }
        }
        val modernPkgWithPerm = PackageInfo().apply {
            packageName = "com.modern.perm"
            applicationInfo = ApplicationInfo().apply {
                packageName = "com.modern.perm"
                targetSdkVersion = Build.VERSION_CODES.TIRAMISU
            }
            requestedPermissions = arrayOf(android.Manifest.permission.POST_NOTIFICATIONS)
        }
        val modernPkgNoPerm = PackageInfo().apply {
            packageName = "com.modern.noperm"
            applicationInfo = ApplicationInfo().apply {
                packageName = "com.modern.noperm"
                targetSdkVersion = Build.VERSION_CODES.TIRAMISU
            }
        }

        `when`(mockPackageManager.getInstalledPackages(PackageManager.GET_PERMISSIONS))
            .thenReturn(listOf(legacyPkg, modernPkgWithPerm, modernPkgNoPerm))

        `when`(mockPackageManager.getApplicationLabel(any())).thenAnswer { invocation ->
            val appInfo = invocation.arguments[0] as ApplicationInfo
            appInfo.packageName
        }

        val items = store.getItems()["application"]!!
        assertThat(items.map { it.key }).containsExactly("com.legacy.app", "com.modern.perm")
    }
}
