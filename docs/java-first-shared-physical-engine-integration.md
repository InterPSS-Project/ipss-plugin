# Selected shared physical-engine integration

This slice checks actual supplied-record imports against Core 1.6.2-SNAPSHOT,
commit `170163cdefab099e213c1c5403da519e2db7b7e5`. Runtime ownership is verified
from the installed library JAR, SHA-256
`c029813cf28c6dbb26f251b29d0abc2f01b97317a09995170cb396d83d266370`.
No Core source overlay, new artifact installation or reference regeneration is
part of the Plugin check.

| Supplied profile | Engine interval | Selected integration scope |
| --- | ---: | --- |
| GENTPJ1 with GENCLS reference machine | 5 ms | Exact record/schema, cold six-state owner, physical power/current ports |
| GENROU + ESST1A + PSS2A | 2.5 ms | Exact 23-field stabilizer import, shared VS/power/speed connections, timestep/input admission |
| GENROU + HYG3 | 5 ms | Exact 37-field governor import, cold nine-state owner, shared governor power/base connections |

The GENTPJ1 fixture creates native `Gentpj1Machine`. The two GENROU records
create native `IeeeVcRoundRotorMachine`. For those two fixtures, these checks
establish import, shared connections, finite evolution, backend agreement,
source isolation and replay only. The installed Core snapshot used a GENROU
fallback for the IEEEVC wrapper whose off-nominal swing law requires a
dedicated adapter. PSS2A/HYG3 coupled physical-equation accuracy therefore
remains pending that IEEEVC swing gate; the moving-fault checks do not close it.

One common test class, `JavaFirstSharedPhysicalEngineIntegrationTest`, runs the
three unchanged profiles through the same import and engine helpers. It checks
cold equilibrium and unchanged retained source values; a .05-second bus fault
through j.2 pu followed by clearing at .10 seconds; finite moving trajectories
through .25 seconds; sparse/dense agreement within 1e-10; and exact checkpoint
replay. Loads explicitly use constant impedance, matching the physical-engine
scope. No supplied DYR/RAW parameter is rewritten or tuned.

Source-poisoning checks change retained machine/controller parameters only
after graph preparation and compare every accepted sample exactly with an
unmodified twin. Semantic checks distinguish authoritative speed, terminal
and air-gap power, current phasors, PSS VS and governor/machine power bases.
The PSS2A import rejects zero/5/10-ms engine configurations and unsupported
input codes 2, 4 and 6 under the selected Core policy.

Eight distinct focused methods pass: five new integration methods and three
existing methods covering GENTPJ1 import identity, HYG3 record-shape/field
conformance, and the maintained PSS2A embedded retained-runtime trajectory.
That retained-runtime reference check is separate from new-engine numerical
qualification. Six unaffected passes were reused; only two affected methods
reran after correcting their algebraic observation assertions.

Two initial observer attempts demanded bit identity across different
publications of a converged point and recorded a 5.55e-17 power difference.
The final test reads published columns and bounds cross-publication algebraic
consistency at 1e-12, below the unchanged 1e-11 network criterion. Exact shared
copy contracts, poisoned-twin comparison and checkpoint replay remain exact.
No model parameter, existing physical threshold or reference file changed.

These checks qualify the stated loader and shared-graph boundaries. HYG3's
result is not blanket numerical certification of its controls, limits,
backlash or water-column variants. Wider machine/controller profiles,
independent new-engine trajectory acceptance, large-case systems and
performance/release gates remain separate. No broad Plugin/Core suite ran.

## Supplied fixture identity

Files remain under `ipss.test.plugin.core/testData/adpter/psse/v33/SMIB/`.

| File | SHA-256 |
| --- | --- |
| `SMIB_v33.raw` | `5701b12727c958de557c8b98c7b84ea4eb94edfa9734ce664904fd49da3ed8ca` |
| `SMIB_v33_gentpj1.dyr` | `871d8d2f177b4ce2540ddb24c378d8e8173b8842efd59e96f750efeb951b88cb` |
| `SMIB_v33_genrou_esst1a_pss2a.dyr` | `aa271ebc2481550d61fb972204911b0b14b2c68694c5930f81bdab93e83be692` |
| `SMIB_v33_genrou_hyg3.dyr` | `97af3a966438aafe2f5c1bc0ebf4d83779d6dc147e38c91e3c09bbd78f4eff7c` |

Private receipts retain both observer failures, the six unchanged passes and
the two successful affected-method reruns. They also record actual runtime
classpath/class origin, source hashes and before/after dependency hashes.
The installed Core library was hash-checked before and after the accepted
test runs. The Core test JAR was absent from their runtime classpaths. A later
disk crosscheck verified that `ipss.core.test-1.6.2-SNAPSHOT.jar` still matches
the explicit pre-install baseline, SHA-256
`c5fd5f35a5433270887d3a4415059a2ad2dd2a8b079fa5088cf5641e8ef0ef5d`.
That separately timed crosscheck is not a Plugin-runtime dependency check.
