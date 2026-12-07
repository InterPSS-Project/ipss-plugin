# Java-first PSS2C import and consumer acceptance

Core physical implementation 4f66d810c, with the PSSSB observation correction
45b9e4bf7, supplies the equation-family PSS2C through the existing
1.6.2-SNAPSHOT artifact contract. Both Plugin and Core retain that version.
Model equations, block-diagram mapping, state coordinates and physical
auxiliary histories are documented in private Core's
docs/dynamic-models/java-first-pss2c.md. Plugin owns record decoding and binding.

## Import and selection

The existing addPss2c builder still returns Ieee2016PSS2CStabilizer. The default
implementation, argument order, admission rules and parser are unchanged.
Native PSS2C and the PSS2CU1 wrapper keep their existing allocation checks;
native imports continue to select terminal electrical power for measurement
and activation. Native records supply zero TPGFILT; typed data may configure
this extension explicitly. Imported data are not corrected in place.

Explicit family selection in the consumer tests calls Pss2cModels.install
with DynModelSelector's PSS2C family choice. Replacement preserves identity,
name, category, status, reference point, source data, one, resolved measurement
buses and the terminal-power option. No global builder default changes.

The only production Plugin edit maps Pss2cPhysicalController to its retained
canonical model identity in DynamicParameterValidator. PSS2C remains uncovered
by that validator, exactly as before; the change does not introduce screening,
receive data, adjust parameters or report new model coverage.

## Focused verification

Receipt java-first-pss2c-plugin-v2 passes 18 selected cases, with zero failures,
errors or skips:

- Eight new PSS2C consumer tests cover both record spellings, metadata,
  three physical profiles on both ordinary solvers under flat/fault operation,
  unchanged reference-input traces, status/activation/receiving events,
  compensated frequency and filtered power, remote derivative/frequency
  bindings, named/recorded channels, canonical validation, malformed wrapper
  rejection and explicit staggered rejection.
- Six existing builder/parser cases retain imported values, correction
  behavior, wrapper allocation and native terminal-power/compensation checks.
- Two existing reference-trajectory cases execute unchanged, including their
  data and acceptance thresholds.
- Two affected PSSSB consumer cases check manual observations with either
  optional second washout at zero and unchanged canonical validator behavior.

The traces compare model output and semantic signals, aggregate named states,
accepted filtered power and activation, machine/network/exciter channels and
recorded publication exactly. Remote derivative traces are flat checks;
independent derivative-fault acceptance is not inferred.

The installed library SHA-256 is
0bd5dc0b065dab6afc3c20e6297b6ac4ad1b11f574992cdf102f17d149a26dc0;
the test artifact is
40b4abe98a30538af7bea2ed127884bd01ef8c229f9c4b5f3af5f7bed140d9ca.
These are already qualified, packaged Core bytes; installing them did not
rebuild or rerun Core tests. The accepted receipt binds Plugin source, fixture
and runtime identities. External numerical JARs match the previous PSSSB
receipt. Maven regenerated the TestConfig-only utility JAR container; both
container identities are recorded without an identical-container claim.

A wrong-checkout preflight rejected before Maven. The first actual attempt
found a test-only call to a nonexistent legacy remote-source accessor before
any tests ran; the test now inspects the existing resolved buses instead.
Those attempts are retained separately. The accepted tests execute once.

Only affected classes and consumers run; no full Core/Plugin suite is repeated.
Owned numerical jobs use CPUs 0-7 and 16-23, with no application timing claim.
New-engine, independent auxiliary/units qualification, performance/release,
CML retirement and SIMD gates remain separate. Plugin-only models stay deferred.
