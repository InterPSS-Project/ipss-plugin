# Java-first PSS2B import and consumer acceptance

Core commit 66a4e61e1 supplies the ordinary PSS2B family and retained-runtime
option guard through 1.6.2-SNAPSHOT. Core and Plugin retain that version.
Private Core's docs/dynamic-models/java-first-pss2b.md maps the diagram,
capacity-specific coordinates, source bases, receiving and accepted histories.
Plugin contains no duplicate model equations.

## Preserved boundary

The parser keeps three exact layouts: 27 legacy typed values, 29 standard
values with both remote fields, and a 31-value typed extension adding A, Ta,
Tb and Ks4. Standard records retain their eight-ramp-coordinate limit,
standard input-lag preparation and accepted-path policy. Typed records retain
their existing algebraic observation policy; larger typed orders remain
separate from standard allocation. The 27-value and standard paths select
terminal electrical power; the typed extension retains its air-gap selection.
Accelerating power retains the same machine power source in every layout.

Import still creates the retained controller. Explicit benchmarking replacement
uses Pss2bModels and preserves the data object, identity, name/category, status,
reference, one, terminal-power policy and resolved bus bindings. No parser,
catalog, default construction, record cardinality or attachment policy changes.
Invalid selectors, missing/extra values, either unresolved remote binding,
remote machine signals and invalid standard ramp allocation preserve an
already attached family.

The only production Plugin change maps Pss2bPhysicalController to the retained
Ieee1992PSS2BStabilizer uncovered-validator identity. It introduces no new
parameter screening or automatic correction. Validation preserves source
data and named histories without receiving the controller.

## Focused acceptance

Receipts java-first-pss2b-plugin-v1/v2 qualify sixteen distinct selected cases:
eleven final paired consumers plus five unchanged cases reused from the first
receipt (two import contracts, two native local-option regressions and one
adjacent ST2CUT validator contract). All execute with zero failures/errors/skips.
The final-source run qualifies the changed consumer class only; the
unchanged import/local/adjacent cases do not repeat. No full Core/Plugin suite
runs.

The new consumers cover all three layouts and metadata, both ordinary solver
flat/fault traces for six selectors, bypass and nondefault output profiles,
both remote measurements, receiving/status reactivation, canonical validation,
invalid-record attachment preservation, named observations and explicit
staggered rejection. A typed product of twelve retains every imported ramp
coordinate on both solvers. A real imported rotor with nonzero stator
resistance distinguishes terminal and air-gap electrical power and accelerating
power at both stages for every record dialect.

Comparisons retain controller coordinates and first slopes, independently
held child inputs/outputs, named/recorded observations, machine quantities,
exciter observations and complex bus voltages/frequencies. Source data stays
unchanged. The native local-option tests retain split-event advancement and
discard-after-endpoint rollback. A selected family rejects that unsupported
option at initialization, before simulation.

## Solver-specific limits

DynamicSimulationSolverBase issues accepted measurement callbacks.
DStabSolverImpl retains its missing-callback limitation: accepted path clocks
stay zero and voltage-derivative sources remain held. The explicit all-algebraic
parent profile also retains a zero output from its held speed path and
equal-gain power cancellation. Dynamic parent states can still move in other
profiles; missing callbacks do not imply every controller output is zero.
Moving-path witnesses remain required elsewhere. These comparisons preserve
the retained behavior, not independent physical qualification of that older
callback boundary. Staggered/local-GENROU family support remains rejected.

The retained cached probes include one scalar-literal compile correction, a
missing output-handler fixture, and rejected movement/zero assumptions before
the solver-specific algebraic witness was made explicit. No model equation,
native threshold or reference fixture changes to fix those probes. A
summary-only escaped-newline error is corrected without rerunning a solve.

## Artifact and evidence boundary

The installed actual-Maven Core artifacts are:

- ipss.core.lib: 4ff1daae6ec0a8a1c6db97b4d85ad4e80fb1e9853744de6ccf40006d3ed448d6
- ipss.core.test: 9b608f32053badc5757199bb0408d0a0f71061b1c26fea1592945a63ae2ecfef

Both receipts bind 107 unchanged runtime JARs and the exact qualified Core
artifact bytes. Builds and simulations use bounded capture and the modeling
CPU partition; no timing or throughput claim follows. The language guard
and git diff check pass. Independent simulator/new-engine, production
performance/release, CML retirement and SIMD gates remain separate.
