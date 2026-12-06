import os
import re
import subprocess
import sys
from typing import List, Set

EXIT_CODE_SUCCESS = 0
EXIT_CODE_BLOCKING = 1
EXIT_CODE_WARNING = 77


def get_git_modified_files(commit: str) -> List[str]:
    """Returns a list of files modified in the given commit.

    Args:
        commit: The commit SHA to check.

    Returns:
        A list of string file paths modified in the commit.

    Examples:
        >>> get_git_modified_files("9d5f8c79")
        [
            "src/com/android/car/settings/accessibility/"
            "CaptionSettingsPreferenceController.java",
            "PREUPLOAD.cfg",
        ]
    """
    try:
        result = subprocess.run(
            ["git", "diff-tree", "--no-commit-id", "--name-only", "-r", commit],
            capture_output=True,
            text=True,
            check=True,
        )
        return result.stdout.splitlines()
    except subprocess.CalledProcessError:
        print(f"Error running git diff-tree for commit {commit}")
        return []


def get_git_modified_lines(file_path: str, commit: str) -> Set[int]:
    """Returns a set of modified line numbers in the given commit.

    Args:
        file_path: The file path to check.
        commit: The commit SHA to check.

    Returns:
        A set of integers representing the line numbers modified in the file.

    Examples:
        >>> get_git_modified_lines(
        ...     "src/com/android/car/settings/accessibility/"
        ...     "CaptionSettingsPreferenceController.java",
        ...     "9d5f8c79",
        ... )
        {15, 30}
    """
    try:
        # -U0 gives diffs with 0 lines of context
        result = subprocess.run(
            ["git", "diff", "-U0", f"{commit}^..{commit}", "--", file_path],
            capture_output=True,
            text=True,
            check=True,
        )
        diff_output = result.stdout

        modified_lines = set()

        for line in diff_output.split("\n"):
            if line.startswith("@@"):
                # Parse hunk header: @@ -old,count +new,count @@
                match = re.search(r"\+(\d+)(?:,(\d+))?", line)
                if match:
                    start_line = int(match.group(1))
                    # If count is omitted in diff, it means 1 line changed
                    count = int(match.group(2)) if match.group(2) else 1

                    for i in range(start_line, start_line + count):
                        modified_lines.add(i)

        return modified_lines
    except subprocess.CalledProcessError:
        print(f"Error running git diff for file {file_path} in commit {commit}")
        return set()


def check_string_inclusion(
    file_path: str, line_num: int, search_string: str
) -> bool:
    """Checks if a specific line in a file contains a given search string.

    Args:
        file_path: The file path to check.
        line_num: The 1-based line number to check.
        search_string: The string to search for.

    Returns:
        True if the search_string is in that line, False otherwise.

    Examples:
        >>> check_string_inclusion(
        ...     "src/com/android/car/settings/accessibility/"
        ...     "CaptionSettingsPreferenceController.java",
        ...     33,
        ...     "FLAG_ACTIVITY_FORWARD_RESULT",
        ... )
        True
    """
    try:
        with open(file_path, "r", encoding="utf-8") as f:
            lines = f.readlines()
            if 1 <= line_num <= len(lines):
                return search_string in lines[line_num - 1]
    except OSError:
        pass
    return False


def run_checks_in_directory(
    dir_path: str, commit: str, is_blocking: bool
) -> int:
    """Discovers and runs check scripts in a directory.

    Args:
        dir_path: The directory to find checks in.
        commit: The commit SHA to pass to scripts.
        is_blocking: True if failures should block (returns 1).
            False for warnings (returns 77).

    Returns:
        The exit code for the runner process (0, 1, or 77).
    """
    if not os.path.exists(dir_path):
        print(f"Directory not found: {dir_path}")
        return 1

    scripts = []
    for filename in os.listdir(dir_path):
        if filename.startswith("check_") and filename.endswith(".py"):
            scripts.append(os.path.join(dir_path, filename))
    scripts.sort()

    has_issues = False
    for script_path in scripts:
        print(f"Running: {script_path} --commit {commit}")
        # Relative to project checkout root
        root_dir = os.path.abspath(
            os.path.join(os.path.dirname(os.path.abspath(__file__)), "../..")
        )

        result = subprocess.run(
            [sys.executable, script_path, "--commit", commit],
            capture_output=True,
            text=True,
            cwd=root_dir,
            check=False,
        )
        print(result.stdout)
        if result.stderr:
            print(result.stderr, file=sys.stderr)

        if is_blocking and result.returncode != EXIT_CODE_SUCCESS:
            has_issues = True
        elif not is_blocking and result.returncode == EXIT_CODE_WARNING:
            has_issues = True

    if has_issues:
        return EXIT_CODE_BLOCKING if is_blocking else EXIT_CODE_WARNING
    return EXIT_CODE_SUCCESS


def strip_comments(content: str) -> str:
    """Strips block (/* ... */) and line (// ...) comments from code content.

    Args:
        content: The code content string.

    Returns:
        The content string with comments removed.

    Examples:
        >>> strip_comments("int x = 4; /* block comment */")
        'int x = 4; '
        >>> strip_comments("/** Javadoc */\\nclass MyClass")
        '\\nclass MyClass'
        >>> strip_comments("val y = 5 // Kotlin line comment")
        'val y = 5 '
    """
    content = re.sub(r"/\*.*?\*/", "", content, flags=re.DOTALL)
    content = re.sub(r"//.*", "", content)
    return content


def is_subclass_of(content: str, parent_class: str) -> bool:
    """Checks if content defines a class extending or subclassing parent_class.

    Args:
        content: The code content string (ideally with comments stripped).
        parent_class: The name of the parent class.

    Returns:
        True if the content subclasses the parent_class, False otherwise.

    Examples:
        >>> is_subclass_of(
        ...     "class MyScreen : PreferenceScreen", "PreferenceScreen"
        ... )
        True
        >>> is_subclass_of(
        ...     "class MyScreen extends PreferenceScreen",
        ...     "PreferenceScreen",
        ... )
        True
    """
    return (
        f"extends {parent_class}" in content
        or re.search(rf':\s*{parent_class}', content) is not None
    )


def is_returning_null(content: str, method_name: str) -> bool:
    """Checks if a method in the content is overridden to return null.

    Args:
        content: The code content string (ideally with comments stripped).
        method_name: The name of the method to check.

    Returns:
        True if the method is overridden to return null, False otherwise.

    Examples:
        >>> is_returning_null(
        ...     "fun getFragmentClass() = null", "getFragmentClass"
        ... )
        True
        >>> is_returning_null(
        ...     "Class<?> getFragmentClass() { return null; }",
        ...     "getFragmentClass",
        ... )
        True
    """
    pattern = (
        rf"{method_name}\s*\(\s*\)[^{{=]*?"
        rf"(?:=\s*null|{{\s*return\s+null\s*;?\s*}})"
    )
    return re.search(pattern, content, re.DOTALL) is not None
