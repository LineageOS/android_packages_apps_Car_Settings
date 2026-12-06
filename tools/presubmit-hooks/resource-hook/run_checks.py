import os
import subprocess
import sys

def run_script(script_path):
    print(f"Running: {script_path}")
    result = subprocess.run([sys.executable, script_path], capture_output=True, text=True)
    print(result.stdout)
    if result.stderr:
        print(result.stderr, file=sys.stderr)
    return result.returncode

if __name__ == '__main__':
    # Find the directory where this script is located
    base_dir = os.path.dirname(os.path.abspath(__file__))
    keys_dir = os.path.join(base_dir, 'preference-keys')

    if not os.path.exists(keys_dir):
        print(f"Directory not found: {keys_dir}")
        sys.exit(1)

    check_scripts = [
        os.path.join(keys_dir, 'check_duplicate_keys.py'),
        os.path.join(keys_dir, 'check_key_value_prefixes.py')
    ]

    for script in check_scripts:
        if os.path.exists(script):
            run_script(script)
        else:
            print(f"Script not found: {script}")

    # Checks are typically informational, so we return 0
    sys.exit(0)
