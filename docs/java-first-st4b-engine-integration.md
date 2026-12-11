# ESST4B physical-engine import qualification

The existing native ESST4B record attaches its Core model through the unchanged
strict importer. The opt-in physical engine prepares that attachment directly;
Plugin contains behavioral integration checks rather than model equations.
The original seventeen constants, alias set, builder and fixtures are unchanged.

`JavaFirstSt4bEngineIntegrationTest` checks the original record and six explicit
typed profiles using the same 1 ms study interval as the existing retained-port
integration case. Profiles cover both PI limit conventions, dynamic sensing,
field feedback, bypassed lags, pure proportional paths, short-time coefficient
preparation and compound-current supply. Every ordinary profile is compared
against both retained modified-Euler solvers for 0.5 seconds with an aligned
fault. Complete trajectories retain angle 0.01 rad, speed 1e-4 pu, voltage
1e-3 pu and field 0.03 pu bounds. All fourteen comparisons pass.

The original record also receives and stays flat without native block
initialization. Three off-base profiles distinguish normalized sensing from
physical terminal supply, check initial system current against the solved
power-flow point, and verify current/field bindings throughout the fault.
An explicit minimum-time multiplier profile independently checks its prepared
group and immutable coefficient snapshot. That cold-policy profile is separate
from the fourteen ordinary retained-solver comparisons; it does not claim
preservation of retained accepted-rate local history.

Two existing checks also execute: strict mapping of all seventeen constants,
and unchanged record cardinality/alias metadata. All seven selected methods
pass without failures, errors or skips. Maximum complete-trajectory errors are
angle 0.000249863 rad, speed 3.96618e-6 pu, voltage 0.000108577 pu and field
0.00349717 pu. No gate, coefficient, reference fixture or waveform was fitted.

The actual runtime uses the qualified 1.6.2-SNAPSHOT Core artifacts from Core
checkpoint `d0819324c6e0c086fbb60df53a93af36242bbaaa`. Library SHA-256:
`a0c88c83cb689e2caa084ec3fb299cf344cdf289ca8157b8696a882321765897`.
Test artifact SHA-256:
`5bdcc19d1627e77532905d8f5a3a5582e7068d3a1006a794d1e521694925fa5c`.
Installation skips tests and preserves the qualified compiled-class bytes.
Runtime JARs and selected test/fixture identities stay unchanged during the
accepted checks. Only this new test and document are added in Plugin.

These are functional import/engine checks. No broad regression catalog or
unrelated allocation suite was repeated, and no performance or whole-plan
completion claim follows. Model diagram/equation/reference evidence remains
in the paired private Core documentation. Wider systems, retained local-policy
replacement and release/retirement remain separate gates.
