#!/usr/bin/env python3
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

    enforced_scripts = []
    for filename in os.listdir(keys_dir):
        if filename.startswith('enforce_') and filename.endswith('.py'):
            enforced_scripts.append(os.path.join(keys_dir, filename))
    enforced_scripts.sort()

    failed = False
    for script in enforced_scripts:
        if os.path.exists(script):
            returncode = run_script(script)
            if returncode != 0:
                failed = True
        else:
            print(f"Script not found: {script}")
            failed = True

    if failed:
        print("One or more enforced checks failed.")
        sys.exit(1)
    else:
        print("All enforced checks passed.")
        sys.exit(0)
