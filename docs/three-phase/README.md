# Three-phase documentation

These documents accompany the three-phase adapters and study integration in
`ipss.plugin.core` and the tests in `ipss.test.plugin.core`. The old
`ipss.plugin.3phase` artifact remains a compatibility dependency. See the
[module consolidation guide](../three-phase-module-consolidation.md) for current
ownership and test commands.

## Study guides

- [CIM distribution import](md/cim-distribution-import.md)
- [IEEE300 and IEEE8500 dynamic co-simulation](md/ieee300-ieee8500-dynamic-cosimulation.md)
- [Large distribution studies](md/interpss-opendss-large-scale-distribution-study-blog.md)
- [Feeder benchmark findings and figures](md/opendss-feeder-benchmark-findings.md)
- [Modeling flyer](html/interpss-three-phase-modeling-flyer.html) and its
  [PDF version](html/interpss-three-phase-modeling-flyer.pdf)

## Historical material

Plans, findings, recorded timings and figures retain their historical context.
Older commands and ownership descriptions may refer to the former module layout;
use the consolidation guide when reproducing a study. Moving these files does
not establish a new numerical or performance qualification.

The [original design note](legacy/notes.txt) is preserved verbatim as an archive,
not as the current network-model design. Historical two-bus and three-bus matrix
outputs are preserved with the
[integration-test resources](../../ipss.test.plugin.core/src/test/resources/threephase-reference/matrices/README.md).
