# ST6B / ESST6B physical engine import qualification

Core binding commit ef750d10d610523eb14a77d0301040b64dda4eea. Both checkouts and tested artifacts use
1.6.2-SNAPSHOT. Core docs/dynamic-models/java-first-engine-st6b.md and its
receiving/reference companions map the five raw coordinates, PID/feedback/
current-limit diagram, physical bases, receiving and typed output labels.

The new test receives original ST6B and temporary ESST6B records into separate
families without initializing native numerical state. ESST6B retains its distinct
17-field order and absent derivative parameters. Original DYR/RAW inputs,
strict schemas, factory defaults and native controller selection are unchanged.

Four methods cover two flat studies, twelve fault runs (two names x original,
bypassed and short-time variants x both retained solvers) and four off-base
provider/current studies. Every 0.5-ms fault trace compares all 1,001 samples:
angle .01 rad, speed 1e-4, physical voltage 1e-3 and physical EFD .03, with
separate response-movement assertions and no event-side exclusions. Native
controllers explicitly receive the same nominal interval as the engine;
prepared TR/TG/TS and uncorrected TDA are asserted after either solver starts.

GENROU normalized VT feeds EC and EC_RATE, physical bus magnitude feeds VBUS,
exciter-base LADIFD feeds IFD and EFD returns to receiving and field publication.
Off-base runs prove normalized sensing differs from physical supply. The
isolated network retains seven GENROU outputs. All 17 typed declarations are
present; Core separately tests both EField and EFD display aliases over one
stored output. No native numerical callback or extra base/speed conversion is
added. Wider provider, compensation and active-stabilizer scopes remain open.

Fourteen selected Plugin cases pass: the four new engine methods, one existing
catalog/cardinality method, eight native builder/equation tests and one existing
independent SMIB conformance test. Their original tolerances, steps, fixtures
and event policies remain unchanged. A retained first compile failure called
another model's snapshot accessor; only the test helper was corrected, and no
solve ran in that attempt. The full native/family port replay and unrelated
Core/Plugin/allocation catalogs were not repeated.

Core independently qualifies ten selected methods, including 42 flat and 42
fault profiles against both retained solvers, mixed-family rows, sparse/dense,
raw-history checkpoint replay, private failed-step/caller-edit rollback,
active PID/current stresses and 34 two-row typed views. Two initial errors are
retained: shared stored-column aliases needed the independently committed
recording fix, and the fixture needed to restore caller-owned parameters before
public history restore. Only the two affected Core methods reran. Primitive
receiving, 640-configuration reference and allocation evidence remains bound by
unchanged class/runtime identities.

Installation skips passed tests. Every installed library/test JAR class entry
matches tested output, and every Plugin report has one Core-library owner.

* ipss.core.lib SHA-256: 7036f324976f25dfcac14134b9350473029a10bd88ee306b50ae33f028025bea
* ipss.core.test SHA-256: 16375a02321e74ef3a3666bf3e9f54603cc4399e603e026a9614f09d53541c5e

Local Core receipts st6b-engine-qualified.json, st6b-engine-paired-qualified.json
and java-first-st6b-engine-plugin-v1/v2 retain source, class, runtime and failed
attempt identities. No whole-run performance or full migration completion claim
follows. Wider system/performance/release gates and earlier model accuracy
questions remain open.
