# Copyright (C) 2026 The Android Open Source Project
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#      http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.

import json
import logging
import time

from mobly import asserts

logger = logging.getLogger(__name__)


def _decode_shell_output(output: str | bytes) -> str:
    if isinstance(output, bytes):
        return output.decode("utf-8")
    return str(output)


class BluetoothAppFunctionHelper:
    """Helper class for interacting with Bluetooth AppFunctions in CarSettings."""

    def __init__(self, android_device, user_id: str):
        self.ad = android_device
        self.user_id = user_id

    def execute_app_function(
        self, function_id: str, parameters: str = "{}"
    ) -> dict:
        """Executes a CarSettings AppFunction via ADB shell command."""
        cmd = (
            f"cmd app_function execute-app-function --package"
            f" com.android.car.settings --function \"{function_id}\""
            f" --parameters '{parameters}' --user {self.user_id}"
        )
        raw_output = _decode_shell_output(self.ad.adb.shell(cmd)).strip()
        try:
            return json.loads(raw_output)
        except json.JSONDecodeError:
            logger.error("Failed to parse app function output: %s", raw_output)
            return {}

    def extract_mac(
        self, metadata_result: dict, device_name: str
    ) -> str | None:
        """Extracts MAC address for a device name from getDeviceStateMetadata."""
        return_value = metadata_result.get(
            "androidAppfunctionsReturnValue", [{}]
        )[0]
        itemizations = return_value.get("itemizationTypes", [])

        bt_itemization = None
        for item in itemizations:
            if item.get("key") == ["bluetooth_device"]:
                bt_itemization = item
                break

        if not bt_itemization:
            return None

        paired_devices = bt_itemization.get("values", [])
        for device in paired_devices:
            if device.get("value") == [device_name]:
                return device.get("key")[0]
        return None

    def get_connection_state(self, mac: str) -> str:
        """Queries connection state setting value for a given MAC address."""
        params = json.dumps({
            "key": "bluetooth_device_connection_state",
            "itemizationKeys": [mac],
        })
        result = self.execute_app_function(
            "com.android.car.settings.appfunctions.devicestate."
            "DeviceStateAppFunctions#getSettingValue",
            params,
        )
        ret_val = result.get("androidAppfunctionsReturnValue", [{}])[0]
        asserts.assert_equal(
            ret_val.get("key"), ["bluetooth_device_connection_state"]
        )
        state = ret_val.get("jsonValue")[0]
        logger.info("Connection state for %s is: %s", mac, state)
        return state

    def wait_for_connection_state(
        self, mac: str, expected_state: str, timeout_seconds: int = 15
    ):
        """Polls until Bluetooth connection state matches expected_state."""
        logger.info(
            "Waiting for connection state to become %s (timeout %ds)...",
            expected_state,
            timeout_seconds,
        )
        for _ in range(timeout_seconds):
            state = self.get_connection_state(mac)
            if state == expected_state:
                logger.info("Connection state became %s", expected_state)
                return
            time.sleep(1)
        asserts.fail(f"Timed out waiting for connection state {expected_state}")

    def set_connection_state(self, mac: str, state: bool):
        """Sets Bluetooth connection state for a given MAC address."""
        state_str = "true" if state else "false"
        params = json.dumps({
            "key": "bluetooth_device_connection_state",
            "value": state_str,
            "itemizationKeys": [mac],
        })
        result = self.execute_app_function(
            "com.android.car.settings.appfunctions.devicestate."
            "DeviceStateAppFunctions#setToValue",
            params,
        )
        logger.info("Set connection state to %s result: %s", state_str, result)

    def get_profile_internet_access(self, mac: str) -> str:
        """Queries internet access profile setting value for a MAC address."""
        params = json.dumps({
            "key": "bluetooth_profile_internet_access",
            "itemizationKeys": [mac],
        })
        result = self.execute_app_function(
            "com.android.car.settings.appfunctions.devicestate."
            "DeviceStateAppFunctions#getSettingValue",
            params,
        )
        ret_val = result.get("androidAppfunctionsReturnValue", [{}])[0]
        asserts.assert_equal(
            ret_val.get("key"), ["bluetooth_profile_internet_access"]
        )
        return ret_val.get("jsonValue")[0]

    def set_profile_internet_access(self, mac: str, state: bool):
        """Sets internet access profile setting value for a MAC address."""
        state_str = "true" if state else "false"
        params = json.dumps({
            "key": "bluetooth_profile_internet_access",
            "value": state_str,
            "itemizationKeys": [mac],
        })
        result = self.execute_app_function(
            "com.android.car.settings.appfunctions.devicestate."
            "DeviceStateAppFunctions#setToValue",
            params,
        )
        logger.info(
            "Set profile internet access to %s result: %s",
            state_str,
            result,
        )

    def wait_for_profile_internet_access(
        self, mac: str, expected_state: str, timeout_seconds: int = 15
    ):
        """Polls until internet access profile state matches expected_state."""
        logger.info(
            "Waiting for profile internet access state to become %s (timeout"
            " %ds)...",
            expected_state,
            timeout_seconds,
        )
        for _ in range(timeout_seconds):
            state = self.get_profile_internet_access(mac)
            if state == expected_state:
                logger.info(
                    "Profile internet access state became %s", expected_state
                )
                return
            time.sleep(1)
        asserts.fail(
            "Timed out waiting for profile internet access state"
            f" {expected_state}"
        )
