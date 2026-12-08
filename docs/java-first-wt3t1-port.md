# WT3T1 explicit shaft-owner acceptance

Core and Plugin remain on 1.6.2-SNAPSHOT. Core documentation
`docs/dynamic-models/java-first-wt3t1.md` maps the four shaft coordinates,
one/two-mass equations, signed speed floor, received frequency/speed references,
aerodynamic-cache epochs and partial callback publication.

Selected shafts attach through `Wt3ShaftModel`; native typed getters/setters
remain available for native/null shafts, while selected owners require the
explicit accessor. The WT3P1 builder consumer now checks/uses `getShaftModel`
and `setPitchControl`, allowing late native pitch records to attach to selected
shafts. Exact source inversion proves that this is the builder's only amendment:
native pitch construction, all data fields, parsing and other methods are
unchanged. Valid WT3T1 reimport still constructs the native shaft and discards
its previous pitch attachment; malformed records cannot replace selected owners.

Thirty-three focused methods pass on the first run: thirteen new integration
methods; native shaft/pitch schema methods; the original shaft conformance gate;
existing native shared-state and managed-bundle tests; and eight directly
affected selected WT3G1/WT3P1 consumer methods. Both Type-3 hosts and ordinary
runtimes keep exact flat/fault feedback, including selected converter/pitch/
shaft composition, no-pitch/single-mass cases and standalone shared-leaf access.

The selected one-second fault trace matches native at all 2,001 endpoints and
directly passes all nine original channel ceilings at 39 retained checkpoints,
with exactly the original interpolation and event exclusions. Reference fixture,
thresholds and source timing remain unchanged. This is existing reference scope,
not a new full raw reference campaign or new-engine qualification. Core receipt
`.verification-build/java-first-wt3t1-plugin-v1` retains per-channel maxima,
source/JAR identities and the exact builder inversion.

The native WT3G2 managed staggered bundle rejects selected shafts before any
model preparation. Its native bundle/shared-state tests pass. Standalone selected
shaft leaf support does not establish a fully selected managed bundle. Broader
source/new-engine, performance/release and CML/SIMD gates stay separate and open.

Only the affected classes/functions and direct callers ran; no broad suite or
unrelated model test ran. Qualified Core packaging/install skipped tests. No
production dependency, published schema, catalog or reference input changed.
Plugin-only controllers remain deferred.
