# PIDGOV/PIDGOVD family import qualification

Native import remains the default. PIDGOV has 21 fields; PIDGOVD/PIDGOVDU has 24.
Feedback is an integer ICON. The two additional deadbands and turbine rating
are supplied only by the 24-field variant; PIDGOV retains zero defaults. No
parser tolerance, catalog alias, schema, maintained fixture or dependency
contract changed. Core and Plugin use 1.6.2-SNAPSHOT.

Explicit family replacement retains ID, native name/category and receiving
bean identity, with one seven-state row per machine. Equation implementation,
block mapping and physical sampling/accepted-history boundaries live in private
Core `docs/dynamic-models/java-first-pidgovd.md`; they are not duplicated here.

The validator preserves the existing PssePidgovdGovernor uncovered identity,
including inactive handling. BSG retains NORMAL/UNSUPPORTED_MODEL outcomes.
LCFB1 keeps its existing reference fallback. This migration adds none of these
unsupported native capabilities.

Eleven focused checks pass: nine new integration cases and two existing
record-builder methods. Both records, established alias/lowercase import,
metadata/bean ownership, rating, receiving corrections, bypass/deadband/curve/
limit profiles, both ordinary solvers, staggered, faults, reference/auxiliary
commands, semantic keys and complete 42-value histories are covered. The native
local-resolution ceiling is retained: a specific unsupported prepared profile
still rejects with the same message/state. It is not counted as a successful
trajectory.

The first synthetic helper wrote integer Feedback as 1.0; strict import correctly
rejected it. The fixture serializer was corrected, the nine new cases reran,
and the two already-passing builder methods were retained. Original failure
reports/sources remain saved. No parser, production equation or threshold was
changed for that correction. No full Core/Plugin suite or independent reference
campaign was repeated.

Core separately passes 39 distinct affected checks and 32 physical zero-byte
profiles. Exact tested Core 1.6.2 JARs stayed unchanged throughout Plugin runs.
These are migration-equivalence and allocation results, not independent
simulator qualification or a whole-run performance claim. Broader engine,
reference, release, CML-retirement and SIMD work remains open.

Paired Core physical port: `524718cfb50455e1124b9843b709bdf146c56bbf`.
