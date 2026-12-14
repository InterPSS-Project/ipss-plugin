# Shared generator-trip protection timing and cold source

This first slice extracts the existing FRQTPAT/VTGTPAT accepted timing into Core. Native receiving, target status mutation, network topology rebuild, physical-action flag, operation flag and action time remain in Plugin. It is not yet a physical-engine protection owner or a full-network protection qualification.

## Blocks and units

`entered thresholds/delays -> immutable GeneratorTripProtectionData -> accepted/post-event START sample -> predictor/corrector (no timer integration) -> positive accepted ENDPOINT -> pickup stage -> independently rounded breaker stage -> boolean operation request -> unchanged native action`

FRQTPAT inputs/thresholds use Hz (`bus frequency pu * nominal Hz`); VTGTPAT uses voltage magnitude pu. All delays, elapsed values and accepted dt use seconds. Band violation is strict `< lower || > upper`; equality is healthy. A healthy start followed by an outside endpoint contributes no prior outside interval. Positive pickup must still wait for an accepted interval. Recovery before pickup clears both timer coordinates. After pickup, breaker timing remains latched even if later endpoints return in band.

Pickup and breaker separately use `elapsed + 0.5 * currentAcceptedDt + 1e-12 >= enteredDelay`. Their delays are never summed or retuned. Positive pickup completion credits no rounding remainder to breaker time; zero pickup credits only the actual outside interval. Core's one caller-owned `GeneratorTripTiming.Memory` contains six timing coordinates/latches and has allocation-free copy/reset. It holds no bus, device, callback, identity or action flag.

Native zero-dt or already-tripped callbacks return before sampling an endpoint. Invalid dt returns false before mutation; nonfinite accepted endpoint returns false before elapsed advancement. Start-sample comparisons preserve existing NaN comparison behavior. The Core positive-only advance entry checks its own declared preconditions, while the native wrapper retains its original early guards and returns successful waiting as true. An operation request invokes the unchanged native action with the same accumulated elapsed time. Native action failure/retry and already-disconnected target behavior are not replaced by the helper.

## Cold API and conversion map

`GeneratorTripProtectionSource.coldConfiguration()` returns a `GeneratorTripSource` containing actual monitored bus, target bus and contributor identities, explicit Hz/voltage-pu metric, copied entered data and relay ID. The thin final FRQTPAT/VTGTPAT classes declare those observation policies. An arbitrary custom base subclass defaults unsupported for cold migration; its native behavior remains usable.

The existing Plugin `GeneratorTripRelayData(lower,upper,pickup,breaker)` constructor/API and validation stay unchanged. An additive `toCoreData()` copies all four values without normalization. Cold descriptors do not initialize/read timer or model output state. Their identities must be resolved into genuine numeric bus observations and generator terminal handles before any future engine runtime; cold metadata alone earns no migration credit.

## Source-preservation evidence

`source-preservation.json` checks exact unchanged native initialization and physical-action method spans. The extracted accepted timing body is textually identical after field qualification into Memory, whitespace removal and the explicit waiting-result translation (`true` native success becomes `false` pure no-operation-request). The independent stage delay arithmetic is unchanged exactly. Reset still writes the same timing zeros and clears the same native flags. No native action/status operation was moved into Core.

## Focused verification and bounded command

Three new Core methods cover manually fixed observed tick tables (including 20.4+20.4 ms => 40 ticks and 20.6+20.6 ms => 42 ticks at 1 ms), endpoint onset, recovery, later in-band latched timing, exact threshold equality, invalid entries and caller-owned checkpoint restoration. Two paired Plugin methods use the actual final thin models and real generator disconnection, checking both metrics, source descriptor identities, bit-exact Core/native timer coordinates, zero-time callbacks, endpoint crossing, independent stages and unchanged operation flags.

All five methods pass in `.verification-build/generator-trip-protection-gate-v1/receipt.json`, with zero failures/errors/skips. No existing parameterized timing/topology suite has been rerun. These paired methods test thin adapter/native action integration; the independent golden expected tick tables establish timing expectations without calculating expected ticks from the new kernel expression.

The prepared command is `python -X utf8 .verification-build/generator-trip-protection-v1/launch.py`. It executed successfully. It reuses the reviewed proper packaged Core/Plugin frozen runtime, compiles only the ten candidate Java files plus the existing observer launcher, and selects exactly the five new methods. It binds source/runtime banks before/after; uses two active processors, inherited CPU mask 0xFF00FF, 2 GiB JVM heaps, 180-second owned compile/test bounds, 16 MiB capture and 2 GiB free-disk reserve. No Maven installation, production dependency or full catalog run is involved.

## Genuine equation-engine owner follow-up

The next slice must introduce numeric protection rows/accepted ownership using actual bus-frequency/voltage observations and prepared generator terminal handles. It must preserve START-sample timing, ENDPOINT eligibility and independent stage rounding; issue typed event requests; and include timer/request/action state in engine checkpoint/rollback. No native callback proxy or source-identity-only descriptor can satisfy that requirement. FamilyDStab/SynchronousMachines wiring and actual full-network trip evidence remain separate pending work.


Build dependency: Core commit b84c6af09 (1.6.2) supplies the additive shared types. The last installed Core JAR predates those types; package/install the updated qualified revision before an ordinary Plugin Maven build. This paired five-method gate compiled the exact candidate Core and Plugin sources over frozen packaged dependencies without installation.
