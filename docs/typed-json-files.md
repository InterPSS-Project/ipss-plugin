# Typed JSON study files

JSON study inputs use a descriptive filename suffix and an optional identity header:

| Input | Filename | `format` |
| --- | --- | --- |
| Contingencies, flat or grouped | `peak.contingency.json` | `ipss.contingency` |
| Branch or interface monitors | `branches.monitor.json` | `ipss.monitor` |
| Branch ratings | `lines.rating.json` | `ipss.rating` |
| AC load-flow settings | `default.aclf.json` | `ipss.aclf` |

Typed headers declare `schemaVersion: 1`. Contingency and monitor exports and saved
ACLF configuration files include the header. Readers validate a declared type and
version, and continue accepting legacy inputs without a `format` header. Existing
rating arrays, maps, and CSV files remain supported; typed rating maps ignore the
header fields when collecting ratings.

The fixture copies under the core, integration-test, and sample modules use this
convention. The Python command helper loads `config/default.aclf.json`. Test and
sample references use the migrated filenames, including external Desktop example
paths. Simulation data, contingency actions, monitor selections, ratings, and
solver settings are preserved. Historical benchmark evidence and native network
formats retain their existing schemas.

`TypedStudyJsonTest` covers exports, legacy reads, invalid declared headers, and
ACLF overlays. `TypedJsonFixturesTest` reads all 18 migrated fixtures through the
existing input APIs. Run the relevant tests with Java 21 and bounded output:

```bash
python tools/run_bounded.py --log target/typed-json-tests.log -- mvn -o -B -pl ipss.plugin.core,ipss.test.plugin.core -am -Dtest=TypedStudyJsonTest,TypedJsonFixturesTest,ContingencyFileUtilTest,AclfRunConfigRecTest,BranchRatingFileUtilTest -Dsurefire.failIfNoSpecifiedTests=false -DargLine=-Xmx2g test
```
