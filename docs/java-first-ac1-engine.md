# Imported rotating AC1 exciter engine qualification

`JavaFirstAc1EngineIntegrationTest` receives the original ESAC1A, EXAC1 and
EXAC1A records with strict import. It checks flat operation without native
CML initialization and fault trajectories on DStabSolverImpl and
DynamicSimulationSolverBase. The original 5 ms bounds remain angle .01 rad,
speed 1e-4 pu, voltage 1e-3 pu and published EFD .03 pu, with a required
nonzero field response. Fixture values and cardinality are unchanged.

Eight affected Plugin cases pass: two three-record AC1 cases, four existing
SEXS/generic engine cases and two existing DC-family cases. They use exact
installed Core 1.6.2 artifacts with unchanged runtime bytes. Core passes 43
affected cases in one selected run; no full Core/Plugin catalog is repeated.

Core's `docs/dynamic-models/java-first-engine-ac1-family.md` maps GENROU VT,
state speed, LADIFD and reverse required EFD to controller rows. LADIFD is
already the exciter-base current for KC/KD. The physical engine explicitly
feeds its point to stage IFD, rectifier IFD_RECT and EXAC1/EXAC1A IFD_WASH;
retained adapters keep their original epochs. All rates, bounds, rectifier
and held diagnostics remain the original equation graph. EXAC1A keeps loaded
output washout; ESAC1A/EXAC1 keep VFE feedback. No hot native CML callback runs.

Qualification includes all 100 supported two-row exciter choices, nine
original/mixed AC1 fault configurations, exact retained adapters, unchanged
physical envelopes, sparse/dense agreement, public replay, private rejected
corrector rollback, current/voltage bases, frozen source/configuration/limiters,
six-channel recording and original-profile refinement. A separate independent
five-state controller ODE uses its own 0.1 ms RK4 and manufactured voltage,
speed and distinct currents with predeclared state/output bounds. That is not
an independent full GENROU/network or external-simulator reference.

Source, pre-package classes, installed artifacts and runtime hashes bind
receipts `java-first-ac1-engine-v1`, `java-first-ac1-engine-artifacts-v1` and
`java-first-ac1-engine-plugin-v1` under Core `.verification-build`. Pending
PSS2A code and its nested classes are excluded; its original working delta
is preserved. No source profile, numerical threshold or sample is fitted.

This closes the exercised three-model engine adoption. Wider compositions,
machine/system/external references, whole-run cost/performance, release and
CML retirement remain open. No allocation or timing campaign is repeated.
