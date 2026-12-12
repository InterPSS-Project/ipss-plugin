# Selected shared physical-engine integration

The current focused Plugin checks use Core 1.6.2-SNAPSHOT, commit
`403b07d4e0905acce876051d4b24033ea5ea6ab4`. Actual runtime ownership resolves
to the installed library JAR, SHA-256
`30592737c0b34c05c98f54e1566e0efad5998ab87a387fc66e71131b98a4e1ca`.
No Core source overlay, artifact installation or reference regeneration occurs
in the Plugin run.

| Supplied profile | Engine interval | Selected check |
| --- | ---: | --- |
| GENTPJ1 with GENCLS reference machine | 5 ms | Exact record/schema, six-state owner and physical power/current ports |
| GENROU + ESST1A + PSS2A | 2.5 ms | Exact 23-field stabilizer import, shared VS/power/speed connections and admission |
| GENROU + HYG3 | 5 ms | Exact 37-field governor import, nine-state owner and shared power/base connections |
| Same PSS2A import with explicit input1 selection 4 | 1.25 ms | Authoritative held PM minus air-gap PE through the common power service |

The supplied GENTPJ1 record creates native `Gentpj1Machine`. The GENROU records
create native `IeeeVcRoundRotorMachine`; the new graph now selects the distinct
`IEEEVC_GENROU` equation owner. These fixtures retain their supplied
frequency-independent native profile, captured during cold preparation.
The earlier plain-GENROU fallback expectation is removed.

One common test class, `JavaFirstSharedPhysicalEngineIntegrationTest`, covers
actual loading, strict import completion, cold equilibrium and unchanged
retained source values. The original three profiles run a .05-second bus fault
through j.2 pu followed by clearing at .10 seconds, finite movement through
.25 seconds, sparse/dense agreement within 1e-10, and exact checkpoint replay.
Loads explicitly use constant impedance. No supplied RAW/DYR byte changes.

## Explicit power-balance selection

The fourth variant changes only the imported PSS2A data object's `ICS1` from
1 to 4 before preparation. A complete scalar-field signature proves that all
other entered parameters, gains, time constants and limits are unchanged.
This is an explicit input-selection variant, not a different DYR fixture or
parameter fit. Its interval is 1.25 ms; either PSS2A channel selecting code 4
rejects an interval above that limit. Other selected inputs retain 2.5 ms.
Code 2 preparation succeeds and history-dependent code 6 still rejects.

The fixture has no governor on its PSS machine, so code 4 reads the held
physical mechanical-power command. The graph uses the same shared typed
command/input and air-gap-power service qualified in Core. Each observation
checks `machine.PM - machine.PE`, the memoryless power-difference row, PSS2A
input1 and the common VS receiver. No inertia, speed or terminal-power
substitution enters that signal.

The variant runs the same .25-second moving fault on sparse and dense backends.
An unpoisoned sparse twin must match exactly after native PM/PE/speed/inertia,
PSS selector/gain and the native IEEEVC frequency flag are poisoned or changed
after preparation. Every accepted point replays exactly from its checkpoint.

## Evidence and scope

All **six affected methods** pass on the pinned installed artifact. Only this
shared integration class reruns; the three separate historical import/reference
methods and broad Plugin/Core suites do not rerun. Checks establish supplied
import, distinct owner selection, wiring, units/bases, finite fault evolution,
source isolation and replay. They do not independently establish physical
trajectory accuracy for these exact imported ESST1A/PSS2A or HYG3 profiles.
Core's separate numerical reference reuses the model laws with independent
integration/network solution; it is not another independent physical model or
an external simulator comparison. Wider variants, parameter ranges, full WECC
dynamic runs, code 6 history and performance/release gates remain separate.

Published algebraic columns can differ by an ULP between converged observation
epochs. Their shared consistency envelope remains 1e-12, below the unchanged
1e-11 network criterion. Exact binding arithmetic, poisoned-twin comparisons and
checkpoint replay remain exact; backend comparisons retain 1e-10.

## Supplied fixture identity

Files remain under `ipss.test.plugin.core/testData/adpter/psse/v33/SMIB/`.

| File | SHA-256 |
| --- | --- |
| `SMIB_v33.raw` | `5701b12727c958de557c8b98c7b84ea4eb94edfa9734ce664904fd49da3ed8ca` |
| `SMIB_v33_gentpj1.dyr` | `871d8d2f177b4ce2540ddb24c378d8e8173b8842efd59e96f750efeb951b88cb` |
| `SMIB_v33_genrou_esst1a_pss2a.dyr` | `aa271ebc2481550d61fb972204911b0b14b2c68694c5930f81bdab93e83be692` |
| `SMIB_v33_genrou_hyg3.dyr` | `97af3a966438aafe2f5c1bc0ebf4d83779d6dc147e38c91e3c09bbd78f4eff7c` |

Private receipts record exact test sources, actual runtime classpath/class
origin and before/after hashes for every runtime JAR. The Core test JAR is
absent from that classpath. Its separately recorded on-disk before/after
crosscheck matches the explicit pre-install baseline:
`ipss.core.test-1.6.2-SNAPSHOT.jar`, SHA-256
`c5fd5f35a5433270887d3a4415059a2ad2dd2a8b079fa5088cf5641e8ef0ef5d`.
The historical 170163 receipts and two rejected ULP observer assertions remain
retained; this checkpoint supersedes their owner/input-admission expectations
without relabeling the earlier results.
