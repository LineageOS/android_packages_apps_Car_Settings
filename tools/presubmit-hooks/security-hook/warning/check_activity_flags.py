#!/usr/bin/env python3
import argparse
import os
import sys

# Add tools/presubmit-hooks to sys.path to import pyhook_utils
base_dir = os.path.dirname(os.path.abspath(__file__))
helper_dir = os.path.abspath(os.path.join(base_dir, "../.."))
sys.path.append(helper_dir)

try:
    import pyhook_utils
except ImportError:
    print(f"Error: Could not import pyhook_utils from {helper_dir}")
    sys.exit(1)


def check_flag_activity_forward_result(commit):
    """Checks modified lines for unsafe FLAG_ACTIVITY_FORWARD_RESULT.

    Avoid FLAG_ACTIVITY_FORWARD_RESULT unless necessary. You should use other
    methods of IPC if possible.

    Args:
        commit: The commit SHA to check.

    Returns:
        A list of strings containing the errors found.
    """
    errors = []
    error_msg = (
        "Avoid FLAG_ACTIVITY_FORWARD_RESULT unless necessary. You should "
        "use other methods of IPC if possible."
    )
    modified_files = pyhook_utils.get_git_modified_files(commit)

    for file_path in modified_files:
        if file_path.endswith((".java", ".kt")) and os.path.exists(file_path):
            modified_lines = pyhook_utils.get_git_modified_lines(
                file_path, commit
            )
            for line_num in modified_lines:
                if pyhook_utils.check_string_inclusion(
                    file_path, line_num, "FLAG_ACTIVITY_FORWARD_RESULT"
                ):
                    errors.append(f"{file_path}:{line_num}: {error_msg}")
    return errors


if __name__ == "__main__":
    parser = argparse.ArgumentParser(
        description="Check for unsafe FLAG_ACTIVITY_FORWARD_RESULT usage on "
        "modified lines."
    )
    parser.add_argument(
        "--commit", required=True, help="The commit SHA to check."
    )
    args = parser.parse_args()

    violation_errors = check_flag_activity_forward_result(args.commit)
    if violation_errors:
        print("Warnings found on modified lines:\n")
        for error in violation_errors:
            print(error)
        print("\nDouble check the context before uploading.")
        sys.exit(pyhook_utils.EXIT_CODE_WARNING)
    else:
        sys.exit(pyhook_utils.EXIT_CODE_SUCCESS)
