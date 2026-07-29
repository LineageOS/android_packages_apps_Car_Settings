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

import asyncio
import logging
import os
import re
import socket
import sys
import threading
import time
import warnings
import xml.etree.ElementTree as ET

from mobly import asserts
from mobly import base_test
from mobly import test_runner
from mobly.controllers import android_device

# pylint: disable=import-error
from bluetooth_app_function_helper import BluetoothAppFunctionHelper
from virtual_bluetooth_peer import VirtualBluetoothHfpPeer, AutoAcceptDelegate
# pylint: enable=import-error

warnings.filterwarnings("ignore", category=DeprecationWarning)
logger = logging.getLogger(__name__)

def _is_port_listening(host: str, port: int) -> bool:
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
        s.settimeout(0.5)
        try:
            s.connect((host, port))
            return True
        except OSError:
            return False

def _decode_shell_output(output: str | bytes) -> str:
    if isinstance(output, bytes):
        return output.decode("utf-8")
    return str(output)

class CarSettingsBluetoothTest(base_test.BaseTestClass):

    def setup_class(self):
        warnings.filterwarnings("ignore", category=DeprecationWarning)
        self.ads = self.register_controller(android_device)
        self.ad = self.ads[0]
        self.serial = self.ad.serial
        logger.info("Using device serial: %s", self.serial)

        self.current_user = _decode_shell_output(
            self.ad.adb.shell("am get-current-user")
        ).strip()
        self.helper = BluetoothAppFunctionHelper(self.ad, self.current_user)

        # Reset Bluetooth and clear stale bonded devices
        self.ad.adb.shell("cmd bluetooth_manager factoryReset")
        time.sleep(2)
        self.ad.adb.shell("cmd bluetooth_manager enable")
        time.sleep(5)

        self.peer_name = "CarSettings Test Peer"
        self.peer_address = None

        netsim_port = 7300
        instance_num = 1
        is_standard_cuttlefish = False
        _, has_colon, port_str = self.serial.rpartition(":")
        if has_colon and port_str.isdigit():
            adb_port = int(port_str)
            if 6520 <= adb_port < 6536:
                instance_num = adb_port - 6520 + 1
                netsim_port = 7300 + (instance_num - 1)
                is_standard_cuttlefish = True

        force_vsock = (
            os.environ.get("FORCE_VSOCK", "false").lower() == "true"
            or not is_standard_cuttlefish
        )
        self.local_port = None
        if not force_vsock and _is_port_listening('127.0.0.1', netsim_port):
            logger.info(
                "netsimd is listening on local port %d, connecting directly.",
                netsim_port,
            )
            transport_spec = f"tcp-client:127.0.0.1:{netsim_port}"
        else:
            logger.info("Using standard vsock forwarding...")
            self.local_port = 16211 + (instance_num - 1)
            self.ad.adb.forward([f"tcp:{self.local_port}", f"vsock:2:{netsim_port}"])
            transport_spec = f"tcp-client:127.0.0.1:{self.local_port}"

        logger.info("Connecting Bumble virtual peer via %s...", transport_spec)
        self.virtual_peer = VirtualBluetoothHfpPeer(
            name=self.peer_name,
            address=self.peer_address,
            transport_spec=transport_spec,
            pairing_delegate=AutoAcceptDelegate()
        )

        import threading
        self.loop = asyncio.new_event_loop()
        asyncio.set_event_loop(self.loop)
        self.loop_thread = threading.Thread(target=self.loop.run_forever, daemon=True)
        self.loop_thread.start()

        future = asyncio.run_coroutine_threadsafe(
            asyncio.wait_for(self.virtual_peer.start(), timeout=15.0),
            self.loop,
        )
        future.result()
        self.peer_address = self.virtual_peer.address
        logger.info("Bumble virtual peer connected successfully with address %s!", self.peer_address)

    def teardown_class(self):
        if hasattr(self, 'virtual_peer') and self.virtual_peer:
            try:
                if hasattr(self, 'loop') and self.loop and self.loop.is_running():
                    future = asyncio.run_coroutine_threadsafe(
                        self.virtual_peer.stop(), self.loop
                    )
                    future.result(timeout=5.0)
                    self.loop.call_soon_threadsafe(self.loop.stop)
            except Exception as e:
                logger.warning("Failed to stop virtual peer: %s", e)
        if hasattr(self, 'local_port') and self.local_port is not None:
            try:
                logger.info("Removing ADB forward: tcp:%d", self.local_port)
                self.ad.adb.forward(["--remove", f"tcp:{self.local_port}"])
            except Exception as e:
                logger.warning("Failed to remove ADB forward: %s", e)

    def _dump_ui(self) -> str:
        self.ad.adb.shell("uiautomator dump /sdcard/window_dump.xml")
        return _decode_shell_output(self.ad.adb.shell("cat /sdcard/window_dump.xml"))

    def _find_and_click_ui(
        self,
        text_pattern: str | None = None,
        resource_id: str | None = None,
        timeout_seconds: int = 15,
    ) -> bool:
        start_time = time.time()
        while time.time() - start_time < timeout_seconds:
            xml_str = self._dump_ui()
            try:
                root = ET.fromstring(xml_str)
                for node in root.iter("node"):
                    text = node.attrib.get("text", "")
                    res_id = node.attrib.get("resource-id", "")

                    match_text = (
                        (re.search(text_pattern, text, re.IGNORECASE) is not None)
                        if text_pattern
                        else True
                    )
                    match_id = (res_id == resource_id) if resource_id else True

                    if match_text and match_id:
                        bounds = node.attrib.get("bounds", "")
                        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds)
                        if m:
                            x = (int(m.group(1)) + int(m.group(3))) // 2
                            y = (int(m.group(2)) + int(m.group(4))) // 2
                            logger.info(
                                "Found UI element text='%s', id='%s' at (%d, %d). Tapping...",
                                text,
                                res_id,
                                x,
                                y,
                            )
                            self.ad.adb.shell(f"input tap {x} {y}")
                            return True
            except Exception as e:
                logger.warning("Failed to parse UI XML: %s", e)
            time.sleep(1)
        return False

    def _pair_flow(self):
        # Check if already paired
        result = self.helper.execute_app_function(
            "com.android.car.settings.appfunctions.devicestate."
            "DeviceStateAppFunctions#getDeviceStateMetadata",
            "{}",
        )
        if self.helper.extract_mac(result, self.peer_name):
            logger.info("Virtual device '%s' is already paired.", self.peer_name)
            return

        logger.info("Dismissing any active overlays and launching Bluetooth Settings...")
        self.ad.adb.shell("am force-stop com.google.android.apps.maps")
        self.ad.adb.shell("input keyevent KEYCODE_HOME")
        time.sleep(1)

        # Ensure permissions
        self.ad.adb.shell(
            f"pm grant --user {self.current_user} com.android.car.settings"
            " android.permission.ACCESS_FINE_LOCATION"
        )
        self.ad.adb.shell(
            f"pm grant --user {self.current_user} com.android.car.settings"
            " android.permission.BLUETOOTH_CONNECT"
        )

        self.ad.adb.shell(
            f"am start -W --user {self.current_user} -a android.settings.BLUETOOTH_SETTINGS"
        )
        time.sleep(1)

        # Click "Pair new device" if present on main Bluetooth settings page
        if self._find_and_click_ui(text_pattern="^Pair new device$", timeout_seconds=5):
            logger.info("Clicked 'Pair new device' button.")
        else:
            # Fallback to direct page launch
            self.ad.adb.shell(
                f"am start --user {self.current_user} -a"
                " com.android.car.settings.action.LAUNCH_SETTINGS_PAGES --es"
                " screen_key bluetooth_pairing_selection_screen"
            )

        logger.info(
            "Waiting for virtual peer '%s' in available devices list...",
            self.peer_name,
        )
        found_peer = self._find_and_click_ui(
            text_pattern=f"^({re.escape(self.peer_name)}|Bumble)$",
            timeout_seconds=25,
        )
        asserts.assert_true(
            found_peer,
            f"Failed to find and click virtual peer '{self.peer_name}' in pairing UI",
        )

        logger.info("Clicked virtual peer. Waiting for pairing completion or dialog...")
        for _ in range(15):
            # Check if pairing finished directly via auto-accept
            result = self.helper.execute_app_function(
                "com.android.car.settings.appfunctions.devicestate."
                "DeviceStateAppFunctions#getDeviceStateMetadata",
                "{}",
            )
            if self.helper.extract_mac(result, self.peer_name):
                logger.info("Virtual device '%s' successfully paired!", self.peer_name)
                return

            # Otherwise, try tapping any pairing confirmation button ("Pair", "Accept", "OK", "Pair & connect")
            if self._find_and_click_ui(text_pattern="(?i)^(pair|accept|ok|pair & connect)$", timeout_seconds=1):
                logger.info("Tapped pairing confirmation button.")
            time.sleep(1)

        asserts.fail(
            f"Device '{self.peer_name}' was not found in paired list after pairing"
        )

    def test_bluetooth_connection_state_app_function(self):
        """Verifies Bluetooth device connection state AppFunctions.

        Checks that getDeviceStateMetadata reports the paired virtual device,
        verifies initial connection state, and verifies toggling connection state
        via setToValue.
        """
        self._pair_flow()

        logger.info("Verifying paired devices via getDeviceStateMetadata...")
        result = self.helper.execute_app_function(
            "com.android.car.settings.appfunctions.devicestate."
            "DeviceStateAppFunctions#getDeviceStateMetadata",
            "{}",
        )
        our_device_mac = self.helper.extract_mac(result, self.peer_name)
        asserts.assert_is_not_none(
            our_device_mac,
            f"Virtual device '{self.peer_name}' not found in paired list",
        )

        logger.info("Connecting device after pairing...")
        self.helper.set_connection_state(our_device_mac, True)
        self.helper.wait_for_connection_state(our_device_mac, "true")

        logger.info("Disconnecting device...")
        self.helper.set_connection_state(our_device_mac, False)
        self.helper.wait_for_connection_state(our_device_mac, "false")

        logger.info("Connecting device...")
        self.helper.set_connection_state(our_device_mac, True)
        self.helper.wait_for_connection_state(our_device_mac, "true")

    def test_bluetooth_profile_internet_access_app_function(self):
        """Verifies Bluetooth internet access profile AppFunctions.

        Checks reading, enabling, disabling, and link reconnection behavior
        for the PAN/internet access profile on a connected device.
        """
        self._pair_flow()

        logger.info("Verifying paired devices via getDeviceStateMetadata...")
        result = self.helper.execute_app_function(
            "com.android.car.settings.appfunctions.devicestate."
            "DeviceStateAppFunctions#getDeviceStateMetadata",
            "{}",
        )
        our_device_mac = self.helper.extract_mac(result, self.peer_name)
        asserts.assert_is_not_none(
            our_device_mac,
            f"Virtual device '{self.peer_name}' not found in paired list",
        )

        logger.info("Connecting device after pairing...")
        self.helper.set_connection_state(our_device_mac, True)

        state = self.helper.get_profile_internet_access(our_device_mac)
        logger.info("Initial profile internet access state: %s", state)

        if state == "true":
            logger.info("Profile is initially enabled. Disabling it first...")
            self.helper.set_profile_internet_access(our_device_mac, False)
            self.helper.wait_for_profile_internet_access(our_device_mac, "false")

        logger.info("Enabling profile internet access...")
        self.helper.set_profile_internet_access(our_device_mac, True)
        self.helper.wait_for_profile_internet_access(our_device_mac, "true")
        state = self.helper.get_profile_internet_access(our_device_mac)
        asserts.assert_equal(state, "true")

        logger.info("Disabling profile internet access...")
        self.helper.set_profile_internet_access(our_device_mac, False)
        self.helper.wait_for_profile_internet_access(our_device_mac, "false")
        state = self.helper.get_profile_internet_access(our_device_mac)
        asserts.assert_equal(state, "false")

        logger.info("Disconnecting Bluetooth link...")
        self.helper.set_connection_state(our_device_mac, False)
        self.helper.wait_for_connection_state(our_device_mac, "false")

        logger.info("Reconnecting Bluetooth link...")
        self.helper.set_connection_state(our_device_mac, True)
        self.helper.wait_for_connection_state(our_device_mac, "true")

        state = self.helper.get_profile_internet_access(our_device_mac)
        logger.info(
            "Profile internet access state after link reconnection: %s", state
        )

if __name__ == '__main__':
    test_runner.main()
