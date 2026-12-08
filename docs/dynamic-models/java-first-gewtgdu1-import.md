# GEWTGDU1 selected-source import qualification

The unchanged native wrapper imports six source constants plus allocation header
fields (catalog cardinality 13). The default builder still constructs the native
source. Explicit Core selection installs a network-local `FamilyGewtgdu1` row
through `Gewtgdu1Models.install` before converter initialization. Use
`getWindSource` for the selected source; native typed accessors retain their
original signatures and native default behavior. Native reimport restores that
original route. No Plugin production parser or model implementation changed.

The tested consumer boundary is received aerodynamic base -> prescribed wind
source -> aerodynamic/shaft/pitch and electrical converter feedback. Model
block/equation documentation remains in the private Core modeling document;
Plugin contains import and consumer checks only.

Thirteen focused methods pass on actual installed Core 1.6.2-SNAPSHOT artifacts:
eight new consumer methods, three adjacent native source methods and two existing
native complete-stack methods. Paired ordinary and retained staggered traces
compare source clock/cache, all 29 stack coordinates, converter output/P/Q,
recorder/named states, complex bus voltage and frequency at each endpoint. The
active electrical controller and configured terminal voltage depression are
asserted. Strict malformed allocation/timing/unknown-name inputs cannot displace
a selected source. Reimport, network isolation, pure observation/rate queries and
staggered attachment-identity rejection also pass.

Receipt: Core `.verification-build/java-first-gewtgdu1-plugin-v1`. Its runtime
JAR bytes are unchanged before/after execution and match the installed qualified
Core output. No full suite reran, and packaging used skipped tests. These are
retained-runtime port checks; no independent trajectory, new-engine acceptance,
whole-stack allocation or performance claim is made. Earlier unchanged kernel,
facade and allocation evidence is reused by source/class identity.
