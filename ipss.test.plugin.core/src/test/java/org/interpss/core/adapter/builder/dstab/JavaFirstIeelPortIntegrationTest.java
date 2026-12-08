package org.interpss.core.adapter.builder.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.CorePluginTestSetup;
import org.interpss.fadapter.builder.*;
import org.interpss.fadapter.psse.*;
import org.interpss.fadapter.psse.dyr.*;
import com.interpss.dstab.controller.equation.*;
import com.interpss.dstab.dynLoad.*;
import com.interpss.dstab.dynLoad.family.FamilyIeelLoad;
import com.interpss.dstab.dynLoad.impl.IeelLoadModel;

/** Imported physical-port, scope, assignment and retained-runtime checks; model equations stay in Core. */
class JavaFirstIeelPortIntegrationTest extends CorePluginTestSetup {
    static final Path DATA=Path.of("testData/adpter/psse");
    static final String PARAMETERS=".23 .31 .46 .37 .22 .41 1.37 -.63 .8 1.7 2.4 .6 1.4 2.2";
    @TempDir Path temp;
    interface Work<T>{T run() throws Exception;}
    static <T>T choice(String value,Work<T> work) throws Exception {
        String old=System.getProperty(DynModelSelector.PROPERTY);
        try{if(value==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,value);return work.run();}
        finally{if(old==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,old);}
    }
    Path file(String text) throws Exception {var p=Files.createTempFile(temp,"ieel-",".dyr");Files.writeString(p,text);return p;}
    static DStabNetworkBuilder topology() throws Exception {
        var b=DStabBuilderTestFixture.createBuilder();var t=new AclfNetworkBuilder(b.getDStabNetwork());t.addArea("7","selected",null);t.addArea("8","other",null);
        b.getDStabNetwork().getDStabBus("Bus1").setArea(b.getDStabNetwork().getArea("7"));
        t.addContributeLoad("Bus1","A",true,new Complex(.4,.1),null,null,null,false);t.addContributeLoad("Bus1","B",true,new Complex(.2,.05),null,null,null,false);t.addContributeLoad("Bus1","C",false,new Complex(.1,.02),null,null,null,false);
        t.addBus("Bus2","outside",2L,115000.,1.,0.,"8",null,null);t.addContributeLoad("Bus2","D",true,new Complex(.3,.08),null,null,null,false);return b;
    }
    DynamicModelImportReport parse(DStabNetworkBuilder builder,String selected,String text) throws Exception {
        return choice(selected,()->{var parser=new PSSEDStabDirectParser(builder);parser.parseDynFile(file(text).toString());return parser.getLastImportReport();});
    }
    static IeelLoadCharacteristic load(com.interpss.dstab.BaseDStabBus<?,?> bus,String id){return bus.getDynLoadModelList().stream().filter(m->m.getId().equals(id)).map(m->assertInstanceOf(IeelLoadCharacteristic.class,m)).findFirst().orElseThrow();}
    static String area(){return "7 'IEELAR' '*' "+PARAMETERS+" /\n";}
    static String local(String id){return "1 'IEELBL' '"+id+"' "+PARAMETERS+" /\n";}

    @Test void canonicalAliasAndUnrelatedSelectorsKeepExpectedImportedRealizations() throws Exception {
        for(String selected:Arrays.asList(null,"SEXS","IEEL","IEELBL","IEELAR","ALL")){
            var b=topology();assertTrue(parse(b,selected,area()+local("A")).isStrictlyComplete());var bus=b.getDStabNetwork().getDStabBus("Bus1");
            assertEquals(Set.of("A","B"),new HashSet<>(bus.getDynLoadModelList().stream().map(m->m.getId()).toList()));
            assertEquals(Set.of("IEEL","IEELBL","ALL").contains(selected==null?"":selected),load(bus,"A") instanceof FamilyIeelLoad);
            assertEquals(Set.of("IEEL","IEELAR","ALL").contains(selected==null?"":selected),load(bus,"B") instanceof FamilyIeelLoad);
        }
    }
    @Test void specificScopeWinsInBothRecordOrdersWithoutAttachingInactiveOrOtherAreaLoads() throws Exception {
        for(String records:List.of(area()+local("A"),local("A")+area())){
            var b=topology();var report=parse(b,"IEEL",records);assertTrue(report.isStrictlyComplete());assertEquals(2,report.count(DynamicModelImportStatus.ATTACHED));
            var bus=b.getDStabNetwork().getDStabBus("Bus1");assertEquals(2,bus.getDynLoadModelList().size());assertEquals("IEELBL",load(bus,"A").getSourceModelName());assertEquals("IEELAR",load(bus,"B").getSourceModelName());assertTrue(b.getDStabNetwork().getDStabBus("Bus2").getDynLoadModelList().isEmpty());
            assertSame(((FamilyIeelLoad)load(bus,"A")).getFamily(),((FamilyIeelLoad)load(bus,"B")).getFamily());
        }
    }
    @Test void repeatedSelectedAreaIsAnOverlapRejectionRatherThanAShadowedSpecificDefault() throws Exception {
        var b=topology();assertTrue(parse(b,"IEEL",area()).isStrictlyComplete());var m=(FamilyIeelLoad)load(b.getDStabNetwork().getDStabBus("Bus1"),"A");int count=m.getFamily().size();
        var report=parse(b,"IEEL",area());assertEquals(1,report.count(DynamicModelImportStatus.ERROR));assertTrue(report.failures().getFirst().message().contains("Duplicate overlapping"));assertEquals(count,m.getFamily().size());
    }
    @Test void wildcardExplicitConflictRejectsBeforeAddingAnyLaterTargets() throws Exception {
        var b=topology();assertTrue(parse(b,"IEEL",local("A")).isStrictlyComplete());var bus=b.getDStabNetwork().getDStabBus("Bus1");var m=(FamilyIeelLoad)load(bus,"A");int count=m.getFamily().size();
        var report=parse(b,"IEEL",local("*"));assertEquals(1,report.count(DynamicModelImportStatus.ERROR));assertEquals(1,bus.getDynLoadModelList().size());assertEquals(count,m.getFamily().size());
    }
    @Test void strictFourteenFieldSchemaAndFiniteDataRejectionsDoNotAddRows() throws Exception {
        String[] fields=PARAMETERS.split(" ");String shortRecord=String.join(" ",Arrays.copyOf(fields,13));
        for(String selected:List.of("IEEL","ALL"))for(String parameters:List.of(shortRecord,PARAMETERS+" 9",PARAMETERS.replace("1.37","NaN"),PARAMETERS.replace("1.37","Infinity"),PARAMETERS.replace("1.37","bad"))){
            var b=topology();String record="1 'IEELBL' 'A' "+parameters+" /\n";var nativeReport=parse(topology(),null,record);var report=parse(b,selected,record);assertEquals(nativeReport.countsByStatus(),report.countsByStatus());assertEquals(1,report.failures().size());assertFalse(report.isStrictlyComplete());assertTrue(b.getDStabNetwork().getDStabBus("Bus1").getDynLoadModelList().isEmpty());assertTrue(FamilyRegistry.of(b.getDStabNetwork()).families().isEmpty());
        }
    }
    @Test void assignmentReportKeepsSourceAliasesAndInactiveStaticOwnership() throws Exception {
        var b=topology();assertTrue(parse(b,"IEEL",area()+local("A")).isStrictlyComplete());
        var sources=List.of(new com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase.SourceLoadIdentity("Bus1","A",true),new com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase.SourceLoadIdentity("Bus1","B",true),new com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase.SourceLoadIdentity("Bus1","C",false));
        var rows=org.interpss.dstab.algo.ImportedLoadModelSupport.assignmentReport(b.getDStabNetwork(),sources);assertEquals("IEELBL",rows.get(0).candidateModel());assertEquals("IEELBL",rows.get(0).appliedModel());assertEquals("IEELAR",rows.get(1).appliedModel());assertEquals("DYNAMIC",rows.get(1).status());assertEquals("INACTIVE",rows.get(2).status());
    }
    @Test void selectedSpecificCharacteristicRetainsCompositeAndAreaPriorityInEveryPosition() throws Exception {
        var root=DATA.resolve("v33/HspModels");var split=Files.readString(root.resolve("cmldznu2.dyr")).split("/",3);String machines=split[0]+"/"+split[1]+"/\n",zone=split[2],specific="2 'IEELBL' '1' "+PARAMETERS+" /\n",area="1 'IEELAR' '*' "+PARAMETERS+" /\n";
        for(String records:List.of(specific+zone+area,area+zone+specific,zone+specific+area)){
            var c=choice("IEEL",()->{var reader=new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false);var result=reader.loadDStab(root.resolve("load-network.raw").toString(),file(machines+records).toString());assertTrue(reader.getLastDynamicImportReport().isStrictlyComplete());return result;});
            var bus=c.getDStabilityNet().getDStabBus("Bus2");assertNull(bus.getInfoOnlyDynModel());assertEquals(1,bus.getDynLoadModelList().size());assertInstanceOf(FamilyIeelLoad.class,load(bus,"1"));assertTrue(c.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());c.getDynSimuAlgorithm().setSimuOutputHandler(new com.interpss.dstab.cache.StateMonitor());assertTrue(c.getDynSimuAlgorithm().initialization());
            var report=((PsseDStabSolver)c.getDynSimuAlgorithm().getSolver()).getLoadModelAssignmentReport();assertEquals("IEELBL",report.getFirst().appliedModel());
        }
    }
    record Fixture(com.interpss.simu.SimuContext context,DynamicModelImportReport report) { }
    Fixture network(String selected,boolean specific) throws Exception {
        String records=Files.readString(DATA.resolve("v36/ieee9_ieelar.dyr")).lines().filter(line->!line.contains("PLBVF1")).collect(java.util.stream.Collectors.joining("\n"))+"\n";
        if(specific)records+="5 'IEELBL' '1' "+PARAMETERS+" /\n";String text=records;
        return choice(selected,()->{var reader=new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false);var c=reader.loadDStab(DATA.resolve("v33/ieee9_v33.raw").toString(),file(text).toString());assertTrue(reader.getLastDynamicImportReport().isStrictlyComplete());return new Fixture(c,reader.getLastDynamicImportReport());});
    }
    static void initialize(Fixture f,int runtime,boolean fault) throws Exception {
        var a=f.context.getDynSimuAlgorithm();assertTrue(a.getAclfAlgorithm().loadflow());a.setSimuStepSec(.001);a.setTotalSimuTimeSec(.1);a.setSimuOutputHandler(new com.interpss.dstab.cache.StateMonitor());
        if(runtime==0)a.setSolver(new com.interpss.dstab.algo.defaultImpl.DStabSolverImpl(a));
        if(runtime==2)a.setSolver(new org.interpss.dstab.algo.StaggeredEulerSolver(a));
        if(fault)f.context.getDStabilityNet().addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus7",f.context.getDStabilityNet(),com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.01),null,.03,.02),"ieel-port-fault");
        assertTrue(a.initialization());
    }
    static void same(Fixture a,Fixture b){
        assertEquals(a.context.getDynSimuAlgorithm().getSimuTime(),b.context.getDynSimuAlgorithm().getSimuTime());
        for(var bus:a.context.getDStabilityNet().getBusList()){
            var other=b.context.getDStabilityNet().getDStabBus(bus.getId());assertEquals(bus.getVoltage(),other.getVoltage(),bus.getId());assertEquals(bus.getFreq(),other.getFreq());
            if(bus.getDynLoadModelList()!=null){assertEquals(bus.getDynLoadModelList().size(),other.getDynLoadModelList().size());for(var raw:bus.getDynLoadModelList()){
                var n=assertInstanceOf(IeelLoadCharacteristic.class,raw);var f=load(other,n.getId());assertEquals(n.getSourceModelName(),f.getSourceModelName());assertEquals(n.getData(),f.getData());assertEquals(n.getInitialVoltage(),f.getInitialVoltage());assertEquals(n.getActivePowerAtOnePu(),f.getActivePowerAtOnePu());assertEquals(n.getReactivePowerAtOnePu(),f.getReactivePowerAtOnePu());assertEquals(n.getLoadPQ(),f.getLoadPQ());assertEquals(n.getEquivY(),f.getEquivY());assertEquals(n.getAccumulatedLoadChangeFactor(),f.getAccumulatedLoadChangeFactor());assertEquals(n.getStates(null),f.getStates(null));assertEquals(n.getNortonCurInj(),f.getNortonCurInj());
            }}
            for(var gen:bus.getContributeGenList())if(gen.getDynamicGenDevice() instanceof com.interpss.dstab.mach.Machine m){var n=(com.interpss.dstab.mach.Machine)((com.interpss.dstab.DStabGen)other.getContributeGen(gen.getId())).getDynamicGenDevice();assertEquals(m.getAngle(),n.getAngle());assertEquals(m.getSpeed(),n.getSpeed());assertEquals(m.getPe(),n.getPe());assertEquals(m.getPm(),n.getPm());assertEquals(m.getIgen(),n.getIgen());}
        }
    }
    void pair(String selected,boolean specific,int runtime,boolean fault) throws Exception {
        var a=network(null,specific);var b=network(selected,specific);assertEquals(a.report.countsByStatus(),b.report.countsByStatus());assertEquals(a.report.sourceCountsByModel(),b.report.sourceCountsByModel());initialize(a,runtime,fault);initialize(b,runtime,fault);same(a,b);
        double start=a.context.getDStabilityNet().getDStabBus("Bus7").getVoltageMag(),movement=0;
        for(int k=0;k<100;k++){
            if(k==20||k==60)for(String id:List.of("Bus5","Bus6","Bus8"))assertEquals(load(a.context.getDStabilityNet().getDStabBus(id),"1").changeLoad(k==20?-.1:.05),load(b.context.getDStabilityNet().getDStabBus(id),"1").changeLoad(k==20?-.1:.05));
            assertTrue(a.context.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.context.getDynSimuAlgorithm().solveDEqnStep(true));same(a,b);movement=Math.max(movement,Math.abs(a.context.getDStabilityNet().getDStabBus("Bus7").getVoltageMag()-start));
        }
        if(fault)assertTrue(movement>1e-5);
    }
    @Test void canonicalAreaAndSpecificImportsRetainAllRuntimeFlatFaultAndChangeTraces() throws Exception {for(int runtime=0;runtime<3;runtime++)for(boolean fault:new boolean[]{false,true})for(boolean specific:new boolean[]{false,true})pair("IEEL",specific,runtime,fault);}
    @Test void selectiveAliasImportsRetainMixedNativeFamilyLoadTraces() throws Exception {for(String selected:List.of("IEELBL","IEELAR"))for(int runtime=0;runtime<3;runtime++)pair(selected,true,runtime,true);}
    @Test void allSelectionRetainsTheCompleteImportedNetworkTrace() throws Exception {for(int runtime=0;runtime<3;runtime++)for(boolean fault:new boolean[]{false,true})pair("ALL",true,runtime,fault);}
    @Test void selectedPowerPlaybackPreservesExistingEmbeddedReferenceBounds() throws Exception {
        var a=network(null,false);var b=network("IEEL",false);assertTrue(a.context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());assertTrue(b.context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());
        var lines=org.interpss.core.dstab.reference.EmbeddedNativeTrajectoryValues.lines(Path.of("testData/reference/psse/ieee9-ieelar/psse.csv"));assertTrue(lines.size()>1);var headings=List.of(lines.getFirst().split(","));
        var first=lines.get(1).split(",");for(var f:List.of(a,b)){var bus=f.context.getDStabilityNet().getDStabBus("Bus5");bus.setVoltage(new Complex(Double.parseDouble(first[headings.indexOf("V5")]),0));bus.setFreq(1+Double.parseDouble(first[headings.indexOf("FDEV5")]));assertTrue(load(bus,"1").initStates());}
        for(String line:lines.subList(1,lines.size())){var row=line.split(",");Complex nativePower=null;for(var f:List.of(a,b)){var bus=f.context.getDStabilityNet().getDStabBus("Bus5");bus.setVoltage(new Complex(Double.parseDouble(row[headings.indexOf("V5")]),0));bus.setFreq(1+Double.parseDouble(row[headings.indexOf("FDEV5")]));var power=load(bus,"1").effectivePower();assertEquals(Double.parseDouble(row[headings.indexOf("IEEL_P")]),power.getReal(),2e-6);assertEquals(Double.parseDouble(row[headings.indexOf("IEEL_Q")]),power.getImaginary(),7e-7);if(nativePower!=null)assertEquals(nativePower,power);nativePower=power;}}
    }
    @Test void loadRecordAreaStillOverridesBusAreaForSelectedImports() throws Exception {
        String raw=Files.readString(DATA.resolve("v33/ieee9_v33.raw"));String prefix="5,'1 ',1,   1,   1,";assertTrue(raw.contains(prefix));var path=Files.createTempFile(temp,"ieel-area-",".raw");Files.writeString(path,raw.replace(prefix,"5,'1 ',1,   7,   9,"));
        var c=choice("IEELAR",()->new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false).loadDStab(path.toString(),file(area()).toString()));
        assertEquals(1,c.getDStabilityNet().getDStabBus("Bus5").getArea().getNumber());assertInstanceOf(FamilyIeelLoad.class,load(c.getDStabilityNet().getDStabBus("Bus5"),"1"));assertTrue(c.getDStabilityNet().getDStabBus("Bus6").getDynLoadModelList().isEmpty());
    }
    @Test void builderSourceEntryPreflightsBeforeChangingExistingAttachments() throws Exception {
        var b=topology();var bus=b.getDStabNetwork().getDStabBus("Bus1");var parent=bus.getContributeLoad("A");var data=new IeelLoadData(.23,.31,.46,.37,.22,.41,1.37,-.63,.8,1.7,2.4,.6,1.4,2.2);
        choice("IEEL",()->{var m=assertInstanceOf(FamilyIeelLoad.class,b.addIeelLoadSource("IEELBL",bus,parent,data));int count=m.getFamily().size();assertThrows(NullPointerException.class,()->b.addIeelLoadSource("IEELBL",bus,parent,null));assertThrows(IllegalArgumentException.class,()->b.addIeelLoadSource("IEELBL",bus,topology().getDStabNetwork().getDStabBus("Bus1").getContributeLoad("A"),data));assertEquals(count,m.getFamily().size());assertEquals(1,bus.getDynLoadModelList().size());return null;});
        assertInstanceOf(IeelLoadModel.class,new IeelLoadModel("IEELBL",bus,parent,data));
    }
}
