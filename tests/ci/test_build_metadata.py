"""Isolated build-automation checks; no server or project dependencies."""
import os
from pathlib import Path
import subprocess
import tempfile
import unittest


INIT_SCRIPT = Path(__file__).resolve().parents[2] / '.github' / 'verify-artifact.gradle'


class BuildMetadataTest(unittest.TestCase):
    def run_fixture(self, plugin_version, tag=''):
        with tempfile.TemporaryDirectory(prefix='beacon-ci-') as directory:
            root = Path(directory)
            (root / 'settings.gradle').write_text("rootProject.name = 'fixture'\n")
            (root / 'build.gradle').write_text("plugins { id 'java' }\nversion = '1.1.1'\n")
            resources = root / 'src/main/resources'
            resources.mkdir(parents=True)
            (resources / 'plugin.yml').write_text(f"name: Fixture\nversion: '{plugin_version}'\n")
            return subprocess.run(
                [os.environ.get('GRADLE_BIN', 'gradle'), '--no-daemon', '--console=plain',
                 '--no-build-cache', '--no-configuration-cache', '-I', str(INIT_SCRIPT),
                 'verifyCiArtifact'],
                cwd=root, env={**os.environ, 'RELEASE_TAG': tag},
                capture_output=True, text=True, timeout=90,
            )

    def test_packaged_version_must_match_gradle_version(self):
        matching = self.run_fixture('1.1.1')
        self.assertEqual(matching.returncode, 0, matching.stdout + matching.stderr)
        self.assertIn('build/plugin version 1.1.1', matching.stdout)
        mismatch = self.run_fixture('1.1.0')
        self.assertNotEqual(mismatch.returncode, 0)
        self.assertIn('Packaged plugin version must equal Gradle project.version', mismatch.stderr)

    def test_release_tag_must_be_stable_and_match_build_version(self):
        matching = self.run_fixture('1.1.1', 'v1.1.1')
        self.assertEqual(matching.returncode, 0, matching.stdout + matching.stderr)
        for tag in ('v1.1.0', '1.1.1', 'v1.1.1-rc1', 'v01.1.1', 'v1.1.1\n'):
            with self.subTest(tag=tag):
                mismatch = self.run_fixture('1.1.1', tag)
                self.assertNotEqual(mismatch.returncode, 0)
                self.assertIn('Release tag must be stable vMAJOR.MINOR.PATCH matching project.version', mismatch.stderr)


if __name__ == '__main__':
    unittest.main()
