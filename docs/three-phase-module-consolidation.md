# Three-phase module consolidation

`ipss.plugin.core` now provides the remaining three-phase Plugin APIs. The move
retains Java package names, public signatures, units, and solver settings.
Existing imports under `org.interpss.threePhase` continue to work.

## Ownership

- `ipss.plugin.core`: OpenDSS, CIM and transmission-file adapters; feeder
  utilities; QSTS study integration and output; transitional distribution OPF
  options, snapshots and result DTOs. These are the 60 production Java files
  previously compiled by `ipss.plugin.3phase`.
- `ipss.test.plugin.core`: the 97 relocated Java test and helper files, their
  resources, feeder fixtures and Python verification helpers. Java packages
  under `org.interpss.threePhase` and `org.interpss.multiNet` remain unchanged.
- External Core: physical three-phase power-flow algorithms, network models,
  dynamic solvers and multi-network algorithms. They remain in Core.
- Optimization: distribution OPF formulation, execution and setpoint application.
  Plugin does not acquire a dependency on Optimization.

`ipss.plugin.3phase` remains in the reactor as an empty compatibility JAR with a
dependency on `ipss.plugin.core` at the same version. Consumers using its Maven
coordinate receive the classes transitively. The compatibility JAR contains no
duplicate classes or logging configuration. New consumers can depend directly
on `ipss.plugin.core`. No Java packages or Maven coordinates are renamed.
Run Maven `clean` before packaging after switching to this layout, so existing
build directories cannot retain classes from the old module.

## Tests and resources

Run three-phase tests from the repository root using the integration module:

```sh
mvn -B -pl ipss.test.plugin.core -am "-Dtest=OpenDSSInlineMatrixRegressionTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
mvn -B -pl ipss.test.plugin.core -am "-Dtest=threePhaseTestSuite,MultiSubNetTestSuite" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

The first command selects parser regression tests; the second selects the legacy
three-phase and multi-network suites. The default reactor verification also
discovers the relocated test classes using the existing Surefire patterns:

```sh
python tools/run_bounded.py --log target/threephase-verify-01.log -- mvn -B "-DargLine=-Xmx2g" clean verify
```

The 225 tracked resource files and 169 tracked feeder-data files retain their
contents. Their new roots are `ipss.test.plugin.core/src/test/resources` and
`ipss.test.plugin.core/testData`. Module-relative paths inside the relocated
tests therefore retain their meaning. The integration CPF test now uses its
local IEEE300 fixture.

Run settings remain in
`ipss.test.plugin.core/src/test/resources/test-config/ipss.plugin.3phase.json`.
The resource basename and JSON keys remain unchanged. See
[test configuration](test-configuration.md) for current configuration rules.
Large benchmarks remain explicitly selected and disabled by default; the
normal regression run does not establish a new 100-feeder qualification.

The source-reactor identity audit accepts an empty compatibility module and
matches old three-phase test identities to their integration-module owner. It
continues to reject missing tests, new skips, new failures and identity collisions.

Study documentation, figures and historical reports now live under
[`docs/three-phase`](three-phase/README.md). The original design note is archived
under `docs/three-phase/legacy`. Historical matrix snapshots are preserved under
`ipss.test.plugin.core/src/test/resources/threephase-reference/matrices`.
For old commands, select `ipss.test.plugin.core` instead of
`ipss.plugin.3phase`, resolve fixture paths from the integration module, and use
the current matching Core version. Retained benchmark results are not rerun or
reinterpreted by this source relocation.
