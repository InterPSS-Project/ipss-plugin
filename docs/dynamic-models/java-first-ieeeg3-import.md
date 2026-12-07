# IEEEG3 / IEEEG3D family import qualification

Native import remains the default. IEEEG3 has 14 real fields; IEEEG3D has 17,
adding dbH, dbL and Trate. IEEEG3DU remains the established alias. The short
record supplies zero defaults for those three values. No catalog/schema,
parser cardinality, maintained fixture or production dependency changed.
Core and Plugin use 1.6.2-SNAPSHOT.

Explicit family replacement preserves ID, native name/category, active status
and receiving-bean identity, with one four-state row per machine. Equations,
block-diagram mapping, receiving phases and physical observation boundaries
are documented in private Core `docs/dynamic-models/java-first-ieeeg3.md`.
They are not duplicated in the adapter.

The validator retains the existing Ieee1981Type3HydroGovernor uncovered
identity, including inactive handling. BSG retains the qualified gate-based
cap for IEEEG3 only, including APPLIED/UNCHANGED and duplicate reports.
IEEEG3D/DU retain NORMAL/UNSUPPORTED_MODEL outcomes. LCFB1 still reads the
native inherited zero compatibility reference, distinct from the actual speed
reference. Inactive Pm recording keeps its integer zero representation.

Twelve distinct affected checks pass: ten integration methods and two existing
record-builder methods. Both variants, established alias/lowercase import,
metadata/ownership, receiving corrections, rating/deadband/pilot/travel rules,
three solvers, faults/commands, LCFB1, complete 47-value histories, semantic
outputs and physical machine samples are covered. The tested Core artifacts
stay byte-identical throughout these checks.

The original 0.5 ms fast-time trajectory becomes nonfinite in native
DStabSolverImpl at step 156, time 0.0785 s. A separate four-profile/three-solver
coarse matrix pins exact native/family prefixes and first failure; its other
eleven arms are finite. It does not count the rejected trajectory as accepted.
The finite trajectory matrix uses `min(0.0005,0.5*A11*enteredTw)` seconds,
giving 10 microseconds for the fast case and 0.5 ms otherwise. Duration stays
0.1 s, command times stay 0.015/0.055 s and every sample retains its finite
assertion. Parameters, equations and acceptance thresholds are unchanged.

Reports and source snapshots retain the initial coarse nonfinite failure and
the rejected assumption that all ordinary coarse solvers must fail. Acceptance
combines ten passing v1 methods, the resolved trajectory method in v2 and the
coarse disposition method in v3. Only corrected affected methods reran; passing
methods were reused. No full Core/Plugin suite or independent reference
campaign was repeated. Core separately passes 40 distinct affected checks and
32 physical zero-byte profiles. These qualify migration equivalence, not an
independent simulator reference or whole-run performance claim.

Independent new-engine/reference, performance/release, CML retirement and SIMD
gates remain open. Plugin-only controllers remain outside this migration slice.

Paired Core physical port: `07e9a7a112acd63ac08e379c84c0ce5aa67e7f74`.
