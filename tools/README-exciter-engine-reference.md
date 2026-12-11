# Explicit-model external engine verification

`verify_exciter_engine_reference.py` supports AC9C and AC11C original SMIB
references. Each choice has its own Java observer, native inputs, projection,
field definitions and unchanged original tolerances. There is no fallback to
another model. `verify_ac11c_engine_reference.py` keeps its existing command
line as a fixed-AC11C compatibility entry point.

Use Java 21/Python 3 on Windows, existing compiled Plugin classes and a Surefire
classpath report. Pass an isolated candidate Core build and its qualification
JSON `compiled_classes` SHA-256 manifest. The candidate build must contain
`ipss.core.lib/classes`, `ipss.core.test/classes` and `ipss.core.test/test-classes`.
Installed Core JARs and implicit working-directory classpath entries are excluded.

```text
python tools/verify_exciter_engine_reference.py --model AC9C --core-build "E:/GitHub/core/.verification-build/ac9c-engine-source-v2/.verification-build/ac9c-engine-v2" --core-manifest "E:/GitHub/core/.verification-build/ac9c-engine-review-qualified.json" --classpath-report "ipss.test.plugin.core/target/surefire-reports/TEST-org.interpss.core.dstab.JavaFirstWt4g1PortIntegrationTest.xml" --output "E:/GitHub/core/.verification-build/ac9c-external-new" --processors 12 --timeout-seconds 180
```

Use a new output directory and the actual retained build/report paths. The
caller supplies affinity; processor budget alone does not partition cores.
Only owned compiler/probe processes are bounded, using the existing
`run_bounded.py`. Maven/install is never invoked. Source, candidate, Plugin
runtime, input and projection identities are checked. Wrong bytecode, unknown
models or changed pinned inputs reject rather than selecting substitute data.

For AC11C, the original nineteen-channel observer and standalone numeric
wrapper remain unchanged. See `README-ac11c-engine-reference.md`.
For AC9C, the pinned fresh contract chooses only `ac9c`, stages its original
verified RAW/DYR in the evidence directory and reads its own numeric resource.
The observer checks seventeen original channels at 0.5 ms over one second,
with the original fault, coordinate conventions and event exclusions.

AC9C's derivative output, current-regulator output and filtered feedback are
observables, not interchangeable raw memories. Its original-profile map
requires positive TE/TA/TF, disconnected limiters and no stabilizer; those
conditions are asserted. The observer computes derivative contribution from
PID_D, clipped VAVR from the limited PID/feedback/current integral, and reports
clipped VR and stored feedback. It does not call retained numerical getters.
There is no separate physical EFD channel in either projection. Neither
fixture establishes excited PSS, limiter switching or external equivalence
of all bypass variants.

The model/block/base/observable maps live in Core:

- `docs/dynamic-models/java-first-engine-ac9c-external-reference.md`
- `docs/dynamic-models/java-first-engine-ac11c-external-reference.md`

Every actual/reference value must be finite. All channel failures aggregate
after preserving actual trace and metric files. Qualified results pertain to
the explicit original fixture/grid only. They do not waive rejected legacy
comparisons, promote pending registration, or make performance/release claims.
Raw simulator exports remain in their authorized private channels; existing
numeric fixtures are not modified, duplicated into source, or downloaded.
