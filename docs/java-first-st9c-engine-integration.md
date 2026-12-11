# Imported ST9C physical engine integration

ST9C is qualified on the paired Core 1.6.2-SNAPSHOT physical engine. The Core
block, state, sample-history and base map is
`docs/dynamic-models/java-first-engine-st9c-network.md` in the paired checkout.
Plugin retains strict record decoding and native default selection. This
checkpoint adds tests and documentation, with no production adapter change.

The original twenty-two-field record and RAW fixture remain byte-identical.
ST9C is the sole accepted imported spelling here; the existing strict schema
still rejects twenty-one/twenty-three fields and the alternate ESST9C name.
Variant zero uses every original parameter. Three explicit structural variants
reuse the coherent low-gain values from the existing retained-port fixture:
compound-source dynamic, fixed-source all-lag bypass, and fixed-source short
TR/TBD/TAS. They are separate typed studies and do not retune the supplied
original record or replace its acceptance gate.

Four new integration methods verify:

* Strict original import, required-field receiving and flat running without
  native initialization. The engine has twenty-two typed ST9C channels and the
  selected eleven-output GENROU phasor layout; native raw states stay zero.
* The original-record fault trajectory against both retained solvers.
* Three typed structural fault trajectories against both retained solvers.
* Original, compound and short-time off-base captures, where normalized sensing
  differs from physical bus voltage. VT/VT_RATE/VT_PREP/VT_COMPLETE receive the
  supported provider's normalized VT; V_RE/V_IM and I_RE/I_IM receive physical
  source phasors and already machine-base stator current, and IFD receives
  exciter-base LADIFD. Reverse EFD publishes the physical machine field.

All eight fault studies use 0.5 ms steps over 0.5 seconds, with the same fault
endpoints, .01-rad angle, 1e-4 speed, 1e-3 voltage and .03 physical-EFD bounds.
All six effective repaired parameters are asserted against the initialized
native controller with the same nominal preparation policy. Each fault must
move physical field voltage; flat trajectories are checked separately.

Thirteen affected methods pass: the four new methods, one existing exact-schema
method, seven existing builder/equation methods and the existing independent
SMIB reference. The first new-test compile used another model's name accessor;
it was corrected to the existing ST9C getName API before numerical execution.
The failed source and compile receipt remain in the local evidence archive.
No numerical production class, fixture threshold or reference artifact changed.

The installed Core library/test JAR class entries match the tested isolated
output exactly, with one Core owner on each accepted Plugin classpath. Core's
ten selected network methods pass all 42 flat and 42 fault profiles against
both retained solvers; the receiving/reference/allocation evidence is reused
through exact class and runtime identity. No broad Core/Plugin suite or
unrelated allocation catalog was repeated. Local receipts in the paired Core
checkout are `st9c-engine-qualified.json`, `st9c-engine-paired-qualified.json`
and `java-first-st9c-engine-plugin-v1/v2` under `.verification-build`.

Active stabilizers, unknown providers, nonzero voltage compensation, active
sampled-differential convergence, full-system performance, release and CML
retirement remain separate gates. Earlier unresolved model decisions are
unchanged. This checkpoint does not complete the overall migration plan.
