# Imported AC6C engine qualification

`JavaFirstAc6cEngineIntegrationTest` receives the original native AC6C record
with strict import. Flat runs leave native state uninitialized. Faults compare
DStabSolverImpl and DynamicSimulationSolverBase using actual published EFD at
the same endpoints. Original 5 ms bounds remain angle .01 rad, speed 1e-4 pu,
voltage 1e-3 pu and EFD .03 pu, with nonzero response required. RAW/DYR bytes
and native parameter cardinality remain unchanged.

Separately labeled typed profiles select amplifier bypass and speed/transfer
bypasses after strict import and before initialization. They use both retained
references and unchanged bounds; neither is relabeled as the original record.
Parser/schema and default production factory selection do not change.

Sixteen affected Plugin cases pass: four new AC6C imports, seven existing
schema/component checks, one native SMIB reference and four AC5 engine
consumers affected by the shared cold map helper. All use exact qualified
Core 1.6.2 artifacts. Core qualifies 51 distinct affected cases: 25 newly
executed engine/binding/rollback/AC5 checks plus 26 unchanged receiving/port
results reused by source, compiled-class and runtime identity. Packaging/install
skips Core tests and preserves every qualified class byte. No full catalog runs.

Core's private model pages map physical receiving/signals, additive storage,
limits, explicit recording and history. Engine physical receiving handles
the enabled speed option separately from retained initialization; component
non-nominal checks do not establish a general non-nominal network reference.
The engine gates start at nominal load-flow speed. Original scalar/native and
zero-step compatibility paths remain unchanged. Explicit diagram views do not
invent native state keys or expand automatic event-side claims.

The exercised scope covers added mixed rows, original/speed/bypass/limiter
faults, independent component dynamics, original-data refinement, active field
bounds, physical bases, source freezing, sparse/dense agreement, recording,
failed candidates/correctors and public replay. Public checkpoints restore
numerical history, not caller parameter edits; repair precedes retry. Component
oracles and existing native references are not independent engine/network
qualification. ESAC6A remains a separate equation/projection graph.

Source, XML classpaths, compiled classes, runtime and artifact hashes bind
receipts java-first-ac6c-engine-receiving-v1, java-first-ac6c-engine-v1,
java-first-ac6c-engine-artifacts-v1 and java-first-ac6c-engine-plugin-v1.
Pending AC3C/PSS2A source remains excluded and preserved. Wider compositions,
non-nominal engine/system and independent external references, recording costs,
whole-run performance, release and CML retirement remain open. No allocation
or timing claim follows from these functional tests.
