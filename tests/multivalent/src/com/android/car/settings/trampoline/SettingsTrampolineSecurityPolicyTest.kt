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

package com.android.car.settings.trampoline

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

/**
 * Comprehensive 100% coverage unit tests for [SettingsTrampolineSecurityPolicy].
 * Utilizes Mockito to mock the [Context] permission checks directly.
 */
@RunWith(AndroidJUnit4::class)
class SettingsTrampolineSecurityPolicyTest {

    private lateinit var mockContext: Context
    private lateinit var securityPolicy: TestableSettingsTrampolineSecurityPolicy

    @Before
    fun setUp() {
        mockContext = mock(Context::class.java)
        securityPolicy = TestableSettingsTrampolineSecurityPolicy()
    }

    @Test
    fun testCheckCallerPermission_myUid_returnsTrue() {
        // Always allow the Car Settings app itself
        val result = securityPolicy.checkCallerPermission(mockContext, Process.myUid())
        assertThat(result).isTrue()
    }

    @Test
    fun testCheckCallerPermission_debuggableAndRoot_returnsTrue() {
        // If the UID is 0 (root)
        // Allow only if Build is debuggable
        securityPolicy.mockIsDebuggableBuild = true
        val result = securityPolicy.checkCallerPermission(mockContext, 0)
        assertThat(result).isTrue()
    }

    @Test
    fun testCheckCallerPermission_debuggableAndShell_returnsTrue() {
        // If the UID is SHELL_UID
        // Allow only if Build is debuggable
        securityPolicy.mockIsDebuggableBuild = true
        val result = securityPolicy.checkCallerPermission(mockContext, Process.SHELL_UID)
        assertThat(result).isTrue()
    }

    @Test
    fun testCheckCallerPermission_debuggableAndNormalAppWithoutPermission_returnsFalse() {
        // If a normal app does not have proper permissions
        // Deny even if Build is debuggable
        securityPolicy.mockIsDebuggableBuild = true
        `when`(
            mockContext.checkPermission(
                eq(Manifest.permission.EXECUTE_APP_FUNCTIONS),
                anyInt(),
                anyInt()
            )
        ).thenReturn(PackageManager.PERMISSION_DENIED)

        val result = securityPolicy.checkCallerPermission(mockContext, 10123)

        assertThat(result).isFalse()
    }

    @Test
    fun testCheckCallerPermission_nonDebuggableAndShell_returnsFalse() {
        // If Build is NOT debuggable
        // Deny even if caller UID is SHELL_UID
        securityPolicy.mockIsDebuggableBuild = false
        `when`(
            mockContext.checkPermission(
                eq(Manifest.permission.EXECUTE_APP_FUNCTIONS),
                anyInt(),
                anyInt()
            )
        ).thenReturn(PackageManager.PERMISSION_DENIED)

        val result = securityPolicy.checkCallerPermission(mockContext, Process.SHELL_UID)

        assertThat(result).isFalse()
    }

    @Test
    fun testCheckCallerPermission_nonDebuggableAndRoot_returnsFalse() {
        // If Build is NOT debuggable
        // Deny even if caller UID is 0 (Root)
        securityPolicy.mockIsDebuggableBuild = false
        `when`(
            mockContext.checkPermission(
                eq(Manifest.permission.EXECUTE_APP_FUNCTIONS),
                anyInt(),
                anyInt()
            )
        ).thenReturn(PackageManager.PERMISSION_DENIED)

        val result = securityPolicy.checkCallerPermission(mockContext, 0)

        assertThat(result).isFalse()
    }

    @Test
    fun testCheckCallerPermission_nonDebuggableAndNormalAppWithPermission_returnsTrue() {
        // If caller is a normal app, but holds the proper permission
        // Allow even if Build is NOT debuggable
        securityPolicy.mockIsDebuggableBuild = false
        `when`(
            mockContext.checkPermission(
                eq(Manifest.permission.EXECUTE_APP_FUNCTIONS),
                anyInt(),
                anyInt()
            )
        ).thenReturn(PackageManager.PERMISSION_GRANTED)

        val result = securityPolicy.checkCallerPermission(mockContext, 10123)

        assertThat(result).isTrue()
    }

    /**
     * Subclass of [SettingsTrampolineSecurityPolicy] for testing purposes to easily mock
     * the static OS Build.IS_DEBUGGABLE platform property without reflection.
     */
    class TestableSettingsTrampolineSecurityPolicy : SettingsTrampolineSecurityPolicy() {
        var mockIsDebuggableBuild: Boolean = false

        override fun isDebuggableBuild(): Boolean {
            return mockIsDebuggableBuild
        }
    }
}
