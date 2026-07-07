# pylint: disable=line-too-long,too-many-nested-blocks,unused-variable,redefined-outer-name
"""Script to enforce that all defined preference keys are used."""
import os
import sys
import xml.etree.ElementTree as ET

# Keys that are temporarily exempt since they are still used in code, or are used for settings
# search indexing. They should eventually all be removed later.
EXEMPT_KEYS = {
    "pk_data_usage_radio_gb",
    "pk_data_usage_radio_mb",
    "pk_storage_music_audio_files",
    "pk_data_usage_settings_entry",
    "pk_bluetooth_profile_phone_calls",
    "pk_bluetooth_profile_media_audio",
    "pk_bluetooth_profile_internet_access",
    "pk_profile_add",
    "pk_profile_rename",
    "pk_profile_selection",
    "psk_profile_management"
}

def get_defined_keys(directory):
    """Scans the directory for XML files and extracts all defined preference keys."""
    defined_keys = set()
    for root, dirs, files in os.walk(directory):
        for file in files:
            if file.endswith('.xml'):
                full_path = os.path.join(root, file)
                try:
                    tree = ET.parse(full_path)
                    for elem in tree.iter('string'):
                        name_attr = elem.get('name')
                        if name_attr and (name_attr.startswith('pk_') or name_attr.startswith('psk_')):
                            defined_keys.add(name_attr)
                except ET.ParseError:
                    pass
    return defined_keys

def get_used_keys(directory):
    """Scans the directory for XML files and extracts all used preference keys."""
    used_keys = set()
    for root, dirs, files in os.walk(directory):
        for file in files:
            if file.endswith('.xml'):
                full_path = os.path.join(root, file)
                try:
                    tree = ET.parse(full_path)
                    for elem in tree.iter():
                        for attr_name, attr_value in elem.attrib.items():
                            if attr_value and (attr_value.startswith('@string/pk_') or attr_value.startswith('@string/psk_')):
                                # Extract the key name after '@string/'
                                key_name = attr_value.split('/')[-1]
                                used_keys.add(key_name)
                except ET.ParseError:
                    pass
    return used_keys

def check_unused_keys(values_dir, xml_dir):
    """Compares defined keys with used keys and returns unused ones, respecting exemptions."""
    defined = get_defined_keys(values_dir)
    used = get_used_keys(xml_dir)

    raw_unused = defined - used

    # Verify that all exempt keys are actually in the raw unused set
    invalid_exempts = EXEMPT_KEYS - raw_unused
    if invalid_exempts:
        print("Error: The following keys in EXEMPT_KEYS are not unused (they are either used in XML or not defined at all):")
        for key in sorted(invalid_exempts):
            print(f"  {key}")
        sys.exit(1)

    unused = raw_unused - EXEMPT_KEYS
    return unused

if __name__ == '__main__':
    values_dir = 'res/values'
    xml_dir = 'res/xml'

    if not os.path.exists(values_dir):
        values_dir = 'packages/apps/Car/Settings/res/values'
        xml_dir = 'packages/apps/Car/Settings/res/xml'
        if not os.path.exists(values_dir):
            print("Directories not found.")
            sys.exit(0)

    unused_keys = check_unused_keys(values_dir, xml_dir)

    if unused_keys:
        print("Found unused preference keys:")
        for key in sorted(unused_keys):
            print(f"  {key}")
        sys.exit(1)
    else:
        print("All defined pk_ and psk_ keys are used.")
        sys.exit(0)
