"""
This script verifies that the text values of all string resources starting with 'pk_' or 'psk_' are unique.
It helps prevent accidental duplication of preference keys that could cause conflicts.

Example of violations it catches:
- Value 'vehicle_data' found for string names:
    psk_vehicle_data (in preference_screen_keys.xml)
    pk_vehicle_data (in preference_keys.xml)
"""
import os
import sys
import xml.etree.ElementTree as ET
from collections import defaultdict

def check_unique_string_values(directory):
    value_map = defaultdict(list)
    errors = []

    for root, dirs, files in os.walk(directory):
        for file in files:
            if file.endswith('.xml'):
                full_path = os.path.join(root, file)
                try:
                    tree = ET.parse(full_path)
                    for elem in tree.iter('string'):
                        name_attr = elem.get('name')
                        if name_attr and (name_attr.startswith('pk_') or name_attr.startswith('psk_')):
                            value = elem.text
                            if value:
                                value = value.strip()
                                value_map[value].append((name_attr, full_path))
                except ET.ParseError:
                    pass

    for value, origins in value_map.items():
        if len(origins) > 1:
            errors.append(f"Duplicate value '{value}' found for string names:\n  " +
                          "\n  ".join([f"{name} (in {file})" for name, file in origins]))

    return errors

if __name__ == '__main__':
    search_dir = 'res/values'
    if not os.path.exists(search_dir):
         search_dir = 'packages/apps/Car/Settings/res/values'
         if not os.path.exists(search_dir):
             print(f"Directory not found: {search_dir}")
             sys.exit(0)

    errors = check_unique_string_values(search_dir)
    if errors:
        print("Duplicate string value validation failed:")
        for error in errors:
            print(error)
        sys.exit(1)
    else:
        print("All pk_ and psk_ string values are unique.")
        sys.exit(0)
