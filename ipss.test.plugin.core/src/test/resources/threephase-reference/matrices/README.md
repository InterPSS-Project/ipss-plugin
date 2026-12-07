# Historical matrix snapshots

`ThreeBusYabc.m` and `twoBusYabc.m` are the original tracked matrix outputs from
the former three-phase module's `output` directory. Their contents are preserved
byte for byte. They are archival examples, not automatically validated numerical
reference fixtures for the current solver.

The corresponding test sources are
`org.interpss.threePhase.system.ThreeBus_3Phase_Test` and
`org.interpss.threePhase.system.TwoBus_3Phase_Test`. Their optional output calls
remain commented out; no active test reads these snapshots.
