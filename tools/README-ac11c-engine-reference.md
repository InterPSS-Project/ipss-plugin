# AC11C engine external-reference probe

`verify_ac11c_engine_reference.py` runs a standalone test utility against an
explicit candidate Core build and the existing cold-paired PowerWorld numeric
projection. It does not invoke Maven, install Core, select a new default, or
qualify engine adoption automatically. It is outside test discovery because
the proposed AC11C registration may still be unpromoted.

The Java probe is
`ipss.test.plugin.core/src/test/java/org/interpss/core/dstab/Ac11cEngineExternalReferenceProbe.java`.
Its block, coordinate, base and evidence map is documented in Core at
`docs/dynamic-models/java-first-engine-ac11c-external-reference.md`.

## Inputs and execution

Use Java 21, Python 3 and Windows. The existing `tools/run_bounded.py` supplies
owned-process-tree deadlines. Normal Plugin classes and a Surefire classpath
report must already exist. The candidate is an isolated Core verification build
with `ipss.core.lib/classes`, `ipss.core.test/classes` and
`ipss.core.test/test-classes`. Its qualification JSON must contain
`compiled_classes`, a map of relative production-class paths to SHA-256 values.

Example, with paths replaced by the actual retained candidate and report:

```text
python tools/verify_ac11c_engine_reference.py --core-build "E:/GitHub/core/.verification-build/ac11c-engine-source-v1/.verification-build/ac11c-engine-v1" --core-manifest "E:/GitHub/core/.verification-build/ac11c-engine-review-qualified.json" --classpath-report "ipss.test.plugin.core/target/surefire-reports/TEST-org.interpss.core.dstab.JavaFirstWt4g1PortIntegrationTest.xml" --output "E:/GitHub/core/.verification-build/ac11c-external-probe-new" --processors 12 --timeout-seconds 180
```

The output directory must be new. Relative report paths resolve from the
caller's working directory. Affinity is inherited from the caller; use the
agreed host partition launcher when sharing the machine. `--processors`
controls the JVM budget, not affinity. No performance or exclusivity claim
follows from functional verification.

The tool excludes installed Core library/test JARs and implicit working-directory
classpath entries. It places candidate classes first, compiles the exact Java
probe and two current reference wrappers into a new directory, and copies the
existing pinned numeric resource there. Candidate class hashes, Plugin runtime
JARs/directories and input/source identities are checked before/after execution.
No Plugin production source or reference fixture is modified.

## Model and reference contract

The original RAW and forty-parameter AC11C DYR hashes are preserved, with the
same constant-impedance load setup, 0.5-ms integration, one-second horizon and
three-cycle Bus1 fault used by `Ac11cIndependentSmibConformanceTest`.
The source projection has 2,003 event-aware samples and a pinned decompressed
digest; post-event occurrence handling and the original boundary exclusions
`abs(t-.05)<.0005` / `abs(t-.10)<.0005` are unchanged.

All nineteen original channel thresholds are checked: two bus magnitudes,
P/Q, relative angle/speed, four internal GENROU states, internal VE, sensed
voltage, six main/PSS/UEL filter/integral memories and OEL PI output. OEL PI
output is explicitly derived from its raw integral plus proportional input;
it is not mislabeled as raw OEL_I. Machine-base stator current is converted
once to system base before P/Q. Angles use degrees and the reference machine's
initial relative offset, matching the original conformance contract.

The projection does not contain physical EFD. The PSS input and memories are
zero in this fixture, so passing it does not establish externally excited PSS
or limiter-switching behavior. Native fields remain uninitialized after the
engine run, guarding against a hidden retained-runtime fallback.

## Evidence and failures

The directory records source/runtime identities, explicit javac/java argument
files, bounded console/exit receipts, the actual engine trajectory and all
nineteen maximum errors/times/thresholds. Every actual/reference quantity must
be finite. All channel failures are aggregated after preserving metrics.
The shared owned-process budget defaults to 180 seconds, with individual compile
and probe limits and a 2-GiB disk reserve. Only this tool's own children can be
closed; existing or foreign jobs are not stopped.

A successful result qualifies this original dynamic model at this grid and
fault. It does not waive failed legacy-envelope comparisons in other variants,
promote registration, establish full-bypass external equivalence, or close
recording/performance/release/retirement gates. Keep the raw simulator export
and private numeric material in their authorized channels; no new simulator
material is downloaded or embedded by this tool.
