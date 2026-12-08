# IEELBL/IEELAR Java-first import checkpoint

The importer now selects the qualified Core IEEL realization through a common
physical-load interface. Default and unrelated choices retain native owners;
`IEEL` selects both source names, source-specific choices select that scope,
and `ALL` follows the existing selector fallback. The two source names remain
one Core model migration. Model equations, block diagrams and numeric storage
documentation stay in private Core.

```mermaid
flowchart LR
  R["Existing 14-field record schema"] --> T["Existing active load targets and priority"]
  T --> B["Builder addIeelLoadSource"]
  B --> C["Core canonical factory and binding preflight"]
  C --> N["Native physical load"]
  C --> F["Family physical load"]
  N --> I["Common IEEL physical identity"]
  F --> I
  I --> P["Duplicate/specific-scope predicates"]
  I --> A["Source assignment report"]
  I --> S["Production staggered load admission"]
```

The builder receives the exact bus/parent objects already resolved by the
reader and delegates to Core. The reader retains its record cardinality,
typed data order, area and explicit-load targeting, active/inactive filtering,
whole explicit-target conflict check and specific-over-default priority.
Existing parser disposition categories are preserved: malformed cardinality
uses rejection, while the retained runtime-error path reports duplicate or
invalid-data errors. The selected path must match native dispositions.

The parser uses the common identity for duplicate and specific/default checks.
Assignment reporting keeps IEELBL/IEELAR as the applied source name rather than
exposing the family implementation class. Production staggered admission accepts
the common zero-coordinate IEEL contract. No solver arithmetic, record schema,
catalog descriptor, existing typed builder body or dependency version changes.

Qualification consists of **26 distinct methods**:

- 13 new selected-import methods cover canonical, alias-only, unrelated and ALL
  choices; exact source scope and priority in both orders; active/inactive and
  outside-area targets; repeated-area and wildcard conflicts without extra
  rows; ten malformed schema/data cases with native status parity; source
  assignment labels; builder preflight; and load-record area overriding bus area.
- They include 24 complete native/family network pairs, each with initialization
  and 100 endpoints, covering all three retained runtimes, flat/fault behavior,
  accepted load changes, mixed native/family scopes and ALL selection. Bus
  phasors/frequency, machine electrical/mechanical boundaries, load normalization,
  physical power/shunt/source and recorder values remain exact. Fault movement
  is required. ALL retains the existing companion-construction routes; this is
  not a claim that every companion machine is selected by a new builder.
- Selected Core power playback matches native exactly and remains within the
  existing embedded reference bounds. No reference data, thresholds or native
  executable artifacts were changed or regenerated.
- Eight unchanged native IEEL methods and five directly affected existing
  load-priority/configuration methods pass and are reused at exact source and
  runtime identities after the selected test-class correction.

All runtime JARs were fingerprinted before/after. The qualified Core version is
`1.6.2-SNAPSHOT`; installed library SHA-256 is
`397cb87daad8a3cbd1a999596638798f70afd3bdc3ee98fcb942594667d737d8`.
The companion Core test utility artifact is unchanged. Test execution used a
2 GiB heap, bounded owned processes/output/free-space guards and the modeling
CPU partition. No full Core/Plugin regression or performance comparison ran.

Private Core receipts are `java-first-ieel-plugin-v1` (fixture generator cast
compile failure), `java-first-ieel-plugin-v2` (three new tests assumed the wrong
parser disposition; all unchanged native/priority methods passed), and
`java-first-ieel-plugin-v3` (13 selected methods and the combined 26-method
source-bound qualification). Only test type/status expectations changed after
the initial production compile. Earlier attempts remain retained.

This accepts the IEEL retained-runtime/import migration. Independent reference
coverage beyond the retained checkpoints, new-engine system qualification,
whole-network serialization, performance/release, CML retirement and SIMD gates
remain separate. Plugin-only controllers remain deferred.
