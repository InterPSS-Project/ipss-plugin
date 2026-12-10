# Imported IEESGO/IEESGOD engine qualification

`JavaFirstIeesgoEngineIntegrationTest` checks actual PSSEMultiFileLoader
receiving of eleven-field IEESGO and fourteen-field IEESGOD on GENROU. The
extended SMIB fixture stays unchanged; a temporary short record retains its
eleven-field prefix. Both schemas run flat without constructing a retained
controller graph. Fault trajectories meet the unchanged 5 ms engine envelope
on both retained modified-Euler references: angle .01 rad, speed 1e-4 pu,
voltage 1e-3 pu, field .03 pu and published shaft PM .005 pu. Positive shaft
movement is required. Exact adapter port parity is a separate gate.

Eight selected Plugin checks pass on the exact qualified Core 1.6.2 artifacts,
including existing SEXS/BBSEX1 engine consumers. Core qualification covers
136 affected cases: 11 final engine tests and 125 unchanged native/equation/
boundary/port, existing governor-engine and recording cases. Only the IEESGO
class reran after correcting a one-ULP exact-bit receiving expectation to the
existing 1e-14 analytical receiving tolerance. The failed assertion is retained.
No numerical implementation, source value, sample time or trajectory gate
changed. Source/runtime/class identities bind reused evidence; installed JAR
classes match both Core runs exactly.

Core's `docs/dynamic-models/java-first-engine-ieesgo.md` maps the five-state
steam block diagram, machine/turbine bases, inverse receiving and auxiliary
gain, upstream demand clamp, ordered turbine weights and six native observation
labels. The engine gate includes all 125 none/TGOV1/GAST/HYGOV/IEESGO row
profiles, independent seven-state swing/governor RK4 dynamics, sparse/dense
faults, limits/bypass, second-order refinement and full rollback/replay.
Physical simultaneous engine inputs and from-start correction are separate
from the retained captured-input adapter and legacy corrector protocol.

Local receipts under Core's `.verification-build` are
`java-first-ieesgo-engine-v1`, `java-first-ieesgo-engine-v2`,
`java-first-ieesgo-engine-artifacts-v1` and `java-first-ieesgo-engine-plugin-v1`.
No broad catalog/reactor or performance comparison reran. Wider governors/PSS,
delay owners, systems/actions and release gates remain open. Pending PSS2A
work is excluded from the qualified source and artifact.
