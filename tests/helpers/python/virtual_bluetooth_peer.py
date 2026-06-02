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

import logging
# pylint: disable=import-error
from bumble.device import Device, AdvertisingData
from bumble import data_types
from bumble.hci import Address, OwnAddressType, HCI_Write_Extended_Inquiry_Response_Command
from bumble.pairing import PairingDelegate
from bumble.transport import open_transport
from bumble import hfp, rfcomm, sdp, core, l2cap
from bumble.keys import JsonKeyStore
# pylint: enable=import-error

logger = logging.getLogger(__name__)

class AutoAcceptDelegate(PairingDelegate):
    """Pairing delegate that automatically accepts all pairing requests."""

    def __init__(self):
        super().__init__(
            io_capability=PairingDelegate.NO_OUTPUT_NO_INPUT
        )

    async def accept(self):
        logger.info("Virtual BT Peer: Auto-accepting pairing request")
        return True

    async def compare_numbers(self, number, _digits):
        logger.info(
            "Virtual BT Peer: Auto-confirming numeric comparison: %s", number
        )
        return True

    async def confirm_key_press(self, _key):
        return True

    async def get_pin(self):
        logger.info("Virtual BT Peer: Providing default PIN code 0000")
        return "0000"

class VirtualBluetoothHfpPeer:
    """Manages a virtual Bluetooth device configured as an HFP Audio Gateway."""

    def __init__(
        self,
        name: str,
        address: str,
        transport_spec: str,
        *,
        pairing_delegate: PairingDelegate = None,
        keystore_path: str = None
    ):
        self.name = name
        self.address = address
        self.transport_spec = transport_spec
        self.pairing_delegate = pairing_delegate
        self.keystore_path = keystore_path
        self.device = None
        self.transport = None
        self.hci_transport = None
        self.ag_protocol = None
        self.rfcomm_server = None
        self.hfp_configuration = None

    async def start(self):
        """Starts the virtual Bluetooth device and HFP service."""
        logger.info(
            "Starting virtual Bluetooth device '%s' on %s...",
            self.name,
            self.transport_spec,
        )
        self.transport = await open_transport(self.transport_spec)
        # pylint: disable=unnecessary-dunder-call
        self.hci_transport = await self.transport.__aenter__()
        # pylint: enable=unnecessary-dunder-call

        self.device = Device.with_hci(
            self.name,
            Address(self.address) if self.address else None,
            self.hci_transport.source,
            self.hci_transport.sink
        )
        self.device.classic_enabled = True
        self.device.advertising_data = bytes(
            AdvertisingData([data_types.CompleteLocalName(self.name)])
        )

        if self.pairing_delegate:
            self.device.pairing_delegate = self.pairing_delegate

        self.device.on('connection', lambda conn: logger.info("Virtual BT Peer: Connected to %s", conn))
        self.device.on('pairing', lambda keys: logger.info("Virtual BT Peer: Paired!"))
        self.device.on('disconnection', lambda conn: logger.info("Virtual BT Peer: Disconnected from %s", conn))

        if self.keystore_path:
            self.device.keystore = JsonKeyStore(
                'CarSettings', self.keystore_path
            )

        # Configure Class of Device: Phone, Smart Phone (with
        # Audio/Telephony/Networking)
        self.device.class_of_device = 0x62020c

        # Setup HFP AG (Audio Gateway)
        self.rfcomm_server = rfcomm.Server(self.device)
        self.hfp_configuration = hfp.AgConfiguration(
            supported_ag_features=[
                hfp.AgFeature.HF_INDICATORS,
                hfp.AgFeature.IN_BAND_RING_TONE_CAPABILITY,
                hfp.AgFeature.REJECT_CALL,
                hfp.AgFeature.CODEC_NEGOTIATION,
                hfp.AgFeature.ESCO_S4_SETTINGS_SUPPORTED,
                hfp.AgFeature.ENHANCED_CALL_STATUS,
            ],
            supported_ag_indicators=[
                hfp.AgIndicatorState.call(),
                hfp.AgIndicatorState.callsetup(),
                hfp.AgIndicatorState.callheld(),
                hfp.AgIndicatorState.service(),
                hfp.AgIndicatorState.signal(),
                hfp.AgIndicatorState.roam(),
                hfp.AgIndicatorState.battchg(),
            ],
            supported_hf_indicators=[
                hfp.HfIndicator.ENHANCED_SAFETY,
                hfp.HfIndicator.BATTERY_LEVEL,
            ],
            supported_ag_call_hold_operations=[],
            supported_audio_codecs=[hfp.AudioCodec.CVSD, hfp.AudioCodec.MSBC],
        )

        def on_dlc(dlc: rfcomm.DLC):
            logger.info("Virtual BT Peer: RFCOMM DLC connected for HFP!")
            self.ag_protocol = hfp.AgProtocol(dlc, self.hfp_configuration)

        channel = self.rfcomm_server.listen(on_dlc)

        # Register a dummy BNEP server to accept connections and respond to
        # setup requests
        bnep_spec = l2cap.ClassicChannelSpec(psm=0x000F)

        def on_bnep_connection(bnep_channel: l2cap.ClassicChannel):
            logger.info("Virtual BT Peer: BNEP L2CAP channel connected!")

            def on_bnep_data(data: bytes):
                logger.info(
                    "Virtual BT Peer: Received BNEP data: %s", data.hex()
                )
                # Check if it is a Setup Connection Request
                if len(data) >= 2 and data[0] == 0x01 and data[1] == 0x01:
                    logger.info(
                        "Virtual BT Peer: Received BNEP Setup Connection "
                        "Request. Responding with Success."
                    )
                    # Send Setup Connection Response (Success)
                    response = bytes([0x01, 0x02, 0x00, 0x00])
                    bnep_channel.write(response)

            bnep_channel.sink = on_bnep_data

        self.device.create_l2cap_server(
            spec=bnep_spec, handler=on_bnep_connection
        )

        # Register HFP and PAN SDP records
        pan_record = [
            sdp.ServiceAttribute(
                sdp.SDP_SERVICE_RECORD_HANDLE_ATTRIBUTE_ID,
                sdp.DataElement.unsigned_integer_32(2),
            ),
            sdp.ServiceAttribute(
                sdp.SDP_SERVICE_CLASS_ID_LIST_ATTRIBUTE_ID,
                sdp.DataElement.sequence(
                    [
                        sdp.DataElement.uuid(core.BT_NAP_SERVICE),
                    ]
                ),
            ),
            sdp.ServiceAttribute(
                sdp.SDP_PROTOCOL_DESCRIPTOR_LIST_ATTRIBUTE_ID,
                sdp.DataElement.sequence(
                    [
                        sdp.DataElement.sequence(
                            [sdp.DataElement.uuid(core.BT_L2CAP_PROTOCOL_ID)]
                        ),
                        sdp.DataElement.sequence(
                            [
                                sdp.DataElement.uuid(core.BT_BNEP_PROTOCOL_ID),
                                # BNEP version 1.0
                                sdp.DataElement.unsigned_integer_16(0x0100),
                                sdp.DataElement.sequence(
                                    [
                                        # IPv4
                                        sdp.DataElement.unsigned_integer_16(
                                            0x0800
                                        ),
                                        # IPv6
                                        sdp.DataElement.unsigned_integer_16(
                                            0x86DD
                                        ),
                                    ]
                                )
                            ]
                        ),
                    ]
                ),
            ),
            sdp.ServiceAttribute(
                sdp.SDP_BLUETOOTH_PROFILE_DESCRIPTOR_LIST_ATTRIBUTE_ID,
                sdp.DataElement.sequence(
                    [
                        sdp.DataElement.sequence(
                            [
                                sdp.DataElement.uuid(core.BT_NAP_SERVICE),
                                sdp.DataElement.unsigned_integer_16(0x0100),
                            ]
                        )
                    ]
                ),
            ),
        ]

        self.device.sdp_service_records = {
            1: hfp.make_ag_sdp_records(1, channel, self.hfp_configuration),
            2: pan_record
        }

        await self.device.power_on()
        if self.device.public_address:
            self.address = str(self.device.public_address).split("/")[0]
            self.device.random_address = self.device.public_address

        # Send Extended Inquiry Response (EIR) for Classic BR/EDR inquiry
        eir_data = bytes(
            AdvertisingData([data_types.CompleteLocalName(self.name)])
        )
        eir_bytes = eir_data + bytes(240 - len(eir_data))
        await self.device.send_command(
            HCI_Write_Extended_Inquiry_Response_Command(
                fec_required=0, extended_inquiry_response=eir_bytes
            )
        )

        # Start advertising (LE) and make discoverable/connectable (Classic)
        await self.device.start_advertising(
            own_address_type=OwnAddressType.PUBLIC
        )
        await self.device.set_discoverable(True)
        await self.device.set_connectable(True)
        logger.info(
            "Virtual Bluetooth device started: public_address=%s, random_address=%s",
            self.device.public_address,
            self.device.random_address,
        )

    async def stop(self):
        """Stops the virtual Bluetooth device."""
        if self.transport:
            # pylint: disable=unnecessary-dunder-call
            await self.transport.__aexit__(None, None, None)
            # pylint: enable=unnecessary-dunder-call
        logger.info("Virtual Bluetooth device stopped.")
