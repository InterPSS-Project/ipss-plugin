# Imported ESAC6A engine qualification

`JavaFirstEsac6aEngineIntegrationTest` receives the original native ESAC6A
record under strict import. Flat engine runs leave native state uninitialized.
Faults compare both retained solver implementations at matching endpoints,
including actual published EFD. Original 5 ms bounds remain angle .01 rad,
speed 1e-4 pu, voltage 1e-3 pu and EFD .03 pu; nonzero response is required.
Original RAW/DYR bytes, native cardinality and production factory stay intact.

The typed speed/transfer-bypass profile is explicitly applied after strict
receiving. It is not relabeled as the original fixture. A separate imported
IEEE voltage-provider check sets nonuniform machine rated voltage before
engine initialization and verifies machine-base sensing, physical terminal
limit scaling, both current views, authoritative speed and reverse EFD. The
two voltage sources must differ; equality at a uniform base is insufficient.

18 selected Plugin cases pass: four new engine, twelve schema/component and
two existing native SMIB references. Core qualifies 68 distinct affected cases:
24 newly executed engine/binding/rollback and 44 unchanged receiving/native/
equation/port results reused by exact source, compiled-class and runtime
identities. Exact tested Core 1.6.2 artifacts are packaged/installed with
tests skipped and every qualified production class byte checked. No full
catalog, allocation test or timing campaign is repeated.

Core private documentation maps the five-state diagram to coordinates,
physical input bases, forcing/projection/publication epochs, initialization,
moving state limits and observation histories. ESAC6A remains a separate
graph from AC6C. Known zero-compensation IEEE providers and plain-machine raw
fallbacks have distinct cold maps; unknown providers reject before callbacks.
Nonzero compensation and active stabilizer owners remain outside this scope.
Five named-state and nine diagram channels preserve their evidence origins,
without inventing native tables or extending automatic event-side recording.

Evidence includes all added mixed-row choices, original/typed faults, an
independent component ODE across sixteen optional bypass combinations,
original-data refinement, active moving-state limits, physical maps/source
freezing, sparse/dense agreement, pure recording, invalid candidates and
failed-step/public-checkpoint replay. Public checkpoints restore numerical
history, not caller parameter edits; repair precedes retry. Independent
component and retained native checks are not independent machine/network or
external-simulator qualification. System comparisons start at nominal speed.

Receipts java-first-esac6a-engine-receiving-v1, java-first-esac6a-engine-v1,
java-first-esac6a-engine-artifacts-v1 and java-first-esac6a-engine-plugin-v1
bind sources, XML classpaths, compiled classes, JARs and artifacts. Pending
AC3C/PSS2A work is excluded and preserved. Wider compositions/providers,
non-nominal system and external references, recording costs, whole-run
performance, release and CML retirement remain open.
