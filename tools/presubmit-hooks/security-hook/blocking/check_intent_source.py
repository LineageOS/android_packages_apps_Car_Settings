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


def check_get_launched_from_package(commit):
    """Checks modified lines in a commit for unsafe getCallingPackage().

    Method getCallingPackage() is prone to misuse. Are you sure you aren't
    trying to call getLaunchedFromPackage()?

    Args:
        commit: The commit SHA to check.

    Returns:
        A list of strings containing the errors found.
    """
    errors = []
    error_msg = (
        "Method getCallingPackage() is prone to misuse. Are you sure you "
        "aren't trying to call getLaunchedFromPackage()?"
    )
    modified_files = pyhook_utils.get_git_modified_files(commit)

    for file_path in modified_files:
        # Check .java and .kt files for getCallingPackage()
        if file_path.endswith((".java", ".kt")) and os.path.exists(file_path):
            modified_lines = pyhook_utils.get_git_modified_lines(
                file_path, commit
            )
            for line_num in modified_lines:
                if pyhook_utils.check_string_inclusion(
                    file_path, line_num, "getCallingPackage()"
                ):
                    errors.append(f"{file_path}:{line_num}: {error_msg}")

        # Check .kt files for callingPackage
        if file_path.endswith(".kt") and os.path.exists(file_path):
            modified_lines = pyhook_utils.get_git_modified_lines(
                file_path, commit
            )
            for line_num in modified_lines:
                if pyhook_utils.check_string_inclusion(
                    file_path, line_num, "callingPackage"
                ):
                    errors.append(f"{file_path}:{line_num}: {error_msg}")
    return errors


if __name__ == "__main__":
    parser = argparse.ArgumentParser(
        description="Check for unsafe getCallingPackage usage on "
        "modified lines."
    )
    parser.add_argument(
        "--commit", required=True, help="The commit SHA to check."
    )
    args = parser.parse_args()

    violation_errors = check_get_launched_from_package(args.commit)
    if violation_errors:
        print("Flagged items found on modified lines:\n")
        for error in violation_errors:
            print(error)
        print(
            "\nIMPORTANT NOTE: If these are actual intended usage, you can "
            "upload using: repo upload . --no-verify"
        )
        sys.exit(pyhook_utils.EXIT_CODE_BLOCKING)
    else:
        sys.exit(pyhook_utils.EXIT_CODE_SUCCESS)
