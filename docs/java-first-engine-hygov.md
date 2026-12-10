# Imported HYGOV/HYGOVD engine qualification

`JavaFirstHygovEngineIntegrationTest` checks actual PSSEMultiFileLoader
receiving for the maintained twelve-field HYGOV and fifteen-field HYGOVD
SMIB fixtures, unchanged. Both schemas run flat without initializing retained
hydro coordinates. Fault trajectories meet the existing 5 ms engine envelope
on both retained modified-Euler references: angle .01 rad, speed 1e-4 pu,
voltage 1e-3 pu, field .03 pu and published shaft PM .005 pu. Positive shaft
movement is required. These tolerance gates are separate from exact adapter
port parity; no source value, sample time or threshold was fitted.

Eight selected Plugin tests pass on exact qualified Core 1.6.2 artifacts,
including existing SEXS and BBSEX1 engine consumers. Core qualification covers
103 affected cases: 11 final engine tests plus 92 unchanged native/equation/
port/boundary, existing governor-engine and shared-recording checks. Only the
enhanced engine class reran; production-class/source/runtime identities bind
the reused evidence. Installed JAR classes match both passing Core runs.

Core's `docs/dynamic-models/java-first-engine-hygov.md` maps the water-column
block diagram, machine-base receiving, configured positive-time multiplier,
committed demand projection, physical PM and four native stored observations.
Its engine evidence includes all 64 none/TGOV1/GAST/HYGOV row combinations,
an independently written six-state swing/filter/servo/water RK4 reference,
limits/bypass, refinement, sparse/dense faults and full rollback/replay.
Retained controllers preserve their cached-power observation sequence.

Local paired receipts under Core's `.verification-build` are
`java-first-hygov-engine-v1`, `java-first-hygov-engine-v2`,
`java-first-hygov-engine-artifacts-v1` and `java-first-hygov-engine-plugin-v1`.
No broad catalog/reactor or performance comparison reran. Wider governor/PSS,
delay-owner, system/action and release gates remain open. Pending PSS2A work
is excluded from the qualified source and artifact.
