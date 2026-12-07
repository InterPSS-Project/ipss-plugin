# PSS6C native/extended records and Core family acceptance

The existing `DStabNetworkBuilder.addPss6c` retains its 34-value native layout
and 35-value typed extension, native return type, default construction and
attachment. Native ICON/CON admission remains exact: four integer ICONs and
thirty CONs. The extension inserts Tpgfilt before the compensation tail; the
native record has no implicit filter. Strict/lenient catalog admission does
not accept that 35th field in the native reader. No parser, schema, factory,
production dependency or model equation changes are introduced by this slice.

| Boundary | Retained tail |
| --- | --- |
| Native indices 32/33 | Xcomp / Tcomp; Tpgfilt is zero |
| Typed extension indices 32/33/34 | Tpgfilt / Xcomp / Tcomp |
| Wrong native width | Strict/lenient rejection preserves the attached family |
| Wrong typed width or missing machine | Builder returns null without replacement |

Explicit private Core selection uses `Pss6cModels.install` with `PSS6C`.
The consumer retains the immutable record object, identifier, name, category,
status, public output and reference metadata. It preserves resolved input buses:
unit speed/electrical/accelerating-power signals ignore remote identifiers;
frequency/voltage/voltage-derivative signals use their configured bus, and
compensation uses the machine terminal. The existing builder restricts second
input codes to 1–6; no new imported channel-2 compensated input is claimed.

All eleven-coordinate equations, receiving, two input sweeps, histories and
numerical combinations remain in private Core. Core
`docs/dynamic-models/java-first-pss6c.md` maps the inspected published diagram,
record/parameter/units layout, ten named native observations, optional power
filter, 31 physical-memory columns and callback/publication rules. Plugin
copies no controller filter or integration law.

The validator reports the selected family as `Ieee2016PSS6CStabilizer`,
retaining its explicit uncovered count without initializing the graph or
changing raw data. Cold named-state access retains the native unreceived-data
exception rather than making validation silently receive the controller.
This is canonical identity preservation, not added parameter-validation coverage.

## Accepted paired verification

Receipt `java-first-pss6c-plugin-v1` records **22 selected cases**, zero
failures/errors/skips: eleven new consumer methods, five existing builder
response/correction/compensation/hysteresis methods, three existing native-schema
methods, one unchanged native full-solver reference method and two affected
typed-PSS5C identity/metadata consumers. Core physical commit `474be3476` is
paired with the already qualified PSS6C kernel. Exact installed Core
1.6.2-SNAPSHOT JAR SHA-256 values are:

- Library: `175fed8f0630a7c1667e3031d3af66bad00ac94aa6a2b81cc5e79cd8c43cc205`.
- Test artifact: `d1a147a1d90dcfe7a8185d6de0cfa3e5db5f4594dfc88fffacf07e339dcdbdcf`.

These are the same artifacts qualified by 42 selected physical/coupled Core
methods and 48 zero-allocation profiles. Installation uses those exact bytes,
without a rebuild or repeated Core tests. The accepted kernel has a separate
26-method/32-profile receipt and unchanged bytecode; the native controller/data
bytecode is unchanged too.

Consumer traces cover both ordinary solvers, flat/fault operation, signed/
bypassed/corrected graphs, remote and compensated/voltage-derivative inputs,
unit-signal remote-identifier ignoring, public writes and inactive/reactivation.
Every eleven-state active/committed/trial vector and first slope is compared,
alongside ten named observations, committed power, two input signals, latch,
raw/gated output, machine/bus/exciter and recorded channels. Native and extended
records retain caller-array independence and their distinct power-filter tails.

The exact native reference case is paired in both ordinary solvers. The
unchanged native checker preserves its original full-solver boundary/output/
ten-state tolerances and reference sampling scope. Other variants are port
comparisons, not newly independent reference qualification. Reference files,
embedded values, source and runtime JAR hashes bind the accepted receipt.
The first fast compile used an overly specific method on a generic network
reference; the corrected helper uses its existing bus lookup. That rejected
source/log remains retained and no numerical law/tolerance changed.

Only affected methods/classes run; no full Core/Plugin suite. Neutral-language
and whitespace checks pass. Heavy work uses CPUs 0–7 and 16–23 on the shared
host, with no application performance claim. Component allocation sources are
preboxed to exclude observer boxing; whole-machine allocation is not inferred.

The migration ledger advances to **101/173 ports**, including **8/15 stabilizers**,
with **72 remaining**. PSS7C is next. Independent new-engine, performance/release,
CML retirement and SIMD gates remain open; Plugin-only controllers stay deferred.
