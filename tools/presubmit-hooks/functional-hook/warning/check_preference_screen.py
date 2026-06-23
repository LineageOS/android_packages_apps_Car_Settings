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


def check_preference_screen_exports(commit):
    """Checks modified PreferenceScreen subclasses for Fragment or Intent.

    PreferenceScreen subclasses should override getFragmentClass() and
    getIntentUri() to return non-null values.

    Args:
        commit: The commit SHA to check.

    Returns:
        A list of strings containing the warnings found.
    """
    warnings = []
    warning_msg = (
        "PreferenceScreen subclass does not provide a Fragment class or "
        "Intent URI. Returning null indicates that it is not meant to "
        "be opened."
    )
    modified_files = pyhook_utils.get_git_modified_files(commit)

    for file_path in modified_files:
        if file_path.endswith((".java", ".kt")) and os.path.exists(file_path):
            try:
                with open(file_path, "r", encoding="utf-8") as f:
                    content = f.read()
                    content = pyhook_utils.strip_comments(content)

                if pyhook_utils.is_subclass_of(content, "PreferenceScreen"):
                    has_fragment_null = pyhook_utils.is_returning_null(
                        content, "getFragmentClass"
                    )
                    has_intent_null = pyhook_utils.is_returning_null(
                        content, "getIntentUri"
                    )

                    if has_fragment_null or has_intent_null:
                        warnings.append(f"{file_path}: {warning_msg}")
            except Exception as e:  # pylint: disable=broad-exception-caught
                print(f"Error checking file {file_path}: {e}", file=sys.stderr)
    return warnings


if __name__ == "__main__":
    parser = argparse.ArgumentParser(
        description="Check that PreferenceScreen are extended properly."
    )
    parser.add_argument(
        "--commit", required=True, help="The commit SHA to check."
    )
    args = parser.parse_args()

    violation_warnings = check_preference_screen_exports(args.commit)
    if violation_warnings:
        print("Warnings found on modified PreferenceScreen classes:\n")
        for warning in violation_warnings:
            print(warning)
        sys.exit(pyhook_utils.EXIT_CODE_WARNING)
    else:
        sys.exit(pyhook_utils.EXIT_CODE_SUCCESS)
