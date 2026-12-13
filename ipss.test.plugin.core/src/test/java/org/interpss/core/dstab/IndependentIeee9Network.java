package org.interpss.core.dstab;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.math3.complex.Complex;
import org.interpss.numeric.NumericConstant;

import com.interpss.core.aclf.impl.func.bus.AclfBusYMatrixHelper;
import com.interpss.core.acsc.SequenceCode;
import com.interpss.core.algo.sc.ScBusModelType;
import com.interpss.dstab.BaseDStabBus;
import com.interpss.dstab.BaseDStabNetwork;
import com.interpss.dstab.ConstantCurrentLoadVoltageCurve;
import com.interpss.dstab.StaticLoadModel;
import com.interpss.dstab.mach.Machine;

/** Test-only frozen original IEEE9 circuit. No engine residual, machine owner,
 * source callback or source identity is retained after cold capture. */
final class IndependentIeee9Network {
    static final double KCL_LIMIT=1e-8;
    private final Complex[][] passive;
    private final double[] initialVoltage,loadP,loadQ,currentScale;
    private final double switchVoltage;
    private final ConstantCurrentLoadVoltageCurve currentCurve;
    private final Complex lgAdmittance;

    private IndependentIeee9Network(Complex[][] passive,double[] initialVoltage,
            double[] loadP,double[] loadQ,double[] currentScale,double switchVoltage,
            ConstantCurrentLoadVoltageCurve currentCurve,Complex lgAdmittance) {
        this.passive=passive;this.initialVoltage=initialVoltage;this.loadP=loadP;this.loadQ=loadQ;
        this.currentScale=currentScale;this.switchVoltage=switchVoltage;this.currentCurve=currentCurve;
        this.lgAdmittance=lgAdmittance;
    }

    static IndependentIeee9Network capture(BaseDStabNetwork<?,?> source) throws Exception {
        if(!source.isLfConverged()||!source.isBusNumberArranged()||source.isPositiveSeqDataOnly()
                ||source.isStaticLoadIncludedInYMatrix()
                ||source.getStaticLoadModel()!=StaticLoadModel.CONST_I
                ||source.getReactiveStaticLoadModel()!=StaticLoadModel.CONST_Z)
            throw new IllegalArgumentException("Original IEEE9 oracle requires solved full-sequence outside-Y P=I/Q=Z source");
        if(source.getBusList().size()!=9)throw new IllegalArgumentException("Original nine buses required");
        var y=new Complex[9][9];for(var row:y)Arrays.fill(row,Complex.ZERO);
        double[] v0=new double[9],p=new double[9],q=new double[9],scales=new double[3];
        var buses=new ArrayList<BaseDStabBus<?,?>>();
        for(int k=0;k<9;k++) {
            var bus=source.getDStabBus("Bus"+(k+1));
            if(bus==null||!bus.isActive()
                    ||bus.getDynLoadModelList()!=null&&!bus.getDynLoadModelList().isEmpty())
                throw new IllegalArgumentException("Original active ordinary bus roster required");
            buses.add(bus);
        }
        var branches=List.copyOf(source.getBranchList());
        var frames=new ArrayList<BaseDStabBus.SequencePreparationState>();
        var branchFrames=new ArrayList<com.interpss.dstab.DStabBranch.SequencePreparationState>();
        for(var bus:buses)frames.add(bus.captureSequencePreparationState());
        for(var branch:branches)branchFrames.add(branch.captureSequencePreparationState());
        Complex[][] negative,zero;
        try {
            for(int k=0;k<9;k++) {
                var bus=buses.get(k);v0[k]=bus.getVoltageMag();
                if(!(v0[k]>0))throw new IllegalArgumentException("Positive original solved voltage required");
                // Original ordinary initialization receives calNetLoadResults,
                // then separates active-I and reactive-Z buckets on this V0.
                Complex demand=bus.isLoad()?bus.calNetLoadResults():Complex.ZERO;
                p[k]=demand.getReal();q[k]=demand.getImaginary();
                Complex shunt=bus.getShuntY()==null?Complex.ZERO:bus.getShuntY();
                double b=AclfBusYMatrixHelper.fixedCompensationB(bus)+AclfBusYMatrixHelper.controlledShuntB(bus);
                y[k][k]=shunt.add(new Complex(0,b));
                bus.setInitVoltMag(v0[k]);bus.resetSeqEquivLoad();
                if(k<3) {
                    var gen=bus.getContributeGenList().stream().filter(g->g.isActive()).findFirst().orElseThrow();
                    if(!(gen.getDynamicGenDevice() instanceof Machine machine))throw new IllegalArgumentException("Actual machine required");
                    // Machine output is machine-current pu; one conversion to
                    // system-current pu, independent of Norton-source stamps.
                    scales[k]=gen.getMvaBase()/(source.getBaseKva()*.001)
                            *bus.getBaseVoltage()/machine.getRatedVoltage();
                    if(!(scales[k]>0)||!Double.isFinite(scales[k]))throw new IllegalArgumentException("Finite positive source-current base required");
                }
            }
            for(var branch:branches)if(branch.isActive()) {
                int f=index(branch.getFromBus().getId()),t=index(branch.getToBus().getId());
                Complex series=Complex.ONE.divide(branch.getZ().multiply(branch.getZMultiplyFactor()));
                Complex ff,tt,ft,tf;
                if(branch.isLine()) {
                    ff=series.add(branch.getHShuntY()).add(branch.getFromShuntY());
                    tt=series.add(branch.getHShuntY()).add(branch.getToShuntY());
                    ft=tf=series.negate();
                } else if(branch.isXfr()) {
                    double a=branch.getFromTurnRatio(),b=branch.getToTurnRatio();
                    ff=branch.isFromShuntOnBusSide()?series.divide(a*a).add(branch.getFromShuntY())
                            :series.add(branch.getFromShuntY()).divide(a*a);
                    tt=series.add(branch.getToShuntY()).divide(b*b);
                    ft=tf=series.divide(-a*b);
                } else throw new IllegalArgumentException("Original line/ordinary transformer roster required");
                y[f][f]=y[f][f].add(ff);y[t][t]=y[t][t].add(tt);
                y[f][t]=y[f][t].add(ft);y[t][f]=y[t][f].add(tf);
            }
            // Original sequence formulation only at cold boundary. Independent
            // dense solves below use copied values, never production LU/residual.
            negative=copy(source.formScYMatrix(SequenceCode.NEGATIVE,ScBusModelType.UNIT_VOLT,false),buses);
            zero=copy(source.formScYMatrix(SequenceCode.ZERO,ScBusModelType.UNIT_VOLT,false),buses);
        } finally {
            for(int k=branches.size()-1;k>=0;k--)branches.get(k).restoreSequencePreparationState(branchFrames.get(k));
            for(int k=buses.size()-1;k>=0;k--)buses.get(k).restoreSequencePreparationState(frames.get(k));
        }
        Complex z=driving(zero,4).add(Complex.ZERO.multiply(3)).add(driving(negative,4));
        if(z.abs()<NumericConstant.SmallScZ.abs())z=NumericConstant.SmallScZ;
        return new IndependentIeee9Network(y,v0,p,q,scales,source.getStaticLoadSwitchVolt(),
                source.getConstantCurrentLoadVoltageCurve(),Complex.ONE.divide(z));
    }

    private static int index(String id) {
        for(int k=0;k<9;k++)if(id.equals("Bus"+(k+1)))return k;
        throw new IllegalArgumentException("Unexpected original bus "+id);
    }
    private static Complex[][] copy(org.interpss.numeric.sparse.ISparseEqnComplex matrix,List<BaseDStabBus<?,?>> buses) {
        Complex[][] out=new Complex[9][9];
        for(int r=0;r<9;r++)for(int c=0;c<9;c++) {
            Complex a=matrix.getA(buses.get(r).getSortNumber(),buses.get(c).getSortNumber());
            out[r][c]=a==null?Complex.ZERO:a;
            finite(out[r][c]);
        }
        return out;
    }
    /** Independent partial-pivot complex elimination, nine cold equations only. */
    private static Complex driving(Complex[][] matrix,int target) {
        int n=matrix.length;Complex[][] a=new Complex[n][n];
        for(int k=0;k<n;k++)a[k]=matrix[k].clone();
        Complex[] b=new Complex[n];Arrays.fill(b,Complex.ZERO);b[target]=Complex.ONE;
        for(int k=0;k<n;k++) {
            int pivot=k;for(int r=k+1;r<n;r++)if(a[r][k].abs()>a[pivot][k].abs())pivot=r;
            if(a[pivot][k].abs()==0)throw new IllegalArgumentException("Singular original sequence circuit");
            var row=a[k];a[k]=a[pivot];a[pivot]=row;Complex rhs=b[k];b[k]=b[pivot];b[pivot]=rhs;
            for(int r=k+1;r<n;r++) {
                Complex m=a[r][k].divide(a[k][k]);
                for(int c=k+1;c<n;c++)a[r][c]=a[r][c].subtract(m.multiply(a[k][c]));
                b[r]=b[r].subtract(m.multiply(b[k]));a[r][k]=Complex.ZERO;
            }
        }
        Complex[] x=new Complex[n];
        for(int r=n-1;r>=0;r--) {
            Complex rhs=b[r];for(int c=r+1;c<n;c++)rhs=rhs.subtract(a[r][c].multiply(x[c]));
            x[r]=rhs.divide(a[r][r]);finite(x[r]);
        }
        return x[target];
    }

    Map<String,Double> check(double time,String side,boolean faultActive,double[] vr,double[] vi,
            double[] irMachine,double[] iiMachine) {
        if(vr.length!=9||vi.length!=9||irMachine.length!=3||iiMachine.length!=3)
            throw new IllegalArgumentException("Complete original nine-node/three-machine point required");
        var result=new LinkedHashMap<String,Double>();double maximum=0;
        Complex[] v=new Complex[9];for(int k=0;k<9;k++){v[k]=new Complex(vr[k],vi[k]);finite(v[k]);}
        for(int k=0;k<9;k++) {
            Complex demand=Complex.ZERO;double mag=v[k].abs();
            if(mag>1e-4) {
                double ratio=mag/initialVoltage[k];
                Complex power=new Complex(loadP[k]*ratio*currentCurve.currentMultiplier(mag,switchVoltage),loadQ[k]*ratio*ratio);
                demand=power.divide(v[k]).conjugate();
            }
            Complex outward=demand;
            for(int c=0;c<9;c++)outward=outward.add(passive[k][c].multiply(v[c]));
            if(k==4&&faultActive)outward=outward.add(lgAdmittance.multiply(v[k]));
            Complex supplied=k<3?new Complex(irMachine[k],iiMachine[k]).multiply(currentScale[k]):Complex.ZERO;
            finite(supplied);Complex residual=supplied.subtract(outward);finite(residual);
            maximum=Math.max(maximum,residual.abs());
            result.put("Bus"+(k+1)+".KCL_REAL",residual.getReal());
            result.put("Bus"+(k+1)+".KCL_IMAG",residual.getImaginary());
            if(k<3) {
                Complex power=v[k].multiply(supplied.conjugate());
                result.put("Bus"+(k+1)+"-mach1.TERMINAL_P_SYSTEM",power.getReal());
                result.put("Bus"+(k+1)+"-mach1.TERMINAL_Q_SYSTEM",power.getImaginary());
            }
        }
        result.put("MAX_KCL",maximum);
        if(maximum>KCL_LIMIT)throw new AssertionError("Independent original IEEE9 KCL "+time+"/"+side+" max="+maximum+" point="+result);
        return Map.copyOf(result);
    }
    private static void finite(Complex value) {
        if(!Double.isFinite(value.getReal())||!Double.isFinite(value.getImaginary()))
            throw new IllegalArgumentException("Nonfinite frozen original circuit value");
    }
}
