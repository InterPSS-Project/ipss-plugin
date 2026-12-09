# WTPTB1 selected pitch-controller import

Strict standard WTPTB1 and validated wrapped WTPTBU1 records use
`addWtptb1Source`, selecting Core's family owner with
`-Dipss.dynmodel.family=WTPTB1`. Explicit `addWtptb1` retains its original
implementation. The 14 constants, wrapped metadata, deferred attachment and
prerequisite/duplicate guards remain unchanged; guards precede row allocation.

Core's `docs/dynamic-models/java-first-wtptb1.md` supplies the block diagram
and maps every parameter, input, state and facade operation. It documents
bounded PI storage versus output clipping, the unclamped sum entering the
servo, zero-time slew bypass, directional angle cross-gating, publication
ordering and precision/event history. Native revision A reuses the kernel
without revision-B PI output clipping; WTPTA1 itself remains unported.

The focused Plugin gate passes 29 methods: selected and original partial,
extended and SMIB suites (ten each), two new integration methods and seven
affected native revision-A observation methods. Construction seams preserve
every reference assertion and threshold. Three baseline and eight nonfault
extended profiles retain their existing recorded-input envelopes; the two
fault profiles retain the existing SMIB convergence/lifecycle gates. This is
bounded existing evidence, without new complete independent acceptance.

Sixteen paired networks exercise zero/positive servo time, both retained
runtimes, fault/optional trip, retained/mixed family wind children and standard
versus wrapped deferred import. Receiving plus 800 endpoints per pair provide
12,816 observations. All pitch states, complete converter named outputs and
three complex bus voltages match. Tests assert actual retained REGCA1/REECA1
hosts and selected pitch owners; mixed cases also assert selected WTDTA1,
WTARA1 and WTTQA1 children. Post-trip pitch states freeze. Prerequisite,
duplicate, explicit-builder and missing-target allocation checks also pass.

Core passes 23 distinct affected methods, including eight new methods. Only
one corrected witness and two later additions reran after the initial focused
gate; failed test-only attempts remain retained locally. The installed library
matches tested Maven classes and the actual Plugin dependency. No broad
reactor reran. Inventory is 149/173, with WTPTA1 and 23 other models remaining.
Native family host binding, full owner-history restart/serialization,
new-engine/staggered qualification, expanded independent acceptance,
allocation/performance and release gates remain open. Plugin-only controllers
remain deferred. Runtime and XML receipts stay outside commits.
