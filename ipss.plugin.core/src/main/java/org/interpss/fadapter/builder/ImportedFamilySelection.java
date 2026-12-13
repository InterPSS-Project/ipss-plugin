package org.interpss.fadapter.builder;

import com.interpss.dstab.BaseDStabNetwork;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.mach.Machine;
import com.interpss.dstab.mach.MachineController;
import com.interpss.dstab.mach.impl.RoundRotorMachineImpl;
import com.interpss.dstab.mach.impl.SalientPoleMachineImpl;
import com.interpss.dstab.mach.family.IeeeVcGenrouModels;
import com.interpss.dstab.mach.family.IeeeVcSalientModels;
import com.interpss.dstab.controller.exc.ieee1968type1.Ieee1968Type1ExciterData;
import com.interpss.dstab.controller.exc.ieee1968type1.Ieeet1Models;
import com.interpss.dstab.controller.gov.ieeesteamtcdr.IeeeSteamTCDRGovernorData;
import com.interpss.dstab.controller.gov.ieeesteamtcdr.TcdrModels;

/** Immutable cold selection for the audited imported synchronous/controller
 * factory seams. Source aliases retain their own data decoding; numerical
 * execution never dispatches on imported model names. No global property is
 * read, no source object is initialized and no post-import replacement occurs.
 * Unlisted builder factories retain their existing behavior and are not
 * certified as selected by this initial capability. */
public final class ImportedFamilySelection {
    private final DynModelSelector selector;
    private ImportedFamilySelection(DynModelSelector selector){this.selector=selector;}
    public static ImportedFamilySelection nativeModels(){return from(DynModelSelector.legacy());}
    public static ImportedFamilySelection from(DynModelSelector requested){
        java.util.Objects.requireNonNull(requested,"requested");
        var copy=DynModelSelector.legacy();
        for(String key:new String[]{"IEEEVC_GENROU","IEEEVC_SALIENT","IEEEVC_GENCLS","IEEET1","TCDR","GAST","TGOV1","IEESGO"})
            copy.use(key,requested.implementation(key));
        return new ImportedFamilySelection(copy);
    }
    RoundRotorMachineImpl createGenrou(BaseDStabNetwork<?,?> network){return IeeeVcGenrouModels.create(selector,network);}
    SalientPoleMachineImpl createGensal(BaseDStabNetwork<?,?> network){return IeeeVcSalientModels.create(selector,network);}
    /** Source characteristic assignment at the cold factory boundary only.
     * Native and Family owners expose the same entered GENROE selection. */
    void setGenrouSaturation(com.interpss.dstab.mach.RoundRotorMachine machine,boolean exponential){
        if(machine instanceof com.interpss.dstab.mach.ieeevc.IeeeVcRoundRotorMachine nativeModel)
            nativeModel.setExponentialSaturation(exponential);
        else if(machine instanceof com.interpss.dstab.mach.family.FamilyIeeeVcGenrouMachine familyModel)
            familyModel.setExponentialSaturation(exponential);
        else throw new IllegalArgumentException("GENROU characteristic requires its declared imported factory owner");
    }
    com.interpss.dstab.mach.impl.EConstMachineImpl createGencls(BaseDStabNetwork<?,?> network){return com.interpss.dstab.mach.family.IeeeVcGenclsModels.create(selector,network);}
    boolean familyGast(){return selector.family("GAST");}
    boolean familyTgov1(){return selector.family("TGOV1");}
    boolean familyIeesgo(){return selector.family("IEESGO");}
    MachineController installGast(String id,com.interpss.dstab.controller.gov.gast.PsseGASTGasTurGovernorData data,Machine machine){return (MachineController)com.interpss.dstab.controller.gov.gast.GastModels.install(selector,id,data,machine);}
    MachineController installTgov1(String id,com.interpss.dstab.controller.gov.tgov1.PsseTGov1SteamTurGovernorData data,Machine machine){return (MachineController)com.interpss.dstab.controller.gov.tgov1.Tgov1Models.install(selector,id,data,machine);}
    MachineController installIeesgo(String id,com.interpss.dstab.controller.gov.ieesgo.PsseIEESGOSteamTurGovernorData data,Machine machine){return (MachineController)com.interpss.dstab.controller.gov.ieesgo.IeesgoModels.install(selector,id,data,machine);}
    boolean familyIeeet1(){return selector.family("IEEET1");}
    boolean familyTcdr(){return selector.family("TCDR");}
    MachineController installIeeet1(String id,Ieee1968Type1ExciterData data,Machine machine){
        return (MachineController)Ieeet1Models.install(selector,id,data,machine);
    }
    MachineController installTcdr(String id,IeeeSteamTCDRGovernorData data,Machine machine){
        return (MachineController)TcdrModels.install(selector,id,"IEEEG1",data,machine);
    }
}
