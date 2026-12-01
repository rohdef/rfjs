#!/usr/bin/env python3
"""Print the version for HEAD. Run from the Git repository being versioned.

Usage: python3 /path/to/scripts/semver.py
The closest reachable stable SemVer tag wins; ties use the highest version.
Untagged builds use <next-version>-<commit-count>.g<12-or-more-char-hash>.
With no tag, the base version is 1.0.0 and the count includes all commits.
"""

import re
import subprocess
import sys


TAG = re.compile(r"v?(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\Z")
HEADER = re.compile(r"^([a-zA-Z][a-zA-Z0-9-]*)(?:\([^\r\n)]*\))?(!)?: ")
BREAKING = re.compile(r"^BREAKING[ -]CHANGE: ", re.MULTILINE)


def git(*args):
    return subprocess.check_output(["git", *args], text=True, stderr=subprocess.PIPE).strip()


def calculate():
    head = git("rev-parse", "--verify", "HEAD^{commit}")
    tags = []
    for tag in git("tag", "--merged", head).splitlines():
        match = TAG.fullmatch(tag)
        if match:
            version = tuple(map(int, match.groups()))
            ref = f"refs/tags/{tag}"
            count = int(git("rev-list", "--count", f"{ref}..{head}"))
            tags.append((count, version, ref))

    if tags:
        count, version, tag = min(tags, key=lambda item: (item[0], tuple(-n for n in item[1]), item[2]))
        if count == 0:
            return ".".join(map(str, version))
        messages = git("log", "--format=%B%x00", f"{tag}..{head}").split("\0")
        bump = 0
        for message in messages:
            message = message.strip()
            header = HEADER.match(message)
            if (header and header.group(2)) or BREAKING.search(message):
                bump = 2
                break
            if header and header.group(1).lower() == "feat":
                bump = 1
        major, minor, patch = version
        if bump == 2:
            version = (major + 1, 0, 0)
        elif bump == 1:
            version = (major, minor + 1, 0)
        else:
            version = (major, minor, patch + 1)
    else:
        version = (1, 0, 0)
        count = int(git("rev-list", "--count", head))

    short_hash = git("rev-parse", "--short=12", head)
    return f"{'.'.join(map(str, version))}-{count}.g{short_hash}"


if __name__ == "__main__":
    try:
        print(calculate())
    except (subprocess.CalledProcessError, OSError) as error:
        detail = error.stderr.strip() if isinstance(error, subprocess.CalledProcessError) and error.stderr else str(error)
        print(f"semver: {detail}", file=sys.stderr)
        sys.exit(1)