package org.interpss.multiNet.trans_dist;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Hashtable;
import java.util.List;

import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.numeric.datatype.Complex3x1;
import org.interpss.threePhase.dataParser.opendss.OpenDSSDataParser;
import com.interpss.core.threephase.powerflow.DistributionPowerFlowAlgorithm;
import com.interpss.core.threephase.powerflow.DistributionPostSolveOutputMode;
import org.interpss.threePhase.util.ThreePhaseObjectFactory;

import com.interpss.core.aclf.AclfGenCode;
import com.interpss.core.aclf.AclfLoadCode;
import com.interpss.core.algo.AclfMethodType;
import com.interpss.core.net.Branch;
import com.interpss.core.threephase.IBranch3Phase;
import com.interpss.core.threephase.IBus3Phase;
import com.interpss.core.threephase.INetwork3Phase;
import com.interpss.core.aclf.BaseAclfBus;
import com.interpss.core.aclf.BaseAclfNetwork;
import com.interpss.dstab.threephase.DStabNetwork3Phase;
import com.interpss.dstab.BaseDStabBus;
import com.interpss.dstab.BaseDStabNetwork;
import com.interpss.dstab.StaticLoadModel;
import com.interpss.dstab.algo.DynamicSimuAlgorithm;
import com.interpss.dstab.algo.DynamicSimuMethod;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.common.DStabSimuException;
import com.interpss.dstab.device.DynamicBusDeviceType;
import com.interpss.dstab.device.ConvergedNetworkAction;
import com.interpss.dstab.device.NetworkIterationAware;
import com.interpss.dstab.device.impl.DynamicBusDeviceImpl;

/** Shared fixture for a positive-sequence dynamic transmission / ABC feeder study. */
final class Ieee300Ieee8500DynamicFixture implements AutoCloseable {
    static final double INITIAL_VOLTAGE_WARNING_THRESHOLD = .95;
    final BaseDStabNetwork<?, ?> transmission;
    final java.util.Map<String, Double> initialPowerFlowVoltages;
    final DynamicSimuAlgorithm algorithm;
    final DStabSolverImpl solver;
    final List<FeederPort> ports = new ArrayList<>();
    final FeederBatch batch;
    Ieee300FaultContinuation faultContinuation;

    @FunctionalInterface interface NetworkSolveObserver {
        void record(String stage, double time, int iterations, double currentResidual, boolean converged)
                throws Exception;
    }

    void observeNetworkSolutions(NetworkSolveObserver observer) {
        invalidateCorrectedEndpointIfSupported();
        batch.observer = observer;
    }

    @FunctionalInterface interface InterfaceVoltageObserver {
        void record(String stage, double time, double voltageChange, double tolerance, boolean converged)
                throws Exception;
    }

    void enablePrimaryInterfaceVoltageGuard() {
        invalidateCorrectedEndpointIfSupported();
        batch.primaryVoltageGuard = true;
    }
    private void invalidateCorrectedEndpointIfSupported() {
        try { solver.getClass().getMethod("invalidateCorrectedEndpoint").invoke(solver); }
        catch (NoSuchMethodException olderCore) { /* Legacy scheduler has no retained endpoint. */ }
        catch (ReflectiveOperationException failure) { throw new IllegalStateException(failure); }
    }
    void configureCorrectedEndpointReuse(boolean enabled) throws Exception {
        try {
            solver.getClass().getMethod("setReuseCorrectedEndpoint", boolean.class).invoke(solver, enabled);
            if (enabled) {
                // This driver owns every static feeder and uses read-only stage observers.
                solver.getClass().getMethod("setCorrectedEndpointReuseEligibility",
                        java.util.function.BooleanSupplier.class).invoke(solver,
                                (java.util.function.BooleanSupplier) () -> true);
            }
        } catch (NoSuchMethodException olderCore) {
            require(!enabled, "Corrected endpoint reuse requires the qualified Core scheduler");
        }
    }
    long reusedCorrectedEndpoints() throws Exception {
        try { return (long)solver.getClass().getMethod("getReusedCorrectedEndpoints").invoke(solver); }
        catch (NoSuchMethodException olderCore) { return 0; }
    }
    void observeInterfaceVoltages(InterfaceVoltageObserver observer) {
        invalidateCorrectedEndpointIfSupported();
        batch.voltageObserver = observer;
    }
    long interfaceVoltageOnlyCorrections() {
        return ports.stream().mapToLong(port -> port.voltageOnlyCorrections).sum();
    }

    static double interfaceVoltageTolerancePu(double transmissionTolerance) {
        requireValidTolerance(transmissionTolerance);
        double tolerance = .5 * transmissionTolerance;
        requireValidTolerance(tolerance);
        return tolerance;
    }

    static double interfaceVoltageChangePu(Complex previous, Complex current,
            DStabSolverImpl.VoltageConvergenceNorm norm) {
        require(current != null && Double.isFinite(current.getReal()) && Double.isFinite(current.getImaginary()),
                "Invalid current boundary voltage");
        require(norm != null, "A boundary voltage norm is required");
        if (previous == null) return Double.POSITIVE_INFINITY;
        require(Double.isFinite(previous.getReal()) && Double.isFinite(previous.getImaginary()),
                "Invalid previous boundary voltage");
        var change = current.subtract(previous);
        return norm == DStabSolverImpl.VoltageConvergenceNorm.COMPLEX_MAGNITUDE ? change.abs()
                : Math.max(Math.abs(change.getReal()), Math.abs(change.getImaginary()));
    }

    void configureTransientTolerances(double voltage, double current, double currentBalance) {
        requireValidTolerance(voltage);
        requireValidTolerance(current);
        requireValidTolerance(currentBalance);
        invalidateCorrectedEndpointIfSupported();
        solver.setVoltageTolerance(voltage);
        ports.forEach(port -> port.currentTolerancePu = current);
        if (faultContinuation != null) faultContinuation.currentBalanceTolerancePu = currentBalance;
    }

    static void requireValidTolerance(double value) {
        require(Double.isFinite(value) && value > 0, "Tolerance must be finite and positive");
    }

    Ieee300Ieee8500DynamicFixture(int count, double step, double duration) throws Exception {
        this(count, step, duration, 1);
    }

    Ieee300Ieee8500DynamicFixture(int count, double step, double duration, int workers) throws Exception {
        this(count, step, duration, workers, true);
    }

    Ieee300Ieee8500DynamicFixture(int count, double step, double duration, int workers,
            boolean useFeederNorton) throws Exception {
        this(count, step, duration, workers, useFeederNorton, false);
    }

    Ieee300Ieee8500DynamicFixture(int count, double step, double duration, int workers,
            boolean useFeederNorton, boolean dynamicFeederSolver) throws Exception {
        this(count, step, duration, workers, useFeederNorton, dynamicFeederSolver, "");
    }

    Ieee300Ieee8500DynamicFixture(int count, double step, double duration, int workers,
            boolean useFeederNorton, boolean dynamicFeederSolver, String replacementBusId) throws Exception {
        this(count, step, duration, workers, useFeederNorton, dynamicFeederSolver, replacementBusId, true);
    }

    Ieee300Ieee8500DynamicFixture(int count, double step, double duration, int workers,
            boolean useFeederNorton, boolean dynamicFeederSolver, String replacementBusId,
            boolean preserveFeederSourceVoltage) throws Exception {
        this(count, step, duration, workers, useFeederNorton, dynamicFeederSolver,
                replacementBusId == null || replacementBusId.isBlank() ? java.util.Set.of()
                        : java.util.Set.of(replacementBusId.strip()), preserveFeederSourceVoltage);
    }

    Ieee300Ieee8500DynamicFixture(int count, double step, double duration, int workers,
            boolean useFeederNorton, boolean dynamicFeederSolver, java.util.Set<String> replacementBusIds,
            boolean preserveFeederSourceVoltage) throws Exception {
        if (count < 0 || count > 100) throw new IllegalArgumentException("Feeder count must be in [0,100]");
        if (workers < 1 || workers > 24) throw new IllegalArgumentException("Worker count must be in [1,24]");
        var requestedBusIds = java.util.Set.copyOf(replacementBusIds);
        if (!requestedBusIds.isEmpty() && count != requestedBusIds.size())
            throw new IllegalArgumentException("Explicit replacement buses must match the feeder count");
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader(30).loadDStab(
                "testData/IEEE300/IEEE300Bus_noHVDC_addXfr_v30.raw",
                "testData/IEEE300/IEEE300_Dyn.dyr");
        transmission = context.getDStabilityNet();
        algorithm = context.getDynSimuAlgorithm();
        var loadflow = algorithm.getAclfAlgorithm();
        loadflow.setLfMethod(AclfMethodType.NR);
        loadflow.getLfAdjAlgo().setApplyAdjustAlgo(false);
        loadflow.setTolerance(1e-8);
        require(loadflow.loadflow(), "IEEE 300 load flow failed");
        var voltages = new java.util.LinkedHashMap<String, Double>();
        for (var bus : transmission.getBusList()) if (bus.isActive()) {
            double voltage = bus.getVoltageMag();
            voltages.put(bus.getId(), voltage);
            if (isLowInitialVoltage(voltage)) System.out.printf(java.util.Locale.ROOT,
                    "TD_INITIAL_VOLTAGE_WARNING bus=%s voltagePu=%.12g thresholdPu=%.2f%n",
                    bus.getId(), voltage, INITIAL_VOLTAGE_WARNING_THRESHOLD);
        }
        initialPowerFlowVoltages = java.util.Collections.unmodifiableMap(voltages);

        // Select the explicit bus, or largest positive-P nongenerator demands.
        // Snapshot before attachment, retaining the deterministic ID tie-break.
        var selected = transmission.getBusList().stream()
                .filter(bus -> bus.isActive() && bus.isLoad() && !bus.isGen()
                        && bus.calNetLoadResults().getReal() > 0
                        && bus.getDynLoadModelList().isEmpty()
                        && bus.getDynamicBusDeviceList().isEmpty())
                .filter(bus -> requestedBusIds.isEmpty() || requestedBusIds.contains(bus.getId()))
                .sorted(Comparator.<BaseDStabBus<?, ?>>comparingDouble(
                        bus -> bus.calNetLoadResults().getReal()).reversed()
                        .thenComparing(BaseDStabBus::getId))
                .limit(count).toList();
        require(selected.size() == count, "Not enough eligible transmission loads; requested buses=" + requestedBusIds);
        transmission.setStaticLoadModel(StaticLoadModel.CONST_Z);
        for (var bus : selected) {
            var port = new FeederPort(bus, transmission.getBaseMva(), useFeederNorton, dynamicFeederSolver,
                    preserveFeederSourceVoltage);
            // Replace the original demand with the feeder-derived Norton port.
            bus.getContributeLoadList().clear();
            bus.setLoadP(0);
            bus.setLoadQ(0);
            bus.setLoadCode(AclfLoadCode.NON_LOAD);
            bus.setNetLoadResults(Complex.ZERO);
            bus.setShuntY((bus.getShuntY() == null ? Complex.ZERO : bus.getShuntY()).add(port.nortonAdmittance));
            port.setDStabBus(bus);
            ports.add(port);
            System.out.printf(java.util.Locale.ROOT,
                    "TD_FEEDER bus=%s buses=%d branches=%d scale=%.9f targetMW=%.6f targetMvar=%.6f compensationMvar=%.6f%n",
                    bus.getId(), port.feeder.getBusList().size(), port.feeder.getBranchList().size(),
                    port.scale, port.originalPower.getReal() * transmission.getBaseMva(),
                    port.originalPower.getImaginary() * transmission.getBaseMva(),
                    port.reactiveCompensation * transmission.getBaseMva());
        }
        algorithm.setSimuMethod(DynamicSimuMethod.MODIFIED_EULER);
        algorithm.setSimuStepSec(step);
        algorithm.setTotalSimuTimeSec(duration);
        algorithm.setOutputPerSteps(1);
        // Keep the loader's operating-point compensation, parameter validation,
        // controller preparation, and imported-model policies.
        require(algorithm.getSolver() instanceof DStabSolverImpl, "Expected the imported dynamic solver");
        solver = (DStabSolverImpl) algorithm.getSolver();
        solver.setMaxIterationTimes(48);
        solver.setVoltageTolerance(1e-9);
        solver.setNetworkAccelerationEnabled(true);
        batch = new FeederBatch(ports, Math.max(1, Math.min(workers, count)), solver);
    }

    @Override public void close() { batch.close(); }

    void enableFaultContinuation(int levels) {
        require(levels >= 1, "Fault continuation levels must be positive");
        if (levels == 1) return;
        require(algorithm.getDynamicEventHandler().getClass()
                == com.interpss.dstab.algo.defaultImpl.DynamicEventProcessor.class,
                "Do not replace a custom event handler with the case continuation handler");
        faultContinuation = new Ieee300FaultContinuation(algorithm, solver, levels);
        algorithm.setDynamicEventHandler(faultContinuation);
    }

    static boolean isLowInitialVoltage(double voltage) {
        require(Double.isFinite(voltage) && voltage > 0, "Invalid initial power-flow voltage");
        return voltage < INITIAL_VOLTAGE_WARNING_THRESHOLD;
    }

    static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    /** Only independent feeder evaluations run concurrently; Core callbacks stay serial. */
    private static final class FeederBatch implements AutoCloseable {
        final List<FeederPort> ports;
        final java.util.concurrent.ExecutorService executor;
        final DStabSolverImpl solver;
        int beforeCalls;
        int actionCalls;
        NetworkIterationAware.Context context;
        NetworkSolveObserver observer;
        InterfaceVoltageObserver voltageObserver;
        boolean primaryVoltageGuard;
        double interfaceVoltageTolerance;
        DStabSolverImpl.VoltageConvergenceNorm voltageNorm;

        FeederBatch(List<FeederPort> ports, int workers, DStabSolverImpl solver) {
            this.ports = ports;
            this.solver = solver;
            executor = workers == 1 ? null : java.util.concurrent.Executors.newFixedThreadPool(workers);
            ports.forEach(port -> port.batch = this);
        }

        void reset(NetworkIterationAware.Context context) {
            beforeCalls = 0;
            actionCalls = 0;
            this.context = context;
            if (primaryVoltageGuard) {
                interfaceVoltageTolerance = interfaceVoltageTolerancePu(context.voltageTolerance());
                voltageNorm = solver.getVoltageConvergenceNorm();
            }
        }

        void evaluateAll() throws DStabSimuException {
            try {
                var tasks = new ArrayList<java.util.concurrent.Callable<Void>>();
                for (var port : ports) {
                    Complex voltage = port.getDStabBus().getVoltage();
                    tasks.add(() -> {
                        var previous = port.output;
                        var previousVoltage = port.evaluatedVoltage;
                        if (primaryVoltageGuard)
                            port.voltageResidual = interfaceVoltageChangePu(previousVoltage, voltage, voltageNorm);
                        port.evaluate(voltage);
                        port.currentResidual = port.output.subtract(previous).abs();
                        return null;
                    });
                }
                if (executor == null) {
                    for (var task : tasks) task.call();
                } else {
                    for (var future : executor.invokeAll(tasks)) future.get();
                }
            } catch (Exception failure) {
                if (failure instanceof InterruptedException) Thread.currentThread().interrupt();
                var exception = new DStabSimuException("Feeder batch failed: " + failure);
                exception.initCause(failure);
                throw exception;
            }
        }

        void beforeIteration() throws DStabSimuException {
            if (beforeCalls++ % ports.size() == 0) evaluateAll();
        }

        void convergedAction() throws DStabSimuException {
            if (actionCalls++ % ports.size() == 0) evaluateAll();
        }

        @Override public void close() { if (executor != null) executor.shutdown(); }
    }

    /** Algebraic port; Core owns all differential integration and event timing. */
    static final class FeederPort extends DynamicBusDeviceImpl
            implements NetworkIterationAware, ConvergedNetworkAction {
        double currentTolerancePu = 1e-7;
        BaseAclfNetwork<?, ?> feeder;
        DistributionPowerFlowAlgorithm powerflow;
        BaseAclfBus<?, ?> source;
        Ieee8500DynamicNetworkSolver dynamicNetworkSolver;
        final Complex originalPower;
        final double nominalVoltageSquared;
        final double boundaryVoltageGain;
        final double feederSourceReferenceVoltage;
        final double transmissionMva;
        final double scale;
        final double reactiveCompensation;
        final Complex nortonAdmittance;
        Complex consumedPower;
        Complex output = Complex.ZERO;
        Complex evaluatedVoltage;
        long solves;
        long powerflowIterations;
        long powerflowNanos;
        double currentResidual;
        double voltageResidual;
        long voltageOnlyCorrections;
        FeederBatch batch;

        FeederPort(BaseDStabBus<?, ?> bus, double transmissionMva, boolean useFeederNorton,
                boolean dynamicFeederSolver, boolean preserveFeederSourceVoltage) throws Exception {
            setId("IEEE8500@" + bus.getId());
            setExtendedDeviceId(getId());
            setDeviceType(DynamicBusDeviceType.DYNAMIC_LOAD);
            setStatus(true);
            this.transmissionMva = transmissionMva;
            originalPower = bus.calNetLoadResults();
            nominalVoltageSquared = bus.getVoltage().abs() * bus.getVoltage().abs();
            OpenDSSDataParser parser = OpenDSSDataParser.forStaticNetwork();
            parser.setBusIdPrefix(bus.getId() + "_");
            require(parser.parseFeederData("testData/feeder/IEEE8500", "Master-InterPSS.dss"),
                    "IEEE 8500 import failed at " + bus.getId());
            require(parser.calcVoltageBases() && parser.convertActualValuesToPU(1.0),
                    "IEEE 8500 per-unit conversion failed at " + bus.getId());
            feeder = parser.getStaticNetwork();
            feeder.setId(getId());
            var standaloneSource = feeder.getBusList().stream().filter(b -> b.getGenCode() == AclfGenCode.SWING)
                    .findFirst().orElseThrow();
            feederSourceReferenceVoltage = standaloneSource.getVoltageMag();
            require(Double.isFinite(feederSourceReferenceVoltage) && feederSourceReferenceVoltage > 0,
                    "Invalid feeder source reference voltage");
            // The interface transformer preserves the supplied feeder operating
            // voltage, rather than imposing the transmission voltage-base offset.
            boundaryVoltageGain = preserveFeederSourceVoltage
                    ? feederSourceReferenceVoltage / bus.getVoltageMag() : 1.0;
            source = feeder.getBus(bus.getId() + "_sourcebus");
            // Transmission supplies the source impedance. Retire the standalone
            // ideal source and its artificial stiff impedance at the port.
            if (standaloneSource != source) {
                for (Branch branch : standaloneSource.getBranchIterable()) branch.setStatus(false);
                standaloneSource.setGenCode(AclfGenCode.NON_GEN);
                standaloneSource.setStatus(false);
                source.setGenCode(AclfGenCode.SWING);
            }
            powerflow = ThreePhaseObjectFactory.createDistPowerFlowAlgorithm((INetwork3Phase) feeder);
            powerflow.setPrimitiveVoltageStateEnabled(true);
            powerflow.setPostSolveOutputMode(DistributionPostSolveOutputMode.VOLTAGE_ONLY);
            powerflow.setTolerance(1e-8);
            powerflow.setMaxIteration(1000);
            powerflow.setMaxControlIterations(100);
            powerflow.setRegulatorControls(parser.getRegulatorControls());
            powerflow.setCapacitorControls(parser.getCapacitorControls());
            powerflow.setRegulatorControlEnabled(true);
            powerflow.setCapacitorControlEnabled(true);
            setSourceVoltage(bus.getVoltage());
            require(powerflow.powerflow(), "IEEE 8500 operating point failed at " + bus.getId());
            // Freeze slow discrete devices for the short transient window. No
            // QSTS clock or control timer is advanced by an algebraic iteration.
            powerflow.setRegulatorControlEnabled(false);
            powerflow.setCapacitorControlEnabled(false);
            powerflow.setFixedPointYMatrixCacheEnabled(true);
            powerflow.setInitBusVoltageEnabled(false);
            powerflow.setTolerance(1e-10);
            require(powerflow.powerflow(), "Tight feeder operating point failed at " + bus.getId());
            settleTerminalPower();
            var unscaled = sourcePowerPu().multiply(feeder.getBaseMva());
            require(unscaled.getReal() > 0 && finite(unscaled), "Invalid feeder source power");
            scale = originalPower.getReal() * transmissionMva / unscaled.getReal();
            // Homothetic power scaling: same per-unit feeder, Sbase *= scale.
            // Physical loads/shunts scale by scale; impedances scale inversely.
            feeder.setBaseKva(feeder.getBaseKva() * scale);
            reactiveCompensation = originalPower.getImaginary()
                    - unscaled.getImaginary() * scale / transmissionMva;
            var sourceNorton = powerflow.calculateSourceNortonAdmittance(source.getId());
            var positiveUnit = Complex3x1.z12_to_abc(new Complex3x1(Complex.ZERO, Complex.ONE, Complex.ZERO));
            var feederAdmittance = sourceNorton.multiply(positiveUnit).to012().b_1
                    .multiply(feeder.getBaseMva() / transmissionMva * boundaryVoltageGain * boundaryVoltageGain)
                    .add(new Complex(0, -reactiveCompensation / nominalVoltageSquared));
            nortonAdmittance = useFeederNorton ? feederAdmittance : Complex.ZERO;
            require(finite(nortonAdmittance), "Nonfinite feeder Norton admittance");
            if (dynamicFeederSolver) {
                String sourceId = source.getId();
                feeder = Ieee8500DynamicNetworkSolver.importOperatingPoint(feeder, bus.getId() + "_");
                source = feeder.getBus(sourceId);
                dynamicNetworkSolver = new Ieee8500DynamicNetworkSolver((DStabNetwork3Phase) feeder, source.getId());
                // Initialization-only PF caches must not consume memory for the full transient.
                powerflow = null;
            }
            evaluate(bus.getVoltage());
        }

        void setSourceVoltage(Complex voltage) {
            require(finite(voltage) && voltage.abs() > 0, "Invalid boundary voltage");
            var feederVoltage = voltage.multiply(boundaryVoltageGain);
            source.setVoltage(feederVoltage);
            abc(source).set3PhaseVotlages(Complex3x1.z12_to_abc(
                    new Complex3x1(Complex.ZERO, feederVoltage, Complex.ZERO)));
        }

        void evaluate(Complex voltage) {
            if (evaluatedVoltage != null) {
                // Rotate/scale the static warm start with the boundary phasor.
                // This changes no device parameters or physical history.
                var ratio = voltage.divide(evaluatedVoltage);
                var phaseRatio = new Complex3x1(ratio, ratio, ratio);
                for (var bus : feeder.getBusList()) {
                    if (bus.isActive()) abc(bus).set3PhaseVotlages(abc(bus).get3PhaseVotlages().multiply(phaseRatio));
                }
            }
            setSourceVoltage(voltage);
            var terminalPower = settleTerminalPower();
            consumedPower = terminalPower.multiply(feeder.getBaseMva() / transmissionMva)
                    .add(new Complex(0, reactiveCompensation * voltage.abs() * voltage.abs()
                            / nominalVoltageSquared));
            require(finite(consumedPower), "Nonfinite feeder power: " + getId());
            output = nortonAdmittance.multiply(voltage)
                    .subtract(consumedPower.divide(voltage).conjugate());
            evaluatedVoltage = voltage;
        }

        // The PF stopping rule uses voltage magnitudes. A dynamic port also
        // requires a reproducible terminal current at this frozen boundary.
        Complex settleTerminalPower() {
            Complex previous = null;
            for (int pass = 0; pass < 20; pass++) {
                long started = System.nanoTime();
                require(dynamicNetworkSolver == null ? powerflow.powerflow() : dynamicNetworkSolver.solve(),
                        "Feeder network solution failed: " + getId());
                powerflowNanos += System.nanoTime() - started;
                powerflowIterations += dynamicNetworkSolver == null ? powerflow.getIterationCount()
                        : dynamicNetworkSolver.lastIterations;
                solves++;
                var power = sourcePowerPu();
                require(finite(power), "Nonfinite terminal power: " + getId());
                if (previous != null && power.subtract(previous).abs() * feeder.getBaseMva() / transmissionMva
                        <= 1e-10 * source.getVoltageMag() / boundaryVoltageGain) return power;
                previous = power;
            }
            throw new IllegalStateException("Feeder terminal current did not settle: " + getId());
        }

        Complex sourcePowerPu() {
            var current = new Complex3x1();
            for (Branch branch : source.getBranchIterable()) {
                if (!branch.isActive()) continue;
                var abc = (IBranch3Phase) branch;
                if (branch.getFromBus() == source) {
                    var other = abc(branch.getToBus());
                    current = current.add(abc.getYffabc().multiply(abc(source).get3PhaseVotlages())
                            .add(abc.getYftabc().multiply(other.get3PhaseVotlages())));
                } else {
                    var other = abc(branch.getFromBus());
                    current = current.add(abc.getYttabc().multiply(abc(source).get3PhaseVotlages())
                            .add(abc.getYtfabc().multiply(other.get3PhaseVotlages())));
                }
            }
            return abc(source).get3PhaseVotlages().dotProduct(current.conjugate()).divide(3);
        }

        static IBus3Phase abc(Object bus) { return (IBus3Phase) bus; }

        @Override public boolean initStates(BaseDStabBus<?, ?> bus) {
            require(bus.getDynLoadModelList().isEmpty(), "Port cannot share a dynamic load");
            require(bus.getActiveStaticLoadModel() == null
                    || bus.getActiveStaticLoadModel() == StaticLoadModel.CONST_Z,
                    "Port requires constant impedance Norton preconditioning");
            return true;
        }

        @Override public void beforeNetworkIteration(int iteration) throws DStabSimuException {
            batch.beforeIteration();
        }

        @Override public boolean applyConvergedNetworkAction() throws DStabSimuException {
            batch.convergedAction();
            boolean voltageNeedsIteration = batch.primaryVoltageGuard
                    && voltageResidual > batch.interfaceVoltageTolerance;
            boolean currentNeedsIteration = currentResidual > currentTolerancePu;
            if (voltageNeedsIteration && !currentNeedsIteration) voltageOnlyCorrections++;
            return voltageNeedsIteration || currentNeedsIteration;
        }

        @Override public void beginNetworkSolution(NetworkIterationAware.Context context) { batch.reset(context); }

        @Override public void endNetworkSolution(boolean converged) {
            if (this == batch.ports.get(0)) {
                double maximum = batch.ports.stream().mapToDouble(port -> port.currentResidual).max().orElse(0);
                System.out.println("TD_COUPLING stage=" + batch.context.stage() + " time="
                        + batch.context.evaluationTime() + " iterations=" + batch.beforeCalls / batch.ports.size()
                        + " currentResidual=" + maximum + " converged=" + converged);
                if (batch.observer != null) try {
                    batch.observer.record(batch.context.stage().toString(), batch.context.evaluationTime(),
                            batch.beforeCalls / batch.ports.size(), maximum, converged);
                } catch (Exception failure) {
                    throw new IllegalStateException("Could not record network-solve residual", failure);
                }
                if (batch.primaryVoltageGuard) {
                    double voltageChange = batch.ports.stream().mapToDouble(port -> port.voltageResidual).max().orElse(0);
                    if (batch.voltageObserver != null) try {
                        batch.voltageObserver.record(batch.context.stage(), batch.context.evaluationTime(),
                                voltageChange, batch.interfaceVoltageTolerance, converged);
                    } catch (Exception failure) {
                        throw new IllegalStateException("Could not record interface-voltage residual", failure);
                    }
                    System.out.println("TD_INTERFACE_VOLTAGE stage=" + batch.context.stage() + " time="
                            + batch.context.evaluationTime() + " maximumChangePu=" + voltageChange
                            + " tolerancePu=" + batch.interfaceVoltageTolerance + " converged=" + converged);
                }
            }
        }

        @Override public boolean requiresIntegrationInputDiscontinuity() { return false; }
        // Only numerical warm-start state changes during a frozen algebraic
        // evaluation; loads and controls have no physical iteration memory.
        @Override public boolean supportsNetworkIterationAcceleration() { return true; }

        // Current/state getters are read-only; every network iteration evaluates
        // the feeder through the solver lifecycle rather than through a getter.
        @Override public Object getOutputObject() { return output; }
        @Override public boolean nextStep(double dt, DynamicSimuMethod method, int flag) { return true; }
        @Override public boolean afterStep(double dt) { return true; }
        @Override public boolean updateAttributes(boolean netChange) { return true; }
        @Override public Hashtable<String, Object> getStates(Object ref) {
            var states = new Hashtable<String, Object>();
            states.put(com.interpss.dstab.common.DStabOutSymbol.OUT_SYMBOL_BUS_DEVICE_ID, getId());
            return states;
        }

        static boolean finite(Complex value) {
            return Double.isFinite(value.getReal()) && Double.isFinite(value.getImaginary());
        }
    }
}
