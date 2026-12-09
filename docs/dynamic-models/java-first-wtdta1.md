# WTDTA1 selected native and converted-source imports

Strict WTDTA1/WTDTAU1/WTDAT1 imports now use `addWtdta1Source` and Core's
native mechanical family. Converted DYD WTGT_A imports use `addWtgtASource`
and the separate typed family. Both select with
`-Dipss.dynmodel.family=WTDTA1`. Explicit `addWtdta1` and `addWtgtA` retain
their original implementations. Record shapes, skip dispositions, target and
duplicate-drive guards are unchanged; the stack getter exposes the actual owner.

Core's `docs/dynamic-models/java-first-wtdta1.md` maps both physical realizations
to equations, row coordinates, metadata, receiving, outputs and observation
boundaries. Native four-coordinate hertz/synchronous mechanics remain distinct
from older three-coordinate angular/initialized-speed mechanics. Converted
records retain machine/model MVA scaling and source W0. Native and typed rows
use separate registry schemas (`WTDTA1` and `WTDTA1_TYPED`).

The focused Plugin gate passes 21 methods: three new integration methods,
seven inherited selected-reference methods, seven original reference methods
and four original observation methods. The reference factory seam changes
construction only; original assertions, sources and acceptance bounds remain.
All 18 retained native mechanical profiles pass their original replay gates
on the family implementation. Known whole-stack coupled differences remain
reported explicitly; this is not complete coupled acceptance or new simulator
evidence.

Twelve distinct paired networks cover eight native combinations (both aliases,
mass branches and retained runtimes on asserted retained hosts), plus four
converted DYD/base/runtime combinations. Receiving plus 800 endpoints yield
9,612 observations of physical values, actual derivative snapshots, complete
converter named outputs and three complex bus voltages. Converted tests cover
50/200 MVA and source-speed/base semantics. Explicit construction, native/typed
schema separation and duplicate/missing-target allocation guards are checked.

Core passes 22 distinct affected methods, including seven new model/factory
methods. The final exact mass-threshold addition reran only its one method.
Actual Plugin library bytes match installed tested Maven output; no full
reactor repeated. Inventory 147/173 records this port. Complete owner/wrapper
restart and serialization, new-engine/staggered-network, independent coupled
acceptance, allocation/performance and release gates remain open. Plugin-only
controllers stay deferred. Local runtime/source/XML receipts stay outside Git.

The initial 20 executions included each of the eight native configurations twice
under different host property strings. Those flags did not select family hosts;
the retained REGCA1/REECA1 builders ignore them. The corrected native method
removes those repeats and asserts actual hosts/selected child; it passes eight
pairs without rerunning unrelated gates. Existing DYD/reference evidence remains.
Native-record family host binding and wind-stack composition stay open.
