package org.interpss.threePhase.powerflow;

import java.util.List;
import org.interpss.numeric.datatype.Complex3x3;
import org.interpss.numeric.exp.IpssNumericException;

import com.interpss.core.threephase.INetwork3Phase;
import org.interpss.threePhase.powerflow.control.CapacitorControlData;
import org.interpss.threePhase.powerflow.control.RegulatorControlData;


public interface DistributionPowerFlowAlgorithm {

    /**
     * Reduce the configured static fixed-point Norton matrix to its single ABC
     * source port, on feeder base. Independent current sources are suppressed.
     * Three numerical RHS solves leave physical voltages and controls unchanged.
     * This excludes dynamic-model admittances and is not a nonlinear load Jacobian.
     */
    default Complex3x3 calculateSourceNortonAdmittance(String sourceBusId) throws IpssNumericException {
        throw new UnsupportedOperationException("Source Norton reduction is not supported");
    }


    /** Explicit options override legacy runtime settings for this algorithm. */
    default DistributionPowerFlowOptions getPowerFlowOptions() {
        return DistributionPowerFlowOptions.DEFAULTS;
    }

    default void setPowerFlowOptions(DistributionPowerFlowOptions options) {
        throw new UnsupportedOperationException("This algorithm does not support fixed-point options");
    }

	INetwork3Phase getNetwork();

	void setNetwork(INetwork3Phase net);

	/**
	 * Order the distribution system buses. If <radialOnly> is set to be true,
	 * then the search algorithm will determine whether the input network structure
	 * has any loop or is radial.
	 *
	 * Breadth-first search (BFS) is used for the ordering. The source bus is ordered with
	 * the sortNumber as 0, and the farest one from the source is ordered with the highest sortNumber.
	 *
	 * @param radialOnly
	 * @return
	 */
	public boolean orderDistributionBuses(boolean radialOnly);

	/**
	 * initialize the bus voltages as follows: set phase A voltages of PQ bus as 1.0/_0, PV bus as Vset/_0 , while the voltages on phases B and C
	 * are set to have -120 and 120 degrees,respectively ; source bus is the swing bus
	 *
	 * @return
	 */
	public boolean initBusVoltages();

	/**
	 * run distribution system power flow simulation
	 * @return  true if power flow converges, false if not converge.
	 */
	public boolean powerflow();

	/** Enables detailed profiling for this algorithm instance. */
	public default void setFixedPointRuntimeProfileEnabled(boolean enabled) {
	}

	public default void setMinIteration(int minimum) {
		if(minimum < 1) throw new IllegalArgumentException("minimum iterations must be positive");
	}

	public default void setPrimitiveVoltageStateEnabled(boolean enabled) {
	}

	/** Prepares control device lookups for a study with fixed device membership. */
	public default void prepareControlLookups() {
	}

	/** Defers unobserved bus voltage objects during a closed QSTS execution. */
	public default void setDeferredVoltageSyncEnabled(boolean enabled) {
	}

	public default void syncThreePhaseVoltages() {
	}

	public void setRegulatorControls(List<RegulatorControlData> controls);

	public List<RegulatorControlData> getRegulatorControls();

	public void setRegulatorControlEnabled(boolean enabled);

	public boolean isRegulatorControlEnabled();

	public void setCapacitorControls(List<CapacitorControlData> controls);

	public List<CapacitorControlData> getCapacitorControls();

	public void setCapacitorControlEnabled(boolean enabled);

	public boolean isCapacitorControlEnabled();

	public DistributionPFMethod getPFMethod();

	public void setPFMethod(DistributionPFMethod method);

	public default DistributionPostSolveOutputMode getPostSolveOutputMode() {
		return DistributionPostSolveOutputMode.FULL_BRANCH_CURRENTS;
	}

	public default void setPostSolveOutputMode(DistributionPostSolveOutputMode mode) {
	}

	public default void syncPositiveSequenceVoltages() {
	}

	public void setTolerance(double tolerance);

	public double getTolerance();

	public void setMaxIteration(int maxIterNum);

	public int getMaxIteration();

	public default void setMaxControlIterations(int maxControlIterations) {
	}

	public default int getMaxControlIterations() {
		return 20;
	}

	public int getIterationCount();

	public boolean isFixedPointFallbackUsed();

	public default int getFixedPointFallbackCount() {
		return 0;
	}

	public void setFixedPointYMatrixCacheEnabled(boolean enabled);

	public boolean isFixedPointYMatrixCacheEnabled();

	public void clearFixedPointYMatrixCache();

	/** Invalidates numeric values after a tap change without discarding topology. */
	public default void notifyRegulatorTapChange() {
		clearFixedPointYMatrixCache();
	}

	public default int getFixedPointYMatrixSymbolicFactorizationCount() {
		return 0;
	}

	public default int getFixedPointYMatrixNumericFactorizationCount() {
		return 0;
	}

	public default int getFixedPointYMatrixValueUpdateCount() {
		return 0;
	}

	public void  setInitBusVoltageEnabled(boolean enableInitBus3PhaseVolts);

	public boolean isInitBusVoltageEnabled();



}
