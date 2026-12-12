# Native AC4 engine adapter boundary

The original EXAC4 and ESAC4A ten-field fixtures select separate cold native
source owners and separate physical engine families, EXAC4_NATIVE and
ESAC4A_NATIVE. Entered records and fixtures are unchanged.

```mermaid
flowchart LR
  Record[Original ten-field record] --> Cold[Exact typed cold source]
  Cold --> Row[Separate physical family row]
  GENROU -->|normalized VT and exciter-base LADIFD| Row
  Row -->|delivered EFD| GENROU
```

The binding applies no second voltage/current conversion, supply multiplier
or speed factor. Native numerical initialization and callbacks remain unused.
Core owns equations, model-block documentation, independent component/native
checks and the 96-case coupled fault qualification. The Plugin test covers
strict receiving, installed-artifact wiring, flat initialization, sparse/dense
fault agreement, public replay, frozen source data/commands/policy and read-only
recording. Compatibility-port bit equality is a separate Core gate.

The raw field channel records storage before publication. For ESAC4A, stage
projection and later delivered clipping use distinct electrical observations;
accepted storage need not lie inside a bound recomputed from the final current.
The stronger raw-state diagnostic remains failed in the Core evidence. No
equation, solver update order or original physical gate was changed.

These checks qualify the selected adapter composition, not all controller
compositions or a broader system/performance/release gate. No new production
dependency, vendor alias or default routing is introduced.
