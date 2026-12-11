package org.interpss.optadj.ieee39.bus_p.sparse;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.interpss.numeric.datatype.AtomicCounter;
import org.interpss.optadj.ieee39.IEEE39_Sample_Data;

import com.interpss.algo.parallel.ContingencyAnalysisMonad;
import com.interpss.core.DclfAlgoObjectFactory;
import com.interpss.core.aclf.AclfBranch;
import com.interpss.core.aclf.AclfNetwork;
import com.interpss.core.contingency.ContingencyBranchOutageType;
import com.interpss.core.contingency.dclf.DclfBranchOutage;
import com.interpss.core.contingency.dclf.DclfOutageBranch;
import com.interpss.core.funcImpl.dclf.AclfNetSsaHelper;
import com.interpss.optadj.bus_p.algo.lf.AclfNetContigencyOptimizer;
import com.interpss.optadj.bus_p.result.OptAdjResultContainer;
import com.interpss.optadj.bus_p.result.SsaResultContainer;
import com.interpss.core.algo.dclf.ContingencyAnalysisAlgorithm;
import com.interpss.core.algo.dclf.solver.IDclfSolver.CacheType;

public class IEEE39_OptBoth_SsaResult_Sparse_Sample {

	public static void main(String args[]) throws Exception {
	    // Load network
	    AclfNetwork net = IEEE39_Sample_Data.createTestCaseNetwork();

		// define an caAlgo object and perform DCLF 
		ContingencyAnalysisAlgorithm dclfAlgo = DclfAlgoObjectFactory.createContingencyAnalysisAlgorithm(net,
				CacheType.SenNotCached, true);
		dclfAlgo.calculateDclf();

		SsaResultContainer ssaBaseResult = new AclfNetSsaHelper(dclfAlgo).baseCaseScan(50.0);
		//ssaResult.printBaseOverLimitInfo();

		// define a contingency list
		List<DclfBranchOutage> contList = new ArrayList<>();
		net.getBranchList().stream()
			// make sure the branch is not connected to a reference bus.
			.filter(branch -> !((AclfBranch)branch).isConnect2RefBus())
			.forEach(branch -> {
				// create a contingency object for the branch outage analysis
				DclfBranchOutage cont = DclfAlgoObjectFactory.createContingency("contBranch:" + branch.getId());
				// create an open CA outage branch object for the branch outage analysis
				DclfOutageBranch outage = DclfAlgoObjectFactory.createCaOutageBranch(
						dclfAlgo.getDclfAlgoBranch(branch.getId()),
						ContingencyBranchOutageType.OPEN);
				cont.setOutageEquip(outage);
				contList.add(cont);
			});
	
		SsaResultContainer ssaN_1Result = new AclfNetSsaHelper(dclfAlgo).contingencyScan(contList, 90.0);
		System.out.println("Total number of branches over limit before OptAdj: " + ssaN_1Result.getCaOverLimitInfo().size());

		SsaResultContainer ssaResult = new SsaResultContainer(ssaBaseResult, ssaN_1Result);

		OptAdjResultContainer optAdjResult = new OptAdjResultContainer(ssaResult);
		
		new AclfNetContigencyOptimizer(true).optimize(dclfAlgo, optAdjResult, 100.0);
		optAdjResult.getOptAdjResults().forEach((genName, result) -> {
			System.out.println("GenAdjustResult: " + genName + ", " + result.toString());
		});

		dclfAlgo.calculateDclf();

		SsaResultContainer ssaResultAfter = new AclfNetSsaHelper(dclfAlgo).calBaseCaseLoading(ssaResult.getBaseOverLimitInfo());	
		System.out.println("Basecase Total number of branches over limit after OptAdj: " + ssaResultAfter.getCaOverLimitInfo().size());
		ssaResultAfter.printBaseOverLimitInfo(ssaResult.getBaseOverLimitInfo());
	
		ssaResultAfter = new AclfNetSsaHelper(dclfAlgo).contingencyScan(contList, ssaResult.getCaOverLimitInfo());	
		System.out.println("CA Total number of branches over limit after OptAdj: " + ssaResultAfter.getCaOverLimitInfo().size());
		ssaResultAfter.printCaOverLimitInfo(ssaResult.getCaOverLimitInfo());		
	}
}
