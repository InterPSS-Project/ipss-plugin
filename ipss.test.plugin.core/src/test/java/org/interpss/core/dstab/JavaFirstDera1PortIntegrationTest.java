package org.interpss.core.dstab;
import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.apache.commons.math3.complex.Complex;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.renewable.*;
import com.interpss.dstab.controller.equation.*;
import com.interpss.dstab.renewable.family.Dera1Equations;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.builder.DStabNetworkBuilder;

/** Paired canonical/wrapped ordinary and staggered trajectories with actual row-history inspection. */
class JavaFirstDera1PortIntegrationTest extends org.interpss.CorePluginTestSetup {
    static final Path BASE=Path.of("testData/adpter/psse/v33/SMIB");
    static Dera1Model model(com.interpss.simu.SimuContext c){return (Dera1Model)((DStabGen)c.getDStabilityNet().getBus("Bus1").getContributeGen("1")).getDynamicGenDevice();}
    com.interpss.simu.SimuContext load(boolean selected,boolean wrapped)throws Exception{
        String previous=System.getProperty(DynModelSelector.PROPERTY);
        try{System.setProperty(DynModelSelector.PROPERTY,selected?"DERA1":"");return new PSSEMultiFileLoader().loadDStab(BASE.resolve("SMIB_v33_wt3g2.raw").toString(),BASE.resolve(wrapped?"SMIB_v33_derau1.dyr":"SMIB_v33_dera1.dyr").toString());}
        finally{if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
    }
    static Object field(Object model,String name)throws Exception{var f=model instanceof Dera1Model?Dera1Model.class.getDeclaredField(name):model.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(model);}
    static void bits(double a,double b){JavaFirstWtara1PortIntegrationTest.bits(a,b);}
    static void storage(Dera1Model n,FamilyDera1 f)throws Exception{
        var d=f.getFamily().store().d;int row=f.getRow();String[] names={"lowTimer","lowFractionTimer","highTimer","highFractionTimer","lowFrequencyTimer","highFrequencyTimer","vmin","vmax","lowFractionLatched","highFractionLatched","lowTripLatched","highTripLatched","frequencyTripLatched","lowVoltageTripEnabled","highVoltageTripEnabled","lowFrequencyTripEnabled","highFrequencyTripEnabled"};
        for(int i=0;i<names.length;i++){var v=field(n,names[i]);bits(v instanceof Boolean b?b?1:0:(Double)v,d[i][row]);}
        long revision=(Long)field(n,"staggeredProtectionRevision");bits(revision&0xffffffffL,d[17][row]);bits((revision>>>32)&0xffffffffL,d[18][row]);
        double[] trial=(double[])field(n,"trial"),first=(double[])field(n,"oldDerivative");for(int i=0;i<10;i++){bits(trial[i],d[19+i][row]);bits(first[i],d[29+i][row]);}bits(field(n,"active")==trial?1:0,d[39][row]);
        String[] scalars={"p","q","systemBaseMva","deviceBaseMva","integrationStep"};for(int i=0;i<5;i++)bits((Double)field(n,scalars[i]),d[40+i][row]);bits((Boolean)field(n,"staggeredReady")?1:0,d[45][row]);
        Object held=field(n,"staggeredHeldSignals");bits(held==null?0:1,d[46][row]);if(held!=null){String[] signals={"voltage","p","q","frequency"};for(int i=0;i<4;i++)bits((Double)field(held,signals[i]),d[47+i][row]);}
        bits((Integer)field(n,"staggeredSubsteps"),d[51][row]);String[] references={"pref","qref","pfAngle","vref","frequencyReference"};for(int i=0;i<5;i++)bits((Double)field(n,references[i]),d[52+i][row]);
    }
    static void same(com.interpss.simu.SimuContext a,com.interpss.simu.SimuContext b)throws Exception{
        var n=model(a);var f=assertInstanceOf(FamilyDera1.class,model(b));assertArrayEquals(n.getStateSnapshot(),f.getStateSnapshot());assertEquals(n.getNamedStates(),f.getNamedStates());assertEquals(n.getStates(null),f.getStates(null));assertEquals(n.getOutputObject(),f.getOutputObject());bits(n.getP(),f.getP());bits(n.getQ(),f.getQ());bits(n.getTripMultiplier(),f.getTripMultiplier());
        assertEquals(n.acceptedStaggeredDiscontinuityVersion(),f.acceptedStaggeredDiscontinuityVersion());assertEquals(n.staggeredLocalStepCount(),f.staggeredLocalStepCount());assertEquals(n.isStaggeredAttachmentIntact(),f.isStaggeredAttachmentIntact());assertEquals(n.isStaggeredOperational(),f.isStaggeredOperational());storage(n,f);
        for(String id:new String[]{"Bus1","Bus2"})assertEquals(a.getDStabilityNet().getBus(id).getVoltage(),b.getDStabilityNet().getBus(id).getVoltage());
    }
    @Test void flatWrappedBothRuntimesTwoStepsFaultAndTripRetainExactPhysicalAndStoredHistories()throws Exception{
        int endpoints=0;
        for(boolean wrapped:new boolean[]{false,true})for(boolean staggered:new boolean[]{false,true})for(double h:new double[]{.0005,1./240})for(boolean trip:new boolean[]{false,true}){
            var a=load(false,wrapped);var b=load(true,wrapped);assertEquals(Dera1Model.class,model(a).getClass());var f=assertInstanceOf(FamilyDera1.class,model(b));assertEquals(1,f.getFamily().size());assertSame(f.getFamily(),FamilyRegistry.of(b.getDStabilityNet()).families().get("DERA1"));
            for(var c:new com.interpss.simu.SimuContext[]{a,b}){var net=c.getDStabilityNet();net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.1),null,.05,.05),"dera-fault");if(trip)net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createGeneratorTripEvent("Bus1","1",net,.2),"dera-trip");JavaFirstWtara1PortIntegrationTest.initialize(c,h,0,staggered);}
            same(a,b);endpoints++;
            for(int tick=0;tick<(int)Math.round(.3/h);tick++){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));same(a,b);endpoints++;}
        }assertEquals(5392,endpoints);
    }
    @Test void heldSignalAndPendingOrdinaryBankReplayWorkThroughImportedPhysicalOwner()throws Exception{
        var a=load(false,false);var b=load(true,false);for(var c:new com.interpss.simu.SimuContext[]{a,b})JavaFirstWtara1PortIntegrationTest.initialize(c,.0005,0,false);var n=model(a);var f=(FamilyDera1)model(b);
        for(var m:new Dera1Model[]{n,f}){m.nextStepWithSignals(.001,com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER,0,.7,.3,.1,.99);m.beginStaggeredStep(.001);}storage(n,f);
        f.getFamily().checkpoint();f.nextStepWithSignals(.001,com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER,1,.9,.2,.05,1);f.afterStep(.02);f.initializeWithSignals(1,.8,-.2,1);f.getFamily().restore();same(a,b);
        double[] nr=new double[10],fr=new double[10];n.evaluateStaggered(.001,nr,0);f.evaluateStaggered(.001,fr,0);assertArrayEquals(nr,fr);storage(n,f);
        for(var m:new Dera1Model[]{n,f}){m.completeStaggeredStep(.001);m.nextStepWithSignals(.001,com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER,1,.9,.2,.05,1);}same(a,b);
    }
    @Test void builderRetainsMissingHostAndOriginalReplacementSemanticsWithoutNewAliasSelection()throws Exception{
        var c=load(true,false);var old=(FamilyDera1)model(c);var builder=new DStabNetworkBuilder(c.getDStabilityNet());String previous=System.getProperty(DynModelSelector.PROPERTY);
        try{System.setProperty(DynModelSelector.PROPERTY,"DERA1");assertNull(builder.addDera1("Bus999","1",old.getData()));assertThrows(IllegalArgumentException.class,()->builder.addDera1("Bus1","1",null));assertSame(old,model(c));assertEquals(1,old.getFamily().size());
            var next=assertInstanceOf(FamilyDera1.class,builder.addDera1("Bus1","1",old.getData()));assertSame(next,model(c));assertSame(old.getFamily(),next.getFamily());assertEquals(2,next.getFamily().size());assertFalse(old.isStaggeredAttachmentIntact());
            System.setProperty(DynModelSelector.PROPERTY,"DERAU1");assertEquals(Dera1Model.class,builder.addDera1("Bus1","1",old.getData()).getClass());
        }finally{if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
    }
}
