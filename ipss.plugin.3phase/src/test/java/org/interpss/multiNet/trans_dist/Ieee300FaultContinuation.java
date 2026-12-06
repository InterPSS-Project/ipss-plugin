package org.interpss.multiNet.trans_dist;

import java.util.ArrayList;

import org.apache.commons.math3.complex.Complex;

import com.interpss.dstab.BaseDStabNetwork;
import com.interpss.dstab.algo.DynamicSimuAlgorithm;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.defaultImpl.DynamicEventProcessor;
import com.interpss.dstab.datatype.DStabSimuTimeEvent;

/** Numerical continuation of a balanced bus-fault operator at one physical instant. */
final class Ieee300FaultContinuation extends DynamicEventProcessor {
    record Level(double time, int index, int count, int iterations,
            double voltageCorrectionPu, double kclResidualPu) { }
    @FunctionalInterface interface Observer { void record(Level level) throws java.io.IOException; }
    private record Entry(int row, int column, Complex before, Complex after) { }
    private final DynamicSimuAlgorithm algorithm;
    private final DStabSolverImpl solver;
    private final int levels;
    Observer observer;
    double currentBalanceTolerancePu = 1e-6;
    long switches;
    long solves;
    long iterations;

    Ieee300FaultContinuation(DynamicSimuAlgorithm algorithm, DStabSolverImpl solver, int levels) {
        Ieee300Ieee8500DynamicFixture.require(levels >= 2 && levels <= 64,
                "Fault continuation requires 2 to 64 numerical levels");
        this.algorithm = algorithm;
        this.solver = solver;
        this.levels = levels;
    }

    @Override public boolean onDynamicEvent(DStabSimuTimeEvent event) {
        if (event.getType() != DStabSimuTimeEvent.ProessDynamicEvent) return super.onDynamicEvent(event);
        var network = algorithm.getNetwork();
        var oldOperator = network.getYMatrix();
        if (oldOperator == null) return super.onDynamicEvent(event);
        int n = oldOperator.getDimension();
        var before = new Complex[n][n];
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) before[i][j] = value(oldOperator.getA(i, j));
        var previousListener = network.getNetChangeListener();
        network.setNetChangeListener(message -> {
            if (previousListener != null) previousListener.onNetChangeEvent(message);
            if (message instanceof DStabSimuTimeEvent change && change.getType() == DStabSimuTimeEvent.YMatrixChangeEvent)
                continueOperator(network, before, change.getTime());
        });
        try { return super.onDynamicEvent(event); }
        finally { network.setNetChangeListener(previousListener); }
    }

    private void continueOperator(BaseDStabNetwork<?, ?> network, Complex[][] before, double eventTime) {
        var target = network.getYMatrix();
        Ieee300Ieee8500DynamicFixture.require(target.getDimension() == before.length,
                "Continuation does not support a change of network dimension");
        var changes = new ArrayList<Entry>();
        for (int i = 0; i < before.length; i++) for (int j = 0; j < before.length; j++) {
            var after = value(target.getA(i, j));
            if (!before[i][j].equals(after)) changes.add(new Entry(i, j, before[i][j], after));
        }
        if (changes.isEmpty()) return;
        Ieee300Ieee8500DynamicFixture.require(changes.size() == 1
                && changes.get(0).row == changes.get(0).column,
                "The case continuation supports a single balanced bus-fault stamp");
        double physicalTime = algorithm.getSimuTime();
        switches++;
        try {
            for (int level = 1; level <= levels; level++) {
                double fraction = level / (double) levels;
                for (var entry : changes) target.setA(level == levels ? entry.after
                        : entry.before.add(entry.after.subtract(entry.before).multiply(fraction)),
                        entry.row, entry.column);
                network.setYMatrixDirty(true);
                Ieee300Ieee8500DynamicFixture.require(solver.networkSolutionStep(),
                        "Fault continuation failed at level " + level + " of " + levels);
                var diagnostic = solver.getLastNetworkSolutionDiagnostics();
                double kcl = kclResidual(network);
                Ieee300Ieee8500DynamicFixture.require(kcl < currentBalanceTolerancePu,
                        "Continuation endpoint violates the current-balance equation: " + kcl);
                Ieee300Ieee8500DynamicFixture.require(algorithm.getSimuTime() == physicalTime,
                        "A numerical continuation level advanced physical time");
                solves++;
                iterations += diagnostic.iterations();
                var record = new Level(eventTime, level, levels, diagnostic.iterations(),
                        diagnostic.maximumVoltageChange(), kcl);
                if (observer != null) observer.record(record);
                System.out.println("TD_FAULT_CONTINUATION time=" + eventTime + " level=" + level
                        + "/" + levels + " iterations=" + diagnostic.iterations() + " kclResidual=" + kcl);
            }
        } catch (Exception failure) {
            throw new IllegalStateException("Numerical fault continuation failed", failure);
        } finally {
            // Retain the exact physical operator, also when an intermediate solve fails.
            for (var entry : changes) target.setA(entry.after, entry.row, entry.column);
            network.setYMatrixDirty(true);
        }
    }

    static double kclResidual(BaseDStabNetwork<?, ?> network) throws Exception {
        var voltage = new Complex[network.getYMatrix().getDimension()];
        java.util.Arrays.fill(voltage, Complex.ZERO);
        for (var bus : network.getBusList()) voltage[bus.getSortNumber()] = bus.getVoltage();
        var current = network.getYMatrix().multiply(voltage);
        double maximum = 0;
        for (var bus : network.getBusList()) if (bus.isActive()) {
            var injection = bus.injCurDynamic(network.getStaticLoadModel(), network.getStaticLoadSwitchVolt(),
                    network.getStaticLoadSwitchDeadZone());
            if (network.getCustomBusCurrInjHashtable() != null)
                injection = injection.add(network.getCustomBusCurrInjHashtable().getOrDefault(bus.getId(), Complex.ZERO));
            maximum = Math.max(maximum, current[bus.getSortNumber()].subtract(injection).abs());
        }
        return maximum;
    }

    private static Complex value(Complex value) { return value == null ? Complex.ZERO : value; }
}
