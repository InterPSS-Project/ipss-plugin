# Imported AC4C engine qualification

`JavaFirstAc4cEngineIntegrationTest` receives the original native AC4C record
with strict import. Flat runs leave native controller state uninitialized and
unchanged. Faults compare DStabSolverImpl and DynamicSimulationSolverBase using
actual published EFD at the same endpoints. Original 5 ms bounds remain angle
.01 rad, speed 1e-4 pu, voltage 1e-3 pu and EFD .03 pu. A nonzero response is
required. Original fixture bytes and native parameter cardinalities are intact.

A separately labeled typed variation sets TA to zero after strict import and
before initialization. It uses both retained references and the same bounds;
it is not relabeled as an original native record. No parser/schema or public
production factory selection changes in this checkpoint.

Ten affected Plugin cases pass: three new imported-engine cases, six existing
AC4C schema/component checks and one existing native SMIB reference check.
They use exact qualified Core 1.6.2 library/test artifacts. The final affected
Core engine run passes 37 cases. Packaging/install skips tests and preserves
all qualified class bytes. No full Core or Plugin catalog is repeated.

Core's private model page maps the preparation and physical signal boundaries,
state/history conventions, limits, explicit recording and transactions. The
qualified cases include all added two-row choices, dynamic/bypass/limiter
faults, active output clipping, independent component dynamics, refinement,
sparse/dense agreement, source freezing, failed-step restoration and public
replay. Native reference evidence is not relabeled as independent engine
qualification. Public checkpoints restore numerical history; caller parameter
errors must be repaired explicitly before retry. Automatic event-side recording
keeps its separately qualified scope.

Source, selected XML classpaths, compiled classes, packaged artifacts and
runtime hashes bind Core receipts java-first-ac4c-engine-v1,
java-first-ac4c-engine-artifacts-v1 and java-first-ac4c-engine-plugin-v2.
The initial Plugin setup rejection launched no Maven/Java job and is retained
separately. Pending AC3C and PSS2A work is excluded and preserved. Wider
compositions, independent engine/system/external references, whole-run costs,
performance, release and CML retirement remain open. No timing or allocation
claim follows from this functional checkpoint.
