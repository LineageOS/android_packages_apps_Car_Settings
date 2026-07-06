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

package com.android.car.settings

import android.content.Context
import androidx.appfunctions.AppFunctionManager
import androidx.appfunctions.metadata.AppFunctionMetadata
import androidx.appfunctions.metadata.AppFunctionPackageMetadata
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.settings.CarSettingsApplication.CAR_SETTINGS_PACKAGE_NAME
import com.android.dx.mockito.inline.extended.ExtendedMockito
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.MockitoSession
import org.mockito.kotlin.any
import org.mockito.kotlin.clearInvocations
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.mockito.quality.Strictness

@RunWith(AndroidJUnit4::class)
class AppFunctionEnablerTest {

    private var mockitoSession: MockitoSession? = null

    @Mock
    private lateinit var mockContext: Context

    @Mock
    private lateinit var mockAppFunctionManager: AppFunctionManager

    @Mock
    private lateinit var mockPackageMetadata: AppFunctionPackageMetadata

    @Mock
    private lateinit var mockMetadata: AppFunctionMetadata

    @Before
    fun setUp() {
        AppFunctionEnabler.resetForTesting()
        mockitoSession = ExtendedMockito.mockitoSession()
            .initMocks(this)
            .strictness(Strictness.LENIENT)
            .startMocking()

        AppFunctionEnabler.setAppFunctionManagerProviderForTesting { mockAppFunctionManager }

        whenever(mockPackageMetadata.packageName).thenReturn(CAR_SETTINGS_PACKAGE_NAME)
        whenever(mockPackageMetadata.appFunctions).thenReturn(listOf(mockMetadata))
        whenever(mockMetadata.id).thenReturn("mock_function_id")

        AppFunctionEnabler.setCoroutineContextForTesting(Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        AppFunctionEnabler.resetForTesting()
        mockitoSession?.finishMocking()
        mockitoSession = null
    }

    /**
     * Checks that [AppFunctionEnabler.enableAppFunctions] registers the observer and triggers enabling when functions are found.
     */
    @Test
    fun enableAppFunctions_registersObserverAndEnables() = runBlocking {
        whenever(mockAppFunctionManager.observeAppFunctions(any()))
            .thenReturn(flowOf(listOf(mockPackageMetadata)))

        AppFunctionEnabler.enableAppFunctions(mockContext)

        verify(mockAppFunctionManager).observeAppFunctions(any())
        verify(mockAppFunctionManager).setAppFunctionEnabled(
            "mock_function_id",
            AppFunctionManager.APP_FUNCTION_STATE_ENABLED
        )
        assertThat(AppFunctionEnabler.isCompletedForTesting()).isTrue()
        assertThat(AppFunctionEnabler.isEnablingForTesting()).isFalse()
    }

    /**
     * Checks that [AppFunctionEnabler.enableAppFunctions] does not crash when [AppFunctionManager] is not available.
     */
    @Test
    fun enableAppFunctions_nullManager_doesNotCrash() {
        AppFunctionEnabler.setAppFunctionManagerProviderForTesting { null }

        AppFunctionEnabler.enableAppFunctions(mockContext)

        assertThat(AppFunctionEnabler.isEnablingForTesting()).isFalse()
        assertThat(AppFunctionEnabler.isCompletedForTesting()).isFalse()
    }

    /**
     * Checks that [AppFunctionEnabler.enableAppFunctions] waits for a non-empty emission of app functions before enabling them.
     *
     * Verifies that empty lists emitted by [AppFunctionManager.observeAppFunctions] are ignored,
     * and the enabler suspends until a non-empty list is emitted, then triggers sequential enabling
     * and transitions to the completed state.
     */
    @Test
    fun enableAppFunctions_emptyFlow_waitsForEmission() = runBlocking {
        val flow = MutableStateFlow<List<AppFunctionPackageMetadata>>(emptyList())
        whenever(mockAppFunctionManager.observeAppFunctions(any()))
            .thenReturn(flow)

        AppFunctionEnabler.enableAppFunctions(mockContext)

        verify(mockAppFunctionManager).observeAppFunctions(any())
        verify(mockAppFunctionManager, never()).setAppFunctionEnabled(any(), any())
        assertThat(AppFunctionEnabler.isEnablingForTesting()).isTrue()
        assertThat(AppFunctionEnabler.isCompletedForTesting()).isFalse()

        // Emit empty list
        flow.value = emptyList()
        verify(mockAppFunctionManager, never()).setAppFunctionEnabled(any(), any())
        assertThat(AppFunctionEnabler.isEnablingForTesting()).isTrue()

        // Emit non-empty list
        flow.value = listOf(mockPackageMetadata)
        verify(mockAppFunctionManager).setAppFunctionEnabled(
            "mock_function_id",
            AppFunctionManager.APP_FUNCTION_STATE_ENABLED
        )
        assertThat(AppFunctionEnabler.isCompletedForTesting()).isTrue()
        assertThat(AppFunctionEnabler.isEnablingForTesting()).isFalse()
    }

    /**
     * Checks that once successful enabling is completed, future calls to [AppFunctionEnabler.enableAppFunctions] are ignored.
     *
     * Verifies that the enabler entering the completed state short-circuits any future calls
     * without querying [AppFunctionManager] again.
     */
    @Test
    fun afterCompleted_futureCallsAreIgnored() {
        whenever(mockAppFunctionManager.observeAppFunctions(any()))
            .thenReturn(flowOf(listOf(mockPackageMetadata)))

        AppFunctionEnabler.enableAppFunctions(mockContext)
        assertThat(AppFunctionEnabler.isCompletedForTesting()).isTrue()

        clearInvocations(mockAppFunctionManager)

        AppFunctionEnabler.enableAppFunctions(mockContext)
        verify(mockAppFunctionManager, never()).observeAppFunctions(any())
    }

    /**
     * Checks that exceptions thrown during sequential enabling are caught and do not prevent completion.
     */
    @Test
    fun enableAppFunctions_exceptionDuringEnabling_doesNotCrashAndCompletes() = runBlocking {
        whenever(mockAppFunctionManager.observeAppFunctions(any()))
            .thenReturn(flowOf(listOf(mockPackageMetadata)))

        // Synchronous throw from the mock behaves as if the suspend function threw
        doThrow(RuntimeException("Test Exception"))
            .whenever(mockAppFunctionManager)
            .setAppFunctionEnabled(any(), any())

        AppFunctionEnabler.enableAppFunctions(mockContext)

        // Should still complete because the exception is caught inside the loop
        assertThat(AppFunctionEnabler.isCompletedForTesting()).isTrue()
    }

    /**
     * Checks that if a second non-empty observation arrives while the first one is still being processed, the second observation is ignored.
     *
     * Verifies that the flow collection is cancelled immediately when the first observation matches,
     * so subsequent emissions from [AppFunctionManager.observeAppFunctions] do not trigger enabling
     * again even if they arrive during the execution of [AppFunctionEnabler.enableAppFunctionsSequential].
     */
    @Test
    fun onlyEnablesFirstObservation() = runBlocking {
        val flow = MutableStateFlow<List<AppFunctionPackageMetadata>>(emptyList())
        whenever(mockAppFunctionManager.observeAppFunctions(any()))
            .thenReturn(flow)

        val mockMetadata1 = mock<AppFunctionMetadata>()
        whenever(mockMetadata1.id).thenReturn("function_1")

        val mockMetadata2 = mock<AppFunctionMetadata>()
        whenever(mockMetadata2.id).thenReturn("function_2")

        val mockPackageMetadata1 = mock<AppFunctionPackageMetadata>()
        whenever(mockPackageMetadata1.packageName).thenReturn(CAR_SETTINGS_PACKAGE_NAME)
        whenever(mockPackageMetadata1.appFunctions).thenReturn(listOf(mockMetadata1))

        val mockPackageMetadata2 = mock<AppFunctionPackageMetadata>()
        whenever(mockPackageMetadata2.packageName).thenReturn(CAR_SETTINGS_PACKAGE_NAME)
        whenever(mockPackageMetadata2.appFunctions).thenReturn(listOf(mockMetadata2))

        // When setAppFunctionEnabled is called for function_1, we simulate a new observation coming in
        whenever(mockAppFunctionManager.setAppFunctionEnabled(eq("function_1"), any()))
            .thenAnswer {
                // Simulate Observation #2 coming in DURING processing of Observation #1
                flow.value = listOf(mockPackageMetadata2)
                null // return Unit (Void in Java)
            }

        AppFunctionEnabler.enableAppFunctions(mockContext)

        // Emit Observation #1 to start the process
        flow.value = listOf(mockPackageMetadata1)

        // Verify that function_1 was enabled
        verify(mockAppFunctionManager).setAppFunctionEnabled(
            eq("function_1"),
            eq(AppFunctionManager.APP_FUNCTION_STATE_ENABLED)
        )

        // Verify that function_2 was NEVER enabled, even though Observation #2 came during function_1 processing
        verify(mockAppFunctionManager, never()).setAppFunctionEnabled(eq("function_2"), any())
    }
}
