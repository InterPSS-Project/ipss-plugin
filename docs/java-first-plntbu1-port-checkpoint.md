# PLNTBU1 retained port checkpoint

Core and Plugin remain at 1.6.2-SNAPSHOT. Core commits `63b8dfb0b`, `ec9f1bab1`,
`4473db4e3` and `eebcd6e0e` supply the shared plant primitives, authoritative
seven-state row, retained physical/lifecycle owner and explicit REAXB/shared
solver attachment. Diagram, columns, units, selectors, base conversion,
anti-windup and observation/publication epochs are documented in Core
`docs/dynamic-models/java-first-plntbu1.md`.

The strict native bus wrapper remains `504 0 7 28 7 15`, with seven ICONs
(including typed branch ID) and 28 CONs. Parser cardinality, parameter positions,
validation and conversion are unchanged; its sole edit calls the explicit
`addPlntbu1Source` builder entry. That entry reads explicit `PLNTBU1` selection;
without selection it creates the original native owner. Existing typed
`addPlntbu1` always creates a native owner, preserving its published return
contract even when an importer selection is set.

The builder stores the common `Plntbu1Control` upstream owner and uses explicit
REAXB plant-source setters, including late GE/REGCA/REGCB binding. All original
bus/regulated-bus lookup, oriented branch resolution, duplicate admission,
plant-bus matching and host support rules are preserved. Exact source inversion
reconstructs both prior production files after removing only this ownership and
factory plumbing. Default construction, electrical equations and solver policy
are unchanged. Native-only typed plant getters explicitly reject hiding a
selected owner; callers use the source accessor when selecting family plants.

Fifteen distinct focused methods qualify: eleven new strict import/actual graph,
selection, lifecycle and independent-checkpoint methods plus four affected
native import/late-binding/reimport consumers. The first run passes fourteen
methods; one new admission fixture incorrectly expected missing-target records
to throw. Two failed fixture attempts are retained. The corrected method compares
every record against native parser admission, requires the six malformed
allocation/data controls to reject, and preserves unresolved/absent-target
skip behavior, duplicate admission and existing owner/row identity. Only that
method was rerun. Source inversion proves all other passing methods/helpers,
production sources and runtime dependencies unchanged across attempts.

Actual graph checks include GEWTGCU1/GEWTECU1 with selected wind, shaft,
aerodynamic and pitch children; REGCA1 with REECA1/B/C/D; and the currently
supported REGCB1 imports with REECA1/D. Both ordinary runtimes and shared graphs
retain exact converter outputs, scalar electrical states, available
named/recorder/derivative snapshots, auxiliary references/outputs, plant
coordinates/cached commands/observations, GE wind clock and bus voltage/frequency.
Moving plant commands and fault voltage depression are explicitly asserted.
Both plant-first and auxiliary-first records, late binding to selected
auxiliaries, native/selected auxiliaries, unique shared registration, prepared
plant replacement rejection and interrupted host receiving qualify. The actual
installed selected plant preserves the original seven-state/two-command
checkpoint at unchanged 1e-12 ceilings.

Private receipts reside in Core `.verification-build/java-first-plntbu1-plugin-v1`,
`-v2` and `-v3`; the combined accepted summary is in `-v3`. The first two failed
fixtures/reports remain retained. Core artifacts were installed with tests
skipped after their focused qualification. Actual runtime SHA-256 identities:

- Core library: `0dc3acc9f1a73bfa416c23d0cce91911144d0f0c814580518179002a08a7a7ab`
- Core test support: `c2c8622208eded4209b0ddf20e0a290060d92e95eb700224dcea2ff2aa56e6d2`

No broad Core/Plugin suite, fixture/threshold change, performance claim or new
whole-owner allocation claim accompanies this port. Primitive controls retain
their prior zero-byte component evidence; physical complex measurement retains
its native allocations. Independent source/physical simulator acceptance,
new-engine/nonlinear-network, performance/release, CML retirement and SIMD
remain separate open gates. Plugin-only controllers remain deferred.
