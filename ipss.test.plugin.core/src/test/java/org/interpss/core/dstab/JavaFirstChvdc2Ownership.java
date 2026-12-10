package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import com.interpss.dstab.BaseDStabNetwork;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.hvdc.model.*;

/** Construction observer for retained network/import contracts. Numerical laws stay in Core.
 * Ports follow the binding's captured choice, including explicit diagnostic ownership. */
public final class JavaFirstChvdc2Ownership {
    private JavaFirstChvdc2Ownership(){ }
    public static Chvdc2NetworkPreparation.Binding checked(Chvdc2NetworkPreparation.Binding b){
        if(DynModelSelector.fromSystemProperty().family("CHVDC2")){
            assertInstanceOf(FamilyChvdc2CoupledRuntime.class,b.runtime());
        }else assertEquals(Chvdc2CoupledRuntime.class,b.runtime().getClass());
        return b;
    }
    public static Chvdc2NetworkPreparation.Binding prepare(BaseDStabNetwork<?,?> n,Chvdc2Parameters p,double h,double time){
        return checked(Chvdc2NetworkPreparation.prepare(n,p,h,time));
    }
    public static void prepareNetwork(BaseDStabNetwork<?,?> n,double h){
        Chvdc2DyrModel.prepareNetwork(n,h);
        for(var model:Chvdc2DyrModel.models(n)){checked(model.getBinding());checkPorts(model.getBinding(),model.getPorts());}
    }
    private static Chvdc2TerminalPorts checkPorts(Chvdc2NetworkPreparation.Binding b,Chvdc2TerminalPorts ports){
        if(b.runtime() instanceof FamilyChvdc2CoupledRuntime)assertInstanceOf(FamilyChvdc2TerminalPorts.class,ports);
        else assertEquals(Chvdc2TerminalPorts.class,ports.getClass());
        return ports;
    }
    public static Chvdc2TerminalPorts ports(Chvdc2NetworkPreparation.Binding b){return checkPorts(b,Chvdc2Models.ports(b));}
    public static Chvdc2TerminalPorts ports(Chvdc2NetworkPreparation.Binding b,Chvdc2TerminalPorts.ProtectionClock clock){
        return ports(b,clock,Chvdc2TerminalPorts.DEFAULT_LOCAL_STEPS,Chvdc2TerminalPorts.IntegrationOwnership.NATIVE_MODEL);
    }
    public static Chvdc2TerminalPorts ports(Chvdc2NetworkPreparation.Binding b,Chvdc2TerminalPorts.ProtectionClock clock,int steps){
        return ports(b,clock,steps,Chvdc2TerminalPorts.IntegrationOwnership.SHARED_DIAGNOSTIC);
    }
    public static Chvdc2TerminalPorts ports(Chvdc2NetworkPreparation.Binding b,Chvdc2TerminalPorts.ProtectionClock clock,int steps,Chvdc2TerminalPorts.IntegrationOwnership ownership){
        return checkPorts(b,Chvdc2Models.ports(b,clock,steps,ownership));
    }
}
