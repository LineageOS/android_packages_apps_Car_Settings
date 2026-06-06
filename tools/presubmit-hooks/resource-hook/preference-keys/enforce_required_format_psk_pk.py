import os
import sys
import xml.etree.ElementTree as ET

# Add all other XML classes that require key: but are exempt from the pk_ rule in this list
EXEMPT_CLASSES = ["ExemptGizmo"]

def check_preference_formats(directory):
    errors = []
    android_ns = "http://schemas.android.com/apk/res/android"
    key_attr = f"{{{android_ns}}}key"

    for root, dirs, files in os.walk(directory):
        for file in files:
            if file.endswith('.xml'):
                full_path = os.path.join(root, file)
                try:
                    tree = ET.parse(full_path)
                    root_elem = tree.getroot()

                    # Check PreferenceScreen (Root)
                    if root_elem.tag == 'PreferenceScreen':
                        key_value = root_elem.get(key_attr)
                        if not key_value:
                            errors.append(f"{full_path}: Missing android:key attribute on PreferenceScreen")
                        elif not key_value.startswith('@string/psk_'):
                            errors.append(f"{full_path}: PreferenceScreen android:key value '{key_value}' does not start with '@string/psk_'")

                    # Check other preferences
                    for elem in tree.iter():
                        if elem != root_elem and elem.tag != 'PreferenceScreen' and elem.tag not in EXEMPT_CLASSES:
                            key_value = elem.get(key_attr)
                            if key_value and not key_value.startswith('@string/pk_'):
                                errors.append(f"{full_path}: Element <{elem.tag}> has android:key '{key_value}' that does not start with '@string/pk_'")
                except ET.ParseError:
                    pass
    return errors

if __name__ == '__main__':
    search_dir = 'res/xml'
    if not os.path.exists(search_dir):
         search_dir = 'packages/apps/Car/Settings/res/xml'
         if not os.path.exists(search_dir):
             print(f"Directory not found: {search_dir}")
             sys.exit(0)

    errors = check_preference_formats(search_dir)
    if errors:
        print("Preference format validation failed:")
        for error in errors:
            print(error)
        sys.exit(1)
    else:
        print("All preference formats are valid.")
        sys.exit(0)
