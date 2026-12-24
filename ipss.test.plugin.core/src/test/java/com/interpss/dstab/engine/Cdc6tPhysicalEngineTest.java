package com.interpss.dstab.engine;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
/** Actual original Kundur import, scoped physical owner and unchanged source laws.
 * Generic roster/admission tests remain in Core. These Plugin fixtures alone
 * exercise the vendor RAW loader; they never prepare a native runtime for the
 * new owner. The separate original-runtime oracle is used only in its paired
 * comparison context. Diagram: java-first-engine-cdc6t-owner.md.
 * RAW is genuinely imported; CDC constants and marker are attached
 * programmatically after LF. This does not cover native CDC DYR decoding.
 */
@org.junit.jupiter.api.Tag("hvdc-two-processors")
class Cdc6tPhysicalEngineTest {
 @TempDir Path folder;
 @Test void coldSentinelsAndFirstPositiveBoundaryMatchOriginalOrdinaryRuntime()throws Exception{RunCdcComparison.main(new String[]{folder.resolve("cold").toString(),"1"});}
 @Test void protectedFaultReplaysExactlyAfterPublicRestoreAndSourcePoison()throws Exception{RunCdcOwner.main(new String[]{folder.resolve("replay").toString()});}
 @Test void lateCommitFailureRestoresWholeOperatorCursorRowsAndIndependentPublicFrame()throws Exception{RunCdcTransactions.main(new String[]{folder.resolve("transactions").toString()});}
 @Test void unqualifiedHybridAcceptedObserversRejectBeforeSourceReceiving()throws Exception{RunCdcMixedAdmission.main(new String[]{folder.resolve("mixed").toString()});}
 @Test void originalAcKclTerminalPowerAndDimensionalDcLossHoldThroughFault()throws Exception{RunCdcPhysics.main(new String[]{folder.resolve("physics").toString()});}
 @Test void genericOuterEntryStateEffectPublishesAndSettlesBeforeNextObservation()throws Exception{RunCdcEntryEffects.main(new String[]{folder.resolve("entry").toString()});}
}
