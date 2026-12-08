# WT3G2 selected-import checkpoint

Core and Plugin use `1.6.2-SNAPSHOT`. Canonical `WT3G2` importer selection
creates the equation-backed physical converter; default import and the typed
`DStabNetworkBuilder.addWt3g2` entry remain native. The new `addWt3g2Source`
entry selects the converter and leaves electrical/shaft/pitch attachment explicit.
WT3T1/WT3P1 also have explicit source entries; their native typed builders stay native.

The schema is unchanged: one integer and thirteen continuous parameters,
fourteen parameters total. The parser requires seventeen fields including
bus/model/ID. Selected imports preserve records, bindings and named-state keys.
Converter receiving, current-source and integration equations stay in Core.

Thirty-four focused Plugin methods qualify. Initial parity checks passed, then
stronger type assertions exposed native fallback for selected WT3T1/WT3P1.
Those failed attempts are retained. Explicit source routing fixes the gap; the
final 34-method gate passes with actual selected-controller/mass assertions:

- Seventeen new import methods cover strict malformed-record rejection, native
  typed builders, missing/wrong hosts, network-local rows, reimport without
  copying child owners, and prepared converter/control replacement rejection.
- Ninety-seven runtime pairs compare all 250 step endpoints: 36 standalone,
  48 full-stack and 13 electrical/partial-stack profiles. Coverage includes both
  ordinary runtimes and the shared runtime, all eight native/selected control
  combinations, both shaft mass variants, all nine electrical flag combinations,
  zero/EPS converter lags, bypassed PLL, zero reactive ceiling and unequal base.
- Six reference pairs compare every one of 2,001 native/selected endpoints and
  retain the original twelve channel ceilings at all 39 admitted reference
  samples. Native/selected electrical controls run in all three runtimes. Original
  interpolation and event-adjacent exclusions persist; independent event-boundary
  closure is not claimed.
- Seventeen existing native schema, receiving/limits, shared-state, complete
  bundle and reference methods pass unchanged.

The original parser schema and every previous builder body reconstruct exactly
after removing the three selected-source entries and restoring their parser calls.
No model arithmetic, fixture, embedded reference helper, threshold or original
native test changed.

Core's seven focused factory methods qualified before packaging. Qualified
Core artifacts were installed with tests skipped:

| Artifact | SHA-256 |
| --- | --- |
| `ipss.core.lib` | `eca4819b69db08d153aff056c1752e753946feb741ad4fbf0f27b30f7895d4d2` |
| `ipss.core.test` | `e175d7640d0cfab218ed3654307e78f994e7db42457363001a6fcc80ae0fa9cb` |

Plugin runtime JAR identities match these artifacts and remain unchanged.
Only related classes were tested; no full Core/Plugin suite or timing campaign.
Local receipts are in Core at `.verification-build/java-first-wt3g2-plugin-v1 through v3`
and the preceding row/owner/group receipts. Equations, block maps, state columns
and ownership evidence are documented in Core.

Core now counts 138/173 migrated, 35 remaining, with 17/19 wind models.
Plugin-only controllers remain deferred. Converted-interface diagnostics,
independent/new-engine/network qualification, performance/release, CML retirement
and SIMD gates remain separate and open.
