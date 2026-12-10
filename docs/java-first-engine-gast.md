# Imported GAST/GASTD engine qualification

`JavaFirstGastEngineIntegrationTest` checks actual PSSEMultiFileLoader receiving
for the nine-field GAST record and twelve-field GASTD record on GENROU. GASTD
uses the maintained SMIB fixture unchanged; GAST uses its nine-field prefix.
Both schemas initialize and run flat without constructing the native delay
blocks. Fault trajectories meet the existing 5 ms engine envelope on both
retained modified-Euler references: angle .01 rad, speed 1e-4 pu, voltage 1e-3
pu, field .03 pu and published shaft PM .005 pu. Positive shaft movement is
required. These are engine tolerance checks; exact legacy port tests remain
separate. No source parameter, sample time or threshold was fitted.

Eight selected Plugin tests pass on the exact qualified Core 1.6.2 artifacts,
including the existing SEXS and BBSEX1 engine consumers. Core evidence covers
113 affected cases and the independent five-state GENCLS/GAST ODE gate. Only
the final enhanced Core test class reran; 101 unchanged checks are bound by
production-class/source/runtime identity. The initial Plugin receipt expected
two generic engine methods; its retained XML shows four passed, so only that
observer count was corrected, without a test rerun.

Core's `docs/dynamic-models/java-first-engine-gast.md` contains the complete
block diagram and binding/base/recording map. This slice qualifies GAST beside
TGOV1 on the existing prepared machine set, not the wider governor/PSS or
system/release gates. Pending PSS2A code is excluded from the Core artifact.
No broad catalog, full-reactor tests or performance comparison was repeated.

Local paired evidence: `java-first-gast-engine-v1`,
`java-first-gast-engine-v2`, `java-first-gast-engine-artifacts-v1` and
`java-first-gast-engine-plugin-v1` under Core's `.verification-build`.
