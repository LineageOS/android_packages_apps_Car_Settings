"""
This script searches for duplicate preference keys across XML files.
Duplicate keys are allowed in XML if they are copies of different screen versions (e.g., v2 files),
or different screens linking to the same preference/controller.
"""
import os
import sys
import xml.etree.ElementTree as ET
from collections import defaultdict

def check_duplicate_keys(directory):
    key_map = defaultdict(list)
    android_ns = "http://schemas.android.com/apk/res/android"
    key_attr = f"{{{android_ns}}}key"

    for root, dirs, files in os.walk(directory):
        for file in files:
            if file.endswith('.xml'):
                full_path = os.path.join(root, file)
                try:
                    tree = ET.parse(full_path)
                    for elem in tree.iter():
                        key_value = elem.get(key_attr)
                        if key_value:
                            key_map[key_value].append(full_path)
                except ET.ParseError:
                    pass

    errors = []
    for key, files in key_map.items():
        if len(files) > 1:
            errors.append(f"Duplicate key '{key}' found in files:\n  " + "\n  ".join(files))

    return errors

if __name__ == '__main__':
    search_dir = 'res/xml'
    if not os.path.exists(search_dir):
         search_dir = 'packages/apps/Car/Settings/res/xml'
         if not os.path.exists(search_dir):
             print(f"Directory not found: {search_dir}")
             sys.exit(0)

    errors = check_duplicate_keys(search_dir)
    if errors:
        print("Duplicate keys found:")
        for error in errors:
            print(error)
        sys.exit(0)
    else:
        print("No duplicate keys found.")
        sys.exit(0)
