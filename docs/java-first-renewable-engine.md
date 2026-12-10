# Plant-free renewable pair on the family engine

The native-record receiving fixture `testData/java-first/regca1-reeca1.dyr`
contains REGCA1, REECA1 and the grid GENCLS record. It deliberately excludes the
plant controller from the maintained reduced source fixture; the original
records and RAW file remain unchanged. This is a plant-free profile, not
qualification of the original complete plant composition.

`JavaFirstRenewableEngineIntegrationTest` loads those records and the existing
three-bus RAW network, solves load flow at `1e-12`, then prepares the qualified
Core 1.6.2 family engine with a fixed 5ms step, bounded network iteration and
failed-step restoration. It asserts actual native converter/controller types,
native record convention, device/system-base power and unchanged source
controller histories. A bus fault exercises the map/network path and exact
public checkpoint replay while retained source voltages stay unchanged.

The Core model page `docs/dynamic-models/java-first-engine-regca1-reeca1.md`
maps diagram blocks, state/command coordinates, initialization, integration
schemes, current/power bases and rollback ownership. Canonical model equations
remain in Core; this receiving slice adds no Plugin production controller.

Two imported renewable cases and the four existing GENROU/SEXS/BBSEX1 engine
consumers pass on the exact qualified Core library/test artifact hashes. Core
separately qualifies its affected engine, graph, physical and three-way
contracts. Neither catalog is rerun in full. A first receiving-test compile
failure from a generic generator cast is retained and corrected in the test;
no numerical source or threshold changed for that correction.

This does not qualify plant/wind/auxiliary/hybrid combinations, network-voltage
memory, TWO_STEP, other converter models, independent external trajectories or
broad fleet/release adoption. Plugin-only controllers remain deferred. There is
no timing or allocation-performance claim.

Core checkpoint: `4e7d115ce9638f92435fa90f90397308d2584a99`.
