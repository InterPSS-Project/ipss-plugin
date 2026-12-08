# WT3P1 explicit pitch-owner acceptance

Core and Plugin remain aligned on 1.6.2-SNAPSHOT. Core modeling documentation
`docs/dynamic-models/java-first-wt3p1.md` maps the three coordinates, speed and
compensation PI blocks, blade-time/live-step branch, rate/contact limits and
post-combination projection. Native model equations and default importing stay
unchanged. The shaft's explicit pitch-owner interface accepts the selected row;
its legacy native typed accessor rejects selected pitch rather than returning
a hidden native owner.

Twenty-four focused methods pass on the first run: twelve selected imported
pitch methods, two native schema methods, two original conformance methods,
four directly affected native managed-bundle methods and four typed-accessor
consumers from the accepted WT3G1 integration class. No unrelated model or broad
Core/Plugin suite ran. Packaging/install skipped tests after Core qualification.

Both Type-3 hosts and both ordinary runtimes retain exact flat/fault feedback,
including all nine electrical modes and selected WT3G1 plus selected pitch.
The selected one-second fault trace matches native at all 2,001 endpoints and
directly passes the original thirteen channel ceilings at 1,996 retained
reference samples after exactly the original event exclusions/interpolation.
Recorded reference-input pitch replay remains exact to the native controller;
its three original error limits pass with maxima 0.00776024, 0.000005456 and 0.
No reference fixture or threshold changed. Source/runtime hashes and per-channel
maxima are retained in Core `.verification-build/java-first-wt3p1-plugin-v1`.

Exact nine-constant parsing, native rate validation, malformed-row ownership,
late native reimport, named states, independent networks, pure queries,
reinitialization and invalid installation are covered. The existing native
WT3G2 managed staggered bundle rejects selected pitch before preparing owners;
native bundle state/rollback/attachment tests still pass. Standalone pitch shared
leaf behavior is qualified separately; full selected managed-bundle, new-engine,
performance/release and broader source qualification remain open.

No Plugin production constructor, parser, catalog, validator, production
schema/dependency or source fixture changed. Plugin-only controllers stay deferred.
