package org.interpss.core.dstab;
import org.interpss.test.DynamicTestSettings;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.device.DynamicGenDevice;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.renewable.*;

/** Original native records through one shared physical facade; no Core overlay.
 * Profile and diagram mapping: docs/dynamic-models/java-first-shared-converter-physical-delivery.md. */
class JavaFirstSharedConverterPhysicalIntegrationTest extends org.interpss.CorePluginTestSetup {
    @TempDir Path temporary;
    static final double H=.0005;
    com.interpss.simu.SimuContext load(int kind,boolean selected)throws Exception {
        return switch(kind){
            case 0->{var h=new JavaFirstRegfma1PortIntegrationTest();h.temporary=temporary;yield h.load(selected,false);}
            case 1->{var h=new JavaFirstRegfmb1PortIntegrationTest();h.temporary=temporary;yield h.load(selected,false);}
            case 2->{var h=new JavaFirstRegfmc1PortIntegrationTest();h.temporary=temporary;yield h.load(selected,false);}
            default->throw new AssertionError(kind);
        };
    }
    static DynamicGenDevice device(com.interpss.simu.SimuContext c){return (DynamicGenDevice)((DStabGen)c.getDStabilityNet().getDStabBus("Bus1").getContributeGen("1")).getDynamicGenDevice();}
    static FamilyDStab engine(com.interpss.simu.SimuContext c,NetworkSolver.Backend backend)throws Exception{
        var lf=com.interpss.core.LoadflowAlgoObjectFactory.createLoadflowAlgorithm(c.getDStabilityNet());lf.setTolerance(1e-12);assertTrue(lf.loadflow());
        return new FamilyDStab(c.getDStabilityNet(),backend,H,NetworkIteration.converged(100,1e-11).withStepRollback());
    }
    static Complex voltage(Map<String,Double> p,String bus){double v=p.get(bus+".vmag"),a=p.get(bus+".vang");return new Complex(v*Math.cos(a),v*Math.sin(a));}
    static void physical(Map<String,Double> p,String id,double deviceMva,double systemMva){
        Complex v=voltage(p,"Bus1"),i=new Complex(p.get(id+".ir"),p.get(id+".ii"));
        Complex required=v.subtract(voltage(p,"Bus2")).divide(new Complex(0,.1));
        assertEquals(0,i.subtract(required).abs(),1e-9,"original RAW Bus1 line KCL");
        Complex s=v.multiply(i.conjugate()).multiply(systemMva/deviceMva);
        assertEquals(s.getReal(),p.get(id+".p"),1e-12);assertEquals(s.getImaginary(),p.get(id+".q"),1e-12);
    }
    @Test void originalThreeNativeImportsUseSharedPhysicalRowsAndReplayWithoutNativeInitialization()throws Exception {
        Class<?>[] nativeKinds={Regfma1Model.class,Regfmb1Model.class,Regfmc1Model.class};
        Class<?>[] familyKinds={FamilyRegfma1.class,FamilyRegfmb1.class,FamilyRegfmc1.class};
        for(int kind=0;kind<3;kind++){
            var n=load(kind,false);var f=load(kind,true);assertEquals(nativeKinds[kind],device(n).getClass());assertEquals(familyKinds[kind],device(f).getClass());
            var original=Map.copyOf(((com.interpss.dstab.controller.cml.ICMLStateProvider)device(f)).getNamedStates());
            String id=device(f).getExtendedDeviceId();var gen=device(f).getParentGen();double mva=gen.getMvaBase(),system=f.getDStabilityNet().getBaseMva();
            var e=engine(f,NetworkSolver.Backend.SPARSE);var dense=engine(n,NetworkSolver.Backend.DENSE);
            for(var model:List.of(e,dense))model.busFault("Bus2",new Complex(0,1),.003,.003);
            gen.setGen(new Complex(Double.NaN,Double.NaN));gen.setMvaBase(777);gen.setZMultiFactor(999);gen.setPosGenZ(new Complex(Double.NaN,Double.NaN));
            e.checkpoint();var points=new ArrayList<Map<String,Double>>();double first=e.sample().get("Bus2.vmag"),minimum=first;
            for(int tick=1;tick<=40;tick++){
                e.step(H);dense.step(H);var p=e.sample();var q=dense.sample();assertEquals(p.keySet(),q.keySet());
                for(var value:p.entrySet())assertEquals(value.getValue(),q.get(value.getKey()),1e-10,value.getKey());
                physical(p,id,mva,system);minimum=Math.min(minimum,p.get("Bus2.vmag"));points.add(p);
            }
            assertTrue(first-minimum>.01,"actual imported network must move");
            e.restore();for(var p:points){e.step(H);assertEquals(p,e.sample());}
            assertEquals(original,((com.interpss.dstab.controller.cml.ICMLStateProvider)device(f)).getNamedStates());
            assertTrue(Double.isNaN(gen.getGen().getReal()));
        }
    }
    @Test void sharedOwnersAndNumericalKernelsResolveToThePinnedActualCoreJar()throws Exception{
        var origin=FamilyDStab.class.getProtectionDomain().getCodeSource().getLocation();Path jar=Path.of(origin.toURI());assertTrue(Files.isRegularFile(jar));assertTrue(jar.toString().endsWith(".jar"));
        for(String name:List.of("com.interpss.dstab.engine.RenewableConverters","com.interpss.dstab.engine.AdditionalConverters","com.interpss.dstab.engine.GridFormingConverters","com.interpss.dstab.engine.PhysicalLoads","com.interpss.dstab.engine.StagedCompressorLoads","com.interpss.dstab.renewable.family.GridFormingPhysicalEquations","com.interpss.dstab.renewable.family.Regfma1Equations","com.interpss.dstab.renewable.family.Regfmb1Equations","com.interpss.dstab.renewable.family.Regfmc1Equations","com.interpss.dstab.controller.equation.ModelFamily","com.interpss.dstab.controller.equation.FamilyGraph"))assertEquals(origin,Class.forName(name).getProtectionDomain().getCodeSource().getLocation(),name);
        String expected=DynamicTestSettings.CONFIG.string("ipss.qualification.expectedCoreSha");assertNotNull(expected,"qualification requires an explicit artifact hash");
        assertEquals(expected,HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(jar))));
    }
}
