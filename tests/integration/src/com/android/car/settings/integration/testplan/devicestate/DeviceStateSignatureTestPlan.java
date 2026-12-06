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

package com.android.car.settings.integration.testplan.devicestate;

/**
 * Test plan for verifying that all expected Car Settings AppFunctions are registered and enabled.
 */
public abstract class DeviceStateSignatureTestPlan {

    /**
     * Verifies the getSettingsInfo AppFunction signature is registered.
     */
    public abstract void testGetSettingsInfoSignature() throws Exception;

    /**
     * Verifies the launchIntent AppFunction signature is registered.
     */
    public abstract void testLaunchIntentSignature() throws Exception;

    /**
     * Verifies the getSettingValue AppFunction signature is registered.
     */
    public abstract void testGetSettingValueSignature() throws Exception;

    /**
     * Verifies the getDeviceStateMetadata AppFunction signature is registered.
     */
    public abstract void testGetDeviceStateMetadataSignature() throws Exception;

    /**
     * Verifies the setToValue AppFunction signature is registered.
     */
    public abstract void testSetToValueSignature() throws Exception;

    /**
     * Verifies the offsetByValue AppFunction signature is registered.
     */
    public abstract void testOffsetByValueSignature() throws Exception;

    /**
     * Verifies the adjustByPercentage AppFunction signature is registered.
     */
    public abstract void testAdjustByPercentageSignature() throws Exception;
}
