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

package com.android.car.settings.integration.test.devicestate;

import static org.junit.Assert.assertTrue;

import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.AndroidJUnit4;
import androidx.test.uiautomator.UiDevice;

import com.android.car.settings.integration.appfunctions.AppFunctionAdbHelper;
import com.android.car.settings.integration.appfunctions.DeviceStateSignatures;
import com.android.car.settings.integration.testplan.devicestate.DeviceStateSignatureTestPlan;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Concrete implementation of {@link DeviceStateSignatureTestPlan}.
 */
@RunWith(AndroidJUnit4.class)
public class DeviceStateSignatureTest extends DeviceStateSignatureTestPlan {

    private static final String PACKAGE_NAME = DeviceStateSignatures.PACKAGE_NAME;

    private UiDevice mDevice;
    private AppFunctionAdbHelper mAppFunctionHelper;

    @Before
    public void setUp() {
        mDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
        mAppFunctionHelper = new AppFunctionAdbHelper(mDevice);
    }

    @Test
    @Override
    public void testGetSettingsInfoSignature() throws Exception {
        assertFunctionSignatureExists(DeviceStateSignatures.GetSettingsInfo.FUNCTION_ID);
    }

    @Test
    @Override
    public void testLaunchIntentSignature() throws Exception {
        assertFunctionSignatureExists(DeviceStateSignatures.LaunchIntent.FUNCTION_ID);
    }

    @Test
    @Override
    public void testGetSettingValueSignature() throws Exception {
        assertFunctionSignatureExists(DeviceStateSignatures.GetSettingValue.FUNCTION_ID);
    }

    @Test
    @Override
    public void testGetDeviceStateMetadataSignature() throws Exception {
        assertFunctionSignatureExists(DeviceStateSignatures.GetDeviceStateMetadata.FUNCTION_ID);
    }

    @Test
    @Override
    public void testSetToValueSignature() throws Exception {
        assertFunctionSignatureExists(DeviceStateSignatures.SetToValue.FUNCTION_ID);
    }

    @Test
    @Override
    public void testOffsetByValueSignature() throws Exception {
        assertFunctionSignatureExists(DeviceStateSignatures.OffsetByValue.FUNCTION_ID);
    }

    @Test
    @Override
    public void testAdjustByPercentageSignature() throws Exception {
        assertFunctionSignatureExists(DeviceStateSignatures.AdjustByPercentage.FUNCTION_ID);
    }

    private void assertFunctionSignatureExists(String expectedFunctionId) throws Exception {
        String output = mAppFunctionHelper.listAppFunctions(PACKAGE_NAME);
        JSONObject root = new JSONObject(output);
        JSONArray array = root.getJSONArray(PACKAGE_NAME);

        boolean found = false;
        for (int i = 0; i < array.length(); i++) {
            JSONObject element = array.getJSONObject(i);
            JSONObject staticMetadata = element.optJSONObject(
                    "AppFunctionStaticMetadata-" + PACKAGE_NAME);
            if (staticMetadata != null) {
                JSONArray functionIds = staticMetadata.optJSONArray("functionId");
                if (functionIds != null && functionIds.length() > 0) {
                    if (functionIds.getString(0).equals(expectedFunctionId)) {
                        found = true;
                        break;
                    }
                }
            }
        }

        assertTrue(
                String.format(
                        "Expected AppFunction signature '%s' was not found on the device",
                        expectedFunctionId),
                found);
    }
}
