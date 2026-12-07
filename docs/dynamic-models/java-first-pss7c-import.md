# PSS7C native/extended records and Core family acceptance

The existing DStabNetworkBuilder.addPss7c keeps its 38-value native layout
(six integer ICONs and 32 CONs) and 39-value typed extension. Its default
construction, native return type and attachment are unchanged. The native
catalog does not admit the extension's inserted power-filter time.

| Boundary | Meaning |
| --- | --- |
| Native indices 36/37 | Xcomp / Tcomp; Tpgfilt is zero |
| Typed indices 36/37/38 | Tpgfilt / Xcomp / Tcomp |
| Native width 37 or 39 | Strict/lenient rejection preserves the attached family |
| Invalid typed width or missing machine | Null result without replacement |

Explicit private Core selection uses Pss7cModels.install with PSS7C. It keeps
the immutable data record, identifier, name/category/status, reference metadata,
public output and resolved input buses. Speed/electrical/accelerating-power
inputs ignore remote identifiers; frequency/voltage/derivative inputs select
the configured bus and compensation uses the machine terminal. The importer
keeps the existing second-input selector boundary; no extra imported signal is
introduced. Invalid remote identifiers on unit-local signals remain ignored.

Core's docs/dynamic-models/java-first-pss7c.md maps the consulted diagram,
all twenty coordinates, nineteen named observations, parameter order/units,
49 physical-memory columns, histories and sampling/publication rules.
Plugin copies no model equation or integration law. The physical adapter
explicitly selects RETAINED_WHOLE_SUM, preserving the retained implementation's
Ks3 placement for benchmarking. The pure equations default to the documented
lower branch. Native records gain no new field and the legacy oracle is
unchanged. This distinction must remain visible: the existing independent
case has Ks3=1 and cannot settle nonunity gain-placement dynamics.

The validator recognizes the family as Ieee2016PSS7CStabilizer and preserves its
explicit uncovered status without receiving or altering raw data. Cold named
state access still fails before receiving, matching the retained owner. This
is identity preservation, not added parameter-validation coverage.

## Paired verification (2026-12-07)

Receipt java-first-pss7c-plugin-v1 passes **22 selected cases**, zero failures,
errors or skips: eleven new consumer tests, five existing PSS7C builder tests,
three native-schema tests, one unchanged native full-solver reference and two
affected PSS6C validator/metadata consumers. Core physical commit e269103f4 is
paired with these exact installed 1.6.2-SNAPSHOT artifact SHA-256 values:

- Library: e76c9a607be14a05b3a40b27b6382d5c7109bfcd59f79e74cc50fa825bf4b3c2.
- Test artifact: 9ccfcb7345e83ceb01350e417a0b063137b19516507c7d02a540905e0c26dd32.

Installation copies the qualified bytes without rebuilding or repeating Core
tests. That physical receipt passes 51 PSS7C and 42 directly affected PSS6C
methods; 48 allocation profiles per owner measure zero bytes. The kernel has
its separate accepted 28-method/32-profile receipt. Retained controller/data,
kernel and common integration bytecode remain unchanged.

Both ordinary solvers compare flat/fault trajectories, signed/bypassed and
heterogeneous ramp configurations, compensation/remote derivatives, public
writes, inactive/reactivation, all twenty active/committed/trial coordinates
and first slopes, nineteen named observations, committed power, latch,
raw/gated output, machine/bus/exciter and recording channels. Source arrays
remain independent and native/typed tails retain different power-filter
semantics. The exact native reference inputs are paired in both solvers;
the unchanged independent checker retains its boundary/output/nineteen-state
tolerances. Other profiles are port checks, not new independent acceptance.

Source, fixture, embedded-reference and runtime JAR identities bind the receipt.
Only affected classes/methods run; no full Core/Plugin suite. Heavy work uses
CPUs 0–7 and 16–23 on the shared host, with no application timing claim.
The ledger advances to **102/173 ports**, **9/15 stabilizers**, **71 remaining**.
Native 30-value PSS5C is next; it remains separate from typed PSS5C.
Independent nonunity-Ks3/new-engine, performance/release, CML retirement and SIMD
gates remain open. Plugin-only controllers stay deferred.
