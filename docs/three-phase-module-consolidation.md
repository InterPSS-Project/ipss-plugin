# Three-phase module consolidation

`ipss.plugin.core` now provides the remaining three-phase Plugin APIs. The move
retains Java package names, public signatures, units, and solver settings.
Existing imports under `org.interpss.threePhase` continue to work.

## Ownership

- `ipss.plugin.core`: the 42 OpenDSS, CIM and transmission-file adapters,
  feeder utilities, QSTS study integration and output classes. Their public
  package names are unchanged.
- `ipss.test.plugin.core`: the relocated Java tests and helper files, their
  resources, feeder fixtures and Python verification helpers. Java packages
  under `org.interpss.threePhase` and `org.interpss.multiNet` remain unchanged.
- External Core: physical three-phase power-flow algorithms, network models,
  dynamic solvers and multi-network algorithms. Core also owns the overhead-line
  constants, phase/neutral reduction, transformer terminal-admittance assembly,
  and shared PV power/capability calculations formerly embedded in adapters.
- `ipss.optimization.algo`: the 18 distribution OPF API, option, snapshot and
  result classes, plus formulation and execution. Their Java names under
  `org.interpss.threePhase.opf.dist` remain unchanged. Network extraction and
  setpoint application remain in `ipss.optimization.plugin`.
  Plugin does not acquire a dependency on Optimization.

`ipss.plugin.3phase` remains in the reactor as a compatibility JAR with a
dependency on `ipss.plugin.core` at the same version. Consumers using its Maven
coordinate receive the adapter classes transitively. The compatibility JAR keeps only
a marker class (`CompatibilityArtifact`)—no duplicate adapters or logging configuration. New consumers can depend directly
on `ipss.plugin.core`. No Java packages or Maven coordinates are renamed.
Run Maven `clean` before packaging after switching to this layout, so existing
build directories cannot retain classes from the old module.

Distribution OPF callers must also declare `org.interpss:ipss.optimization.algo`,
or the `ipss.optimization.plugin` integration artifact which depends on it.
The compatibility JAR deliberately does not introduce an Optimization dependency
into Plugin. A dependency on `ipss.plugin.3phase` alone no longer supplies the
distribution OPF contracts. The new Optimization dependency replaces that use;
the Java imports do not change.

## Numerical boundary and versions

`OpenDSSLineGeometryParser` converts conductor records into
`OverheadLineConstants.Conductor`; Core calculates impedance and capacitance.
The existing per-mile units, 60-Hz constants, resistance-mode switch and missing
radius fallback are preserved. Capacitance remains nF/mile until the adapter
converts it to branch admittance; it must not be converted twice.
`OpenDSSLineParser` delegates service-loop neutral reduction to
`PhaseLineMatrixReduction`, while keeping syntax, phase labels and import policy.

`OpenDSSTransformerParser` keeps terminal identities, connection-token mapping
and excitation-winding selection. Core's `ThreeWindingTransformerAdmittance`
computes the physical winding admittances and terminal matrix products.
`OpenDSSPVSystemParser` and `OpenDSSTimeSeriesData` share Core's
`PvPowerCalculator`; curve lookup, profile indexing and input defaults stay in
the adapters. The extraction does not change those policies or solver settings.

These APIs require the matching Core and Plugin `1.6.3-SNAPSHOT` development
line. Optimization is `0.7.1-SNAPSHOT`, with matching Core/Plugin dependencies.
Build/install Core first, Plugin second and Optimization third. Local validation
may override these properties with a unique snapshot suffix to avoid replacing
another checkout's cached artifacts. Maven snapshot reads use the existing
`codeartifact-snapshots` server ID and its environment-based credential entry.

`ThreePhaseArtifactOwnershipTest` verifies the adapter/Core runtime class owners
and that Plugin does not load distribution OPF contracts. Optimization's
`DistOpfContractOwnershipTest` verifies that all 18 contracts come from its
algorithm artifact exactly once.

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
python tools/run_bounded.py --log .verification-build/threephase-verify-01.log -- mvn -B "-DargLine=-Xmx2g" clean verify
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
