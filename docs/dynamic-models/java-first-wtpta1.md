# WTPTA1 selected native pitch import

Standard WTPTA1 and existing WTPTAU1 alias records select Core's
`FamilyNativeWtpta1` through `addWtpta1Source` with
`-Dipss.dynmodel.family=WTPTA1`. Explicit `addWtpta1` retains its original
native implementation. The ten constants, deferred attachment and existing
missing-controller/duplicate/mixed-pitch guards remain unchanged.

Core's `docs/dynamic-models/java-first-wtpta1.md` provides the diagram and
complete coordinate/facade map. Native records retain bounded PI storage,
raw PI sums, moving torque speed-reference input and exact zero-time bypass.
The separate older typed family retains clipped PI/summed outputs, initial
speed reference, unbounded output-gated integral storage and rate-limited
small-time servo. Common prepared Heun stages, sequential typed complete
steps and retained two-step history remain distinct numerical paths.

The focused Plugin gate passes 32 methods: selected/original native
conformance suites (eight each), selected/original observation suites (seven
each), plus two new integration methods. Reference factory seams preserve
all original assertions, fixtures and bounds. Sixteen staged recorded-input
profiles retain their envelopes. Four abrupt-order profiles retain the
modified-Euler counterexample and separate native-precision/two-step gate.
All 20 native profiles import and initialize; 16 unforced coupled profiles
retain their existing finite/lifecycle diagnostics, without claiming new
independent whole-stack trajectory acceptance.

Sixteen paired networks exercise standard versus alias/deferred records,
zero/positive servo time, both retained runtimes, fault/optional trip and
mixed family wind children. Receiving plus 800 endpoints per pair produce
12,816 observations of all pitch states, complete converter named outputs
and three complex bus voltages. Tests assert actual retained REGCA1/REECA1
hosts and selected native pitch owner; mixed cases also assert selected
mechanical, aerodynamic and torque children. Post-trip states freeze.
Explicit-builder, duplicate and missing-target allocation checks pass.

Core passes 24 distinct affected methods, including nine new methods and
180 paired native/typed trajectories. Only two corrected analytic witnesses
and one added direct-family method reran after the initial focused gate.
Failed compile/witness attempts remain retained locally. Installed Core bytes
match actual tested Maven output and the Plugin dependency; no broad reactor
reran. Inventory is 150/173 ports, with 23 remaining.

Native family host import binding, complete owner-history restart/serialization,
expanded independent acceptance, new-engine/staggered qualification,
allocation/performance and release gates remain open. Plugin-only controllers
remain deferred. Local runtime, failed-attempt and XML receipts stay outside
commits.
