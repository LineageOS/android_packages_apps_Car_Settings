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

import android.content.Context
import android.content.Intent
import android.content.pm.UserInfo
import android.os.UserManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.settings.preferenceservice.compositekey.ProfileOpaqueKeyCoder
import com.android.settingslib.metadata.PreferenceChangeReason
import com.google.common.truth.Truth.assertThat
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.nullable
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.spy
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations

@RunWith(AndroidJUnit4::class)
class ProfileStoreTest {

    private val context = spy(ApplicationProvider.getApplicationContext<Context>())
    private lateinit var storeSelection: ProfileStore
    private lateinit var storeRename: ProfileStore
    private lateinit var storeAdd: ProfileStore
    private lateinit var mockitoCloseable: AutoCloseable

    @Mock
    private lateinit var mockProfileHelper: ProfileHelper
    @Mock
    private lateinit var mockUserManager: UserManager

    private val currentUser = UserInfo(10, "Current User", UserInfo.FLAG_ADMIN)
    private val otherUser = UserInfo(11, "Other User", 0)

    @Before
    fun setUp() {
        mockitoCloseable = MockitoAnnotations.openMocks(this)

        `when`(context.getSystemService(Context.USER_SERVICE)).thenReturn(mockUserManager)
        `when`(context.mainExecutor).thenReturn(Runnable::run)

        // Inject mockProfileHelper into ProfileHelper.sInstance via reflection
        val field = ProfileHelper::class.java.getDeclaredField("sInstance")
        field.isAccessible = true
        field.set(null, mockProfileHelper)

        `when`(
            mockProfileHelper.getAllLivingProfiles(null)
        ).thenReturn(listOf(currentUser, otherUser))
        `when`(mockUserManager.getUserInfo(currentUser.id)).thenReturn(currentUser)
        `when`(mockUserManager.getUserInfo(otherUser.id)).thenReturn(otherUser)

        storeSelection = ProfileStore(context, ProfileStore.KEY_PROFILE_SELECTION)
        storeRename = ProfileStore(context, ProfileStore.KEY_PROFILE_RENAME)
        storeAdd = ProfileStore(context, ProfileStore.KEY_PROFILE_ADD)
    }

    @After
    fun tearDown() {
        // Reset ProfileHelper.sInstance to avoid leaking state
        val field = ProfileHelper::class.java.getDeclaredField("sInstance")
        field.isAccessible = true
        field.set(null, null)

        if (::mockitoCloseable.isInitialized) {
            mockitoCloseable.close()
        }
    }

    private fun getKeyForProfile(baseKey: String, profileId: Int): String {
        return ProfileOpaqueKeyCoder(baseKey).encode(profileId)
    }

    @Test
    fun getItems_returnsAllLivingProfiles() {
        val items = storeSelection.getItems()
        val profileItems = items["profile"]
        assertThat(profileItems).isNotNull()
        assertThat(profileItems).hasSize(2)
        assertThat(profileItems!![0].key).isEqualTo("10")
        assertThat(profileItems[0].name).isEqualTo("Current User")
        assertThat(profileItems[1].key).isEqualTo("11")
        assertThat(profileItems[1].name).isEqualTo("Other User")
    }

    @Test
    fun getValue_profileSelection_currentUser_returnsTrue() {
        `when`(mockProfileHelper.isCurrentProcessUser(currentUser)).thenReturn(true)
        val key = getKeyForProfile(ProfileStore.KEY_PROFILE_SELECTION, currentUser.id)
        val value = storeSelection.getValue(key, java.lang.Boolean::class.java) as Boolean?
        assertThat(value).isTrue()
    }

    @Test
    fun getValue_profileSelection_otherUser_returnsFalse() {
        `when`(mockProfileHelper.isCurrentProcessUser(otherUser)).thenReturn(false)
        val key = getKeyForProfile(ProfileStore.KEY_PROFILE_SELECTION, otherUser.id)
        val value = storeSelection.getValue(key, java.lang.Boolean::class.java) as Boolean?
        assertThat(value).isFalse()
    }

    @Test
    fun getValue_profileRename_returnsNull() {
        val key = getKeyForProfile(ProfileStore.KEY_PROFILE_RENAME, otherUser.id)
        val value = storeRename.getValue(key, String::class.java)
        assertThat(value).isNull()
    }

    @Test
    fun getValue_profileAdd_returnsNull() {
        val value = storeAdd.getValue(ProfileStore.KEY_PROFILE_ADD, String::class.java)
        assertThat(value).isNull()
    }

    @Test
    fun setValue_profileSelection_true_switchesProfile() {
        val key = getKeyForProfile(ProfileStore.KEY_PROFILE_SELECTION, otherUser.id)
        `when`(mockProfileHelper.switchProfile(otherUser.id)).thenReturn(true)

        storeSelection.setValue(key, Boolean::class.javaObjectType, true)

        verify(mockProfileHelper).switchProfile(otherUser.id)
    }

    @Test
    fun setValue_profileSelection_false_doesNotSwitchProfile() {
        val key = getKeyForProfile(ProfileStore.KEY_PROFILE_SELECTION, otherUser.id)

        storeSelection.setValue(key, Boolean::class.javaObjectType, false)

        verify(mockProfileHelper, never()).switchProfile(anyInt())
    }

    @Test(expected = UnsupportedOperationException::class)
    fun setValue_profileRename_throwsException() {
        val key = getKeyForProfile(ProfileStore.KEY_PROFILE_RENAME, otherUser.id)
        storeRename.setValue(key, String::class.java, "New Name")
    }

    @Test(expected = UnsupportedOperationException::class)
    fun setValue_profileAdd_throwsException() {
        storeAdd.setValue(ProfileStore.KEY_PROFILE_ADD, String::class.java, "New Profile")
    }

    @Test
    fun contains_validKey_returnsTrue() {
        val key = getKeyForProfile(ProfileStore.KEY_PROFILE_SELECTION, currentUser.id)
        assertThat(storeSelection.contains(key)).isTrue()
    }

    @Test
    fun contains_invalidKey_returnsFalse() {
        assertThat(storeSelection.contains("invalid_key")).isFalse()
    }

    @Test
    fun broadcastReceiver_notifiesObserversOnChange() {
        @Suppress("UNCHECKED_CAST")
        val observer = mock(
            com.android.settingslib.datastore.KeyedObserver::class.java
        ) as com.android.settingslib.datastore.KeyedObserver<String?>

        val latch = CountDownLatch(1)
        Mockito.doAnswer {
            latch.countDown()
            null
        }.`when`(observer).onKeyChanged(nullable(String::class.java), anyInt())

        storeSelection.addObserver(observer, Runnable::run)

        // Send broadcast
        val intent = Intent(Intent.ACTION_USER_INFO_CHANGED)
        ApplicationProvider.getApplicationContext<Context>().sendBroadcast(intent)

        idleMainLooper(latch)

        // Verify observer is notified
        verify(observer).onKeyChanged(null, PreferenceChangeReason.VALUE)

        storeSelection.removeObserver(observer)
    }

    private fun idleMainLooper(latch: CountDownLatch) {
        try {
            val clazz = Class.forName("org.robolectric.shadows.ShadowLooper")
            val method = clazz.getMethod("idleMainLooper")
            method.invoke(null)
        } catch (e: ClassNotFoundException) {
            latch.await(5, TimeUnit.SECONDS)
        }
    }
}
