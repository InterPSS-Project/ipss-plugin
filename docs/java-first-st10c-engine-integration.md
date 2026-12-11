# Imported ST10C physical engine integration

ST10C is qualified on the paired Core 1.6.2-SNAPSHOT physical engine. Its
diagram, ten raw memories, thirty-one outputs and physical base map are in
`docs/dynamic-models/java-first-engine-st10c-network.md` in the paired Core
checkout. Plugin retains strict record decoding and native default selection;
this checkpoint adds only integration tests and documentation.

All thirty values in the supplied original ST10C record are asserted before
variant edits. Original RAW/DYR files remain byte-identical. The strict schema
still accepts exactly thirty fields, rejects twenty-nine/thirty-one fields and
introduces no ESST10C decoder alias. Variant zero preserves the complete record.
Three separate structural variants reuse existing retained-port fixture values:
compound source, coherent all-lag bypass, and short TR/T1. They do not retune or
replace the original-record acceptance gate.

Four new methods cover original flat receiving without native initialization,
original faults against both retained solvers, three structural fault variants
against both solvers, and three off-base sensing/source/current studies.
The engine declares forty-one typed ST10C channels and selects the eleven-output
GENROU phasor layout; the retained controller's ten raw states stay untouched
during cold engine receiving.

Fault studies use 0.5 ms steps over 0.5 seconds, retaining .01-rad angle, 1e-4
speed, 1e-3 voltage and .03 physical-EFD bounds. Every fault must move physical
field voltage. Initialized native references explicitly share the nominal
preparation policy; all three effective TR/KR/T1 values are asserted equal.

The supported zero-compensation provider supplies normalized VT to both sensing
and separate sensor forcing. Physical V_RE/V_IM and already machine-base
I_RE/I_IM remain separate, with exciter-base LADIFD supplying IFD. Reverse EFD
publishes the physical machine field. Off-base tests force normalized sensing
to differ from physical bus voltage and verify every phasor/current capture.
No extra base conversion, speed multiplier or native numerical callback is
introduced by the binding.

Fourteen affected methods pass on their first run: four new imported-engine
methods, the existing cardinality method, eight existing builder/equation
methods and the unchanged independent SMIB reference. Installed library/test
JAR class entries match qualified Core output exactly, with one Core owner per
accepted Plugin report. Core's ten selected network methods pass all 42 flat
and 42 fault profiles against both retained solvers. Earlier receiving,
independent reference and allocation results are reused by exact identities;
no broad catalog or unrelated allocation suite repeats.

Local receipts in the paired Core checkout are st10c-engine-qualified.json,
st10c-engine-paired-qualified.json and java-first-st10c-engine-plugin-v1 under
.verification-build. Active stabilizers, nonzero compensation, unknown
providers, wider active-switching convergence, complete-system performance,
release and CML retirement remain separate gates. Earlier unresolved model
decisions are unchanged; this does not complete the overall migration plan.
