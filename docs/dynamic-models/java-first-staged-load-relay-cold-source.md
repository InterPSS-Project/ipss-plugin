# Staged-load relay cold-source metadata

This additive capability describes existing source law and identity only. It does not claim an active source, initialize a relay, advance timers or authorize load/transfer actions. Unknown subclasses default to unsupported. No schema, dependencies or existing constructor/data-record contracts change.

```mermaid
flowchart LR
  A[Entered five-stage data and final source identities] --> B[Plugin metadata override]
  B --> C[Core immutable StagedLoadSheddingSource]
  C --> D[Future cold numeric target resolution]
  D -. unimplemented .-> E[Owned accepted timer and capacity/action rows]
```

`StagedLoadSheddingSource` carries exact relay/host/load identities, authoritative wildcard flag, immutable existing five-stage data, sensing metric and transfer metadata. FREQUENCY_HZ means bus frequencyPU times system nominalHz; VOLTAGE_PU means terminal magnitudePU. Pickup/breaker timers are seconds, fractions of initial capacity are dimensionless. No thresholds/time constants are transformed. Literal* or# does not silently override the existing constructor wildcard interpretation.

`GeneratorTransfer` freezes entered bus/ID/delay and exact contributor references in source order; ID-1 retains every contributor including inactive ones. A null entered target retains its raw ID/delay and empty selected-reference list. `BranchTransfer` retains each entered slot including null unused targets. Negative finite transfer delays are preserved: native source treats them as immediate, distinct from the existing LoadSheddingStage nonnegative pickup/breaker validation. Nonfinite transfer delays are rejected as unsupported cold metadata, with no source mutation. References are actual same-network identities, lists defensive and immutable; these are preparation-only references, not runtime callbacks or transferable physical ownership certificates.

Core base `AbstractStagedLoadSheddingRelayModel.coldConfiguration()` defaults unsupported, avoiding accidental certification of unknown overridden hooks. Protected final wildcardTarget() exposes existing constructor interpretation. Plugin LDS/LVS overrides read only their final entered fields and Core read-only metadata. Existing monitoredValue/violates/afterStep/reset/transfer/action/current-law implementations remain unchanged. This metadata hunk is separate from the parallel accepted-timing kernel extraction.

Focused verification: all four Core/Plugin methods pass in the combined consumer gate (`.verification-build/staged-load-cold-combined-gate-v2/receipt.json`): descriptor/reference/list/absence/negative-delay controls, unknown-subclass no-callback rejection, actual LDS/LVS metric and exact/wildcard policies, ordered/inactive generator references, branch slots, and unchanged raw cold timers/statuses. The paired interface check uses two candidate Plugin adapters over the actual packaged Core/Plugin dependency banks; dependency bytes remain unchanged. The first combined compile failed solely because the fixture used a wildcard-typed bus contributor list; the concrete DStabBus correction is retained separately. No physical/source claim or moving/network accuracy follows.

Remaining ownership: composite/dynamic exact target capacity, owned shunt and nonlinear current correction, atomic accepted actions, controlled generator/branch lifecycle and full rollback still require genuine prepared owners. Existing StaticLoadTargets excludes dynamic/composite hosts. This capability never suppresses that guard or marks relays harmless to pass initialization.

Only finite transfer delays are supported by this metadata contract. Negative finite delays preserve native immediate operation; no normalization is performed. Nullable absent targets preserve unused ID and delay, and metadata extraction neither changes target status nor invokes init/output/action callbacks. Plugin tests compare raw primitive and primitive-array history before/after cold extraction, including elapsed/timers/latches and transfer fields.


Plugin integration requires the additive Core source interface from commit c1e1f4ee6 (1.6.2). The previously installed Core JAR predates this API; package/install the updated qualified Core before an ordinary Plugin Maven build. The four-method paired gate compiled these exact adapters/tests against the candidate Core interface with frozen packaged dependencies. No Maven install or full-reactor repetition was performed for metadata-only hooks.
