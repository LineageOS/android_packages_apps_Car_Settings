import os
import sys
import xml.etree.ElementTree as ET

def check_key_value_prefixes(directory):
    errors = []

    for root, dirs, files in os.walk(directory):
        for file in files:
            if file.endswith('.xml'):
                full_path = os.path.join(root, file)
                try:
                    tree = ET.parse(full_path)
                    for elem in tree.iter('string'):
                        name_attr = elem.get('name')
                        value = elem.text
                        if name_attr and value:
                            value = value.strip()
                            if name_attr.startswith('pk_'):
                                expected_value = name_attr[3:] # Remove 'pk_'
                                if value != expected_value:
                                    errors.append(f"{full_path}: string name '{name_attr}' expected value '{expected_value}' but got '{value}'")
                            elif name_attr.startswith('psk_'):
                                expected_value = name_attr[4:] # Remove 'psk_'
                                if value != expected_value:
                                    errors.append(f"{full_path}: string name '{name_attr}' expected value '{expected_value}' but got '{value}'")
                except ET.ParseError:
                    pass
    return errors

if __name__ == '__main__':
    search_dir = 'res/values'
    if not os.path.exists(search_dir):
         search_dir = 'packages/apps/Car/Settings/res/values'
         if not os.path.exists(search_dir):
             print(f"Directory not found: {search_dir}")
             sys.exit(0)

    errors = check_key_value_prefixes(search_dir)
    if errors:
        print("Key value prefix validation failed:")
        for error in errors:
            print(error)
        sys.exit(1)
    else:
        print("All pk_ and psk_ strings have matching value prefixes.")
        sys.exit(0)
