#!/usr/bin/env python3
#
# Copyright (c) 2026 Jentastic contributors
#
# This program is free software: you can redistribute it and/or modify
# it under the terms of the GNU General Public License as published by
# the Free Software Foundation, either version 3 of the License, or
# (at your option) any later version.
#
# This program is distributed in the hope that it will be useful,
# but WITHOUT ANY WARRANTY; without even the implied warranty of
# MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
# GNU General Public License for more details.
#
# You should have received a copy of the GNU General Public License
# along with this program.  If not, see <https://www.gnu.org/licenses/>.
#
"""Prepares and checks a release of this fork. The steps are in guide/releases.md.

  scripts/nexus-release.py prepare 2.8.526   bump config.properties and draft the notes
  scripts/nexus-release.py check             what nexus-release.yml checks before it builds
"""

import argparse
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CONFIG = "config.properties"
NOTES = "release-notes"
TODO = "<!-- TODO: describe this release for its users, then delete this line -->"
SECTIONS = (("feat", "Novedades"), ("fix", "Correcciones"), ("perf", "Rendimiento"))


def git(*args):
    return subprocess.run(["git", *args], cwd=ROOT, check=True, capture_output=True, text=True).stdout.strip()


def value(config, key):
    match = re.search(rf"^{key}=(\d[\d.]*)$", config, re.MULTILINE)
    if not match:
        sys.exit(f"{key} is missing from {CONFIG}")
    return match.group(1)


def order(version):
    return tuple(int(part) for part in version.split("."))


def version_arg(text):
    if not re.fullmatch(r"\d+\.\d+\.\d+", text):
        raise argparse.ArgumentTypeError(f"'{text}' is not X.Y.Z")
    return text


def last_tag():
    tags = git("tag", "--list", "nexus-v*", "--sort=-v:refname").splitlines()
    return tags[0] if tags else None


def draft(version):
    """The notes, with the commits since the last release (or, before the first, the last version bump)."""
    start = last_tag() or git("log", "-1", "--format=%H", "-G^VERSION_NAME_BASE=", "--", CONFIG)
    subjects = git("log", "--no-merges", "--format=%s", f"{start}..HEAD").splitlines()
    lines = [f"# MeshtaCore {version}", "", TODO]
    for kind, title in SECTIONS:
        matches = (re.match(rf"{kind}(?:\([^)]*\))?!?: (.+)", subject) for subject in subjects)
        items = [f"- {match.group(1)}" for match in matches if match]
        if items:
            lines += ["", f"## {title}", "", *items]
    return "\n".join(lines) + "\n"


def prepare(version):
    path = ROOT / CONFIG
    config = path.read_text(encoding="utf-8")
    current = value(config, "VERSION_NAME_BASE")
    if order(version) <= order(current):
        sys.exit(f"{version} is not newer than {current}")
    notes = ROOT / NOTES / f"{version}.md"
    if notes.exists():
        sys.exit(f"{notes.relative_to(ROOT)} already exists")
    code = int(value(config, "JENTASTIC_VERSION_CODE")) + 1
    text = draft(version)
    config = re.sub(r"(?m)^VERSION_NAME_BASE=.*$", f"VERSION_NAME_BASE={version}", config)
    config = re.sub(r"(?m)^JENTASTIC_VERSION_CODE=.*$", f"JENTASTIC_VERSION_CODE={code}", config)
    notes.parent.mkdir(exist_ok=True)
    notes.write_text(text, encoding="utf-8")
    path.write_text(config, encoding="utf-8")
    print(f"{current} -> {version}, versionCode {code}. Now write {notes.relative_to(ROOT)}")


def check(version, code):
    config = (ROOT / CONFIG).read_text(encoding="utf-8")
    version = version or value(config, "VERSION_NAME_BASE")
    code = int(code or value(config, "JENTASTIC_VERSION_CODE"))
    problems = []
    notes = ROOT / NOTES / f"{version}.md"
    if not notes.is_file():
        problems.append(f"{NOTES}/{version}.md is missing: run scripts/nexus-release.py prepare {version}")
    elif TODO in notes.read_text(encoding="utf-8"):
        problems.append(f"{NOTES}/{version}.md still has its TODO line")
    tag = last_tag()
    if tag:
        # Android refuses an update whose code is not higher, and the app only offers a higher version.
        released = git("show", f"{tag}:{CONFIG}")
        if code <= int(value(released, "JENTASTIC_VERSION_CODE")):
            problems.append(f"versionCode {code} is not higher than the one in {tag}")
        if order(version) <= order(tag.removeprefix("nexus-v")):
            problems.append(f"{version} is not newer than {tag}")
    if problems:
        sys.exit("\n".join(problems))
    print(f"{version} ({code}) is ready to release")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("prepare").add_argument("version", type=version_arg)
    checking = commands.add_parser("check")
    checking.add_argument("version", nargs="?")
    checking.add_argument("--code", help="versionCode, when it does not come from config.properties")
    args = parser.parse_args()
    if args.command == "prepare":
        prepare(args.version)
    else:
        check(args.version, args.code)


if __name__ == "__main__":
    main()
