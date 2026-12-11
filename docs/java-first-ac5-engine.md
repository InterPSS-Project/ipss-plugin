# Imported AC5C and ESAC5A engine qualification

`JavaFirstAc5EngineIntegrationTest` receives the original native AC5C and
ESAC5A records with strict import. Flat runs leave native controller state
uninitialized. Faults compare DStabSolverImpl and DynamicSimulationSolverBase
using actual published field output at identical endpoints. Original 5 ms
bounds remain angle .01 rad, speed 1e-4 pu, voltage 1e-3 pu and EFD .03 pu.
Each profile must respond to the fault. Fixture bytes and parameter
cardinalities remain unchanged.

Two separately labeled typed profiles select regulator bypass, then optional
lag bypasses with speed enabled after strict import and before initialization.
They use both retained references and the same bounds. Neither is relabeled
as an original native record. No parser/schema or default factory selection
changes. Model-specific options retain their variant behavior.

Nineteen affected Plugin cases pass: four new imported-engine checks, seven
existing AC5C schema/component cases, six ESAC5A schema/component cases and
two existing native SMIB reference cases. All use exact qualified Core 1.6.2
library/test artifacts. Core has 43 distinct affected cases: 23 newly executed
engine/binding/rollback checks plus 20 unchanged receiving/port results reused
with matching source, compiled-class and runtime identity. Packaging/install
skips tests and preserves all qualified class bytes. No full catalog is repeated.

Core's private model pages map physical signal/receiving boundaries, raw
coordinates, variant rules, feedback bypasses, limits, recording and histories.
The exercised scope covers all added mixed choices, original/speed/bypass/
limiter faults, independent component dynamics, original-data refinement,
active field limits, physical bases, source freezing, sparse/dense agreement,
failed steps and public replay. The controller oracle and existing native
references are not independent engine/network qualification. Automatic
event-side recording retains its separate scope. Public numerical-history
checkpoints do not repair caller parameter edits; repair precedes retry.

Source, selected XML classpaths, compiled classes, packaged artifacts and
runtime hashes bind receipts java-first-ac5-engine-receiving-v1,
java-first-ac5-engine-v1, java-first-ac5-engine-artifacts-v1 and
java-first-ac5-engine-plugin-v1. An inherited terminal-label wording artifact
is recorded separately from the correct source selectors/XML evidence; no
numerical rerun or change follows. Pending AC3C/PSS2A work remains excluded
and preserved. Wider compositions, independent engine/system/external
references, recording costs, whole-run performance, release and CML retirement
remain open. No timing or allocation claim follows from these functional tests.
