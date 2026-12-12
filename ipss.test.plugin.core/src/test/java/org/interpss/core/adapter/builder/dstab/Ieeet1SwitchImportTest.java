package org.interpss.core.adapter.builder.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.interpss.CorePluginTestSetup;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import org.interpss.fadapter.psse.dyr.DynamicModelCatalog;
import org.interpss.fadapter.psse.dyr.DynamicModelImportStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.common.exp.InterpssException;
import com.interpss.dstab.controller.exc.ieee1968type1.Ieee1968Type1Exciter;

/** Selector validation precedes attachment. IEEET2 has no qualified owner;
 * a source record must not silently receive IEEET1 equations. */
class Ieeet1SwitchImportTest extends CorePluginTestSetup {
    @TempDir Path directory;
    private int next;
    private Path record(String selector,boolean extension)throws Exception {
        Path file=directory.resolve("selector-"+(next++)+".dyr");
        Files.writeString(file,"1 'IEEET1' '1' .02 101 .03 5 -4 .6 .7 .8 .9 "+selector+" 3 .1 4 .2"+(extension?" 1":"")+" /\n");return file;
    }
    @Test void strictNonzeroSwitchReportsUnsupportedAndPreservesExistingController()throws Exception {
        var builder=DStabBuilderTestFixture.createWithMachine();var prior=builder.addExcIeeet1("Bus1","1",.02,17,.03,5,-4,1,.5,.03,.5,1,0,2,0);
        var machine=builder.getDStabNetwork().getMachine("Bus1-mach1");var controllers=List.copyOf(machine.getControllerList());
        var parser=new PSSEDStabDirectParser(builder).setStrictImport(true);var file=record("1",false);
        assertThrows(InterpssException.class,()->parser.parseDynFile(file.toString()));
        assertSame(prior,machine.getExciter());assertEquals(controllers,machine.getControllerList());
        var report=parser.getLastImportReport();assertFalse(report.isStrictlyComplete());assertEquals(1,report.count(DynamicModelImportStatus.UNSUPPORTED));
        assertEquals(0,report.count(DynamicModelImportStatus.ATTACHED));assertEquals(0,report.count(DynamicModelImportStatus.ERROR));
        assertTrue(report.entries().getFirst().message().contains("IEEET2"));assertTrue(report.entries().getFirst().message().contains("Switch=0"));
    }
    @Test void nonstrictImportRetainsUnsupportedStatusForEveryUnqualifiedNonzeroSelector()throws Exception {
        for(String selector:new String[]{"1","7","-1",".5"})for(boolean extension:new boolean[]{false,true}) {
            var builder=DStabBuilderTestFixture.createWithMachine();var parser=new PSSEDStabDirectParser(builder);var file=record(selector,extension);
            parser.parseDynFile(file.toString());assertNull(builder.getDStabNetwork().getMachine("Bus1-mach1").getExciter());
            assertEquals(1,parser.getLastImportReport().count(DynamicModelImportStatus.UNSUPPORTED));assertFalse(parser.getLastImportReport().isStrictlyComplete());
        }
    }
    @Test void zeroSelectorKeepsBothCardinalitiesAndEveryFollowingFieldAligned()throws Exception {
        for(String selector:new String[]{"0","-0.0","0e0"})for(boolean extension:new boolean[]{false,true}) {
            var builder=DStabBuilderTestFixture.createWithMachine();var parser=new PSSEDStabDirectParser(builder).setStrictImport(true);
            parser.parseDynFile(record(selector,extension).toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());
            var owner=assertInstanceOf(Ieee1968Type1Exciter.class,builder.getDStabNetwork().getMachine("Bus1-mach1").getExciter());var d=owner.getData();
            assertEquals(101,d.getKa());assertEquals(3,d.getE1());assertEquals(.1,d.getSeE1());assertEquals(4,d.getE2());assertEquals(.2,d.getSeE2());assertEquals(extension?1:0,d.getSpdmlt());
        }
        var descriptor=DynamicModelCatalog.find("IEEET1").orElseThrow();assertEquals(14,descriptor.parameterCount());assertTrue(descriptor.recordSchema().accepts(15));
        assertTrue(DynamicModelCatalog.find("IEEET2").isEmpty());
    }
    @Test void invalidSelectorNumbersAreRejectedBeforeAttachment()throws Exception {
        for(String selector:new String[]{"NaN","Infinity","not-a-number"}) {
            var builder=DStabBuilderTestFixture.createWithMachine();var parser=new PSSEDStabDirectParser(builder);
            parser.parseDynFile(record(selector,false).toString());assertNull(builder.getDStabNetwork().getMachine("Bus1-mach1").getExciter());
            assertEquals(1,parser.getLastImportReport().count(DynamicModelImportStatus.REJECTED));assertEquals(0,parser.getLastImportReport().count(DynamicModelImportStatus.ERROR));
        }
    }
    @Test void cardinalityValidationRemainsIndependentOfSelectorGuard()throws Exception {
        for(boolean extra:new boolean[]{false,true}) {
            var file=record("1",false);String text=Files.readString(file);
            Files.writeString(file,extra?text.replace(" /"," 0 0 /"):text.replace(" 4 .2 /"," 4 /"));
            var builder=DStabBuilderTestFixture.createWithMachine();var parser=new PSSEDStabDirectParser(builder);
            parser.parseDynFile(file.toString());assertEquals(1,parser.getLastImportReport().count(DynamicModelImportStatus.REJECTED));
            assertEquals(0,parser.getLastImportReport().count(DynamicModelImportStatus.UNSUPPORTED));assertNull(builder.getDStabNetwork().getMachine("Bus1-mach1").getExciter());
        }
    }
}
