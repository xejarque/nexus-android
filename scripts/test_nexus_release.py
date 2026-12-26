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
"""Run with: python3 scripts/test_nexus_release.py"""

import contextlib
import importlib.util
import io
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

SCRIPTS = Path(__file__).resolve().parent
WORKFLOWS = SCRIPTS.parent / ".github" / "workflows"

sys.dont_write_bytecode = True
spec = importlib.util.spec_from_file_location("nexus_release", SCRIPTS / "nexus-release.py")
release = importlib.util.module_from_spec(spec)
spec.loader.exec_module(release)


def config(version, code):
    return f"VERSION_NAME_BASE={version}\nJENTASTIC_VERSION_CODE={code}\n"


class CheckTest(unittest.TestCase):
    """check(), against a last release tagged nexus-v1.0.0 with versionCode 100."""

    def run_main(self, code, *args):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / "config.properties").write_text(config("1.0.1", code), encoding="utf-8")
            (root / "release-notes").mkdir()
            (root / "release-notes" / "1.0.1.md").write_text("notes\n", encoding="utf-8")

            def git(*command):
                return "nexus-v1.0.0" if command[0] == "tag" else config("1.0.0", 100)

            with mock.patch.object(release, "ROOT", root), mock.patch.object(release, "git", git):
                with mock.patch.object(sys, "argv", ["nexus-release.py", "check", *args]):
                    with contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(io.StringIO()):
                        release.main()

    def test_a_higher_version_code_passes(self):
        self.run_main(101)

    def test_a_version_code_that_is_not_higher_fails(self):
        with self.assertRaises(SystemExit) as failure:
            self.run_main(100)
        self.assertIn("versionCode 100", str(failure.exception))

    def test_no_version_code_from_outside_the_tag(self):
        with self.assertRaises(SystemExit):
            self.run_main(101, "--code", "999")


class WorkflowTest(unittest.TestCase):
    def test_a_release_needs_the_tests_and_takes_no_version_code(self):
        workflow = (WORKFLOWS / "nexus-release.yml").read_text(encoding="utf-8")

        self.assertNotIn("version_code", workflow)
        self.assertIn("uses: ./.github/workflows/nexus-tests.yml", workflow)
        self.assertIn("needs: tests", workflow)


if __name__ == "__main__":
    unittest.main()
