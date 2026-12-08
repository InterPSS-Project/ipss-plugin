package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import org.apache.commons.math3.complex.Complex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.dyr.DynamicModelCatalog;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.mach.model.*;
import com.interpss.dstab.wind.family.*;

/** Exact imported electrical ownership and actual native/family converter graphs; no new reference ceilings. */
class JavaFirstGewtecu1PortIntegrationTest {
    static final Path ROOT=Path.of("testData","adpter","psse","v33","SMIB");
    static final double STEP=1.0/240;
    @TempDir Path temporary;
    record Fixture(com.interpss.simu.SimuContext context,Gewtgcu1Model model) { }
    static String original() throws Exception { return Files.readString(ROOT.resolve("SMIB_v33_gewtgcu1_gewtecu1.dyr")); }
    static String section(String text,String name) {
        int found=text.indexOf("'"+name+"'"); assertTrue(found>=0); int start=text.lastIndexOf('\n',found)+1;
        return text.substring(start,text.indexOf('/',found)+1);
    }
    static List<String> tokens(String text) {
        return new ArrayList<>(Pattern.compile("'[^']*'|[^\\s/]+").matcher(text).results().map(m->m.group()).toList());
    }
    static int field(String name) {
        var fields=Gewtecu1Data.class.getRecordComponents();
        for(int i=0;i<fields.length;i++) if(fields[i].getName().equals(name)) return 10+i;
        throw new IllegalArgumentException(name);
    }
    static String electricalRecord(int flags,int profile,int remote) throws Exception {
        var row=tokens(section(original(),"GEWTECU1")); assertEquals(86,row.size());
        row.set(field("remoteBus"),""+remote); row.set(field("powerFactorFlag"),""+(flags&1));
        row.set(field("varFlag"),""+((flags>>1)&1)); row.set(field("activePowerControlFlag"),""+((flags>>2)&1));
        row.set(field("pqPriorityFlag"),""+((flags>>3)&1)); row.set(field("windFreeFlag"),""+((flags>>4)&1));
        for(var f:Gewtecu1Data.class.getRecordComponents()) {
            if(profile>=1&&profile<=3&&f.getName().endsWith("Time")) row.set(field(f.getName()),switch(profile) {
                case 1->"0"; case 2->"1e-10"; default->"1.0000000000000002e-10"; });
            if(profile==4&&f.getName().endsWith("Gain")) row.set(field(f.getName()),Double.toString(-Double.parseDouble(row.get(field(f.getName())))));
        }
        return String.join(" ",row)+" /\n";
    }
    static String records(int flags,int profile,int remote,int full) throws Exception {
        String original=original(); var converter=tokens(section(original,"GEWTGCU1")); converter.set(11,""+full);
        return original.replace(section(original,"GEWTGCU1"),String.join(" ",converter)+" /")
                .replace(section(original,"GEWTECU1"),electricalRecord(flags,profile,remote).stripTrailing());
    }
    Fixture load(String choice,int flags,int profile,int remote,int full) throws Exception {
        org.interpss.IpssCorePlugin.init(); String prior=System.getProperty(DynModelSelector.PROPERTY);
        try {
            if(choice==null) System.clearProperty(DynModelSelector.PROPERTY); else System.setProperty(DynModelSelector.PROPERTY,choice);
            var file=Files.createTempFile(temporary,"gewtecu1-",".dyr"); Files.writeString(file,records(flags,profile,remote,full));
            var context=new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false)
                    .loadDStab(ROOT.resolve("SMIB_v33_wt2g1.raw").toString(),file.toString());
            var host=assertInstanceOf(Gewtgcu1Model.class,((DStabGen)context.getDStabilityNet().getBus("Bus1").getContributeGen("1")).getDynamicGenDevice());
            return new Fixture(context,host);
        } finally { if(prior==null) System.clearProperty(DynModelSelector.PROPERTY); else System.setProperty(DynModelSelector.PROPERTY,prior); }
    }
    void parse(Fixture f,String text,boolean selected) throws Exception {
        String prior=System.getProperty(DynModelSelector.PROPERTY);
        try {
            if(selected) System.setProperty(DynModelSelector.PROPERTY,"GEWTECU1"); else System.clearProperty(DynModelSelector.PROPERTY);
            var file=Files.createTempFile(temporary,"ge-electrical-reparse-",".dyr"); Files.writeString(file,text);
            var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(f.context.getDStabilityNet())).setStrictImport(true);
            parser.parseDynFile(file.toString()); assertTrue(parser.getLastImportReport().isStrictlyComplete());
        } finally { if(prior==null) System.clearProperty(DynModelSelector.PROPERTY); else System.setProperty(DynModelSelector.PROPERTY,prior); }
    }
    static DynModelSelector select(String key) { return DynModelSelector.legacy().use(key,DynModelSelector.Implementation.FAMILY); }
    static void stack(Fixture f,int selected,int missing) {
        var m=f.model; var net=f.context.getDStabilityNet(); var builder=new DStabNetworkBuilder(net);
        if((missing&1)==0) {
            var d=new Gewt2mu1Data(4.61,.09,.68,1.37,.19);
            if((selected&1)!=0) assertInstanceOf(FamilyGewt2mu1.class,Gewt2mu1Models.install(select("GEWT2MU1"),net,m,d));
            else builder.addGewt2mu1("Bus1","1",d);
        }
        if((missing&2)==0) {
            var d=new Gewtaru1Data(19.1,2.2,26,-1.2,.047,1.16,52,97,1180);
            if((selected&2)!=0) assertInstanceOf(FamilyGewtaru1.class,Gewtaru1Models.install(select("GEWTARU1"),net,m,d));
            else builder.addGewtaru1("Bus1","1",d);
        }
        if((missing&4)==0) {
            var d=new Gewtgdu1Data(.02,.04,.1,.01,.09,.05);
            if((selected&4)!=0) assertInstanceOf(FamilyGewtgdu1.class,Gewtgdu1Models.install(select("GEWTGDU1"),net,m,d));
            else builder.addGewtgdu1("Bus1","1",d);
        }
        if((missing&8)==0) {
            var d=new Gewtptu1Data(.21,11.7,3.2,1.9,1.4,-1.2,25,-4.8,4.2,.73);
            if((selected&8)!=0) assertInstanceOf(FamilyGewtptu1.class,Gewtptu1Models.install(select("GEWTPTU1"),net,m,d));
            else builder.addGewtptu1("Bus1","1",d);
        }
        if((missing&16)==0) {
            var d=new Reaxbu1Data(0,.03,1.2,.8,.2,-.2,.15,-.15);
            if((selected&16)!=0) assertInstanceOf(FamilyReaxbu1.class,Reaxbu1Models.install(select("REAXBU1"),net,m,"REAX3BU1",d));
            else builder.addReax3bu1("Bus1","1",d);
        }
    }
    static void initialize(Fixture f,int runtime,boolean fault) throws Exception {
        var a=f.context.getDynSimuAlgorithm(); a.getAclfAlgorithm().getDataCheckConfig().setAllowGenWithoutMachine(true);
        assertTrue(a.getAclfAlgorithm().loadflow()); a.setSimuStepSec(STEP); a.setTotalSimuTimeSec(.1); a.setSimuOutputHandler(new StateMonitor());
        if(runtime==1) a.setSolver(new com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase(a));
        if(runtime==2) a.setSolver(new org.interpss.dstab.algo.StaggeredEulerSolver(a));
        if(fault) f.context.getDStabilityNet().addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",f.context.getDStabilityNet(),
                com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.05),null,.05,.025),"electrical-port-fault");
        assertTrue(a.initialization());
    }
    static Map<String,Object> sample(Fixture f) {
        var m=f.model; var values=new LinkedHashMap<String,Object>();
        values.put("ip",m.getActiveCurrentState()); values.put("reactive",m.getReactiveState()); values.put("voltageFilter",m.getFilteredVoltageState());
        values.put("P",m.getP()); values.put("Q",m.getQ()); values.put("deltaQ",m.getDeltaQ()); values.put("output",m.getOutputObject());
        values.put("named",m.getNamedStates()); values.put("recorder",Map.copyOf(m.getStates(null)));
        values.put("electrical",m.getElectricalSource().getNamedStates()); values.put("tripped",m.getElectricalSource().isTripped());
        values.put("tripVersion",m.getElectricalSource().staggeredInputDiscontinuityVersion());
        double[] x=new double[m.staggeredStateCount()]; m.readStaggeredState(x,0);
        for(int i=0;i<x.length;i++) values.put("coordinate"+i,x[i]);
        if(m.getWindSource()!=null) { values.put("wind.time",m.getWindSource().getTime()); values.put("wind.speed",m.getWindSource().getWindSpeed()); }
        if(m.getShaftModel()!=null) values.put("shaft",m.getShaftModel().getNamedStates());
        if(m.getAerodynamicSource()!=null) values.put("aero",m.getAerodynamicSource().getNamedStates());
        if(m.getPitchControl()!=null) values.put("pitch",m.getPitchControl().getNamedStates());
        if(m.getAuxiliarySource()!=null) { values.put("aux.named",m.getAuxiliarySource().getNamedStates()); values.put("aux.q",m.getAuxiliarySource().getReactiveOutput()); values.put("aux.p",m.getAuxiliarySource().getActiveOutput()); }
        for(var bus:f.context.getDStabilityNet().getBusList()) { values.put(bus.getId()+".voltage",bus.getVoltage()); values.put(bus.getId()+".frequency",bus.getFreq()); }
        return values;
    }
    static void run(Fixture a,Fixture b,int runtime,boolean fault) throws Exception {
        assertInstanceOf(Gewtecu1Model.class,a.model.getElectricalSource()); assertInstanceOf(FamilyGewtecu1.class,b.model.getElectricalSource());
        initialize(a,runtime,fault); initialize(b,runtime,fault); assertEquals(sample(a),sample(b)); double initial=a.model.getP(),movement=0;
        for(int k=0;k<24;k++) {
            for(var f:List.of(a,b)) if(f.model.getAuxiliarySource()!=null) {
                if(k==8) f.model.getAuxiliarySource().setExternalSignals(.04,-.02);
                if(k==16) f.model.getAuxiliarySource().setReferences(.01,.02);
            }
            assertTrue(a.context.getDynSimuAlgorithm().solveDEqnStep(true),"native endpoint "+k);
            assertTrue(b.context.getDynSimuAlgorithm().solveDEqnStep(true),"selected endpoint "+k);
            assertEquals(sample(a),sample(b),"electrical endpoint "+k); movement=Math.max(movement,Math.abs(a.model.getP()-initial));
        }
        if(fault) assertTrue(movement>1e-5);
        if(a.model.getWindSource()!=null) {
            double expected=runtime!=2&&a.model.getShaftModel()==null?0:.1;
            assertEquals(expected,a.model.getWindSource().getTime(),1e-12);
            assertEquals(a.model.getWindSource().getTime(),b.model.getWindSource().getTime());
        }
    }
    @Test void exactWrapperSelectsCanonicalOwnerAndPreservesAllTypedData() throws Exception {
        var a=load(null,2,0,0,0); var b=load("GEWTECU1",2,0,0,0);
        var n=assertInstanceOf(Gewtecu1Model.class,a.model.getElectricalSource()); var f=assertInstanceOf(FamilyGewtecu1.class,b.model.getElectricalSource());
        assertEquals(82,DynamicModelCatalog.find("GEWTECU1").orElseThrow().parameterCount()); assertEquals(n.getData(),f.getData());
        assertEquals(76,Gewtecu1Data.class.getRecordComponents().length); assertEquals(18,f.getFamily().layout().stateCount());
        assertTrue(f.getNamedStates().isEmpty()); assertThrows(UnsupportedOperationException.class,b.model::getElectricalController);
    }
    @Test void typedBuilderRemainsNativeEvenWhileImporterSelectionIsEnabled() throws Exception {
        var f=load("GEWTECU1",2,0,0,0); var d=f.model.getElectricalSource().getData(); String prior=System.getProperty(DynModelSelector.PROPERTY);
        try { System.setProperty(DynModelSelector.PROPERTY,"GEWTECU1");
            var n=new DStabNetworkBuilder(f.context.getDStabilityNet()).addGewtecu1("Bus1","1",d);
            assertInstanceOf(Gewtecu1Model.class,n); assertSame(n,f.model.getElectricalController());
        } finally { if(prior==null) System.clearProperty(DynModelSelector.PROPERTY); else System.setProperty(DynModelSelector.PROPERTY,prior); }
    }
    @Test void malformedWrapperCardinalityFlagsTimesAndLimitsCannotReplaceOrAddRows() throws Exception {
        var f=load("GEWTECU1",2,0,0,0); var owner=(FamilyGewtecu1)f.model.getElectricalSource(); var base=tokens(electricalRecord(2,0,0));
        var bad=new ArrayList<String>();
        for(int i=4;i<10;i++) { var row=new ArrayList<>(base); row.set(i,"999"); bad.add(String.join(" ",row)+" /\n"); }
        var row=new ArrayList<>(base); row.remove(row.size()-1); bad.add(String.join(" ",row)+" /\n");
        row=new ArrayList<>(base); row.add("99"); bad.add(String.join(" ",row)+" /\n");
        for(var entry:Map.of("varFlag","2","voltageFilterTime","-1","voltageIntegralGain","NaN","converterCurrentLimit","0","voltageMinimum","2").entrySet()) {
            row=new ArrayList<>(base); row.set(field(entry.getKey()),entry.getValue()); bad.add(String.join(" ",row)+" /\n");
        }
        int count=owner.getFamily().size();
        for(String record:bad) { assertThrows(Exception.class,()->parse(f,record,true)); assertSame(owner,f.model.getElectricalSource()); assertEquals(count,owner.getFamily().size()); }
    }
    @Test void missingGeneratorAndWrongHostCannotCreateOrReplaceARow() throws Exception {
        var f=load("GEWTECU1",2,0,0,0); var owner=(FamilyGewtecu1)f.model.getElectricalSource(); int count=owner.getFamily().size();
        String prior=System.getProperty(DynModelSelector.PROPERTY);
        try { System.setProperty(DynModelSelector.PROPERTY,"GEWTECU1"); var builder=new DStabNetworkBuilder(f.context.getDStabilityNet());
            assertNull(builder.addGewtecu1Source("Bus999","1",owner.getData())); assertNull(builder.addGewtecu1Source("Bus1","99",owner.getData()));
            assertNull(builder.addGewtecu1Source("Bus2","1",owner.getData())); assertSame(owner,f.model.getElectricalSource()); assertEquals(count,owner.getFamily().size());
        } finally { if(prior==null) System.clearProperty(DynModelSelector.PROPERTY); else System.setProperty(DynModelSelector.PROPERTY,prior); }
    }
    @Test void unrelatedAndNearNameSelectionsKeepNativeImportWhileAllUsesCanonicalSelection() throws Exception {
        for(String key:List.of("GEWTGDU1","GEWT2MU1","GEWTARU1","GEWTPTU1","GEWTECU1U","GEWTECU"))
            assertInstanceOf(Gewtecu1Model.class,load(key,2,0,0,0).model.getElectricalSource());
        assertInstanceOf(Gewtecu1Model.class,JavaFirstGewtgcu1PortIntegrationTest.canonicalHost("GEWTGCU1").getElectricalSource());
        assertInstanceOf(FamilyGewtecu1.class,JavaFirstGewtgcu1PortIntegrationTest.canonicalHost("ALL").getElectricalSource());
    }
    @Test void selectedNetworksAndNativeOrSelectedReimportsRetainExplicitOwnerIsolation() throws Exception {
        var a=load("GEWTECU1",2,0,0,0); var b=load("GEWTECU1",2,0,0,0);
        var x=(FamilyGewtecu1)a.model.getElectricalSource(); var y=(FamilyGewtecu1)b.model.getElectricalSource(); assertNotSame(x.getFamily(),y.getFamily());
        parse(a,electricalRecord(2,0,0),false); assertInstanceOf(Gewtecu1Model.class,a.model.getElectricalSource());
        parse(a,electricalRecord(3,0,0),true); var replacement=(FamilyGewtecu1)a.model.getElectricalSource();
        assertSame(x.getFamily(),replacement.getFamily()); assertNotEquals(x.getRow(),replacement.getRow()); assertSame(y,b.model.getElectricalSource()); assertTrue(y.getNamedStates().isEmpty());
    }
    @Test void importedIconTimeAndSignedGainProfilesKeepAllSeventySixDataComponents() throws Exception {
        for(int flags:new int[]{0,1,2,4,8,16,31}) for(int profile=0;profile<5;profile++) {
            var a=load(null,flags,profile,0,0); var b=load("GEWTECU1",flags,profile,0,0);
            var f=(FamilyGewtecu1)b.model.getElectricalSource(); var d=a.model.getElectricalSource().getData(); assertEquals(d,f.getData());
            int index=0; for(var component:Gewtecu1Data.class.getRecordComponents()) {
                double value=component.getType()==String.class?(d.qDroopEnabled()?1:0):((Number)component.getAccessor().invoke(d)).doubleValue();
                assertEquals(value,f.getFamily().store().p[index++][f.getRow()],component.getName());
            }
        }
    }
    @Test void actualOrdinaryAndSharedGraphsKeepFlatFaultAndBothReactiveModes() throws Exception {
        for(int runtime=0;runtime<3;runtime++) for(boolean fault:new boolean[]{false,true}) for(int full=0;full<2;full++)
            run(load(null,2,0,0,full),load("GEWTECU1",2,0,0,full),runtime,fault);
    }
    @Test void zeroEpsSignedGainAndRemoteFallbackImportsKeepCompleteEventGraphs() throws Exception {
        for(int runtime=0;runtime<3;runtime++) for(int profile:new int[]{1,2,4})
            run(load(null,3,profile,0,0),load("GEWTECU1",3,profile,0,0),runtime,true);
        for(int runtime=0;runtime<3;runtime++) for(int remote:new int[]{2,999})
            run(load(null,3,0,remote,0),load("GEWTECU1",3,0,remote,0),runtime,true);
    }
    @Test void everyActualSelectedLeafCombinationKeepsTheImportedElectricalFeedbackGraph() throws Exception {
        for(int runtime=0;runtime<3;runtime++) for(int mask=0;mask<32;mask++) {
            var a=load(null,2,0,0,0); var b=load("GEWTECU1",2,0,0,0); stack(a,0,0); stack(b,mask,0); run(a,b,runtime,true);
        }
    }
    @Test void partialStacksRetainTheNativeDormantCallbacksAndDimensions() throws Exception {
        for(int runtime:new int[]{0,2}) for(int missing:new int[]{4,2|4,1,1|2|4|8|16}) {
            var a=load(null,2,0,0,0); var b=load("GEWTECU1",2,0,0,0); stack(a,0,missing); stack(b,31,missing); run(a,b,runtime,true);
        }
    }
    @Test void justAboveEpsImportedLagsRetainTheDeclaredPrescribedInputStageArithmetic() throws Exception {
        for(int flags:new int[]{0,3,12,31}) {
            var a=load(null,flags,3,0,0); var b=load("GEWTECU1",flags,3,0,0); initialize(a,0,false); initialize(b,0,false);
            for(int k=0;k<100;k++) for(int stage=0;stage<2;stage++) {
                var v=new Complex(stage==0?.95:.97,0); a.model.getDStabBus().setVoltage(v); b.model.getDStabBus().setVoltage(v);
                assertTrue(a.model.getElectricalSource().step(1e-15,stage)); assertTrue(b.model.getElectricalSource().step(1e-15,stage));
                assertEquals(sample(a),sample(b));
            }
        }
    }
    @Test void sharedPreparationAndRepeatedQueriesRetainCoordinatesAndWindClock() throws Exception {
        var a=load(null,2,0,0,0); var b=load("GEWTECU1",2,0,0,0); stack(a,0,0); stack(b,31,0);
        initialize(a,0,false); initialize(b,0,false); a.model.prepareStaggeredIntegration(STEP); b.model.prepareStaggeredIntegration(STEP);
        double[] left=new double[a.model.staggeredStateCount()],right=left.clone(); var before=sample(b);
        for(int k=0;k<20;k++) { a.model.evaluateStaggered(STEP,left,0); b.model.evaluateStaggered(STEP,right,0); assertArrayEquals(left,right); assertEquals(sample(a),sample(b)); }
        assertEquals(before,sample(b)); assertEquals(0,b.model.getWindSource().getTime());
    }
    @Test void selectedElectricalReplacementBreaksPreparedIdentityBeforeAnyAdvance() throws Exception {
        var f=load("GEWTECU1",2,0,0,0); stack(f,31,0); initialize(f,2,false);
        var old=f.model.getElectricalSource(); var before=sample(f);
        Gewtecu1Models.install(select("GEWTECU1"),f.context.getDStabilityNet(),f.model,old.getData()); assertFalse(f.model.isStaggeredAttachmentIntact());
        assertThrows(IllegalStateException.class,()->f.model.evaluateStaggered(STEP,new double[f.model.staggeredStateCount()],0));
        f.model.setElectricalSource(old); assertEquals(before,sample(f));
    }
    @Test void receivingDiscardsPendingImportedElectricalHistoryAndPreservesAllOtherOwners() throws Exception {
        var a=load(null,2,0,0,0); var b=load("GEWTECU1",2,0,0,0); stack(a,0,0); stack(b,31,0); initialize(a,0,false); initialize(b,0,false);
        var method=com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER;
        assertTrue(a.model.nextStep(.001,method,0)); assertTrue(b.model.nextStep(.001,method,0));
        assertTrue(a.model.initStates(a.model.getDStabBus())); assertTrue(b.model.initStates(b.model.getDStabBus())); assertEquals(sample(a),sample(b));
        assertFalse(a.model.nextStep(.001,method,1)); assertFalse(b.model.nextStep(.001,method,1));
        assertFalse(a.model.getElectricalSource().step(.001,1)); assertFalse(b.model.getElectricalSource().step(.001,1)); assertEquals(sample(a),sample(b));
    }
}
