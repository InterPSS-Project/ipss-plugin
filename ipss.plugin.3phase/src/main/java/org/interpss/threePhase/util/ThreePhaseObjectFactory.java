package org.interpss.threePhase.util;

import org.interpss.numeric.NumericConstant;
import com.interpss.dstab.threephase.DStab3PBranch;
import com.interpss.dstab.threephase.DStab3PBus;
import com.interpss.dstab.threephase.DStab3PGen;
import com.interpss.dstab.threephase.DStab3PLoad;
import com.interpss.dstab.threephase.DStab3W3PBranch;
import com.interpss.dstab.threephase.impl.DStab3PBusImpl;
import com.interpss.dstab.threephase.impl.DStab3PGenImpl;
import com.interpss.dstab.threephase.impl.DStab3PLoadImpl;
import com.interpss.dstab.threephase.impl.DStab3W3PBranchImpl;
import com.interpss.dstab.threephase.impl.Dstab3PBranchImpl;
import com.interpss.dstab.threephase.DStabNetwork3Phase;
import com.interpss.dstab.threephase.impl.DStabNetwork3phaseImpl;
import com.interpss.dstab.threephase.model.DStabGen3PhaseAdapter;

import com.interpss.dstab.threephase.model.impl.DStabGen3PhaseAdapterImpl;

import org.interpss.threePhase.opf.dist.DistOpfAlgorithm;
import org.interpss.threePhase.opf.dist.impl.DistOpfAlgorithmImpl;
import org.interpss.threePhase.powerflow.DistributionPowerFlowAlgorithm;
import org.interpss.threePhase.powerflow.impl.DistributionPowerFlowAlgorithmImpl;
import org.interpss.threePhase.qsts.QstsScheduleData;
import org.interpss.threePhase.qsts.QstsStudy;


import com.interpss.common.datatype.Constants;

import com.interpss.common.exp.InterpssException;

import com.interpss.core.aclf.BaseAclfNetwork;

import com.interpss.core.aclf.netAdj.AclfNetAdjustment;

import com.interpss.core.aclf.netAdj.NetAdjustFactory;

import com.interpss.core.acsc.AcscFactory;

import com.interpss.core.acsc.BusScCode;

import com.interpss.core.acsc.BusScGrounding;

import com.interpss.core.threephase.INetwork3Phase;
import com.interpss.core.threephase.Static3PBus;
import com.interpss.core.threephase.Static3PBranch;
import com.interpss.core.threephase.Static3PGen;
import com.interpss.core.threephase.Static3PLoad;
import com.interpss.core.threephase.Static3PNetwork;
import com.interpss.core.threephase.Static3PhaseFactory;
import com.interpss.core.net.OriginalDataFormat;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.StaticLoadModel;

public class ThreePhaseObjectFactory {

	public static Static3PNetwork createStatic3PhaseNetwork() {
		return com.interpss.core.threephase.ThreePhaseObjectFactory.createStatic3PhaseNetwork();
	}

	public static Static3PBus createStatic3PBus(String busId, Static3PNetwork net) {
		return com.interpss.core.threephase.ThreePhaseObjectFactory.createStatic3PBus(busId, net);
	}

	public static Static3PGen createStatic3PGenerator(String genId) {
		return com.interpss.core.threephase.ThreePhaseObjectFactory.createStatic3PGenerator(genId);
	}

	public static Static3PLoad createStatic3PLoad(String loadId) {
		return com.interpss.core.threephase.ThreePhaseObjectFactory.createStatic3PLoad(loadId);
	}

	public static Static3PBranch createStatic3PBranch(String fromBusId, String toBusId, String cirId,
			Static3PNetwork net) throws InterpssException {
		return com.interpss.core.threephase.ThreePhaseObjectFactory.createStatic3PBranch(fromBusId, toBusId, cirId, net);
	}

	public static  DStabNetwork3Phase create3PhaseDStabNetwork() {
		return com.interpss.dstab.threephase.DStab3PhaseObjectFactory.create3PhaseDStabNetwork();
	}

	/*
	public static Static3PXformer create3PXformer(){
		return com.interpss.dstab.threephase.DStab3PhaseObjectFactory.create3PXformer();
	}
	*/

	public static DStab3PBus create3PAclfBus(String busId, BaseAclfNetwork net) throws InterpssException{
		return com.interpss.dstab.threephase.DStab3PhaseObjectFactory.create3PAclfBus(busId, net);
	}

	public static DStab3PBus create3PDStabBus(String busId, DStabNetwork3Phase net) {
		return com.interpss.dstab.threephase.DStab3PhaseObjectFactory.create3PDStabBus(busId, net);
	}

	public static DStab3W3PBranch createBranch3W3Phase(){
		return com.interpss.dstab.threephase.DStab3PhaseObjectFactory.createBranch3W3Phase();
	}

	public static DStab3W3PBranch createBranch3W3Phase(String fromBusId, String toBusId, String cirId,BaseAclfNetwork net) throws InterpssException{
		return com.interpss.dstab.threephase.DStab3PhaseObjectFactory.createBranch3W3Phase(fromBusId, toBusId, cirId, net);
	}



	public static DStab3PBranch create3PBranch(String fromBusId, String toBusId, String cirId,BaseAclfNetwork net) throws InterpssException{
		return com.interpss.dstab.threephase.DStab3PhaseObjectFactory.create3PBranch(fromBusId, toBusId, cirId, net);
	}

	public static DStab3PGen  create3PGenerator(String genId){
		return com.interpss.dstab.threephase.DStab3PhaseObjectFactory.create3PGenerator(genId);
	}

	public static DStabGen3PhaseAdapter  create3PDynGenerator(String genId){
		return com.interpss.dstab.threephase.DStab3PhaseObjectFactory.create3PDynGenerator(genId);
	}

	public static DStab3PLoad create3PLoad(String loadId){
		return com.interpss.dstab.threephase.DStab3PhaseObjectFactory.create3PLoad(loadId);
	}
	public static DStab3PBranch create3PBranch() {
		return com.interpss.dstab.threephase.DStab3PhaseObjectFactory.create3PBranch();
	}

	public static DistributionPowerFlowAlgorithm createDistPowerFlowAlgorithm(INetwork3Phase net){
		if (net == null) {
			throw new IllegalArgumentException("Network must implement INetwork3Phase: null");
		}
		return new DistributionPowerFlowAlgorithmImpl(net);
	}

	public static DistributionPowerFlowAlgorithm createDistPowerFlowAlgorithm(Object net){
		if (!(net instanceof INetwork3Phase)) {
			throw new IllegalArgumentException("Network must implement INetwork3Phase: "
					+ (net == null ? "null" : net.getClass().getName()));
		}
		return createDistPowerFlowAlgorithm((INetwork3Phase) net);
	}

	public static DistOpfAlgorithm createDistOpfAlgorithm(INetwork3Phase net){
		return new DistOpfAlgorithmImpl(net);
	}

	public static QstsStudy createQstsStudy(INetwork3Phase net, QstsScheduleData scheduleData){
		return QstsStudy.from(net, scheduleData);
	}

}
