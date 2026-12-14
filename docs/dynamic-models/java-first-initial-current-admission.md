# Shared time-zero current admission

Imported dynamic studies now use Core's mandatory initial current-balance gate.
Matching artifact versions alone are insufficient: use the tested Core and
migration-adapter payloads together. This adapter slice changes no model
mathematics; migrated model implementations remain in private Core.

```mermaid
flowchart LR
  I[Import original records and explicit policies] --> P[Prepare numerical receiving through common owner interfaces]
  P --> R[Complete all zero-time model and governor receiving]
  R --> C[Core evaluates actual operator and device currents]
  C -->|large or nonfinite mismatch| F[Log bus, model and initialized states; reject before time advances]
  C -->|accepted| S[Permit positive-time integration]
```

`DefaultDynamicSimulationSolver` and the deprecated `PsseDStabSolver` compatibility
entry both delegate their numerical lifecycle to Core's
`DynamicSimulationSolverBase`. The compatibility class does not create a
startup compensation source. Genuine caller-owned current sources remain part
of the physical balance exactly once. Rounded inputs, insufficient LF precision
or model initialization errors must be diagnosed at their source.

Core keeps motor circuit reactive-power receiving ahead of the source dialect's
static reactive remainder. Shared composite source groups propagate the same
numerical preparation to each actual active source owner. CIMTR4 standard
receiving uses its already implemented saturation-consistent equilibrium.
These are Core contracts; adapters preserve record identity, units and policy
registration rather than duplicating their equations.

Selected actual-Maven checks cover the IEEE300 physical profile and the WECC
native initial point with explicitly declared accurate LF. They do not qualify
all native defaults, WECC physical owner protocols, supplied event horizons or
all model variants. Existing failed runs and original-profile results remain
separate. Core's model/block/evidence maps provide the exact source and test
scope. The current Plugin documentation correction preserves source line count
and changes no executable statement or published signature.
