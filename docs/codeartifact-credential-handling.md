# CodeArtifact credential handling

Deployment checks run before AWS credentials are obtained. A separate push and pull request workflow runs the same checks with read-only repository permissions and no AWS role.

The guard rejects changes to the reviewed token creation block, unmasked token references, environment dumps, shell tracing and AWS debug logging in workflow run steps. The token block disables shell tracing before requesting a token, binds its lifetime to the assumed role session, rejects empty or multiline responses and registers the token with GitHub masking before exporting it. Regression tests reproduce the former unmasked export and exercise masking with a synthetic token while Bash tracing is initially enabled. No real AWS credentials are needed for these checks.

Run locally with Python 3, PyYAML 6.0.3 and Bash:

```sh
python -m pip install PyYAML==6.0.3
python tools/check_codeartifact_workflows.py
python -m unittest discover -s tools -p 'test_codeartifact_workflows.py'
```

For diagnostics, capture credential commands and authenticated build logs in memory, redact sensitive values before displaying or saving them, and report only status, summaries and artifact metadata. Do not print environment contents, raw authentication responses or credential-bearing log excerpts. Do not upload token files or credential-bearing Maven settings as artifacts.

These checks catch known workflow regressions. They cannot guarantee that arbitrary future scripts, dependencies or diagnostic tools will never disclose a secret. Workflow and guard changes still need code review. Repository administrators can make the `credential-logging` check required through branch protection; this change does not modify repository rules or IAM permissions.
