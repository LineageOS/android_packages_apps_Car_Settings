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

package com.android.car.settings.testutils;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Mark a test should not run on Robolectric in multivalent test suite. Should only target methods
 * instead of classes to make the skipping mechanism as granular as possible.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface SkipOnRobolectric {
    /**
     * High level categorical reason for why this test is able to run on Robolectric.
     */
    enum Reason {
        /**
         * Logic has not been migrated from device to support bivalent yet.
         */
        NOT_MIGRATED,

        /**
         * Test fails or crashes due to Mockito usage errors or unsupported mocking in Robolectric.
         */
        MOCK_INCOMPATIBILITY,

        /**
         * Test requires Activity or UI layout inflation (e.g. CarUi) which is not supported in
         * Robolectric.
         */
        REQUIRE_ACTIVITY_UI
    }

    /** Required Reason enum value. */
    Reason reason();

    /**
     * Optional string to provide context for the crash or test failure. This is option to encourage
     * keeping the {@link Reason} category self-explainatory.
     */
    String details() default "";
}
