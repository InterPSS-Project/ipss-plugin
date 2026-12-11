# Imported ESAC2A engine qualification

`JavaFirstEsac2aEngineIntegrationTest` receives the original native ESAC2A
record with strict import. It checks flat operation without initializing
native CML and compares faults on DStabSolverImpl and
DynamicSimulationSolverBase. At 5 ms the original bounds remain angle .01 rad,
speed 1e-4 pu, voltage 1e-3 pu and published EFD .03 pu, with a required
nonzero field response. The original fixture and native cardinality are unchanged.

Eight affected Plugin cases pass on final qualified Core 1.6.2 artifacts:
two ESAC2A import/engine cases, two existing AC1 cases and four SEXS consumer
cases. Core qualifies 45 distinct affected cases, including eleven final
ESAC2A engine gates. The final test addition reruns only that owner; 34
unchanged results reuse exact source/class/runtime evidence. No full Core
or Plugin catalog is repeated; packaging/install skips Core tests.

Core's private model documentation maps the selected physical bindings,
receiving rules, state coordinates, live field-limit behavior and recording.
Its acceptance includes mixed rows, original physical fault bounds, active
field-limit contact and replay, independent controller dynamics, selected
signal/base checks, frozen source choices and failed-step restoration.
The independent controller reference is not a full independent network or
external-simulator trajectory. Active-limit coverage belongs to the Core
fixture; this original imported record is not relabeled as an active-limit test.

Source, selected classpaths, compiled classes, packaged artifacts and runtime
hashes bind Core receipts java-first-esac2a-engine-v2/-v3,
java-first-esac2a-engine-artifacts-v2 and java-first-esac2a-engine-plugin-v2.
Pending PSS2A work remains excluded and preserved. Wider compositions,
machine/system/external references, whole-run costs/performance, release and
CML retirement remain open. No allocation or timing claim follows.
