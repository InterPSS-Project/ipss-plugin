# CDC6T physical-owner delivery

The six `Cdc6tPhysicalEngineTest` methods pass against actual Core
`946fa506f0904c7321e27f4f0404d7e30ac6bf81` / 1.6.2-SNAPSHOT with no Core source overlays.
The library SHA-256 is `2e049d8ccf540fb38ae1b510e282a9aa8d1edc596771380a52e61f69e7311ead`. All eleven inspected Core
class origins and payloads match that tested JAR; installed dependencies and
the nonempty Core test artifact remain unchanged during the gate.

```mermaid
flowchart LR
  RAW[Original Kundur RAW import] --> LF[Converged static LCC / AC network]
  LF --> SOURCE[Explicit CDC constants and source marker]
  SOURCE --> ROW[Core genuine Vi / Id / Vr and protection row]
  ROW --> I[Both physical AC terminal currents]
  I --> NET[Shared converged network]
  NET --> ROW
```

The fixture retains the existing Bus8-disconnect and four-GENCLS adaptation.
CDC constants and its marker are attached programmatically after load flow.
This is original-network-import and actual-JAR physical-owner evidence, not
native CDC DYR decoding or a new parser/catalog claim. The canonical block,
state/history, phase and unit maps are in the Core repository at
`docs/dynamic-models/java-first-engine-cdc6t-owner.md` and its linked component map.
Production uses Modified Euler; no RK4 production path is introduced.

The six methods cover original cold sentinels plus first positive boundary,
protected fault/public replay after source poisoning, late-commit failure with
operator/cursor/all-row restoration, no-op material preflight, explicit mixed
accepted-observer rejection, original AC KCL/terminal power/DC dimensional loss,
and a generic entry-effect publication-order discriminator. Independent physics
checks cover 205 points: KCL 5.100e-11 pu, complex-power identity 8.882e-16,
line-loss residual 1.805e-16 and DC-drop residual zero. Public replay preserves
280 fault endpoints exactly. Source constants, event and tolerances are unchanged.

Mixed DERA/electronic/other accepted-observer ownership remains explicitly
unsupported pending a separately ordered hybrid protocol. CHVDC2, broader CDC
control/resistance/mode profiles and native CDC DYR input remain separate gates.
Earlier controller/machine/import receipts retain their own artifacts. No full
Core/Plugin suite or unchanged 300-point native reference was repeated here.

Receipt retained in the Core workspace: `.verification-build/plugin-cdc-actual-v1/attempt-1797148310541661400/receipt.json`.
