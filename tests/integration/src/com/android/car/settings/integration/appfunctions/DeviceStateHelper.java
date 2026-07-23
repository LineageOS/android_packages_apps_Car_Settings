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

package com.android.car.settings.integration.appfunctions;

import static org.junit.Assert.assertTrue;

import androidx.annotation.Nullable;
import androidx.test.uiautomator.UiDevice;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Higher-level helper for querying and modifying device settings state via AppFunctions.
 */
public class DeviceStateHelper {

    private final UiDevice mDevice;
    private final AppFunctionAdbHelper mAppFunctionHelper;

    public DeviceStateHelper(UiDevice device) {
        if (device == null) {
            throw new IllegalArgumentException("UiDevice cannot be null");
        }
        this.mDevice = device;
        this.mAppFunctionHelper = new AppFunctionAdbHelper(device);
    }

    /**
     * Executes the getSettingsInfo AppFunction and returns the intentUri
     * for the specified screen ID.
     */
    @Nullable
    public String getSettingsInfoIntentUri(
            String targetScreenId, String category) throws Exception {
        String parametersJson = String.format(
                "{\"%s\":[\"%s\"]}",
                DeviceStateSignatures.GetSettingsInfo.PARAM_CATEGORIES,
                category);
        String output = mAppFunctionHelper.executeAppFunction(
                DeviceStateSignatures.PACKAGE_NAME,
                DeviceStateSignatures.GetSettingsInfo.FUNCTION_ID,
                parametersJson);

        JSONObject obj;
        try {
            obj = new JSONObject(output);
        } catch (Exception e) {
            throw new AssertionError(
                    "Failed to parse JSON response from execute-app-function. Output was: "
                            + output, e);
        }

        JSONArray array = obj.getJSONArray("androidAppfunctionsReturnValue");
        for (int i = 0; i < array.length(); i++) {
            JSONObject screen = array.getJSONObject(i);
            JSONArray ids = screen.optJSONArray("id");
            if (ids != null && ids.length() > 0 && ids.getString(0).equals(targetScreenId)) {
                JSONArray intentUris = screen.optJSONArray("intentUri");
                if (intentUris != null && intentUris.length() > 0) {
                    return intentUris.getString(0);
                }
            }
        }
        return null;
    }

    /**
     * Executes the launchIntent AppFunction to launch the specified settings screen on the device.
     */
    public void launchIntent(String intentUri) throws Exception {
        String parametersJson = String.format(
                "{\"%s\":\"%s\"}",
                DeviceStateSignatures.LaunchIntent.PARAM_INTENT_URI,
                intentUri);
        String output = mAppFunctionHelper.executeAppFunction(
                DeviceStateSignatures.PACKAGE_NAME,
                DeviceStateSignatures.LaunchIntent.FUNCTION_ID,
                parametersJson);

        assertTrue("Failed to launch intent via AppFunction. Output was: " + output,
                output.contains("SUCCESS"));
        mDevice.waitForIdle();
    }
}
