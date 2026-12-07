# Java-first ST2CUT import and consumer acceptance

Core physical commit 013523aa0 supplies the six-coordinate ST2CUT family
through 1.6.2-SNAPSHOT. Core and Plugin retain that version. Private Core's
docs/dynamic-models/java-first-st2cut.md maps the equations, published diagram,
canonical and native observation coordinates, receiving and voltage histories.
Plugin retains native decoding and physical attachment.

## Preserved boundary

The native record has twenty values:
MODE1, REMOTE1, MODE2, REMOTE2, K1, K2, T1–T10, VSMAX, VSMIN, VCU, VCL.
The catalog accepts ST2CUT and its WSCCST alias, rejects missing/extra values,
and retains the existing deferred machine/exciter prerequisites. Both
measurement buses must resolve before attachment.

Valid import still creates St2cutStabilizer and appends it through the retained
handler. Alternate-profile fixtures deliberately remove the previous controller
before valid re-import. Invalid mode, unresolved first/second remote source,
missing-value and extra-value records preserve an attached family. No catalog,
parser, defaults, cardinality or attachment behavior changes.

Explicit family replacement retains the same immutable St2cutData, identity,
name, category, status, reference point, one and both resolved bus bindings.
The only production Plugin edit preserves St2cutStabilizer as the canonical
uncovered validator identity for St2cutPhysicalController. It adds no new
parameter screening or automatic correction.

## Focused acceptance

Receipt java-first-st2cut-plugin-v1 passes all seventeen selected Maven cases:
twelve new consumers, all four unchanged ST2CUT reference/component cases and
one affected adjacent IEEEST validator-identity case. There are zero
failures/errors/skips. No full Core or Plugin suite runs.

The new consumers cover:

- Native data, metadata, alias and deferred prerequisites.
- Seven input selectors on both ordinary solvers under flat/fault operation,
  with a moving stabilizer output required for active inputs.
- Substituted-lag and algebraic structures, unchanged reference-input traces,
  both resolved remote measurements and the local terminal-voltage gate.
- Fresh receiving, status/reactivation and live public gain publication.
- The real imported rotor's electrical and accelerating-power inputs at
  both stages, after publishing each changed stator-current boundary.
- Canonical validation identity, exact cardinality and unresolved-source
  rejection, six named coordinates and explicit staggered rejection.

ST2CUT mode 3 retains Machine.getPe on the applicable machine base, including
the imported rotor; mode 4 retains accelerating power from the same machine
power. This differs from IEEEST's retained mode-3 terminal-power discriminator.
The fixture uses nonzero stator resistance to distinguish those sources and
does not substitute an extra current solve inside the controller.

Compared channels include all six canonical coordinates and first slopes,
native state observations, selected input signals, recorded output, machine,
network and exciter quantities. The immutable imported record remains unchanged.

The first cached-classpath attempt used the repository root instead of the
test module as its fixture working directory and failed before loading a
network. That attempt is retained. Only the harness working directory changed;
all twelve corrected probes pass before final Maven acceptance. No model
equation, reference fixture, threshold or parser policy changes to fix it.

## Artifact and evidence boundary

The qualified Core JARs are installed directly without rebuilding or rerunning
Core tests. Library SHA-256:
c2c5ea60dc59e5d9268d184b3e478ae6622843b8453c8f07ba804c060b677153.
Test artifact SHA-256:
65b1d08430ede06c937f307875f8e8788ad4114a76ad4b4bffbbe4253c7343e3.

Installed Core bytes remain unchanged through the paired run; source/POM and
runtime JAR identities are retained with the receipt. The only runtime JAR
change from the prior paired IEEEST run is the expected Core library.
Maven compiles one affected production source and two test sources, and only
the selected seventeen tests execute.

Existing independent reference tolerances and input bytes remain unchanged.
Passing their retained component/coarse trajectory contracts does not close
the broader independent source-stack discrepancies documented in private
Core's ST2CUT bypass-observation note. New-engine, performance/release, CML
retirement and SIMD gates remain separate. There is no performance claim.
