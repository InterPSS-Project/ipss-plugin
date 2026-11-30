"""Fail on known CodeArtifact logging regressions; never print workflow contents.

Run before AWS credential setup and in the credential-free PR workflow.
PyYAML is a CI-only dependency. This guard is not a general secret scanner.
"""
from pathlib import Path
import json
import os
import re
import sys
import yaml

APPROVED_TOKEN_SCRIPT = 'set +x\nset +v\nset -euo pipefail\ntoken="$(aws codeartifact get-authorization-token \\\n  --domain ipss \\\n  --domain-owner 078183419290 \\\n  --region us-east-1 \\\n  --duration-seconds 0 \\\n  --query authorizationToken \\\n  --output text)"\nif [[ -z "$token" || "$token" == None || "$token" =~ [[:space:]] || "$token" == *$\'\\n\'* || "$token" == *$\'\\r\'* ]]; then\n  printf \'%s\\n\' \'CodeArtifact returned an invalid token; value suppressed.\' >&2\n  exit 1\nfi\nprintf \'::add-mask::%s\\n\' "$token"\nprintf \'CODEARTIFACT_AUTH_TOKEN=%s\\n\' "$token" >> "$GITHUB_ENV"\nunset token'
PREFLIGHT = "python -m pip install --disable-pip-version-check PyYAML==6.0.3\npython -B tools/check_codeartifact_workflows.py\npython -B -m unittest discover -s tools -p 'test_codeartifact_workflows.py'\npython -B -m unittest discover -s tools -p 'test_maven_release.py'"
APPROVED_PWSH_TOKEN_SCRIPT = 'Set-PSDebug -Off\n$ErrorActionPreference = \'Stop\'\n$token = aws codeartifact get-authorization-token --domain ipss --domain-owner 078183419290 --region us-east-1 --duration-seconds 0 --query authorizationToken --output text\nif ($LASTEXITCODE -ne 0 -or ($token -isnot [string]) -or -not $token -or $token -eq \'None\' -or $token -match \'\\s\' -or $token.Contains("`n") -or $token.Contains("`r")) {\n  throw \'CodeArtifact returned an invalid token; value suppressed.\'\n}\nWrite-Output "::add-mask::$token"\n"CODEARTIFACT_AUTH_TOKEN=$token" | Out-File -FilePath $env:GITHUB_ENV -Encoding utf8 -Append\nRemove-Variable token'
APPROVED_ROLE_BINDING = 'if [[ "$AWS_ROLE_TO_ASSUME" != "$EXPECTED_AWS_ROLE_ARN" ]]; then\n  echo "::error::Configure the repository-specific AWS role described in docs/codeartifact-credential-handling.md."\n  exit 1\nfi'
TOKEN_REFERENCE = re.compile(r'\$(?:\{)?(?:token|CODEARTIFACT_AUTH_TOKEN)\b|CODEARTIFACT_AUTH_TOKEN', re.I)
UNSAFE_TRACE = re.compile(r'(?m)(?:^|[;\n])\s*(?:bash\s+-[A-Za-z]*[xv][A-Za-z]*|set\s+(?:-[A-Za-z]*[xv][A-Za-z]*|-o\s+(?:xtrace|verbose)))(?:\s|;|$)')
ENV_DUMP = re.compile(r'(?im)(?:^|[;\n])\s*(?:printenv\b|(?:env|set|export|declare\s+-[px])\s*(?:$|[;|])|(?:get-childitem|gci|dir|ls)\s+env:|cat\s+["\x27]?\$\{?GITHUB_ENV)')


def validate_workflow(document):
    problems = []
    if not isinstance(document, dict) or not isinstance(document.get('jobs'), dict):
        return ['invalid workflow structure']
    for job_name, job in document['jobs'].items():
        if not isinstance(job, dict):
            continue
        if job.get('uses') and not pinned_action(job['uses']):
            problems.append(f'{job_name}: reusable workflows must be local or pinned')
        steps = job.get('steps', [])
        preflights = [i for i, s in enumerate(steps) if isinstance(s, dict)
                      and isinstance(s.get('run'), str) and s['run'].strip() == PREFLIGHT
                      and not s.get('if') and not s.get('continue-on-error')]
        for index, step in enumerate(steps):
            if not isinstance(step, dict):
                continue
            if str(step.get('uses', '')).startswith('aws-actions/configure-aws-credentials@'):
                if not any(i < index for i in preflights):
                    problems.append(f'{job_name}: AWS credentials require an unconditional preflight first')
            uses = step.get('uses', '')
            if uses and not pinned_action(uses):
                problems.append(f'{job_name}: external actions must use immutable commits or image digests')
            run = step.get('run', '')
            if not isinstance(run, str):
                problems.append(f'{job_name}: invalid run script')
                continue
            if 'get-authorization-token' in run or 'GetAuthorizationToken' in run:
                if run.strip() not in (APPROVED_TOKEN_SCRIPT, APPROVED_PWSH_TOKEN_SCRIPT):
                    problems.append(f'{job_name}: token creation must use the reviewed masking block')
                if step.get('shell', 'bash') != ('pwsh' if run.strip() == APPROVED_PWSH_TOKEN_SCRIPT else 'bash'):
                    problems.append(f'{job_name}: token masking block has the wrong shell')
                if step.get('continue-on-error'):
                    problems.append(f'{job_name}: token creation must fail closed')
            else:
                safe = run.replace('${env.CODEARTIFACT_AUTH_TOKEN}', '')
                if TOKEN_REFERENCE.search(safe):
                    problems.append(f'{job_name}: token use outside the reviewed masking block')
            if UNSAFE_TRACE.search(run) or re.search(r'(?m)^.*\baws\b.*--debug\b', run):
                problems.append(f'{job_name}: tracing or AWS debug output can expose credentials')
            if ENV_DUMP.search(run):
                problems.append(f'{job_name}: environment dumps can expose credentials')
    return problems


def pinned_action(uses):
    if uses.startswith('./'):
        return True
    if uses.startswith('docker://'):
        return bool(re.fullmatch(r'docker://[^\s@]+@sha256:[0-9a-f]{64}', uses))
    return bool(re.fullmatch(r'[^\s@]+/[\w./-]+@[0-9a-f]{40}', uses))


def validate_roles(document, config, deployment=False):
    problems = []
    for job_name, job in document.get('jobs', {}).items():
        for step in job.get('steps', []):
            if not step.get('uses', '').startswith('aws-actions/configure-aws-credentials@'):
                continue
            role = step.get('with', {}).get('role-to-assume')
            permissions = job.get('permissions', document.get('permissions', {}))
            if permissions.get('id-token') != 'write':
                problems.append(f'{job_name}: AWS authentication requires job-scoped OIDC permission')
            if role not in config['allowedRoles']:
                problems.append(f'{job_name}: AWS role is outside the repository allowlist')
            if role == config['publishRole'] and job_name != 'publish':
                problems.append(f'{job_name}: publishing credentials are restricted to the publish job')
            if role in (config['verifyRole'], config['publishRole']) and role.startswith('${{'):
                expected = config['verifyRoleArn'] if role == config['verifyRole'] else config['publishRoleArn']
                prior = job.get('steps', [])[:job.get('steps', []).index(step)]
                if not any(p.get('env', {}).get('AWS_ROLE_TO_ASSUME') == role and p.get('env', {}).get('EXPECTED_AWS_ROLE_ARN') == expected and p.get('run') == APPROVED_ROLE_BINDING and not p.get('if') and not p.get('continue-on-error') for p in prior):
                    problems.append(f'{job_name}: role variables must be checked against their approved ARN')
    if deployment:
        jobs = document.get('jobs', {})
        verify, publish = jobs.get('verify', {}), jobs.get('publish', {})
        def roles(job):
            return [s.get('with', {}).get('role-to-assume') for s in job.get('steps', [])
                    if s.get('uses', '').startswith('aws-actions/configure-aws-credentials@')]
        if roles(verify) != [config['verifyRole']] or roles(publish) != [config['publishRole']]:
            problems.append('deploy.yml: verification and publication require their separate approved roles')
        needs = publish.get('needs', [])
        if isinstance(needs, str): needs = [needs]
        if 'verify' not in needs or publish.get('if') != "startsWith(github.ref, 'refs/tags/v')":
            problems.append('deploy.yml: publication must depend on verification and require a release tag')
        for step in publish.get('steps', []):
            run = step.get('run', '')
            if re.search(r'\bmvn\b.*\b(?:clean|install|verify|package|deploy)\b', run):
                problems.append('deploy.yml: publishing credentials must not run a project lifecycle')
        publisher_steps = publish.get('steps', [])
        validators = [i for i, s in enumerate(publisher_steps) if 'tools/maven_release.py validate ' in s.get('run', '')]
        auth = [i for i,s in enumerate(publisher_steps) if s.get('uses', '').startswith('aws-actions/configure-aws-credentials@')]
        if not validators or not auth or min(validators) > min(auth):
            problems.append('deploy.yml: validate the bundle before obtaining publication credentials')
        if not any('tools/maven_release.py publish ' in s.get('run','') for s in publisher_steps):
            problems.append('deploy.yml: publish only the validated artifact bundle')
    return problems


def main():
    root = Path(__file__).resolve().parents[1]
    failures = []
    policy_path = root / 'tools/ci-roles.json'
    policy = json.loads(policy_path.read_text(encoding='utf-8')) if policy_path.exists() else None
    workflows = sorted((root / '.github/workflows').glob('*.y*ml'))
    for path in workflows:
        try:
            document = yaml.safe_load(path.read_text(encoding='utf-8'))
            failures.extend(f'{path.name}: {p}' for p in validate_workflow(document))
            if policy:
                failures.extend(f'{path.name}: {p}' for p in validate_roles(document, policy, path.name == 'deploy.yml'))
        except (yaml.YAMLError, ValueError, TypeError):
            # Parser exceptions can include credential-bearing source lines.
            failures.append(f'{path.name}: invalid YAML; contents suppressed')
    if failures:
        print('\n'.join(failures), file=sys.stderr)
        return 1
    print(f'Credential logging guard passed for {len(workflows)} workflows.')
    return 0


if __name__ == '__main__':
    raise SystemExit(main())
