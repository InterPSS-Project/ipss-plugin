# WTTQA1 selected torque-controller import

Strict WTTQA1/WTTQAU1 imports now use `addWttqa1Source`, selecting Core's family
owner and the native raw-power curve with `-Dipss.dynmodel.family=WTTQA1`.
Explicit `addWttqa1` retains the older typed filtered-power curve;
`addWttqa1FromNativeRecord` retains the original native implementation. The
16-value schema, replacement policy and missing-target guards are unchanged.
The stack getter exposes the actual selected owner.

Core's `docs/dynamic-models/java-first-wttqa1.md` maps the power sensor,
ordered/default curve, speed-reference sensor, PI error/gating, torque limit
and power publication to all row coordinates and facade operations. Complete
sequential helper updates remain distinct from staged common Heun and retained
two-step history. Receiving bias, published algebraic caches, tiny-time-constant
bypasses, actual observations and binary32 frozen-event policy are documented.

The focused Plugin gate passes 17 methods: two new integration methods,
five inherited selected-reference methods, their five original counterparts
and five feedback methods. Factory seams change construction only; every
original assertion, source fixture and bound remains identical. All ten recorded
torque-state/curve profiles pass their original four-channel envelopes on the
selected owner. No new simulator data or full coupled acceptance is claimed.

Twenty-four paired networks cover two disturbances, selectors 0/1/2, both
retained runtimes and mixed retained/selected WTDTA1/WTARA1 children, with
receiving plus 800 endpoints each (19,224 observations). All tests assert actual
retained REGCA1/REECA1 host classes and selected torque owner; mixed cases
also assert both family wind children. Physical states, diagnostics, derivative
snapshots, complete converter named outputs and three complex bus voltages
match. Explicit builder dialects, replacement, network isolation and missing
target allocation are checked.

Core passes 27 distinct affected methods, including nine new model/factory
methods. Only two added event/factory methods ran after the initial 25 checks.
The actual Plugin library matches tested installed Maven output; no broad
suite reran. Inventory 148/173 records the port. Native family host import binding,
full restart/serialization, new-engine/staggered qualification, independent
whole-stack acceptance, allocation/performance and release gates remain open.
Plugin-only controllers remain deferred; local runtime/XML receipts stay
outside commits.
