# CodeArtifact CI credentials and publication

CI uses GitHub OIDC. The verification role can read the `ipss` Maven release and snapshot repositories. A separate publishing role can write only this repository's listed Maven release coordinates. Both roles use one-hour maximum sessions; publication requests a 15-minute session. The shared read policy requires `--duration-seconds 0`, so CodeArtifact tokens expire with their role session.

The exact role expressions and ARNs are in `tools/ci-roles.json`. The package and attachment allowlist is in `tools/maven-release.json`. The corresponding IAM policy documents are in `docs/iam/`.

The credential-free push/PR workflow checks every workflow. External actions use full commit SHAs and the actionlint container uses an immutable image digest. Dependabot proposes reviewed action updates. The credential guard rejects mutable actions, unknown AWS roles, token logging, environment dumps and tracing. A preflight runs before AWS authentication. Synthetic Bash and PowerShell tests cover masking with tracing initially enabled, invalid token responses and authentication failures.

For release tags, the verification job runs the build under read-only credentials and stages only the allowlisted POMs and JARs, their SHA-256 hashes and the source commit. The publishing job downloads the immutable artifact ID from that verification job, checks its tag, commit, complete package set, paths and checksums before authentication, and uploads the prebuilt files. It runs the Maven deploy-file goal from an empty temporary directory instead of running a project lifecycle with publishing credentials. Source archives, Maven settings and credentials are excluded from the bundle. Existing binary classifiers, including Plugin's core tests JAR, remain part of the allowlist where applicable.

Run locally with Python 3, PyYAML 6.0.3 and Bash. PowerShell runtime checks execute when `pwsh` is available:

```sh
python -m pip install PyYAML==6.0.3
python -B tools/check_codeartifact_workflows.py
python -B -m unittest discover -s tools -p 'test_codeartifact_workflows.py'
python -B -m unittest discover -s tools -p 'test_maven_release.py'
```

For diagnostics, capture authentication output and authenticated logs in memory and redact sensitive values before displaying or saving excerpts. Prefer exit codes, summaries and artifact metadata. Never print token responses, process environments, credential-bearing Maven settings or raw authenticated logs. Do not enable shell tracing or AWS debug logging around credentials.

These checks catch known workflow regressions; they are not a general secret scanner or a guarantee about arbitrary future code. Workflow and policy changes require review. Administrators can make the credential and workflow-lint checks required through repository rules.

## Repository configuration

The verification role is `ipss-plugin-verify`; the publishing role is `ipss-plugin-publish`, in AWS account `078183419290`. Verification trusts only `InterPSS-Project/ipss-plugin` on `master` and `v*` release tags. Publishing trusts only that repository on `v*` tags. The workflow runs branch verification and permits publication only after the tag verification job succeeds.
