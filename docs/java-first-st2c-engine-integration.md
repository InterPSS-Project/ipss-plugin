# ST2C physical engine import qualification

Core and Plugin remain aligned on 1.6.2-SNAPSHOT. Plugin owns the native 25-field
DYR decoding; Core owns the vendor-neutral six-state graph, physical receiving,
prepared network bindings and execution. Native factory defaults are unchanged.

The paired Core model map is `docs/dynamic-models/java-first-engine-st2c.md`;
receiving and independent analytic/RK4 references are linked there. Model blocks
and raw coordinates remain sensor VSENSE, integral PID_I, derivative PID_D_LAG,
regulator VR, field FIELD and feedback FB_LAG. Native named `EFD` is raw FIELD;
physical `Exciter Efd` is the published output, including algebraic bypass.

`JavaFirstSt2cEngineIntegrationTest` adds four qualified import checks:

- Strict original-record receiving remains flat without native initialization.
- Original-record faults meet unchanged angle .01 rad, speed 1e-4, bus voltage
  1e-3 and physical EFD .03 against both retained solvers.
- Three explicitly typed variants cover loaded supply, all time bypasses and
  loaded TE=0 under the same fault limits; the original DYR is never rewritten.
- A nonunit machine-voltage case separates normalized provider sensing from
  physical terminal phasors and machine-base current, while LADIFD remains
  exciter-base. The reverse EFD edge publishes the physical controller output.

These tests use the original reference study interval of 0.5 ms. They cover the
admitted zero-IEEEVC provider profile; unknown providers, nonzero IEEEVC and
unsupported active stabilizers remain explicit Core preparation rejections.

Fourteen selected Plugin tests pass: four new engine checks, seven native
`St2cExciterTest` cases, one exact 25-field catalog check and two existing
independent-native SMIB reference cases. The latter remain a separate native
reference claim. The observer initially expected only one reference case;
saved XML corrected the count to two without any numerical rerun. Maven itself
reported fourteen passing tests, zero failures/errors/skips.

Exact installed Core library/test JAR entries match the tested isolated output,
and the Plugin classpath has one Core owner. Core installation skipped tests;
only these affected Plugin classes ran. No broad catalogs, unrelated allocation
tests or performance measurements were repeated. Core receiving, native parity,
independent component and allocation evidence is reused by class/runtime identity.
The Core network gate additionally qualifies fifteen flat/fifteen fault profiles,
coherent phasors, unchanged unselected layouts, dense/sparse, exact replay,
rollback, source freezing, invalid-point recovery and typed recording.

Receipts reside in the paired Core ignored verification directory:
`java-first-st2c-engine-network-v1/v2/v3`,
`java-first-st2c-engine-artifacts-v1`, `java-first-st2c-engine-plugin-v1`,
and `st2c-engine-paired-qualified.json`. Historical failed mixed Core fixtures
and the Plugin observer-count correction remain retained. This scoped model
adoption leaves broader compensation, stabilizer, performance and release/CML
retirement gates open; Plugin-only controllers remain outside this migration.
