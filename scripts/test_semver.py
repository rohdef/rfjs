from pathlib import Path
import subprocess
import tempfile
import unittest


SCRIPT = Path(__file__).with_name("semver.py")
ROOT = Path(__file__).resolve().parent.parent


class SemverTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory(dir=ROOT)
        self.addCleanup(self.tmp.cleanup)
        self.repo = Path(self.tmp.name)
        self.git("init", "-q")
        self.git("config", "user.name", "Test")
        self.git("config", "user.email", "test@example.com")
        self.commit("initial")

    def git(self, *args):
        return subprocess.check_output(["git", *args], cwd=self.repo, text=True).strip()

    def commit(self, message):
        self.git("commit", "--allow-empty", "-q", "-m", message)

    def version(self):
        return subprocess.check_output(["python3", str(SCRIPT)], cwd=self.repo, text=True).strip()

    def prerelease(self, version, count):
        self.assertEqual(self.version(), f"{version}-{count}.g{self.git('rev-parse', '--short=12', 'HEAD')}")

    def test_no_tags_and_exact_tags(self):
        self.prerelease("1.0.0", 1)
        self.commit("feat: new")
        self.prerelease("1.0.0", 2)
        self.git("tag", "v1.2.3")
        self.assertEqual(self.version(), "1.2.3")

    def test_bump_precedence_and_conventional_syntax(self):
        self.git("tag", "1.2.3")
        self.commit("docs: text")
        self.prerelease("1.2.4", 1)
        self.commit("fix(scope): repair")
        self.prerelease("1.2.4", 2)
        self.commit("feat(scope): add")
        self.prerelease("1.3.0", 3)
        self.commit("refactor(api)!: incompatible")
        self.prerelease("2.0.0", 4)

    def test_breaking_footer(self):
        self.git("tag", "v2.5.8")
        self.commit("fix: change\n\nBREAKING CHANGE: incompatible")
        self.prerelease("3.0.0", 1)

    def test_ignore_invalid_and_unreachable_tags(self):
        self.git("tag", "v1.2.3")
        self.git("tag", "v9.0.0-rc.1")
        self.git("tag", "v01.2.3")
        self.git("checkout", "-qb", "other")
        self.commit("feat: other")
        self.git("tag", "v8.0.0")
        self.git("checkout", "-q", "-")
        self.commit("fix: current")
        self.prerelease("1.2.4", 1)

    def test_closest_tag_and_same_commit_tie(self):
        self.git("tag", "v9.0.0")
        self.commit("feat: feature")
        self.git("tag", "1.3.0")
        self.git("tag", "v1.4.0")
        self.assertEqual(self.version(), "1.4.0")
        self.commit("fix: fix")
        self.prerelease("1.4.1", 1)

    def test_tag_name_matching_branch(self):
        self.git("tag", "v1.2.3")
        self.commit("fix: change")
        self.git("branch", "v1.2.3")
        self.prerelease("1.2.4", 1)

    def test_unborn_repository_reports_error(self):
        empty = self.repo / "empty"
        empty.mkdir()
        subprocess.check_call(["git", "init", "-q", str(empty)])
        result = subprocess.run(["python3", str(SCRIPT)], cwd=empty, text=True, capture_output=True)
        self.assertNotEqual(result.returncode, 0)
        self.assertEqual(result.stdout, "")
        self.assertIn("semver:", result.stderr)

    def test_annotated_tag_and_merge_history(self):
        self.git("tag", "-a", "v1.0.0", "-m", "release")
        self.git("checkout", "-qb", "feature")
        self.commit("feat: feature")
        self.git("checkout", "-q", "-")
        self.commit("docs: update")
        self.git("merge", "--no-ff", "-qm", "merge feature", "feature")
        self.prerelease("1.1.0", 3)


if __name__ == "__main__":
    unittest.main()