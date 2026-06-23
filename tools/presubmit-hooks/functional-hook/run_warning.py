#!/usr/bin/env python3
import argparse
import os
import sys

# Add tools/presubmit-hooks to sys.path to import pyhook_utils
base_dir = os.path.dirname(os.path.abspath(__file__))
helper_dir = os.path.abspath(os.path.join(base_dir, ".."))
sys.path.append(helper_dir)

try:
    import pyhook_utils
except ImportError:
    print(f"Error: Could not import pyhook_utils from {helper_dir}")
    sys.exit(1)

if __name__ == "__main__":
    parser = argparse.ArgumentParser(
        description="Run warning checks on a specific commit."
    )
    parser.add_argument(
        "--commit", required=True, help="The commit SHA to check."
    )
    args = parser.parse_args()

    warning_dir = os.path.join(base_dir, "warning")
    exit_code = pyhook_utils.run_checks_in_directory(
        warning_dir, args.commit, is_blocking=False
    )

    if exit_code == pyhook_utils.EXIT_CODE_WARNING:
        print("Warning checks found issues.")
    else:
        print("Warning checks completed.")
    sys.exit(exit_code)
