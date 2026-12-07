# WSIEG1 family import qualification

The default 36-field WSIEG1 record still constructs the native Core governor:
two secondary-host fields followed by 34 constants. There is no new alias,
record schema, machine mapping or default runtime selection. Both repositories
use Core 1.6.2-SNAPSHOT.

The explicit family replacement retains primary and optional passive-secondary
IDs, names, categories, activity, all constants and physical hosts. One primary
row integrates six coordinates; the LP binding integrates zero. Equations,
state ownership, receiving corrections and lifecycle mapping are documented
in the private Core `docs/dynamic-models/java-first-wsieg1.md`; no equation
implementation is duplicated here.

`DynamicParameterValidator` preserves native primary identity and the existing
passive-shaft policy. `PsseGovernorBsgProcessor` resolves either binding to one
owner, applies the existing initialized-travel cap once and preserves
APPLIED/UNCHANGED/NORMAL/DUPLICATE_OWNER reporting. HP-first and LP-first rows
are both covered. LCFB1 continues to use the primary reference.

Focused verification passes eleven distinct checks: eight new integration
cases, two existing shaft-initialization methods and one prepared-exciter
measurement method. Four maintained records, lower-case spelling, exact field
count, metadata, ordinary/default/staggered execution, faults, reference events,
lag bypasses, deadbands and initial travel limits retain complete native/family
histories and physical samples exactly. Validation includes inactive primaries;
BSG compares every state/history except the intended effective-upper-limit
change. All imported fixtures remain unchanged.

The initial gate passed eight checks. Three methods alone reran after invalid
typed test profiles and temporary filename identity were corrected; their
original sources and failures are retained. No production equation, imported
record, reference artifact or acceptance threshold changed for those fixes.
No full Core/Plugin suite or independent reference campaign was repeated.
Core's 31 focused physical cases and 64 zero-byte allocation profiles are
separate evidence, not an elapsed-performance claim. Exact tested Core JAR
bytes remained stable throughout these Plugin runs.

This qualifies the migration port against its native oracle. Existing independent
reference discrepancies remain open; the model is not promoted to VERIFIED.

Paired Core physical port: `1a21f40e4ccdd3a68852e0e902458c3c16d8bda4`.
