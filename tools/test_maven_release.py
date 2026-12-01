"""Exercise release-bundle trust boundaries without AWS or a Maven build."""
import copy
import hashlib
import json
import os
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import zipfile

from maven_release import stage, validate, checked_file, publish, deploy_commands

COMMIT = 'a' * 40
CONFIG = {'artifacts': [{'groupId': 'example', 'artifactId': 'parent', 'packaging': 'pom'},
                        {'groupId': 'example', 'artifactId': 'engine', 'packaging': 'jar'}]}


class MavenReleaseTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory(prefix='release-bundle-test-')
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.repository = self.root / 'm2'
        self.bundle = self.root / 'bundle'
        for artifact in CONFIG['artifacts']:
            name, packaging = artifact['artifactId'], artifact['packaging']
            folder = self.repository / 'example' / name / '1.0.0'
            folder.mkdir(parents=True)
            (folder / (name + '-1.0.0.pom')).write_text(
                '<project xmlns="http://maven.apache.org/POM/4.0.0"><modelVersion>4.0.0</modelVersion>'
                '<groupId>example</groupId><artifactId>' + name + '</artifactId><version>1.0.0</version>'
                '<packaging>' + packaging + '</packaging></project>')
            if packaging == 'jar':
                with zipfile.ZipFile(folder / (name + '-1.0.0.jar'), 'w') as jar:
                    jar.writestr('example/Engine.class', b'compiled-test-fixture')
        stage(self.repository, self.bundle, COMMIT, '1.0.0', CONFIG)

    def manifest(self):
        return json.loads((self.bundle / 'manifest.json').read_text())

    def replace_manifest(self, manifest):
        (self.bundle / 'manifest.json').write_text(json.dumps(manifest))

    def test_complete_parent_and_jar_bundle_matches_allowlist(self):
        result = validate(self.bundle, 'v1.0.0', COMMIT, CONFIG)
        self.assertEqual(2, len(result['artifacts']))
        self.assertEqual({'manifest.json', 'parent-1.0.0.pom', 'engine-1.0.0.pom', 'engine-1.0.0.jar'},
                         {p.name for p in self.bundle.iterdir()})

    def test_modified_jar_is_rejected(self):
        with (self.bundle / 'engine-1.0.0.jar').open('ab') as output: output.write(b'tampered')
        with self.assertRaises(ValueError): validate(self.bundle, 'v1.0.0', COMMIT, CONFIG)

    def test_extra_sources_archive_is_rejected(self):
        (self.bundle / 'engine-1.0.0-sources.jar').write_bytes(b'not allowed')
        with self.assertRaises(ValueError): validate(self.bundle, 'v1.0.0', COMMIT, CONFIG)

    def test_wrong_tag_or_source_commit_is_rejected(self):
        for tag, commit in [('v2.0.0', COMMIT), ('v1.0.0', 'b' * 40)]:
            with self.subTest(tag=tag, commit=commit):
                with self.assertRaises(ValueError): validate(self.bundle, tag, commit, CONFIG)

    def test_another_package_or_missing_package_is_rejected(self):
        manifest = self.manifest()
        manifest['artifacts'][0]['artifactId'] = 'another-project'
        self.replace_manifest(manifest)
        with self.assertRaises(ValueError): validate(self.bundle, 'v1.0.0', COMMIT, CONFIG)
        manifest['artifacts'].pop()
        self.replace_manifest(manifest)
        with self.assertRaises(ValueError): validate(self.bundle, 'v1.0.0', COMMIT, CONFIG)

    def test_changed_pom_coordinates_fail_even_with_updated_checksum(self):
        pom = self.bundle / 'engine-1.0.0.pom'
        pom.write_text(pom.read_text().replace('<groupId>example</groupId>', '<groupId>another</groupId>'))
        manifest = self.manifest()
        manifest['artifacts'][1]['files'][0]['sha256'] = hashlib.sha256(pom.read_bytes()).hexdigest()
        self.replace_manifest(manifest)
        with self.assertRaises(ValueError): validate(self.bundle, 'v1.0.0', COMMIT, CONFIG)

    def test_path_traversal_is_rejected(self):
        for name in ['../settings.xml', '/settings.xml', 'nested/settings.xml']:
            with self.subTest(name=name):
                with self.assertRaises(ValueError): checked_file(self.bundle, name)

    def test_duplicate_files_are_rejected(self):
        manifest = self.manifest()
        manifest['artifacts'][1]['files'].append(copy.deepcopy(manifest['artifacts'][1]['files'][0]))
        self.replace_manifest(manifest)
        with self.assertRaises(ValueError): validate(self.bundle, 'v1.0.0', COMMIT, CONFIG)

    def test_snapshot_release_is_rejected(self):
        with self.assertRaises(ValueError):
            stage(self.repository, self.root / 'snapshot', COMMIT, '1.0.0-SNAPSHOT', CONFIG)

    def test_sources_inside_a_jar_are_rejected_even_with_updated_checksum(self):
        jar = self.bundle / 'engine-1.0.0.jar'
        with zipfile.ZipFile(jar, 'a') as output: output.writestr('example/Engine.java', 'source')
        manifest = self.manifest()
        manifest['artifacts'][1]['files'][1]['sha256'] = hashlib.sha256(jar.read_bytes()).hexdigest()
        self.replace_manifest(manifest)
        with self.assertRaises(ValueError): validate(self.bundle, 'v1.0.0', COMMIT, CONFIG)

    def test_publisher_runs_only_deploy_file_in_an_empty_directory(self):
        invocations = []
        def execute(command, cwd, check):
            self.assertTrue(check)
            self.assertNotEqual(self.bundle, cwd)
            self.assertEqual({'settings.xml'}, {p.name for p in cwd.iterdir()})
            self.assertNotIn('SYNTHETIC-PUBLISH-TOKEN', (cwd / 'settings.xml').read_text())
            self.assertIn('org.apache.maven.plugins:maven-deploy-plugin:3.1.4:deploy-file', command)
            self.assertFalse({'clean', 'install', 'verify', 'package', 'deploy'} & set(command))
            invocations.append(command)
        with patch.dict(os.environ, {'CODEARTIFACT_AUTH_TOKEN': 'SYNTHETIC-PUBLISH-TOKEN'}):
            with patch('maven_release.subprocess.run', side_effect=execute), patch('builtins.print'):
                publish(self.bundle, 'v1.0.0', COMMIT, CONFIG)
        self.assertEqual(2, len(invocations))

    def test_existing_tests_classifier_is_preserved(self):
        config = copy.deepcopy(CONFIG)
        config['artifacts'][1]['classifiers'] = ['tests']
        attachment = self.repository / 'example/engine/1.0.0/engine-1.0.0-tests.jar'
        with zipfile.ZipFile(attachment, 'w') as jar:
            jar.writestr('example/TestFixture.class', b'compiled-test-fixture')
        target = self.root / 'classifier-bundle'
        manifest = stage(self.repository, target, COMMIT, '1.0.0', config)
        validate(target, 'v1.0.0', COMMIT, config)
        self.assertEqual(attachment.read_bytes(), (target / attachment.name).read_bytes())
        commands = deploy_commands(target, manifest, self.root / 'settings.xml')
        self.assertIn('-Dclassifiers=tests', commands[1])

    def test_generated_runtime_pom_keeps_the_verified_runtime_jar(self):
        config = {'artifacts': [{'groupId': 'example', 'artifactId': 'runtime', 'packaging': 'jar', 'generatedPom': True}]}
        runtime = self.bundle / 'engine-1.0.0.jar'
        target = self.root / 'runtime-bundle'
        stage(self.repository, target, COMMIT, '1.0.0', config, extra_jar=runtime)
        self.assertEqual(runtime.read_bytes(), (target / 'runtime-1.0.0.jar').read_bytes())
        validate(target, 'v1.0.0', COMMIT, config)


if __name__ == '__main__': unittest.main()
