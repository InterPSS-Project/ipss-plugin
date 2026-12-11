# Imported DC-exciter engine qualification

`JavaFirstEsdcEngineIntegrationTest` receives the original ESDC2A, ESDC1A,
DC1C and DC2C fixtures with strict import. It preserves native Switch versus
typed SPDMLT, checks flat initialization without retained controller-state
mutation, and compares faults on both DStabSolverImpl and
DynamicSimulationSolverBase. Original 5 ms bounds remain angle .01 rad,
speed 1e-4 pu, voltage 1e-3 pu and published field .03 pu, with a required
nonzero field response. No fixture or record schema changes.

Eight affected Plugin cases pass on exact installed Core 1.6.2 artifacts:
the two four-record DC cases plus six existing SEXS/BBSEX1 cases. No full
Plugin/Core catalog is rerun. Core qualifies 41 affected cases and reuses
32 unchanged cases after its final nine-case ODE addition, using exact
source/class/runtime identities rather than repeating those tests.

Core's `docs/dynamic-models/java-first-engine-esdc-family.md` maps selected
GENROU sensed VT, physical VBUS, state Speed and reverse required-EFD bindings
to the five-state DC diagram. Its separate receiving adapter preserves native
time corrections, cold limiter-presence snapshots and source freezing. Runtime
rates, algebraic field solves, limit order and projection remain delegated to
the original equation component; no native initialization/output/step callback
runs. Required output overrides stale retained EFD0 setup metadata.

Coverage includes all 49 supported two-row exciter combinations, twelve
original/mixed DC fault configurations, exact native/family references,
unchanged engine envelopes, sparse/dense agreement, public replay, private
post-corrector rollback, voltage-base separation, source/limiter freezing,
six-channel recording and original-profile refinement. An independent
five-state controller ODE uses manufactured voltages/speed and its own
0.1 ms RK4 reference. That is not a full independent GENROU/network or external
simulator reference. No numerical threshold, source data or sample is fitted.

Local Core receipts are `java-first-esdc-engine-v1`, `v2`,
`java-first-esdc-engine-artifacts-v1` and `java-first-esdc-engine-plugin-v1`
under `.verification-build`. Pre-package classes match installed artifacts;
Plugin runtime and original fixture bytes stay fixed. Pending PSS2A code and
nested classes are excluded; its working delta is preserved. The setup-only
source-isolation preflight needed shared-list normalization before validating
that unchanged delta; no numerical/test gate changed.

This closes the exercised native DC-family adoption. Arbitrary limiter/PSS/
governor compositions, wider machine/system/external references, whole-run
cost/performance, release and CML retirement remain open. No full reactor,
allocation or elapsed-performance campaign is added.
