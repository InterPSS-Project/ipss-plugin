# Imported AC1C and AC2C engine qualification

`JavaFirstAccEngineIntegrationTest` receives the original native AC1C/AC2C
records with strict import. Flat runs do not initialize or mutate native
controller state. Faults compare DStabSolverImpl and DynamicSimulationSolverBase
using actual published field output on the same observation grid. Original
5 ms bounds remain angle .01 rad, speed 1e-4 pu, voltage 1e-3 pu and EFD .03 pu,
with a nonzero fault response required. Fixture bytes/cardinalities are unchanged.

A separately labeled typed variant sets TE to zero after strict record import
and before initialization. It runs both models on both references with the
same bounds. That variation is not relabeled as an original native record.

Nine affected Plugin cases pass: three new original/typed-algebraic cases,
two existing ESAC2A cases and four SEXS consumer cases. They use final qualified
Core 1.6.2 artifacts. Core qualifies 86 distinct affected cases; only the final
fourteen-case engine owner reruns after correcting a public-checkpoint test
assumption. The other 72 passing results reuse exact source/class/runtime
identity. No full Core or Plugin catalog is repeated; installation skips tests.

Core's private model page maps physical receiving/bindings, raw coordinates,
field limits, checked algebraic acceptance, diagram recording and transactions.
The engine rejects unresolved algebraic field points and nonfinite candidates;
retained port behavior stays unchanged. Public checkpoints restore numerical
history rather than caller parameter edits. Invalid parameters must be repaired
before resuming. Broader auxiliary owners remain explicit preparation gates.

Qualification includes mixed rows, dynamic/algebraic/bypass/limiter faults,
active field limits, independent controller dynamics and affine roots, physical
signal bases, source freezing, diagram recording, refinement, sparse/dense
agreement and failed-step/replay controls. A controller oracle is not a full
independent network or external-simulator reference. Automatic event-side
recording follows its separate qualification scope.

Source, selected classpaths, compiled classes, packaged artifacts and runtime
hashes bind Core receipts java-first-acc-engine-v1/-v2,
java-first-acc-engine-artifacts-v1 and java-first-acc-engine-plugin-v1.
Pending PSS2A work remains excluded and preserved. Wider compositions,
system/external references, whole-run costs/performance, release and CML
retirement remain open. No allocation or timing claim follows.
