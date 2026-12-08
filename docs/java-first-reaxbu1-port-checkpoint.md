# REAXB retained port checkpoint

Core and Plugin remain at 1.6.2-SNAPSHOT. Core `5789cf836`, `61c398c50` and
`85e4a2b5d` provide the REAXBU1 two-axis equations, row-backed plant/observation
lifecycle and explicit GE/generic electrical/shared-solver attachment. The
block diagram, row columns, units, zero-weight convention, plant callback order
and exceptional publication epochs are documented in Core
`docs/dynamic-models/java-first-reaxbu1.md`.

REAX3BU1 and REAX4BU1 keep their native fourteen-field wrappers, one attachment
ICON, seven constants and allocation header. Native construction remains default;
explicit selection preserves the entered name, typed data and upstream plant.
The only Plugin production change is five getter substitutions in late PLNTBU1
binding. Exact source inversion reconstructs the prior builder bytes. Parser,
catalog, validation, creation policy, record contracts and default data stay
unchanged. Generic occupied-port rules still require explicit detachment before
selection; GE retains its original replacement-allowed policy.

Nineteen selected methods pass with no failures/errors/skips: thirteen new
schema/host/coupling/lifecycle/analytic methods and six original direct plant,
REGCB/shared-owner and selected-pitch consumers. Two new test compile-time type
errors and one standalone-probe working-directory setup failure are retained;
the new class alone was compiled for fixture admission, then the final selected
Maven gate passed on its first numerical run. No production fix, numerical
threshold change or broad Core/Plugin suite followed those harness corrections.

The actual imported graph matrix includes GEWTGCU1/GEWTECU1, REGCA1 with
REECA1/B/C/D, and the currently supported REGCB1 imports with REECA1/D. Both
ordinary runtimes and native shared graphs retain exact endpoint coordinates,
scalar electrical state/history fields, available named/recorder/snapshot maps,
auxiliary reference/output/observations, converter outputs, bus voltage/frequency
and GE wind clock. Faults retain an explicit voltage-depression assertion. Zero
lag/threshold, zero participation, selected GE shaft/aerodynamic/pitch/wind
composition and nonunity machine-base conversion are covered. Shared graphs
bind one auxiliary and one plant exactly once. Late plant-first/auxiliary-first/
after-selection records preserve the plant link; malformed records preserve
selected ownership. Valid native reimport retains each host's prior replacement
or occupied-port rejection. Queries do not integrate states; owner/plant changes
retain prepared-attachment rejection, and host receiving retains native history
rules. The installed selected lag preserves the independent closed-form
predictor/corrector checkpoints at unchanged 1e-15 ceilings.

Receipts are retained in Core `.verification-build/java-first-reaxbu1-plugin-v1`,
`-v2` and `-v3`, plus the two narrow harness-admission directories. The accepted
receipt is `-v3`; earlier compile/setup attempts remain separate. Core artifact
identities are in `.verification-build/java-first-reaxbu1-artifacts-v1`.
Qualified packaging/install skipped tests and runtime dependency bytes stayed
unchanged throughout Plugin checks. No performance claim or benchmark ran.

Retained migration credit follows the Core ledger reconciliation. This does not
upgrade physical status or create a new independent whole-network simulator
trajectory. The existing private REAXB replay corpus is absent from both this
worktree and the main checkout, so no unavailable simulator replay is claimed.
Independent physical/source, new-engine/nonlinear-network, performance/release,
CML retirement and SIMD gates remain open. Plugin-only controllers stay deferred.
