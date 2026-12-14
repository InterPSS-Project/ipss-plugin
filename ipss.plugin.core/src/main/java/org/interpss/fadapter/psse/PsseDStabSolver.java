package org.interpss.fadapter.psse;

import com.interpss.dstab.algo.DynamicSimuAlgorithm;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import org.interpss.dstab.validation.DynamicParameterValidator;
import org.interpss.dstab.validation.ParameterValidatingSolver;

/**
 * Compatibility entry point for imported dynamic studies.
 *
 * <p>Initialization delegates to Core's standard dynamic lifecycle. Core
 * checks the actual time-zero operator and device currents, rejecting large
 * or nonfinite mismatches before positive-time integration. Residuals are
 * diagnostics; no automatic startup current is installed. Genuine explicit
 * current owners remain counted once. Imported model and governor policies
 * retain their established initialization order.</p>
 *
 *
 * @deprecated Use {@link org.interpss.dstab.algo.DefaultDynamicSimulationSolver}.
 */
@Deprecated(since="1.4.8",forRemoval=false)
public class PsseDStabSolver extends DynamicSimulationSolverBase implements ParameterValidatingSolver, org.interpss.dstab.algo.ImportedModelPolicySolver {
    private DynamicParameterValidator.Report parameterValidationReport;

    /** Final per-source ownership, including ordinary loads with no DYR assignment. */
    public record LoadModelAssignment(String bus,String loadId,String candidateModel,
            String appliedModel,String status,java.util.List<String> reasons) { }

    private final org.interpss.fadapter.psse.GovernorPolicyReplay governorPolicy=new org.interpss.fadapter.psse.GovernorPolicyReplay();
    /** Registration is inert; numerical replay occurs only after final startup preparation. */
    public void setGovernorBlockingPolicy(java.util.List<org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Entry> policy) {
        governorPolicy.register(dstabAlgo.getNetwork(),policy);
    }
    public java.util.List<org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Entry> getGovernorBlockingReport(){return governorPolicy.report();}

    @Override
    protected void prepareInitialGovernorPolicy() { governorPolicy.reset(); }

    @Override
    protected boolean applyInitialGovernorPolicy(com.interpss.dstab.BaseDStabNetwork<?,?> network) {
        return governorPolicy.apply(network,getClass());
    }
    private com.interpss.dstab.dynLoad.LoadModelThresholds loadModelThresholds;
    public void setLoadModelThresholds(com.interpss.dstab.dynLoad.LoadModelThresholds thresholds) {loadModelThresholds=thresholds;}
    public com.interpss.dstab.dynLoad.LoadModelThresholds getLoadModelThresholds(){return loadModelThresholds;}
    public java.util.List<com.interpss.dstab.dynLoad.impl.Cmldznu2Model.InitializationScreen> getLoadModelScreeningReport(){
        return org.interpss.dstab.algo.ImportedLoadModelSupport.screeningReport(dstabAlgo.getNetwork());
    }
    public java.util.List<LoadModelAssignment> getLoadModelAssignmentReport() {
        return org.interpss.dstab.algo.ImportedLoadModelSupport.assignmentReport(dstabAlgo.getNetwork(),getSourceLoadIdentities());
    }

    @Override
    protected void prepareImportedLoadModels(com.interpss.dstab.BaseDStabNetwork<?,?> network) {
        org.interpss.dstab.algo.ImportedLoadModelSupport.applyThresholds(network,loadModelThresholds);
        if(isStepSensitiveModelSubstepsEnabled() && dstabAlgo.getSimuMethod()==com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER)
            org.interpss.dstab.algo.ImportedLoadModelSupport.prepareCompositeMotorSubstepsBeforeReceiving(network,dstabAlgo.getSimuStepSec());
    }

    @Override
    protected void prepareDeviceLocalSubsteps(com.interpss.dstab.device.DynamicBusDevice device, String busId,
            double outerStep, java.util.List<LocalSubstepPreparation> report) {
        org.interpss.dstab.algo.ImportedLoadModelSupport.prepareMotorSubsteps(device,busId,outerStep,report);
    }

    public PsseDStabSolver(DynamicSimuAlgorithm algorithm) {
        super(algorithm);
    }

    @Override
    public DynamicParameterValidator.Report getParameterValidationReport() { return parameterValidationReport; }

    @Override
    public DynamicParameterValidator.Report validateModelParameters() {
        parameterValidationReport=DynamicParameterValidator.validate(dstabAlgo.getNetwork(),
                dstabAlgo.getSimuStepSec(),getParameterTimeStepMultiple(),this::parameterValidationSubsteps);
        return parameterValidationReport;
    }

    @Override
    protected void validateBeforeInitialization() {
        var validation=validateModelParameters();
        validation.requireNoErrors();
        if(validation.count(DynamicParameterValidator.Severity.WARNING)>0||!validation.uncoveredModels().isEmpty())
            org.slf4j.LoggerFactory.getLogger(getClass()).warn(
                    "Dynamic parameter validation: {} warnings; {} model families need additional rules. Inspect getParameterValidationReport().",
                    validation.count(DynamicParameterValidator.Severity.WARNING),validation.uncoveredModels().size());
    }
}
