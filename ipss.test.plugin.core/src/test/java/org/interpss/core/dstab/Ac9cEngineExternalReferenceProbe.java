package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static com.interpss.dstab.controller.exc.ac9c.Ac9cEquations.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.core.dstab.reference.*;
import com.interpss.dstab.controller.exc.ac9c.Ac9cExciter;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.mach.family.GenrouEquations;

/** Isolated qualification probe, not installed engine adoption. The pinned
 * original model and all seventeen native external-reference gates are reused.
 * Raw simulator material remains private; only the existing pinned projection
 * is read. Map: docs/dynamic-models/java-first-engine-ac9c-external-reference.md. */
public final class Ac9cEngineExternalReferenceProbe {
    private static final double H=.0005;
    private static final String[] LABEL={"Bus1 V","Bus2 V","P MW","Q Mvar","relative angle","relative speed",
            "Eqp","PsiDp","PsiQpp","Edp","VE","sensed Vt","Derivative","Integral","VR","VAVR","VF"};
    private static final double[] TOLERANCE={.001,.0005,.2,.5,.05,2e-5,.001,.001,.001,.001,.02,.001,.001,.001,.1,.05,.005};

    public static void main(String[] args)throws Exception {
        if(args.length!=2)throw new IllegalArgumentException("plugin module and evidence directory required");
        Path root=Path.of(args[0]).resolve("testData/adpter/psse/v33/SMIB"),out=Path.of(args[1]);Files.createDirectories(out);
        var reference=FreshExciterPowerWorldReference.reference("ac9c");assertEquals(2003,reference.samples().size());
        Path staged=FreshExciterPowerWorldReference.stageInputs("ac9c",root,out.resolve("native-inputs"));
        String[] files={"SMIB_v33.raw","SMIB_v33_genrou_ac9c.dyr"};
        IpssCorePlugin.init();var context=ReferenceLoadModel.constantImpedanceLoader().loadDStab(staged.resolve(files[0]).toString(),staged.resolve(files[1]).toString());
        var net=context.getDStabilityNet();context.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);
        assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());assertEquals(100000,net.getBaseKva());
        var nativeSource=assertInstanceOf(Ac9cExciter.class,net.getMachine("Bus1-mach1").getExciter());
        assertNull(net.getMachine("Bus1-mach1").getStabilizer());
        var e=new FamilyDStab(net,NetworkSolver.Backend.DENSE,H,NetworkIteration.converged(40,1e-11).withStepRollback())
                .busFault("Bus1",new Complex(0,.2),.05,.05);
        assertEquals(1,e.family("AC9C").size());assertEquals(1,e.family("GENROU").size());
        System.out.println("AC9C_EXTERNAL core_origin="+FamilyDStab.class.getProtectionDomain().getCodeSource().getLocation());
        System.out.println("AC9C_EXTERNAL reference_origin="+FreshExciterPowerWorldReference.class.getProtectionDomain().getCodeSource().getLocation());
        double initialAngle=e.sample().get("Bus1-mach1.angle")-e.sample().get("Bus2-mach1.angle");
        List<double[]> rows=new ArrayList<>();rows.add(record(e,initialAngle));
        for(int k=0;k<2000;k++){e.step(H);rows.add(record(e,initialAngle));}
        assertEquals(0,nativeSource.reference);assertEquals(0,nativeSource.outputSignal);assertEquals(0,nativeSource.kpr);
        int[] fields={reference.fieldIndex("Bus","1","TSVpu"),reference.fieldIndex("Bus","2","TSVpu"),
                reference.fieldIndex("Generator","1 1","TSMW"),reference.fieldIndex("Generator","1 1","TSMvar"),
                reference.fieldIndex("Generator","1 1","TSRotorAngle"),reference.fieldIndex("Generator","1 1","TSSpeed"),
                reference.fieldIndex("Generator","1 1","TSMachineState:3"),reference.fieldIndex("Generator","1 1","TSMachineState:4"),
                reference.fieldIndex("Generator","1 1","TSMachineState:5"),reference.fieldIndex("Generator","1 1","TSMachineState:6"),
                reference.fieldIndex("Generator","1 1","TSExciterState:1"),reference.fieldIndex("Generator","1 1","TSExciterState:2"),
                reference.fieldIndex("Generator","1 1","TSExciterState:3"),reference.fieldIndex("Generator","1 1","TSExciterState:4"),
                reference.fieldIndex("Generator","1 1","TSExciterState:5"),reference.fieldIndex("Generator","1 1","TSExciterState:6"),
                reference.fieldIndex("Generator","1 1","TSExciterState:7")};
        int refAngle=reference.fieldIndex("Generator","2 1","TSRotorAngle"),refSpeed=reference.fieldIndex("Generator","2 1","TSSpeed");
        var first=reference.postEventSamples().get(0);double initialPwAngle=first.value(fields[4])-first.value(refAngle);
        double[] maximum=new double[17],maximumTime=new double[17];int checked=0;
        for(var expected:reference.postEventSamples()) {
            // Exactly the existing native conformance exclusions, not wider windows.
            if(Math.abs(expected.time()-.05)<H||Math.abs(expected.time()-.10)<H)continue;
            double[] actual=interpolate(rows,expected.time()),values=new double[17];
            for(int k=0;k<17;k++)values[k]=expected.value(fields[k]);
            values[4]-=expected.value(refAngle)+initialPwAngle;values[5]-=expected.value(refSpeed);
            for(int k=0;k<17;k++){assertTrue(Double.isFinite(actual[k+1])&&Double.isFinite(values[k]),LABEL[k]+" finite reference point");
                double difference=Math.abs(actual[k+1]-values[k]);if(difference>maximum[k]){maximum[k]=difference;maximumTime[k]=expected.time();}}
            checked++;
        }
        assertTrue(checked>1900);var actualCsv=new StringBuilder("time_s,v1,v2,pMW,qMvar,angleDeg,speed,eqp,psiDp,psiQpp,edp,ve,sensedV,derivative,pidIntegral,vr,vavr,vf\n");
        for(double[] row:rows){for(int k=0;k<row.length;k++){if(k>0)actualCsv.append(',');actualCsv.append(row[k]);}actualCsv.append('\n');}
        Files.writeString(out.resolve("engine-actual.csv"),actualCsv);
        var metrics=new StringBuilder("channel,max_error,time_s,tolerance\n");
        for(int k=0;k<17;k++)metrics.append(LABEL[k]).append(',').append(maximum[k]).append(',').append(maximumTime[k]).append(',').append(TOLERANCE[k]).append('\n');
        Files.writeString(out.resolve("metrics.csv"),metrics);
        var checks=new ArrayList<org.junit.jupiter.api.function.Executable>();
        for(int k=0;k<17;k++){int channel=k;System.out.println("AC9C_EXTERNAL channel="+LABEL[k]+" max_error="+maximum[k]+" time="+maximumTime[k]+" tolerance="+TOLERANCE[k]);
            checks.add(()->assertTrue(maximum[channel]<TOLERANCE[channel],LABEL[channel]+" max error "+maximum[channel]+" at "+maximumTime[channel]));}
        System.out.println("AC9C_EXTERNAL samples="+rows.size()+" checked_reference_points="+checked+" reference_profile=ac9c");
        assertAll("original seventeen external-reference channel gates",checks);
    }

    /** The external case reports derivative, VAVR and VF observables rather
     * than every raw storage coordinate. Positive TE/TA/TF are required by this
     * original-profile observer; no bypass variant is inferred from its result. */
    private static double[] record(FamilyDStab e,double initialAngle) {
        var sample=e.sample();var m=e.family("GENROU");var f=e.family("AC9C");
        assertTrue(f.store().p[TE][0]>1e-12&&f.store().p[TA][0]>1e-12&&f.store().p[TF][0]>1e-12,
                "Original-profile observable map requires dynamic field, amplifier and feedback");
        double vr=m.output(0,m.layout().outputIndex("VTR")),vi=m.output(0,m.layout().outputIndex("VTI"));
        double ir=m.output(0,m.layout().outputIndex("ITR"))*m.store().p[GenrouEquations.IMULT][0];
        double ii=m.output(0,m.layout().outputIndex("ITI"))*m.store().p[GenrouEquations.IMULT][0];
        for(int input:new int[]{VUEL,VOEL,VSCL_SUM,VSCL_UEL,VSCL_OEL})assertTrue(Double.isNaN(f.inputValue(0,input)),"reference has no connected limiter");
        assertEquals(0,f.inputValue(0,VS));double sensed=f.store().p[TR][0]>1e-12?f.state(0,SENSED):f.inputValue(0,VT);
        double error=f.store().p[VREF][0]-sensed;
        double derivative=f.store().p[TDR][0]>1e-12?f.store().p[KDR][0]*(error-f.state(0,PID_D))/f.store().p[TDR][0]:0;
        double pid=f.store().p[KPR][0]*error+f.state(0,PID_I)+derivative;
        double limitedPid=Math.max(f.store().p[VPIDMIN][0],Math.min(f.store().p[VPIDMAX][0],pid));
        double vavr=Math.max(f.store().p[VAMIN][0],Math.min(f.store().p[VAMAX][0],f.store().p[KPA][0]*(limitedPid-f.state(0,FEEDBACK))+f.state(0,CURRENT_I)));
        double regulator=Math.max(f.store().p[VRMIN][0],Math.min(f.store().p[VRMAX][0],f.state(0,REGULATOR)));
        return new double[]{e.time(),sample.get("Bus1.vmag"),sample.get("Bus2.vmag"),(vr*ir+vi*ii)*100,(vi*ir-vr*ii)*100,
                Math.toDegrees(sample.get("Bus1-mach1.angle")-sample.get("Bus2-mach1.angle")-initialAngle),sample.get("Bus1-mach1.speed")-sample.get("Bus2-mach1.speed"),
                m.state(0,GenrouEquations.EQ1),m.state(0,GenrouEquations.PSIKD),m.state(0,GenrouEquations.PSIKQ),m.state(0,GenrouEquations.ED1),
                f.state(0,FIELD),sensed,derivative,f.state(0,PID_I),regulator,vavr,f.state(0,FEEDBACK)};
    }

    private static double[] interpolate(List<double[]> rows,double time) {
        assertTrue(time>=rows.get(0)[0]-1e-9&&time<=rows.get(rows.size()-1)[0]+1e-9);
        for(int k=0;k<rows.size();k++){double[] lo=rows.get(k);if(Math.abs(lo[0]-time)<1e-9)return lo;
            if(k+1<rows.size()&&rows.get(k+1)[0]>time){double[] hi=rows.get(k+1),result=new double[lo.length];for(int j=0;j<result.length;j++)result[j]=lo[j]+(hi[j]-lo[j])*(time-lo[0])/(hi[0]-lo[0]);return result;}}
        return rows.get(rows.size()-1);
    }
}
