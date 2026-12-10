# WTGIBFFRA selected inertia-response option

Strict standard one-ICON/45-CON imports use `addWtgibffraSource` with
`-Dipss.dynmodel.family=WTGIBFFRA`. Explicit `addWtgibffra` retains the
original implementation. Field order, unproved alias/wrapper rejection,
deferred attachment, REGCA1/REGCB1 plus REECD-only host policy, machine-base
conversion and remote/local frequency selection remain unchanged.

Core's `docs/dynamic-models/java-first-wtgibffra.md` maps the block diagram,
all grouped band parameters, four states and complete hybrid/roundoff memory.
The family retains the published energy-balanced recovery equation, floor band
selection, incident-power capture, compensated ramps/clock, predictor rollback,
cooldown and separate explicit history. Native automatic/too-short recovery
discrepancies remain disclosed. External Paux and inertia Paux still sum before
REECD voltage division; weak-grid control remains an independent absolute Pref.

The original once-before-initialization attachment guard now has a pure Core
readiness operation. Plugin calls it before allocating a selected row; the
original setter keeps the same check and null guards. Duplicate, late and
missing-target rejection therefore cannot leave an orphan family/row.

The focused Plugin gate passes 38 methods: selected/original partial-reference
suites (three each), selected/original SMIB suites (six each), selected/original
parser suites (nine each) and two new integration methods. Every original
reference assertion, fixture and bound is preserved. Seven independent kernel
profiles retain phase/filter/sustained-mode gates. Existing coupled network and
step-halving checks pass, while callback/reset maxima and automatic recovery
remain separate unaccepted discrepancies.

Sixteen paired networks exercise local/remote frequency, external Paux,
coexisting weak-grid option and trip. They compare receiving plus 5,000 endpoints
(80,016 observations), all four inertia states, 17 variables, mode/band, full
converter named outputs and three complex bus voltages by raw bits. Actual
retained REGCA1/REECD hosts, selected inertia owner and weak-grid presence are
asserted. REGCB1/REECD selected import class assertions cover attachment rather
than a new full-network trajectory qualification. Explicit builder behavior and
late/duplicate/missing allocation guards are checked on both converter types.

Core passes 65 distinct affected methods, including 288 paired hybrid
trajectories, 33 interleaved rows, all original model assertions and selected
REECD routing. After extracting the readiness guard, only its two affected
methods per implementation reran. A new Plugin test initially lacked dynamic
generator casts; that compile attempt ran no tests and remains retained. Its
test-only correction changed no numerical law or threshold. Installed Core
matches tested Maven output and the actual Plugin runtime; no broad reactor
reran. Inventory is 152/173, with 21 remaining.

Full owner-history restart, new-engine hybrid/staggered bindings, family host
composition, expanded independent alternate-band/base/frequency and callback
acceptance, allocation/performance and release gates remain open. Plugin-only
controllers remain deferred. Local runtime/XML/failed-attempt receipts are
excluded from commits.
