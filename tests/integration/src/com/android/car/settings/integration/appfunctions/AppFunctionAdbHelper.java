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

import android.os.UserHandle;

import androidx.test.uiautomator.UiDevice;

/**
 * Helper class that abstracts away the execution of AppFunctions via ADB shell commands.
 */
public class AppFunctionAdbHelper {

    private final UiDevice mDevice;

    public AppFunctionAdbHelper(UiDevice device) {
        if (device == null) {
            throw new IllegalArgumentException("UiDevice cannot be null");
        }
        this.mDevice = device;
    }

    /**
     * Executes an arbitrary AppFunction via ADB shell command and returns the JSON output string.
     */
    public String executeAppFunction(
            String packageName, String functionId, String parametersJson) throws Exception {
        int userId = getCurrentUserId();
        String command = String.format(
                "/system/bin/cmd app_function execute-app-function "
                        + "--package %s "
                        + "--function %s "
                        + "--parameters %s "
                        + "--user %d",
                packageName, functionId, parametersJson, userId);

        return mDevice.executeShellCommand(command);
    }

    /**
     * Lists all app functions for the current user and all packages.
     */
    public String listAppFunctions() throws Exception {
        return listAppFunctions(null);
    }

    /**
     * Lists all app functions for the current user and specified package.
     */
    public String listAppFunctions(String packageName) throws Exception {
        int userId = getCurrentUserId();
        String baseCommand = "/system/bin/cmd app_function list-app-functions ";
        if (packageName != null && !packageName.isEmpty()) {
            baseCommand += String.format("--package %s ", packageName);
        }
        baseCommand += String.format("--user %d", userId);

        return mDevice.executeShellCommand(baseCommand);
    }

    private int getCurrentUserId() {
        try {
            return (int) UserHandle.class.getMethod("myUserId").invoke(null);
        } catch (Exception e) {
            return 0;
        }
    }
}
