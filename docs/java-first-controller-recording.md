# Prepared controller-role recording

The matching Core 1.6.2 artifact exposes engine-owned controller recording by
machine ID, role and declared display name. Plugin record decoding and study
defaults are unchanged. Model equations and block mappings remain in Core.

```java
var monitor = new StateMonitor();
monitor.addControllerMonitor("Bus1-mach1", ControllerRecording.Role.EXCITER);
var recording = monitor.prepareControllerMonitoring(engine, 201);
monitor.recordControllers();
for (int step = 1; step <= 200; step++) {
    engine.step(0.005);
    if (step % 2 == 0 || step == 200) monitor.recordControllers();
}
var efd = monitor.getControllerSamples("Bus1-mach1",
    ControllerRecording.Role.EXCITER, DStabOutSymbol.OUT_SYMBOL_EXC_EFD);
monitor.releaseControllerMonitoring();
```

Empty names select all channels declared by the attached role. SEXS declares
the existing `Exciter Efd` table key and the two existing named-state labels
`First integrator` and `Second integrator`. BBSEX1 declares `Exciter Efd`.
SEXS additionally declares pure computed `Voltage error` and `Lead-lag output`.
BBSEX1 adds `Voltage error`, `Lead-lag output`, `Regulator output` and
`Before field limit`. These read only declared scalar dependencies; stored
output keys continue to mean the last published value.
TGOV1 declares `Governor Pm` plus explicitly identified diagram views for valve,
turbine and reheater storage. Named-state/diagram labels are distinguished from
legacy table keys in the returned channel metadata. Unknown names or absent
roles reject at preparation; unsupported roles are not inferred from records.

Recording reads selected published columns and the accepted engine clock.
It does not initialize or advance source controllers, build state tables or
evaluate outputs. Storage is reserved during preparation; cold exports are
detached arrays. Existing retained monitor preparation and handler callbacks
keep their own lifecycle. Caller-selected forced/equal-time samples retain
their order. The optional `runControllers(step, total, outputPerSteps)` API
automatically records initial/final, decimated-grid and both discontinuity
sides on the existing aligned fixed-step engine. Event sides are staged
privately and committed only after step success; numerical rollback follows
the existing engine policy, without an extra global state frame.

The focused receiving gate runs `JavaFirstEngineIntegrationTest`,
`JavaFirstBbsex1EngineIntegrationTest` and `PreparedTdMonitoringTest`: nine
tests pass against the exact qualified Core artifact. The added imported SEXS
case checks role selection, fault observations, explicit equal-time samples,
completed-log export and exact monitored/unmonitored trajectories/network work.
The primitive monitor and script-consumer checks remain green. No broad test
catalog or elapsed-performance comparison is run for this slice.

Wider model declarations/readers, stage/history-dependent signals, stabilizer/limiter
roles, unaligned event stepping and full-run performance remain separate
Core qualification work. This page does not expand the supported model set.


The automatic imported-case gate checks exact thinned timestamps, both sides
of fault application/clearing, a positive computed-signal jump and the final
published output. Monitored/unmonitored trajectories and network work match
exactly. A terminal event's right side serves the final sample; equal-time
sides are not deduplicated. Pending events at a starting clock are observed
when the existing step applies them. Manual recording remains available.
