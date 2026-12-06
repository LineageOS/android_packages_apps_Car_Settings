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
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.hardware.SensorPrivacyManager
import android.os.Process
import android.os.UserHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.settings.R
import com.android.car.settings.preferenceservice.compositekey.PackageOpaqueKeyCoder
import com.android.car.settings.privacy.PermissionUtils
import com.android.car.settings.testutils.SkipOnRobolectric
import com.android.dx.mockito.inline.extended.ExtendedMockito
import com.google.common.truth.Truth.assertThat
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.MockitoAnnotations
import org.mockito.MockitoSession

@RunWith(AndroidJUnit4::class)
@SkipOnRobolectric(
    reason = SkipOnRobolectric.Reason.MOCK_INCOMPATIBILITY,
    details = "MockitoSession was not concluded with 'finishMocking()'"
)
class CameraInfotainmentAppsStoreTest {

    private lateinit var context: Context
    private lateinit var store: CameraInfotainmentAppsStore
    private lateinit var key: String
    private lateinit var userHandle: UserHandle
    private lateinit var mockitoSession: MockitoSession

    @Mock
    private lateinit var mockPackageManager: PackageManager

    @Mock
    private lateinit var mockSensorPrivacyManager: SensorPrivacyManager

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        context = Mockito.mock(Context::class.java)
        key = CameraInfotainmentAppsStore.KEY
        userHandle = Process.myUserHandle()

        Mockito.`when`(context.getString(R.string.pk_camera_infotainment_apps_list))
            .thenReturn(key)
        Mockito.`when`(context.packageManager).thenReturn(mockPackageManager)
        Mockito.`when`(mockSensorPrivacyManager.cameraPrivacyAllowlist).thenReturn(emptyList())

        mockitoSession = ExtendedMockito.mockitoSession()
            .mockStatic(PermissionUtils::class.java, Mockito.withSettings().lenient())
            .startMocking()

        store = CameraInfotainmentAppsStore(
            context,
            mockPackageManager,
            mockSensorPrivacyManager
        )
    }

    @After
    fun tearDown() {
        if (::mockitoSession.isInitialized) {
            mockitoSession.finishMocking()
        }
    }

    /**
     * Invalid key should return null instead of raising exception.
     */
    @Test
    fun getValue_invalidKey_returnsNull() {
        val value = store.getValue("invalid_key", String::class.java)
        assertThat(value).isNull()
    }

    /**
     * Core functionality of data store. Returns a JSON string of children apps with title,
     * subtitle, and intentUri.
     */
    @Test
    fun getValue_validKey_returnsChildrenJson() {
        val pkgName = "com.example.app"
        val appLabel = "Example App"
        val badgedLabel = "Example App Badged"

        val appInfo = ApplicationInfo().apply {
            packageName = pkgName
            enabled = true
        }
        val packageInfo = PackageInfo().apply {
            packageName = pkgName
            applicationInfo = appInfo
        }

        Mockito.`when`(
            PermissionUtils.getPackagesWithPermissionGroup(
                context,
                Manifest.permission_group.CAMERA,
                userHandle,
                false
            )
        ).thenReturn(listOf(packageInfo))

        Mockito.`when`(
            mockSensorPrivacyManager.getSensorPrivacyState(
                SensorPrivacyManager.TOGGLE_TYPE_SOFTWARE,
                SensorPrivacyManager.Sensors.CAMERA
            )
        ).thenReturn(SensorPrivacyManager.StateTypes.DISABLED)

        Mockito.`when`(
            mockPackageManager.getApplicationInfoAsUser(
                pkgName,
                PackageManager.GET_META_DATA,
                userHandle.identifier
            )
        ).thenReturn(appInfo)
        Mockito.`when`(mockPackageManager.getApplicationLabel(appInfo)).thenReturn(appLabel)
        Mockito.`when`(mockPackageManager.getUserBadgedLabel(appLabel, userHandle))
            .thenReturn(badgedLabel)

        val result = store.getValue(key, String::class.java)
        assertThat(result).isNotNull()

        val jsonArray = JSONArray(result)
        assertThat(jsonArray.length()).isEqualTo(1)

        val firstItem = jsonArray.getJSONObject(0)
        assertThat(firstItem.getString("title")).isEqualTo(badgedLabel)
        assertThat(firstItem.has("subtitle")).isTrue()
        assertThat(firstItem.has("intentUri")).isTrue()
    }

    @Test
    fun getValue_intentUri_serializesUserIdExtra() {
        val pkgName = "com.example.app"
        val appLabel = "Example App"
        val badgedLabel = "Example App Badged"

        val appInfo = ApplicationInfo().apply {
            packageName = pkgName
            enabled = true
        }
        val packageInfo = PackageInfo().apply {
            packageName = pkgName
            applicationInfo = appInfo
        }

        Mockito.`when`(
            PermissionUtils.getPackagesWithPermissionGroup(
                context,
                Manifest.permission_group.CAMERA,
                userHandle,
                false
            )
        ).thenReturn(listOf(packageInfo))

        Mockito.`when`(
            mockSensorPrivacyManager.getSensorPrivacyState(
                SensorPrivacyManager.TOGGLE_TYPE_SOFTWARE,
                SensorPrivacyManager.Sensors.CAMERA
            )
        ).thenReturn(SensorPrivacyManager.StateTypes.DISABLED)

        Mockito.`when`(
            mockPackageManager.getApplicationInfoAsUser(
                pkgName,
                PackageManager.GET_META_DATA,
                userHandle.identifier
            )
        ).thenReturn(appInfo)
        Mockito.`when`(mockPackageManager.getApplicationLabel(appInfo)).thenReturn(appLabel)
        Mockito.`when`(mockPackageManager.getUserBadgedLabel(appLabel, userHandle))
            .thenReturn(badgedLabel)

        val result = store.getValue(key, String::class.java)
        assertThat(result).isNotNull()

        val jsonArray = JSONArray(result)
        val firstItem = jsonArray.getJSONObject(0)
        val intentUri = firstItem.getString("intentUri")

        val parsedIntent = Intent.parseUri(intentUri, 0)
        assertThat(parsedIntent.hasExtra(Intent.EXTRA_USER_ID)).isTrue()
        assertThat(parsedIntent.getIntExtra(Intent.EXTRA_USER_ID, -1))
            .isEqualTo(userHandle.identifier)
    }

    /**
     * Read-only store test. Calling setValue should operate safely without changing state or
     * throwing exception.
     */
    @Test
    fun setValue_readOnly_operatesSafely() {
        store.setValue(key, String::class.java, "some_value")
    }

    /**
     * Tests that contains returns true on predefined key.
     */
    @Test
    fun contains_validKey_returnsTrue() {
        assertThat(store.contains(key)).isTrue()
    }

    /**
     * Invalid key should return false instead of raising exception.
     */
    @Test
    fun contains_invalidKey_returnsFalse() {
        assertThat(store.contains("invalid_key")).isFalse()
    }

    @Test
    fun getValue_withTargetPackage_returnsSingleJsonObject() {
        val pkgName = "com.example.app"
        val appLabel = "Example App"
        val badgedLabel = "Example App Badged"

        val appInfo = ApplicationInfo().apply {
            packageName = pkgName
            enabled = true
        }
        val packageInfo = PackageInfo().apply {
            packageName = pkgName
            applicationInfo = appInfo
        }

        Mockito.`when`(
            PermissionUtils.getPackagesWithPermissionGroup(
                context,
                Manifest.permission_group.CAMERA,
                userHandle,
                false
            )
        ).thenReturn(listOf(packageInfo))

        Mockito.`when`(
            mockPackageManager.getApplicationInfoAsUser(
                pkgName,
                PackageManager.GET_META_DATA,
                userHandle.identifier
            )
        ).thenReturn(appInfo)
        Mockito.`when`(mockPackageManager.getApplicationLabel(appInfo)).thenReturn(appLabel)
        Mockito.`when`(mockPackageManager.getUserBadgedLabel(appLabel, userHandle))
            .thenReturn(badgedLabel)

        val targetKey = PackageOpaqueKeyCoder(key).encode(pkgName)
        val result = store.getValue(targetKey, String::class.java)
        assertThat(result).isNotNull()

        val jsonObject = JSONObject(result)
        assertThat(jsonObject.getString("title")).isEqualTo(badgedLabel)
        assertThat(jsonObject.has("intentUri")).isTrue()
    }
}
