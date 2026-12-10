package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.apache.commons.math3.complex.Complex;
import com.interpss.dstab.svc.*;
import com.interpss.dstab.controller.equation.*;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.builder.DStabNetworkBuilder;

/** Paired real imported SVC owners, MSS network actions and restored regulator history. */
class JavaFirstSvsmo1t2PortIntegrationTest extends org.interpss.CorePluginTestSetup {
    static final Path RAW=Path.of("testData/psse/v35/PSSE_5Bus_svsmo1t2_synthetic.raw"),DYR=Path.of("testData/psse/v35/PSSE_5Bus_svsmo1t2_synthetic.dyr");
    @TempDir Path temp;
    static Svsmo1t2Model model(com.interpss.simu.SimuContext c){return c.getDStabilityNet().getDStabBus("Bus4").getDynamicBusDeviceList().stream().filter(Svsmo1t2Model.class::isInstance).map(Svsmo1t2Model.class::cast).findFirst().orElseThrow();}
    com.interpss.simu.SimuContext load(boolean selected,Path raw,Path dyr)throws Exception{
        String before=System.getProperty(DynModelSelector.PROPERTY);
        try{System.setProperty(DynModelSelector.PROPERTY,selected?"SVSMO1T2":"");return new PSSEMultiFileLoader().loadDStab(raw.toString(),dyr.toString());}
        finally{if(before==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,before);}
    }
    static void init(com.interpss.simu.SimuContext c,boolean staggered,double h)throws Exception{
        var a=c.getDynSimuAlgorithm();assertTrue(a.getAclfAlgorithm().loadflow());a.setSimuMethod(com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER);a.setSimuStepSec(h);a.setTotalSimuTimeSec(.3);a.setSimuOutputHandler(new com.interpss.dstab.cache.StateMonitor());
        if(staggered)a.setSolver(new org.interpss.dstab.algo.StaggeredEulerSolver(a));assertTrue(a.initialization());
    }
    static Object field(Object o,String key)throws Exception{var f=o.getClass().getDeclaredField(key);f.setAccessible(true);return f.get(o);}
    static void bits(double a,double b){assertEquals(Double.doubleToRawLongBits(a),Double.doubleToRawLongBits(b),()->a+" != "+b);}
    static double[] coords(Svsmo1t2Model m){return new double[]{m.getVoltageLeadLagState(),m.getGainLeadLagState(),m.getFastIntegrator(),m.getSusceptance(),m.getSlowIntegrator()};}
    static void memory(Svsmo1t2Model n,FamilySvsmo1t2 f)throws Exception{
        var d=f.getFamily().store().d;int row=f.getRow();String[] names={"slowBias","deadbandLocked","tripped","deadbandTimer","uv1Timer","uvTripTimer","ov1Timer","ov2Timer","pllRecoveryRemaining","shortTimer"};
        for(int i=0;i<10;i++){Object v=field(n,names[i]);bits(v instanceof Boolean b?b?1:0:(Double)v,d[i][row]);}
        var start=field(n,"predictorStart");bits(start==null?0:1,d[20][row]);if(start!=null){var rate=field(n,"predictorRates");String[] keys={"voltageLeadLagState","gainLeadLagState","fastIntegrator","susceptance","slowIntegrator"};for(int i=0;i<5;i++){bits((Double)field(start,keys[i]),d[10+i][row]);bits((Double)field(rate,keys[i]),d[15+i][row]);}}
        bits((Boolean)field(n,"staggeredInitialized")?1:0,d[21][row]);boolean held=(Boolean)field(n,"staggeredInputHeld");bits(held?1:0,d[22][row]);bits((Boolean)field(n,"acceptedStateProjection")?1:0,d[23][row]);if(held){bits((Double)field(n,"staggeredRemoteVoltage"),d[24][row]);bits((Double)field(n,"staggeredHostVoltage"),d[25][row]);}bits((Integer)field(n,"staggeredSubsteps"),d[26][row]);
        long version=(Long)field(n,"staggeredDiscreteVersion");bits(version&0xffffffffL,d[27][row]);bits(version>>>32,d[28][row]);String[] refs={"systemBaseMva","initialB","voltageReference"};for(int i=0;i<3;i++)bits((Double)field(n,refs[i]),d[29+i][row]);
        Object ns=field(n,"switching"),fs=field(f,"switching");for(String key:new String[]{"pendingDirection","breakerDeadline","clock","operationCount"})assertEquals(field(ns,key),field(fs,key));assertArrayEquals((double[])field(ns,"pickup"),(double[])field(fs,"pickup"));
        var nb=(List<?>)field(ns,"banks");var fb=(List<?>)field(fs,"banks");assertEquals(nb.size(),fb.size());for(int i=0;i<nb.size();i++)for(String key:new String[]{"slot","nominal","active","openedAt"})assertEquals(field(nb.get(i),key),field(fb.get(i),key));
    }
    static void same(com.interpss.simu.SimuContext a,com.interpss.simu.SimuContext b)throws Exception{
        var n=model(a);var f=assertInstanceOf(FamilySvsmo1t2.class,model(b));assertArrayEquals(coords(n),coords(f));assertEquals(n.getNamedStates(),f.getNamedStates());assertEquals(n.getStates(null),f.getStates(null));assertEquals(n.getOutputObject(),f.getOutputObject());assertEquals(n.getSwitchingNamedStates(),f.getSwitchingNamedStates());bits(n.getVoltageMeasurement(),f.getVoltageMeasurement());bits(n.getVoltageError(),f.getVoltageError());bits(n.getGainLeadLagOutput(),f.getGainLeadLagOutput());bits(n.getFastControllerOutput(),f.getFastControllerOutput());bits(n.getMvarOutput(),f.getMvarOutput());assertEquals(n.acceptedStaggeredDiscontinuityVersion(),f.acceptedStaggeredDiscontinuityVersion());assertEquals(n.staggeredLocalStepCount(),f.staggeredLocalStepCount());assertEquals(n.hasAcceptedDerivativeHistoryInvalidation(),f.hasAcceptedDerivativeHistoryInvalidation());for(int i=0;i<5;i++)assertEquals(n.isAcceptedDerivativeHistoryInvalidated(i),f.isAcceptedDerivativeHistoryInvalidated(i));memory(n,f);
        for(int i=1;i<=5;i++){var na=a.getDStabilityNet().getDStabBus("Bus"+i);var fa=b.getDStabilityNet().getDStabBus("Bus"+i);assertEquals(na.getVoltage(),fa.getVoltage());assertEquals(a.getDStabilityNet().getYMatrix().getA(na.getSortNumber(),na.getSortNumber()),b.getDStabilityNet().getYMatrix().getA(fa.getSortNumber(),fa.getSortNumber()));}
    }
    @Test void bothRuntimesTwoStepsFaultAndMssVariantsRetainExactNetworkAndStoredHistories()throws Exception{
        Path bankRaw=Files.writeString(temp.resolve("bank.raw"),Files.readString(RAW).replace("0 / END OF FIXED SHUNT DATA","4,'CP',0,2.0,12.0\n0 / END OF FIXED SHUNT DATA"));var records=new StringBuilder();
        for(var record:org.interpss.fadapter.psse.dyr.PsseDyrRecordReader.read(DYR)){var fields=new ArrayList<>(record.fields());if(record.canonicalModelName().equals("SVSMO1T2")){fields.set(3,"1");fields.set(5,"4");fields.set(6,"'CP'");fields.set(61,"0");fields.set(62,"0.04");fields.set(64,"0.02");}records.append(String.join(" ",fields)).append(" /\n");}Path bankDyr=Files.writeString(temp.resolve("bank.dyr"),records);
        int points=0;boolean operated=false;
        for(boolean mss:new boolean[]{false,true})for(boolean staggered:new boolean[]{false,true})for(double h:new double[]{.0005,1./240}){
            var a=load(false,mss?bankRaw:RAW,mss?bankDyr:DYR);var b=load(true,mss?bankRaw:RAW,mss?bankDyr:DYR);assertEquals(Svsmo1t2Model.class,model(a).getClass());var f=assertInstanceOf(FamilySvsmo1t2.class,model(b));assertEquals(1,f.getFamily().size());assertSame(f.getFamily(),FamilyRegistry.of(b.getDStabilityNet()).families().get("SVSMO1T2"));
            for(var c:new com.interpss.simu.SimuContext[]{a,b}){var net=c.getDStabilityNet();net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus4",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.8),null,.05,.02),"svc-fault");init(c,staggered,h);}same(a,b);points++;
            for(int tick=0;tick<(int)Math.round(.3/h);tick++){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));same(a,b);points++;}
            if(mss)operated|=f.getSwitchingNamedStates().get("operations")>0;
        }assertEquals(2696,points);assertTrue(operated,"Paired qualification must exercise a physical MSS operation");
    }
    @Test void importedPendingCorrectionHeldInputAndReceivingReferencesRestoreExactly()throws Exception{
        var a=load(false,RAW,DYR);var b=load(true,RAW,DYR);init(a,false,.0005);init(b,false,.0005);var n=model(a);var f=(FamilySvsmo1t2)model(b);
        for(var m:new Svsmo1t2Model[]{n,f}){m.getRemoteBus().setVoltage(new Complex(.5,0));assertTrue(m.nextStep(.001,null,0));m.beginStaggeredStep(.001);}same(a,b);f.getFamily().checkpoint();
        f.getRemoteBus().setVoltage(new Complex(1.1,0));f.getSwitchedShunt().setBActual(.1);assertTrue(f.initStates(f.getDStabBus()));assertTrue(f.nextStep(.002,null,0));f.getFamily().restore();n.getRemoteBus().setVoltage(new Complex(1.1,0));same(a,b);
        double[] nr=new double[5],fr=new double[5];n.evaluateStaggered(.001,nr,0);f.evaluateStaggered(.001,fr,0);assertArrayEquals(nr,fr);for(var m:new Svsmo1t2Model[]{n,f}){assertTrue(m.nextStep(.001,null,1));m.completeStaggeredStep(.001);}same(a,b);
    }
    @Test void canonicalAliasAndMissingHostBuilderPoliciesRemainUnchanged()throws Exception{
        var c=load(true,RAW,DYR);var f=(FamilySvsmo1t2)model(c);var builder=new DStabNetworkBuilder(c.getDStabilityNet());String before=System.getProperty(DynModelSelector.PROPERTY);
        try{System.setProperty(DynModelSelector.PROPERTY,"SVSMO1T2");assertNull(builder.addSvsmo1t2("Bus999","1",f.getData()));assertNull(builder.addSvsmo1t2("Bus4","missing",f.getData()));assertThrows(NullPointerException.class,()->builder.addSvsmo1t2("Bus4","1",null));assertEquals(1,f.getFamily().size());
            var another=assertInstanceOf(FamilySvsmo1t2.class,builder.addSvsmo1t2("Bus4","1",f.getData()));assertSame(f.getFamily(),another.getFamily());assertEquals(2,f.getFamily().size());assertTrue(f.isStaggeredAttachmentIntact());assertTrue(another.isStaggeredAttachmentIntact());
            System.setProperty(DynModelSelector.PROPERTY,"SVSMO1T3");assertEquals(Svsmo1t2Model.class,builder.addSvsmo1t2("Bus4","1",f.getData()).getClass());
        }finally{if(before==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,before);}
    }
}
