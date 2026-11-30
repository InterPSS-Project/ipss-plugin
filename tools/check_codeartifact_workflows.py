"""Fail on known CodeArtifact logging regressions; never print workflow contents.

Run before AWS credential setup and in the credential-free PR workflow.
PyYAML is a CI-only dependency. This guard is not a general secret scanner.
"""
from pathlib import Path
import re
import sys
import yaml

APPROVED_TOKEN_SCRIPT = r"""set +x
set +v
set -euo pipefail
token="$(aws codeartifact get-authorization-token \
  --domain ipss \
  --domain-owner 078183419290 \
  --region us-east-1 \
  --duration-seconds 0 \
  --query authorizationToken \
  --output text)"
if [[ -z "$token" || "$token" == *$'\n'* || "$token" == *$'\r'* ]]; then
  printf '%s\n' 'CodeArtifact returned an invalid token; value suppressed.' >&2
  exit 1
fi
printf '::add-mask::%s\n' "$token"
printf 'CODEARTIFACT_AUTH_TOKEN=%s\n' "$token" >> "$GITHUB_ENV"
unset token"""
PREFLIGHT = """python3 -m pip install --disable-pip-version-check PyYAML==6.0.3
python3 tools/check_codeartifact_workflows.py
python3 -m unittest discover -s tools -p 'test_codeartifact_workflows.py'"""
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
            run = step.get('run', '')
            if not isinstance(run, str):
                problems.append(f'{job_name}: invalid run script')
                continue
            if 'get-authorization-token' in run or 'GetAuthorizationToken' in run:
                if run.strip() != APPROVED_TOKEN_SCRIPT:
                    problems.append(f'{job_name}: token creation must use the reviewed masking block')
                if step.get('shell', 'bash') != 'bash':
                    problems.append(f'{job_name}: token masking block requires bash')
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


def main():
    root = Path(__file__).resolve().parents[1]
    failures = []
    workflows = sorted((root / '.github/workflows').glob('*.y*ml'))
    for path in workflows:
        try:
            document = yaml.safe_load(path.read_text(encoding='utf-8'))
            failures.extend(f'{path.name}: {p}' for p in validate_workflow(document))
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
