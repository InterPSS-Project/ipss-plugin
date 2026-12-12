# IEEET1 Switch import boundary

The direct DYR adapter now preserves the model-selection meaning of Switch.
Switch=0 imports the existing IEEET1 owner with fourteen constants or the
existing fifteen-constant SPDMLT extension. Switch=1 selects IEEET2 in the
independent reference library, whose owner is not implemented here. Nonzero
selectors therefore receive UNSUPPORTED and never attach IEEET1 equations.
Nonfinite or malformed selector values receive REJECTED. Strict import fails;
nonstrict import retains the failure report. An existing controller is untouched.

Validation follows cardinality checks and explicit parameter overrides, before
attachment. Field order, catalog cardinalities, builder signatures, supplied
fixtures and reference trajectories stay unchanged. The typed no-Switch builder
still selects IEEET1. No IEEET2 alias or implementation is claimed.

Two generated tests previously treated Switch as unused. Their selector is now
zero and their remaining parameters/limits/trajectories stay intact: the field-
mapping test and the narrow-rail retained-port profile. Independent source
evidence supersedes the ignored-selector assumption; the new tests cover its
rejection explicitly. Private source/version provenance remains in Core's
evidence archive and model documentation.

Five new import tests cover both strictness modes, atomic rejection with a
preexisting controller, zero lexical forms and both cardinalities, field
alignment, invalid numeric values and independent cardinality rejection.
Direct builder, field mapping, zero-KE baseline, generated port profiles and
catalog checks are selected separately. All ten selected methods pass with
zero failures, errors or skips against the unchanged installed Core runtime.
No broad suite, Core installation or physical-network qualification was run.
No model equations or source constants are introduced into Plugin.
