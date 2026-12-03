package org.interpss.threePhase.dataParser.psse;

import org.interpss.fadapter.builder.AclfNetworkObjectFactory;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import com.interpss.dstab.threephase.DStabNetwork3Phase;
import com.interpss.dstab.threephase.algo.DynamicEventProcessor3Phase;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import org.interpss.threePhase.util.ThreePhaseObjectFactory;

import com.interpss.common.exp.InterpssException;
import com.interpss.core.aclf.Aclf3WBranch;
import com.interpss.core.aclf.AclfBranch;
import com.interpss.core.aclf.AclfGen;
import com.interpss.core.aclf.AclfLoad;
import com.interpss.core.aclf.BaseAclfBus;
import com.interpss.core.aclf.BaseAclfNetwork;
import com.interpss.simu.SimuContext;

/**
 * Multi-file dynamic loader that preserves three-phase network object types.
 */
public class PSSE3PhaseMultiFileLoader extends PSSEMultiFileLoader {

    private static final AclfNetworkObjectFactory OBJECT_FACTORY =
            new AclfNetworkObjectFactory() {
                @Override
                public BaseAclfBus<?, ?> createBus(String busId,
                        BaseAclfNetwork<?, ?> network) {
                    return ThreePhaseObjectFactory.create3PDStabBus(
                            busId, (DStabNetwork3Phase) network);
                }

                @Override
                public AclfBranch createBranch() {
                    return ThreePhaseObjectFactory.create3PBranch();
                }

                @Override
                public Aclf3WBranch create3WBranch() {
                    return ThreePhaseObjectFactory.createBranch3W3Phase();
                }

                @Override
                public AclfGen createGen(String genId) {
                    return ThreePhaseObjectFactory.create3PGenerator(genId);
                }

                @Override
                public AclfLoad createLoad(String loadId) {
                    return ThreePhaseObjectFactory.create3PLoad(loadId);
                }
            };

    public PSSE3PhaseMultiFileLoader(int version) {
        super(version);
    }

    @Override
    public SimuContext loadDStab(String... files) throws InterpssException {
        DStabNetwork3Phase network = ThreePhaseObjectFactory.create3PhaseDStabNetwork();
        SimuContext context = super.loadDStab(network, OBJECT_FACTORY, files);
        // The imported positive-sequence policy solver requires a scalar Y
        // matrix. Dynamic phase networks own an ABC operator and event stamps.
        var algorithm = context.getDynSimuAlgorithm();
        algorithm.setSolver(new DStabSolverImpl(algorithm));
        algorithm.setDynamicEventHandler(new DynamicEventProcessor3Phase());
        return context;
    }
}
