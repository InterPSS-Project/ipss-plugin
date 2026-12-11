# ST5 physical engine import qualification

Core binding commit ff4a36f790e99882ea2ca8240674a7e53dee845b; Plugin source snapshot recorded in the paired
commit receipt. Both use 1.6.2-SNAPSHOT. The Core model pages
docs/dynamic-models/java-first-engine-st5{,-receiving,-reference}.md map all
eight raw states, three compensated paths, physical bases and typed views.

The importer retains its native/default controller selection. The new engine
explicitly receives the imported ST5B, ESST5B or ST5C without native numerical
initialization. ST5B/ST5C use the original supplied DYR files; ESST5B is a
temporary copy of ST5B reordered into the existing eighteen-field schema.
No supplied fixture, parser schema, parameter order or factory default changes.

Four imported-engine methods cover three flat studies, eighteen fault studies
(three runtime names, original/bypassed/short-field typed variants and both
retained solvers), and six off-base provider/current studies. At 0.5 ms, every
fault compares angle .01 rad, speed 1e-4, physical bus voltage 1e-3 and physical
EFD .03 at all 1,001 samples; response movement is asserted separately. There
are no event-side exclusions in these engine comparisons.

Every native source is explicitly configured with the same nominal step as the
engine before initialization. Prepared T1 equality is checked for each solver.
This is necessary because DStabSolverImpl does not configure the nominal policy
itself; its unconfigured short ST5B would retain a lag while the prepared engine
bypasses it. The original Core mismatch remains in its diagnostic receipts.
Entered short T1 remains unchanged; no equation, parameter fitting, numerical
gate or solver-default change is introduced.

The physical binding uses supported zero-IEEEVC normalized sensing, separate
uncompensated VBUS for potential-source limits, and exciter-base LADIFD with no
extra conversion/speed multiplier. The off-base study proves the sensing and bus
values differ. ST5 requires no appended GENROU phasors; its isolated imported
network retains the seven-output layout. The source's raw states/reference and
numerical fields remain uninitialized, while its family has all 24 typed views.

Twenty affected Plugin cases pass without skips/failures/errors: the four new
engine methods, one existing source-specific catalog method, five ST5B builder/
equation tests, seven ST5C builder/equation tests and three existing independent
reference tests. The latter retain all original input files, steps, tolerances
and near-event policies. The broad port-comparison catalog and unrelated
allocation/full-reactor suites are not repeated. Core independently qualifies
eleven selected network/regression methods, including 42 flat and 42 fault
profiles, both solver references, mixed families, active stage-point field
bounds, all 48 two-row typed views and rollback/replay.

Installed Core output was already tested before install, so installation skips
tests. Every class entry in the installed library/test JAR matches qualified
output, and each accepted Plugin report has exactly one Core-library owner.

* ipss.core.lib SHA-256: 0df835d345605c4d9124bcf7d9aa496ca2df3db9b0efc7522289cbf352e0e909
* ipss.core.test SHA-256: 72fec63705ec4284afbc16af07ae509b5e3630ad301dcf7cf3c0d04e03ec272f

Ignored evidence in the paired Core checkout:
java-first-st5-engine-network-v1 through v3, st5-engine-qualified.json,
java-first-st5-engine-artifacts-v1, java-first-st5-engine-plugin-v1 and
st5-engine-paired-qualified.json. Core retains the initial fixture/policy and
projection-epoch failures and their diagnostic outputs; numerical sources and
accepted bounds stay unchanged. No whole-run speed claim follows. Wider
provider/stabilizer profiles, other models' accuracy decisions and broader
migration release remain open.
