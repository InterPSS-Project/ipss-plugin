"""Negative controls for the original leak and runtime masking behavior."""
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest

from check_codeartifact_workflows import APPROVED_TOKEN_SCRIPT, APPROVED_PWSH_TOKEN_SCRIPT, PREFLIGHT, validate_workflow, validate_roles


def workflow(script=APPROVED_TOKEN_SCRIPT):
    return {'jobs': {'deploy': {'steps': [
        {'run': PREFLIGHT},
        {'uses': 'aws-actions/configure-aws-credentials@61815dcd50bd041e203e49132bacad1fd04d2708'},
        {'shell': 'bash', 'run': script},
        {'run': '<password>${env.CODEARTIFACT_AUTH_TOKEN}</password>'},
    ]}}}


class WorkflowPolicyTest(unittest.TestCase):
    def test_approved_workflow(self):
        self.assertEqual([], validate_workflow(workflow()))

    def test_original_unmasked_export_is_rejected(self):
        old = 'token="$(aws codeartifact get-authorization-token --output text)"\necho "CODEARTIFACT_AUTH_TOKEN=$token" >> "$GITHUB_ENV"'
        self.assertTrue(validate_workflow(workflow(old)))

    def test_masking_order_lifetime_and_tracing_regressions_are_rejected(self):
        variants = [
            APPROVED_TOKEN_SCRIPT.replace("printf '::add-mask::%s\\n' \"$token\"\n", ''),
            APPROVED_TOKEN_SCRIPT.replace('--duration-seconds 0', '--duration-seconds 43200'),
            APPROVED_TOKEN_SCRIPT.replace('set +x', 'set -x'),
            APPROVED_TOKEN_SCRIPT + '\necho "$token"',
        ]
        for variant in variants:
            with self.subTest(variantIndex=variants.index(variant)):
                self.assertTrue(validate_workflow(workflow(variant)))

    def test_environment_dump_and_debug_commands_are_rejected(self):
        for command in ['env', 'printenv', 'set', 'export', 'bash -x build.sh', 'set -o xtrace', 'set -euxo pipefail', 'bash -xe build.sh',
                        'aws --debug codeartifact list-packages', 'cat "$GITHUB_ENV"', 'Get-ChildItem Env:']:
            with self.subTest(command=command):
                doc = workflow()
                doc['jobs']['deploy']['steps'].append({'run': command})
                self.assertTrue(validate_workflow(doc))

    def test_missing_late_or_conditional_preflight_is_rejected(self):
        for mode in ['missing', 'late', 'conditional', 'continue']:
            doc = workflow()
            steps = doc['jobs']['deploy']['steps']
            if mode == 'missing': steps.pop(0)
            elif mode == 'late': steps.append(steps.pop(0))
            elif mode == 'conditional': steps[0]['if'] = 'false'
            else: steps[0]['continue-on-error'] = True
            with self.subTest(mode=mode): self.assertTrue(validate_workflow(doc))

    def test_token_creation_cannot_ignore_failure(self):
        doc = workflow()
        doc['jobs']['deploy']['steps'][2]['continue-on-error'] = True
        self.assertTrue(validate_workflow(doc))

    def test_other_token_references_are_rejected(self):
        doc = workflow()
        doc['jobs']['deploy']['steps'].append({'run': 'echo "$CODEARTIFACT_AUTH_TOKEN"'})
        self.assertTrue(validate_workflow(doc))


class MaskingRuntimeTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.bash = shutil.which('bash')
        git_bash = Path('C:/Program Files/Git/bin/bash.exe')
        if git_bash.is_file(): cls.bash = str(git_bash)
        if not cls.bash: raise RuntimeError('Bash required; do not skip credential masking tests')

    def run_block(self, token, fail=False):
        with tempfile.TemporaryDirectory(prefix='masking-regression-') as directory:
            root = Path(directory)
            block = root / 'token.sh'
            block.write_text(APPROVED_TOKEN_SCRIPT + '\n', encoding='utf-8')
            target = root / 'github-env'
            env = os.environ.copy()
            env.update({'GITHUB_ENV': str(target), 'FAKE_CODEARTIFACT_TOKEN': token,
                        'FAKE_AWS_FAILURE': '1' if fail else '0'})
            # Stub in this shell: no actual AWS process or credential is used.
            wrapper = 'aws() { if [[ "$FAKE_AWS_FAILURE" == 1 ]]; then return 17; fi; [[ "$*" == *"--duration-seconds 0"* ]] || return 18; printf "%s\\n" "$FAKE_CODEARTIFACT_TOKEN"; }; source "$1"'
            result = subprocess.run([self.bash, '-x', '-c', wrapper, 'masking-test', str(block)],
                                    env=env, capture_output=True, text=True)
            return result, target.read_text() if target.exists() else ''

    def test_shell_tracing_does_not_print_token_before_masking(self):
        sentinel = 'SYNTHETIC-CODEARTIFACT-TEST-TOKEN'
        result, exported = self.run_block(sentinel)
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertEqual('::add-mask::' + sentinel + '\n', result.stdout)
        self.assertNotIn(sentinel, result.stderr)
        self.assertEqual('CODEARTIFACT_AUTH_TOKEN=' + sentinel + '\n', exported)

    def test_empty_or_multiline_token_is_not_exported_or_printed(self):
        for sentinel in ['', 'None', 'SYNTHETIC SPACES', 'SYNTHETIC\nINJECTED', 'SYNTHETIC\rINJECTED']:
            with self.subTest(case='invalid token'):
                result, exported = self.run_block(sentinel)
                self.assertNotEqual(0, result.returncode)
                self.assertEqual('', result.stdout)
                self.assertEqual('', exported)
                self.assertIn('value suppressed', result.stderr)

    def test_aws_failure_does_not_export_a_token(self):
        result, exported = self.run_block('SYNTHETIC-UNUSED-TOKEN', fail=True)
        self.assertNotEqual(0, result.returncode)
        self.assertEqual('', result.stdout)
        self.assertEqual('', exported)
        self.assertNotIn('SYNTHETIC-UNUSED-TOKEN', result.stderr)


class RoleSeparationTest(unittest.TestCase):
    def setUp(self):
        self.verify = 'arn:aws:iam::078183419290:role/ipss-example-verify'
        self.publish = 'arn:aws:iam::078183419290:role/ipss-example-publish'
        self.config = {'verifyRole': self.verify, 'publishRole': self.publish,
                       'allowedRoles': [self.verify, self.publish]}
        action = 'aws-actions/configure-aws-credentials@61815dcd50bd041e203e49132bacad1fd04d2708'
        self.document = {'jobs': {
            'verify': {'permissions': {'id-token': 'write'}, 'steps': [
                {'uses': action, 'with': {'role-to-assume': self.verify}}]},
            'publish': {'permissions': {'id-token': 'write'}, 'needs': 'verify',
                'if': "startsWith(github.ref, 'refs/tags/v')", 'steps': [
                    {'run': 'python -B tools/maven_release.py validate --bundle verified'},
                    {'uses': action, 'with': {'role-to-assume': self.publish}},
                    {'run': 'python -B tools/maven_release.py publish --bundle verified'}]}}}

    def test_separate_roles_and_precredential_validation_pass(self):
        self.assertEqual([], validate_roles(self.document, self.config, deployment=True))

    def test_publishing_role_cannot_run_verification(self):
        self.document['jobs']['verify']['steps'][0]['with']['role-to-assume'] = self.publish
        self.assertTrue(validate_roles(self.document, self.config, deployment=True))

    def test_other_repository_role_is_rejected(self):
        self.document['jobs']['verify']['steps'][0]['with']['role-to-assume'] = 'arn:aws:iam::078183419290:role/other-repository'
        self.assertTrue(validate_roles(self.document, self.config))

    def test_publication_requires_tag_and_verified_predecessor(self):
        for field in ['if', 'needs']:
            import copy
            document = copy.deepcopy(self.document)
            document['jobs']['publish'].pop(field)
            self.assertTrue(validate_roles(document, self.config, deployment=True))

    def test_project_build_under_publishing_role_is_rejected(self):
        self.document['jobs']['publish']['steps'].append({'run': 'mvn -B clean deploy'})
        self.assertTrue(validate_roles(self.document, self.config, deployment=True))

    def test_validation_after_credentials_is_rejected(self):
        steps = self.document['jobs']['publish']['steps']
        steps[0], steps[1] = steps[1], steps[0]
        self.assertTrue(validate_roles(self.document, self.config, deployment=True))

    def test_oidc_permission_is_required(self):
        self.document['jobs']['verify']['permissions'] = {'contents': 'read'}
        self.assertTrue(validate_roles(self.document, self.config))

    def test_mutable_action_tag_is_rejected(self):
        doc = workflow()
        doc['jobs']['deploy']['steps'][1]['uses'] = 'aws-actions/configure-aws-credentials@v5'
        self.assertTrue(validate_workflow(doc))

    def test_powershell_masking_block_is_accepted(self):
        doc = workflow(APPROVED_PWSH_TOKEN_SCRIPT)
        doc['jobs']['deploy']['steps'][2]['shell'] = 'pwsh'
        self.assertEqual([], validate_workflow(doc))

    def test_powershell_masking_cannot_be_removed(self):
        doc = workflow(APPROVED_PWSH_TOKEN_SCRIPT.replace('Write-Output "::add-mask::$token"', ''))
        doc['jobs']['deploy']['steps'][2]['shell'] = 'pwsh'
        self.assertTrue(validate_workflow(doc))


@unittest.skipUnless(shutil.which('pwsh'), 'PowerShell is unavailable on this platform')
class PowerShellMaskingRuntimeTest(unittest.TestCase):
    def probe(self, value, fail=False):
        with tempfile.TemporaryDirectory(prefix='powershell-masking-') as folder:
            root = Path(folder)
            script = root / 'token.ps1'
            script.write_text(APPROVED_PWSH_TOKEN_SCRIPT, encoding='utf-8')
            wrapper = root / 'probe.ps1'
            wrapper.write_text('function global:aws { $global:LASTEXITCODE = [int]$env:FAKE_AWS_EXIT; Write-Output ($env:FAKE_CODEARTIFACT_TOKEN -split "`n") }\nSet-PSDebug -Trace 2\n& $env:SCRIPT_TO_TEST\n', encoding='utf-8')
            target = root / 'github-env'
            environment = os.environ.copy()
            environment.update({'SCRIPT_TO_TEST': str(script), 'GITHUB_ENV': str(target),
                                'FAKE_CODEARTIFACT_TOKEN': value, 'FAKE_AWS_EXIT': '17' if fail else '0'})
            result = subprocess.run([shutil.which('pwsh'), '-NoProfile', '-NonInteractive', '-File', str(wrapper)],
                                    env=environment, capture_output=True, text=True)
            return result, target.read_text(encoding='utf-8-sig') if target.exists() else ''

    def test_masks_before_export_with_initial_tracing_enabled(self):
        value = 'SYNTHETIC-POWERSHELL-TOKEN'
        result, exported = self.probe(value)
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertIn('::add-mask::' + value, result.stdout)
        self.assertEqual(1, result.stdout.count(value))
        self.assertNotIn(value, result.stderr)
        self.assertEqual('CODEARTIFACT_AUTH_TOKEN=' + value, exported.strip())

    def test_native_cli_multiline_output_is_rejected(self):
        result, exported = self.probe('SYNTHETIC-FIRST\nSYNTHETIC-SECOND')
        self.assertNotEqual(0, result.returncode)
        self.assertNotIn('SYNTHETIC-FIRST', result.stdout + result.stderr)
        self.assertEqual('', exported)

    def test_aws_failure_does_not_export_or_echo_token(self):
        result, exported = self.probe('SYNTHETIC-FAILURE-TOKEN', fail=True)
        self.assertNotEqual(0, result.returncode)
        self.assertNotIn('SYNTHETIC-FAILURE-TOKEN', result.stdout + result.stderr)
        self.assertEqual('', exported)


if __name__ == '__main__':
    unittest.main()
