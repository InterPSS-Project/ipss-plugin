package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static org.interpss.core.dstab.JavaFirstGewtecu1PortIntegrationTest.original;
import static org.interpss.core.dstab.JavaFirstGewtecu1PortIntegrationTest.section;
import static org.interpss.core.dstab.JavaFirstGewtecu1PortIntegrationTest.tokens;
import static org.interpss.core.dstab.JavaFirstGewtecu1PortIntegrationTest.electricalRecord;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.*;
import org.interpss.fadapter.psse.dyr.DynamicModelCatalog;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.equation.*;
import com.interpss.dstab.mach.model.*;
import com.interpss.dstab.wind.Gewtgcu1Converter;
import com.interpss.dstab.wind.family.*;

/** Strict imported converter ownership, actual mixed child records and complete retained runtime graphs. */
class JavaFirstGewtgcu1PortIntegrationTest {
    static final Path ROOT=JavaFirstGewtecu1PortIntegrationTest.ROOT;
    static final double STEP=1.0/240;
    static final String SHAFT="1 'USRMDL' '1' 'GEWT2MU1' 103 0 1 5 4 3 0 4.61 .09 .68 1.37 .19 /\n";
    static final String AERO="1 'USRMDL' '1' 'GEWTARU1' 105 0 1 9 1 4 0 19.1 2.2 26 -1.2 .047 1.16 52 97 1180 /\n";
    static final String WIND="1 'USRMDL' '1' 'GEWTGDU1' 106 0 1 6 0 4 0 .02 .04 .1 .01 .09 .05 /\n";
    static final String PITCH="1 'USRMDL' '1' 'GEWTPTU1' 104 0 2 10 3 3 0 0 .21 11.7 3.2 1.9 1.4 -1.2 25 -4.8 4.2 .73 /\n";
    static final String AUX="1 'USRMDL' '1' 'REAX3BU1' 107 0 1 7 2 4 0 .03 1.2 .8 .2 -.2 .15 -.15 /\n";
    static final String[] LEAVES={"GEWTECU1","GEWT2MU1","GEWTARU1","GEWTGDU1","GEWTPTU1","REAXBU1"};
    @TempDir Path temporary;
    record Fixture(com.interpss.simu.SimuContext context,Gewtgcu1Converter model) { }
    static String choice(int mask) {
        var result=new StringJoiner(",");result.add("GEWTGCU1");for(int i=0;i<6;i++)if((mask&(1<<i))!=0)result.add(LEAVES[i]);return result.toString();
    }
    static int field(String name) {
        var fields=Gewtgcu1Data.class.getRecordComponents();for(int i=0;i<fields.length;i++)if(fields[i].getName().equals(name))return 10+i;throw new IllegalArgumentException(name);
    }
    static String converterRecord(int profile,int full) throws Exception {
        var t=tokens(section(original(),"GEWTGCU1"));assertEquals(30,t.size());t.set(field("fullConverterFlag"),""+full);
        if(profile>=1&&profile<=3)t.set(field("voltageSensorTime"),profile==1?"0":profile==2?"1e-10":"1.0000000000000002e-10");
        if(profile==4){t.set(field("compensationReactance"),"-.13");t.set(field("curvePower1"),"-.2");t.set(field("lvplGain"),"-2.37");}
        if(profile==5){t.set(field("turbineCount"),"37");t.set(field("turbineRatedMw"),"2.1");t.set(field("equivalentReactance"),".317");t.set(field("activeCurrentRecoveryRate"),"0");}
        return String.join(" ",t)+" /\n";
    }
    static String records(int profile,int full,int children,boolean electrical) throws Exception {
        return converterRecord(profile,full)+(electrical?electricalRecord(2,0,0):"")
                +((children&1)!=0?SHAFT:"")+((children&2)!=0?AERO:"")+((children&4)!=0?WIND:"")
                +((children&8)!=0?PITCH:"")+((children&16)!=0?AUX:"")+section(original(),"GENCLS")+"\n";
    }
    static Gewtgcu1Converter host(com.interpss.simu.SimuContext context) {
        return assertInstanceOf(Gewtgcu1Converter.class,((DStabGen)context.getDStabilityNet().getDStabBus("Bus1").getContributeGen("1")).getDynamicGenDevice());
    }
    static Gewtgcu1Converter canonicalHost(String choice) throws Exception {
        String prior=System.getProperty(DynModelSelector.PROPERTY);org.interpss.IpssCorePlugin.init();
        try{if(choice==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,choice);
            return host(new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false).loadDStab(ROOT.resolve("SMIB_v33_wt2g1.raw").toString(),ROOT.resolve("SMIB_v33_gewtgcu1_gewtecu1.dyr").toString()));
        }finally{if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    Fixture loadText(String choice,String text) throws Exception {
        String prior=System.getProperty(DynModelSelector.PROPERTY);org.interpss.IpssCorePlugin.init();
        try {if(choice==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,choice);
            var file=Files.createTempFile(temporary,"ge-converter-",".dyr");Files.writeString(file,text);
            var loader=new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false);
            var context=loader.loadDStab(ROOT.resolve("SMIB_v33_wt2g1.raw").toString(),file.toString());
            assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());return new Fixture(context,host(context));
        }finally{if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    Fixture load(String choice,int profile,int full,int children,boolean electrical) throws Exception {return loadText(choice,records(profile,full,children,electrical));}
    void parse(Fixture f,String choice,String text) throws Exception {
        String prior=System.getProperty(DynModelSelector.PROPERTY);
        try{if(choice==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,choice);
            var file=Files.createTempFile(temporary,"ge-reparse-",".dyr");Files.writeString(file,text);
            var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(f.context.getDStabilityNet())).setStrictImport(true);parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());
        }finally{if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    static void initialize(Fixture f,int runtime,boolean fault) throws Exception {
        var a=f.context.getDynSimuAlgorithm();a.getAclfAlgorithm().getDataCheckConfig().setAllowGenWithoutMachine(true);assertTrue(a.getAclfAlgorithm().loadflow());
        a.setSimuStepSec(STEP);a.setTotalSimuTimeSec(.1);a.setSimuOutputHandler(new StateMonitor());
        if(runtime==1)a.setSolver(new com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase(a));
        if(runtime==2)a.setSolver(new org.interpss.dstab.algo.StaggeredEulerSolver(a));
        if(fault)f.context.getDStabilityNet().addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",f.context.getDStabilityNet(),com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.05),null,.05,.025),"converter-port-fault");
        assertTrue(a.initialization());
    }
    static Object value(Object object,String name) throws Exception {var f=object.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(object);}
    static Map<String,Object> sample(Fixture f) throws Exception {
        var m=f.model;var result=new LinkedHashMap<String,Object>();
        result.put("ip",m.getActiveCurrentState());result.put("reactive",m.getReactiveState());result.put("filter",m.getFilteredVoltageState());
        result.put("P",m.getP());result.put("Q",m.getQ());result.put("deltaQ",m.getDeltaQ());result.put("source",m.getOutputObject());
        result.put("named",m.getNamedStates());result.put("recorder",Map.copyOf(m.getStates(null)));
        if(m.getElectricalSource()!=null){result.put("trip",m.getElectricalSource().isTripped());result.put("tripVersion",m.getElectricalSource().staggeredInputDiscontinuityVersion());}
        if(m.getWindSource()!=null){result.put("wind.time",m.getWindSource().getTime());result.put("wind.speed",m.getWindSource().getWindSpeed());}
        if(m.getAuxiliarySource()!=null){result.put("aux.q",m.getAuxiliarySource().getReactiveOutput());result.put("aux.p",m.getAuxiliarySource().getActiveOutput());result.put("aux.referenceQ",m.getAuxiliarySource().getReactiveReference());result.put("aux.referenceP",m.getAuxiliarySource().getActiveReference());}
        if(m.getAuxiliarySource()!=null&&m.getAuxiliarySource().getPlantSource()!=null){var plant=m.getAuxiliarySource().getPlantSource();result.put("plant.named",plant.getNamedStates());result.put("plant.snapshot",plant.getStateDerivativeSnapshot());result.put("plant.P",plant.getActiveOutput());result.put("plant.Q",plant.getReactiveOutput());}
        double[] x=new double[m.staggeredStateCount()];m.readStaggeredState(x,0);for(int i=0;i<x.length;i++)result.put("coordinate"+i,x[i]);
        if(m instanceof FamilyGewtgcu1Model selected){var family=selected.getFamily();int row=selected.getRow();result.put("ipCommand",family.inputValue(row,Gewtgcu1Equations.IP_COMMAND));result.put("reactiveCommand",family.inputValue(row,Gewtgcu1Equations.REACTIVE_COMMAND));boolean pending=family.stepPending(row);result.put("pending",pending);
            if(pending)for(int i=0;i<3;i++){result.put("start"+i,family.store().x0[i][row]);result.put("first"+i,family.store().f0[i][row]);}
        } else {result.put("ipCommand",value(m,"ipCommand"));result.put("reactiveCommand",value(m,"reactiveCommand"));Object old=value(m,"oldState");result.put("pending",old!=null);
            if(old!=null){Object first=value(m,"predictor");String[] names={"ip","reactive","filteredVoltage"};for(int i=0;i<3;i++){result.put("start"+i,value(old,names[i]));result.put("first"+i,value(first,names[i]));}}}
        for(var bus:f.context.getDStabilityNet().getBusList()){result.put(bus.getId()+".voltage",bus.getVoltage());result.put(bus.getId()+".frequency",bus.getFreq());}
        return result;
    }
    static void run(Fixture a,Fixture b,int runtime,boolean fault) throws Exception {
        assertInstanceOf(Gewtgcu1Model.class,a.model);assertInstanceOf(FamilyGewtgcu1Model.class,b.model);initialize(a,runtime,fault);initialize(b,runtime,fault);assertEquals(sample(a),sample(b));
        double initial=a.model.getP(),movement=0;
        for(int k=0;k<24;k++) {
            for(var f:List.of(a,b))if(f.model.getAuxiliarySource()!=null){if(k==8)f.model.getAuxiliarySource().setExternalSignals(.04,-.02);if(k==16)f.model.getAuxiliarySource().setReferences(.01,.02);}
            assertTrue(a.context.getDynSimuAlgorithm().solveDEqnStep(true),"native endpoint="+k);assertTrue(b.context.getDynSimuAlgorithm().solveDEqnStep(true),"selected endpoint="+k);assertEquals(sample(a),sample(b),"endpoint="+k);movement=Math.max(movement,Math.abs(a.model.getP()-initial));
        }
        if(fault)assertTrue(movement>1e-5);
    }

    @Test void exactWrapperPreservesAllTwentyTypedComponentsAndRawReceivingIsDeferred() throws Exception {
        var a=load(null,0,0,31,true);var b=load("GEWTGCU1",0,0,31,true);var m=assertInstanceOf(FamilyGewtgcu1Model.class,b.model);
        assertEquals(26,DynamicModelCatalog.find("GEWTGCU1").orElseThrow().parameterCount());assertEquals(a.model.getData(),b.model.getData());assertEquals(20,Gewtgcu1Data.class.getRecordComponents().length);
        assertTrue(m.getNamedStates().isEmpty());assertEquals(3,m.getFamily().layout().stateCount());assertEquals(13,m.getFamily().layout().discreteCount());
        assertInstanceOf(Gewtecu1Model.class,m.getElectricalSource());assertTrue(m.getElectricalSource().getNamedStates().isEmpty());
    }
    @Test void typedConverterAndLeafBuilderEntriesRemainNativeWhileSelectionIsEnabled() throws Exception {
        var f=load("GEWTGCU1",0,0,31,true);String prior=System.getProperty(DynModelSelector.PROPERTY);
        try{System.setProperty(DynModelSelector.PROPERTY,"ALL");var b=new DStabNetworkBuilder(f.context.getDStabilityNet());
            var n=b.addGewtgcu1("Bus1","1",f.model.getData());assertInstanceOf(Gewtgcu1Model.class,n);
            assertInstanceOf(Gewtecu1Model.class,b.addGewtecu1("Bus1","1",f.model.getElectricalSource().getData()));
            assertInstanceOf(Gewt2mu1Model.class,b.addGewt2mu1("Bus1","1",f.model.getShaftModel().getData()));assertInstanceOf(Gewtaru1Model.class,b.addGewtaru1("Bus1","1",f.model.getAerodynamicSource().getData()));
            assertInstanceOf(Gewtgdu1Model.class,b.addGewtgdu1("Bus1","1",f.model.getWindSource().getData()));assertInstanceOf(Gewtptu1Model.class,b.addGewtptu1("Bus1","1",f.model.getPitchControl().getData()));
            assertInstanceOf(Reaxbu1Model.class,b.addReax3bu1("Bus1","1",f.model.getAuxiliarySource().getData()));assertSame(n,host(f.context));
        }finally{if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    @Test void malformedWrapperCountsSelectorsRatesAndCurvesCannotReplaceOrCreateRows() throws Exception {
        var f=load("GEWTGCU1",0,0,0,false);var owner=(FamilyGewtgcu1Model)f.model;var base=tokens(converterRecord(0,0));var bad=new ArrayList<String>();
        for(int index=4;index<10;index++){var row=new ArrayList<>(base);row.set(index,"999");bad.add(String.join(" ",row)+" /\n");}
        var row=new ArrayList<>(base);row.removeLast();bad.add(String.join(" ",row)+" /\n");row=new ArrayList<>(base);row.add("99");bad.add(String.join(" ",row)+" /\n");
        for(var item:Map.of("turbineCount","0","fullConverterFlag","2","turbineRatedMw","0","equivalentReactance","0","voltageSensorTime","-1","lvplVoltage2",".5","compensationReactance","NaN").entrySet()){
            row=new ArrayList<>(base);row.set(field(item.getKey()),item.getValue());bad.add(String.join(" ",row)+" /\n");}
        int rows=owner.getFamily().size();for(String record:bad){assertThrows(Exception.class,()->parse(f,"GEWTGCU1",record));assertSame(owner,host(f.context));assertEquals(rows,owner.getFamily().size());}
    }
    @Test void missingTargetsAndWrongChildHostsCannotCreateAnOrphanConverterOrLeaf() throws Exception {
        var f=load(choice(63),0,0,31,true);var owner=(FamilyGewtgcu1Model)f.model;String prior=System.getProperty(DynModelSelector.PROPERTY);
        try{System.setProperty(DynModelSelector.PROPERTY,choice(63));var b=new DStabNetworkBuilder(f.context.getDStabilityNet());int rows=owner.getFamily().size();
            assertNull(b.addGewtgcu1Source("Bus999","1",f.model.getData()));assertNull(b.addGewtgcu1Source("Bus1","99",f.model.getData()));
            assertNull(b.addGewtecu1Source("Bus2","1",f.model.getElectricalSource().getData()));assertNull(b.addGewt2mu1Source("Bus2","1",f.model.getShaftModel().getData()));
            assertNull(b.addGewtaru1Source("Bus2","1",f.model.getAerodynamicSource().getData()));assertNull(b.addGewtgdu1Source("Bus2","1",f.model.getWindSource().getData()));assertNull(b.addGewtptu1Source("Bus2","1",f.model.getPitchControl().getData()));assertNull(b.addReax3bu1Source("Bus2","1",f.model.getAuxiliarySource().getData()));
            assertSame(owner,host(f.context));assertEquals(rows,owner.getFamily().size());
        }finally{if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    @Test void unrelatedAndNearNamesKeepNativeConverterWhileAllUsesCanonicalSelection() throws Exception {
        for(String key:List.of("GEWTGCU","GEWTGCU1U","GEWTECU1","GEWTGDU1","GEWT2MU1","GEWTARU1","GEWTPTU1"))assertInstanceOf(Gewtgcu1Model.class,load(key,0,0,31,true).model);
        var all=load("ALL",0,0,31,true);assertInstanceOf(FamilyGewtgcu1Model.class,all.model);assertInstanceOf(FamilyGewtecu1.class,all.model.getElectricalSource());assertInstanceOf(FamilyGewtgdu1.class,all.model.getWindSource());
        for(int runtime=0;runtime<3;runtime++)for(int full=0;full<2;full++)run(load(null,0,full,31,true),load("ALL",0,full,31,true),runtime,true);
    }
    @Test void networkIsolationAndConverterReimportDoNotCopyChildrenOrSharePhysicalHistory() throws Exception {
        var a=load("GEWTGCU1",0,0,31,true);var b=load("GEWTGCU1",0,0,31,true);var x=(FamilyGewtgcu1Model)a.model;var y=(FamilyGewtgcu1Model)b.model;
        assertNotSame(x.getFamily(),y.getFamily());parse(a,null,converterRecord(0,0));assertInstanceOf(Gewtgcu1Model.class,host(a.context));assertNull(host(a.context).getElectricalSource());
        parse(a,"GEWTGCU1",converterRecord(1,1));var z=assertInstanceOf(FamilyGewtgcu1Model.class,host(a.context));assertSame(x.getFamily(),z.getFamily());assertNotEquals(x.getRow(),z.getRow());assertNull(z.getElectricalSource());assertSame(y,host(b.context));
    }
    @Test void importedModeSensorRecoveryAndSignedCurveProfilesPreserveEveryTypedColumn() throws Exception {
        for(int full=0;full<2;full++)for(int profile=0;profile<6;profile++) {
            var a=load(null,profile,full,0,false);var b=load("GEWTGCU1",profile,full,0,false);var f=(FamilyGewtgcu1Model)b.model;var d=a.model.getData();assertEquals(d,f.getData());int index=0;
            for(var component:Gewtgcu1Data.class.getRecordComponents())assertEquals(((Number)component.getAccessor().invoke(d)).doubleValue(),f.getFamily().store().p[index++][f.getRow()],component.getName());
        }
    }
    @Test void threeRuntimeCompleteGraphsKeepFlatFaultAndBothConverterModes() throws Exception {
        for(int runtime=0;runtime<3;runtime++)for(boolean fault:new boolean[]{false,true})for(int full=0;full<2;full++)run(load(null,0,full,31,true),load("GEWTGCU1",0,full,31,true),runtime,fault);
    }
    @Test void zeroAndEpsSensorImportsKeepCompleteFlatFaultFeedbackGraphs() throws Exception {
        for(int runtime=0;runtime<3;runtime++)for(int profile:new int[]{1,2})for(int full=0;full<2;full++)run(load(null,profile,full,31,true),load("GEWTGCU1",profile,full,31,true),runtime,true);
    }
    @Test void allSixtyFourActuallyImportedLeafCombinationsKeepAllThreeRuntimeTraces() throws Exception {
        for(int runtime=0;runtime<3;runtime++)for(int mask=0;mask<64;mask++)run(load(null,0,mask&1,31,true),load(choice(mask),0,mask&1,31,true),runtime,true);
    }
    @Test void partialStacksKeepDormantCallbacksDimensionsAndNativePreparationRejections() throws Exception {
        for(int runtime:new int[]{0,2})for(int children:new int[]{31&~4,31&~6,31&~1,0})run(load(null,0,0,children,true),load(choice(63),0,0,children,true),runtime,true);
        var leftReceiving=load(null,0,0,31&~2,true);var rightReceiving=load(choice(63),0,0,31&~2,true);
        assertThrows(IllegalArgumentException.class,()->initialize(leftReceiving,0,false));assertThrows(IllegalArgumentException.class,()->initialize(rightReceiving,0,false));assertEquals(leftReceiving.model.getNamedStates(),rightReceiving.model.getNamedStates());assertEquals(leftReceiving.model.getP(),rightReceiving.model.getP());
        var left=load(null,0,0,31&~2,false);var right=load(choice(63),0,0,31&~2,false);
        assertThrows(IllegalStateException.class,()->initialize(left,2,false));assertThrows(IllegalStateException.class,()->initialize(right,2,false));assertEquals(left.model.getNamedStates(),right.model.getNamedStates());
    }
    @Test void justAboveEpsSensorKeepsDeclaredPrescribedInputConverterStages() throws Exception {
        for(int full=0;full<2;full++) {
            var a=load(null,3,full,0,false);var b=load("GEWTGCU1",3,full,0,false);initialize(a,0,false);initialize(b,0,false);
            for(int k=0;k<100;k++)for(int stage=0;stage<2;stage++) {
                for(var f:List.of(a,b)){f.model.getDStabBus().setVoltage(new Complex(stage==0?.95:.97,0));f.model.setCommands(stage==0?.8:-.3,stage==0?.4:-.2);}
                assertTrue(a.model.nextStep(1e-15,com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER,stage));assertTrue(b.model.nextStep(1e-15,com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER,stage));assertEquals(sample(a),sample(b));
            }
        }
    }
    @Test void repeatedSharedQueriesAndChildReplacementPreserveCoordinatesAndWindClock() throws Exception {
        var a=load(null,0,0,31,true);var b=load(choice(63),0,0,31,true);initialize(a,0,false);initialize(b,0,false);a.model.prepareStaggeredIntegration(STEP);b.model.prepareStaggeredIntegration(STEP);
        var before=sample(b);double[] left=new double[29],right=new double[29];
        for(int k=0;k<20;k++){a.model.evaluateStaggered(STEP,left,0);b.model.evaluateStaggered(STEP,right,0);assertArrayEquals(left,right);assertEquals(sample(a),sample(b));}
        assertEquals(before,sample(b));assertEquals(0,b.model.getWindSource().getTime());
        var old=b.model.getWindSource();Gewtgdu1Models.install(DynModelSelector.legacy(),b.context.getDStabilityNet(),b.model,old.getData());assertFalse(b.model.isStaggeredAttachmentIntact());
        assertThrows(IllegalStateException.class,()->b.model.evaluateStaggered(STEP,new double[29],0));b.model.setWindSource(old);assertEquals(before,sample(b));
    }
    @Test void plantBeforeAfterAndAuxiliaryAliasesRetainExplicitLinkOnTheSelectedConverter() throws Exception {
        for(boolean first:new boolean[]{false,true})for(String alias:List.of("REAX3BU1","REAX4BU1")) {
            String text=records(0,0,31,true).replace(AUX,JavaFirstReaxbu1PortIntegrationTest.AUX.replace("REAX3BU1",alias));
            String plant=JavaFirstReaxbu1PortIntegrationTest.PLANT;text=first?plant+text:text+plant;
            var a=loadText(null,text);var b=loadText("GEWTGCU1,REAXBU1,PLNTBU1",text);
            assertNotNull(a.model.getAuxiliarySource().getPlantSource());assertNotNull(b.model.getAuxiliarySource().getPlantSource());assertInstanceOf(FamilyPlntbu1.class,b.model.getAuxiliarySource().getPlantSource());
            assertEquals(alias,b.model.getAuxiliarySource().getModelName());run(a,b,2,false);
        }
    }
    @Test void receivingResetsPendingConverterHistoryAndRetainsObservedDeltaBeforeTheNextObservation() throws Exception {
        var a=load(null,0,0,31,true);var b=load(choice(63),0,0,31,true);initialize(a,0,false);initialize(b,0,false);
        var method=com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER;assertTrue(a.model.nextStep(.001,method,0));assertTrue(b.model.nextStep(.001,method,0));
        for(var f:List.of(a,b)){var v=f.model.getDStabBus().getVoltage();f.model.getDStabBus().setVoltage(new Complex(1.4,0));f.model.getOutputObject();f.model.getDStabBus().setVoltage(v);double correction=f.model.getDeltaQ();assertTrue(correction>0);assertTrue(f.model.initStates(f.model.getDStabBus()));assertEquals(correction,f.model.getDeltaQ());}
        assertEquals(sample(a),sample(b));assertFalse(a.model.nextStep(.001,method,1));assertFalse(b.model.nextStep(.001,method,1));assertEquals(sample(a),sample(b));
    }
}
