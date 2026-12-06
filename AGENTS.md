# AGENTS.md

## Project Overview

- **Purpose** — Extend the InterPSS Core engine with file adapters, study workflows, three-phase simulation, and other power-system applications.
- **Tech Stack** — Java 21, Maven, InterPSS Core, IEEE Open Data Model, Eclipse EMF, JUnit 5 and Surefire, and Python 3 verification tools.
- **Package Manager** — Use Maven (`mvn`) from the repository root with a Java 21 JDK. Use the configured `codeartifact` server for private dependencies or install matching sibling build artifacts into the local Maven repository.

## Essential Commands

- **Resolve dependencies** — `mvn -B dependency:go-offline`. For changes spanning Core and Plugin, run `mvn -B clean install` from the matching Core checkout first. The legacy `maven.sh` bootstraps an older local JAR and does not replace the Core version selected in `pom.xml`.
- **Build and install locally** — `mvn -B clean install`.
- **Run dev server** — This repository is a Java library and study toolkit. Use samples or tests for local development.
- **Run tests** — `mvn -B test`. To select the Core Plugin suite, run `mvn -B -pl ipss.test.plugin.core -am "-Dtest=CorePluginTestSuite" "-Dsurefire.failIfNoSpecifiedTests=false" test`.
- **Run a single test class** — `mvn -B -pl ipss.test.plugin.core -am "-Dtest=OpenDSSInlineMatrixRegressionTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`. Use `-Dtest=OpenDSSInlineMatrixRegressionTest#inlineAndNamedMatricesHaveEqualPerUnitImpedanceShuntsAndSolvedLosses` to select a single method. Confirm Surefire actually ran the selected test.
- **Lint and format** — `git diff --check`. Run `python tools/check_neutral_benchmark_language.py` for documentation or new Java files. The Maven reactor has no dedicated formatting task.
- **Typecheck** — `mvn -B test-compile` compiles production and test sources.
- **Run CI-equivalent verification** — `mvn -B clean verify`.

## Project Structure

| Module | Purpose |
| --- | --- |
| `ipss.plugin.core/` | File adapters, three-phase import and study integration, load-flow and contingency workflows, dynamic model integration, optimization interfaces, and results. |
| `ipss.plugin.ecf/` | Experimental equivalent-circuit power flow. |
| `ipss.plugin.3phase/` | Compatibility artifact depending on `ipss.plugin.core`; no production classes or tests. Documentation lives under `docs/three-phase/`. |
| `ipss.test.plugin.core/` | Integration tests and reference fixtures, including three-phase and multi-network tests. The main suite is `org.interpss.CorePluginTestSuite`. |
| `ipss.sample/` | Runnable examples and custom solver demonstrations. |
| `ipss.plugin.py/` and `ipss.plugin.opt/` | Sibling modules outside the active root Maven reactor. |
| `docs/` and `tools/` | Architecture, benchmark guidance, validation scripts, and build helpers. |

## Code Style & Conventions

- Match the surrounding Java conventions. Use adapter-facing Core APIs for migrated dynamic models and preserve units, parameter ordering, and model attachment behavior.

### Architecture

#### Dependency Chain
```
ipss-core (external) → ipss.plugin.core → ipss.plugin.3phase (compatibility)
                         ↑
ieee-odm (external) ─────┘
```

- **ipss-core** (`com.interpss:ipss.core.lib`): Power system engine — network objects, buses, branches, base algorithms
- **ieee-odm** (`org.ieee.odm`): IEEE Open Data Model schema for data exchange (PSSE, IEEE CDF formats)
- **EMF** (Eclipse Modeling Framework): Used for complex data structures in ipss-core

#### ipss.plugin.core Key Packages

- `org.interpss.plugin.aclf` — AC load flow network implementation
- `org.interpss.plugin.opf` — Optimal power flow framework: constraint collectors (`IConstraintCollector`), objective collectors, solver adapters (ojAlgo, LP Solve, Apache)
- `org.interpss.plugin.optadj` — Network optimization (ATC, generation dispatch)
- `org.interpss.plugin.contingency` — DCLF contingency analysis, parallel contingency solver
- `org.interpss.plugin.result` — Result handling, data frames (DFlib), JSON/CSV/Parquet export
- `org.interpss.plugin.exchange` — Format adapters (PSSE, etc.)

#### Three-phase packages in ipss.plugin.core

Package names remain unchanged after consolidation. See `docs/three-phase-module-consolidation.md`.

- `org.interpss.threePhase.dataParser.opendss` — OpenDSS file parser: `OpenDSSDataParser` as entry point, device-specific parsers (`OpenDSSLineParser`, `OpenDSSTransformerParser`, `OpenDSSLoadParser`, `OpenDSSRegulatorParser`, `OpenDSSCapacitorParser`)
- `org.interpss.threePhase.opf.dist` — Distribution OPF API, options, snapshots and result DTOs now provided by `ipss.optimization.algo`, alongside formulation/execution. Network integration and `DistOpfObjectFactory` belong to `ipss.optimization.plugin`. Plugin does not provide these classes or depend on Optimization. Distribution OPF uses HiGHS exclusively.
- `org.interpss.threePhase.powerflow` — Retained output integration; physical PF algorithms and controls now belong to Core `com.interpss.core.threephase.powerflow`.
- `com.interpss.core.threephase` / `com.interpss.dstab.threephase` (Core) — Static phase contracts and dynamic phase objects/models. Shared static/dynamic multi-network operations belong to `com.interpss.core.multinet`.
- Core also owns overhead-line constants, neutral reduction, transformer terminal-admittance products and shared PV power/capability calculations. Format adapters delegate to those APIs and retain parsing/default/identifier policy.

### Key Design Patterns

**Collector/Solver pattern** (used in both OPF and DistOPF):
1. Extract model data from network into an immutable snapshot
2. Constraint collectors build sparse constraint rows (`OpfConstraint`)
3. Objective collectors fill the cost vector
4. Solver adapters (ojAlgo, OR-Tools, Apache) solve the LP/QP
5. Results mapped back to network objects

**DistOPF data flow** (Optimization): static network snapshot → formulation/model rows → HiGHS bridge → result data → Optimization-owned setpoint applier → Core static PF validation. Plugin has no dependency on Optimization; callers that solve DistOPF depend on the Optimization integration artifact. Native HiGHS is selected first, with command discovery as the fallback.

**OpenDSS import flow**: `OpenDSSDataParser.parseFeederData(dir, masterFile)` → `getDistNetwork()` returns `DStabNetwork3Phase`

### Conventions

- Use neutral benchmark/reference-simulator language in all documentation and new Java files; do not name the proprietary native simulator or its release in prose. Existing Java files at policy baseline `ef2740df941448932e8e24f66ec2ba5b721575d0` are exempt. Preserve class names, packages, APIs, protocol identifiers, and resource paths. Keep exact tool/version provenance in the existing private evidence manifests rather than public prose.
- Before delivering documentation or new Java files, run `python tools/check_neutral_benchmark_language.py`. Keep documentation-generator output neutral too. The separate wording CI check enforces this policy without requiring a simulator or Maven.

- DistOPF uses static power-flow network model only — never include dynamic simulation Y-matrix contributions
- OPF variable indexing is centralized in `DistOpfVariableIndex` — collectors look up column numbers, never hard-code index arithmetic
- Three-phase data uses per-unit on feeder base; `OpenDSSUnitConverter` handles OpenDSS → PU conversion
- Three-phase and multi-network tests live in `ipss.test.plugin.core` and use JUnit 5
- Test resources (DSS files, CSV fixtures) live under `src/test/resources/` or `testData/`

### Generated-output storage

- Run long simulations, diagnostic sweeps, and verbose builds through
  `python tools/run_bounded.py --log target/<unique-run>.log -- <command> ...`.
  It retains 2 GiB of free disk space and caps console capture at 16 MiB;
  exceeding either limit stops the command with a failure status.
- Do not redirect unbounded command output directly to a file. Keep Java test
  heaps bounded on this workstation, for example `-DargLine=-Xmx2g` for Maven.
- Benchmark trace writers enforce a 512 MiB per-file limit and a 2 GiB free-space
  reserve. Keep full comparison samples and event-side duplicates; never silently
  reduce sampling or discard channels to make a run fit. Larger exports require
  an explicit reviewed budget and enough space.
- Keep optional full-network and state diagnostics off unless the current
  comparison needs them. Avoid copying entire private evidence trees into
  temporary build directories; reference or selectively stage needed files.
- Preserve supplied references and files listed by evidence manifests. Cleanup
  may remove old, regenerable outputs only after checking that they are neither
  active nor retained dependencies. Do not add automatic deletion of references.

## Git & Workflow Rules

- Run `git diff --check` for edits. For code changes, run the relevant Maven tests and confirm the selected tests executed. Use full reactor verification for cross-module or release-sensitive changes when available, and report any gates you could not run.
- Add or update test coverage when changing behavior and the existing tests miss the changed case. Keep test run settings in JSON resources or Java fixtures, following `docs/test-configuration.md`.
- Keep commits atomic, with concise Conventional Commit prefixes such as `feat:`, `fix:`, or `docs:`. Keep local logs and build outputs out of commits.

## Boundaries (Do Not Touch)

- Keep generated build outputs (`target/`, `.flattened-pom.xml`) out of hand edits. Update source inputs or run the relevant generator.
- Never commit credentials, `.env` files, CodeArtifact tokens, private reference data, or restricted simulator material. Keep model implementations relocated to private Core out of Plugin sources and release artifacts.
- Ask before adding a new production dependency or changing a published schema or artifact contract when the task has not already authorized that change.

## Credential diagnostics

- Read `docs/codeartifact-credential-handling.md` before changing authentication or inspecting authenticated build logs. Run its workflow guard and regression tests for credential/workflow changes.
- Capture authentication-command output and authenticated logs in memory. Redact sensitive values before displaying or saving any excerpt. Prefer exit codes, build summaries and artifact metadata. Never print raw CodeArtifact token responses, process environments, credential-bearing Maven settings or raw hosted build logs.
- Do not enable shell tracing or AWS debug logging around credentials. Register dynamic tokens with GitHub masking before exporting them, and bind assumed-role token lifetime to the role session.
