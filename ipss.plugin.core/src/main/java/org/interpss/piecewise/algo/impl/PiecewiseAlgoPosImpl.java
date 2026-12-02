 /*
  * @(#)PiecewiseAlgoPosImpl.java   
  *
  * Copyright (C) 2006-2016 www.interpss.org
  *
  * This program is free software; you can redistribute it and/or
  * modify it under the terms of the GNU LESSER GENERAL PUBLIC LICENSE
  * as published by the Free Software Foundation; either version 2.1
  * of the License, or (at your option) any later version.
  *
  * This program is distributed in the hope that it will be useful,
  * but WITHOUT ANY WARRANTY; without even the implied warranty of
  * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  * GNU General Public License for more details.
  *
  * @Author Mike Zhou
  * @Version 1.0
  * @Date 04/15/2016
  * 
  *   Revision History
  *   ================
  *
  */

package org.interpss.piecewise.algo.impl;

import java.util.List;
import java.util.function.Function;

import org.apache.commons.math3.complex.Complex;
import org.interpss.numeric.exp.IpssNumericException;
import org.interpss.numeric.matrix.ComplexFullMatrixEqn;
import org.interpss.numeric.sparse.ISparseEqnComplex;

import com.interpss.algo.subAreaNet.base.BaseCuttingBranch;
import com.interpss.algo.subAreaNet.base.BaseSubArea;
import com.interpss.algo.subAreaNet.seqPos.SubNetworkPos;
import com.interpss.core.aclf.AclfBranch;
import com.interpss.core.aclf.AclfBus;
import com.interpss.core.aclf.AclfNetwork;

/**
 * Piecewise algorithm implementation for single phase or positive sequence network.
 * 
 * @author Mike
 *
 */
public class PiecewiseAlgoPosImpl<TSub extends BaseSubArea<ISparseEqnComplex, Complex[][], Complex>> 
					extends AbstractPiecewiseAlgoAdapter<AclfBus, AclfNetwork, Complex, TSub> {
	// AclfNetwork object
	//private AclfNetwork net;
	
	// Equivalent Z-matrix for cutting branch current calculation
	private ComplexFullMatrixEqn equivZMatrixEqn;
	
	/**
	 * Constructor
	 * 
	 * @param net AclfNetwork object
	 */
	public PiecewiseAlgoPosImpl(AclfNetwork net) {
		super();
		this.parentNet = net;
	}

	/**
	 * Constructor
	 * 
	 * @param net AclfNetwork object
	 */
	public PiecewiseAlgoPosImpl(AclfNetwork net, List<TSub> subAreaNetList) {
		super();
		this.parentNet = net;
		this.subAreaNetList = subAreaNetList;
	}
	
	@Override
	public void buildNortonEquivNet(Function<AclfBus,Complex> injCurrentFunc)  throws IpssNumericException {
  		for (TSub subarea: this.subAreaNetList) {
  			solveSubAreaNet(subarea.getFlag(), injCurrentFunc);
  	  		//System.out.println("y1: \n" + y1.toString());
  			
  			// cache bus voltage stored in the subarea Y-matrix sparse eqn into the hashtable
  	  		parentNet.getBusList().forEach(bus -> {
  	  			if (bus.getSubAreaFlag() == subarea.getFlag()) {
  	  				subarea.getBusVoltage().put(bus.getId(), subarea.getYSparseEqn().getX(bus.getSortNumber()));
  	  			}
  	  		}); 
  	  		
  	  		formSubAreaZMatrix(subarea);
  		}
	}

	/**
	 * Solve for SubArea/Network open circuit bus voltage. The bus injection current is calculated
	 * using the injCurrentFunc - injection current calculation function. The bus voltage results are stored in the subarea
	 * Y-matrix sparse eqn object.
	 * 
	 * @param areaFlag subarea flag
	 * @param injCurrentFunc injection current calculation function
	 * @throws IpssNumericException
	 */
	private void solveSubAreaNet(int areaFlag, Function<AclfBus,Complex> injCurrentFunc) throws IpssNumericException {
		// there is no need to form the Y matrix if it has not changed
		TSub subArea = this.getSubArea(areaFlag);
  		if (this.netYmatrixDirty) {
  			if (subArea instanceof SubNetworkPos)
  				((SubNetworkPos)subArea).formYMatrix();
  			else	
  				subArea.setYSparseEqn(parentNet.formYMatrix(areaFlag));
  			subArea.getYSparseEqn().factorization(1.0e-10);
  		}
  		//System.out.println("y1: \n" + y1.toString());
  		
  		parentNet.getBusList().forEach(bus -> {
				if (bus.getSubAreaFlag() == areaFlag) {
					// we use the function to calculate the bus injection current
					subArea.getYSparseEqn().setBi(injCurrentFunc.apply(bus), bus.getSortNumber());
				}
			});
  		
  		subArea.getYSparseEqn().solveEqn();	
	}
	
	
	/**
	 * calculate subarea interface bus z-matrix. The matrix is stored in
	 * SubArea.zMatrix field.
	 * 
	 * @param subarea the subarea object
	 * @return the z-matrix
	 * @throws IpssNumericException
	 */
	private void formSubAreaZMatrix(TSub subarea) throws IpssNumericException {
		int areaNodes = subarea.getInterfaceBusIdList().size();
		subarea.setZMatrix(new Complex[areaNodes][areaNodes]);
		for (int i = 0; i < areaNodes; i++) {
			int row = parentNet.getBus(subarea.getInterfaceBusIdList().get(i)).getSortNumber();
			if (!subarea.getYSparseEqn().getBusId(row).equals(subarea.getInterfaceBusIdList().get(i))) {
				// the y-matrix row number and the bus.sortNumber should match
				throw new IpssNumericException("Programming error: PiecewiseAlgorithm.subAreaZMatrix()");
			}
			subarea.getYSparseEqn().setB2Unity(row);
			
			subarea.getYSparseEqn().solveEqn();
			
			for (int j = 0; j < areaNodes; j++) {
				int col = parentNet.getBus(subarea.getInterfaceBusIdList().get(j)).getSortNumber();
				subarea.getZMatrix()[j][i] = subarea.getYSparseEqn().getX(col);
			}
		}
		/*
 		for (int i = 0; i < area1Nodes; i++)
 	 		for (int j = 0; j < area1Nodes; j++)
 	 			System.out.println("zMatrix [" + i + "," + j + "]" + ComplexFunc.toStr(zMatrix[i][j]));
		*/
	}	
	
	@Override
	public void calculateCuttingBranchCurrent(BaseCuttingBranch<Complex>[] cuttingBranches) throws IpssNumericException { 
		
		Complex[] eCutBranch = cuttingBranchOpenCircuitVoltage(cuttingBranches); 
		
		// we build the equiv Z only if the network Y matrix has changed
		if (this.netYmatrixDirty) {
			Complex[][] equivZMatrix = buildEquivZMtrix(cuttingBranches);
			this.equivZMatrixEqn = new ComplexFullMatrixEqn(equivZMatrix);
			this.equivZMatrixEqn.inverseMatrix();
		}
		
    	Complex[] curAry = this.equivZMatrixEqn.solveEqn(eCutBranch, false);	
    	
    	for (int i = 0; i < cuttingBranches.length; i++) {
    		//System.out.println("Branch cur: " + cuttingBranches[i] + " " + ComplexFunc.toStr(curAry[i]));
    		cuttingBranches[i].setCurrent(curAry[i]);
    	}
	}
	
	/**
	 * calculate open circuit voltage difference for the cutting branches. 
	 * Pre-condition: the network bus open-circuit voltage has been calculated
	 * and stored in the netVoltage hashtable. 
	 * 
	 * @param cuttingBranches cutting branch objects
	 * @return cutting branch voltage difference array
	 */
	private Complex[] cuttingBranchOpenCircuitVoltage(BaseCuttingBranch<Complex>[] cuttingBranches) {
		int nCutBranches = cuttingBranches.length;
		Complex[] eCutBranch = new Complex[nCutBranches];    // transport[M] x open circuit[E]
  		for ( int i = 0; i < nCutBranches; i++) {
  			AclfBranch branch = parentNet.getBranch(cuttingBranches[i].getBranchId());
  			// assume branch current from bus -> to bus
  			// current positive direction - into the sub-area network
  			TSub fromSubArea = this.getSubArea(branch.getFromBus().getSubAreaFlag());
  			TSub toSubArea = this.getSubArea(branch.getToBus().getSubAreaFlag());
  			eCutBranch[i] = fromSubArea.getBusVoltage().get(branch.getFromBus().getId())
                        .add(toSubArea.getBusVoltage().get(branch.getToBus().getId())
                                .multiply(toPortWeight(branch, true)));
  			//System.out.println("E open: " + cnt + ", " + ComplexFunc.toStr(eCutBranch[cnt]));
  		}
  		return eCutBranch;
	}
	
	/**
	 * build equivalent z-matrix for solving cutting branch current
	 * 
	 * @param cuttingBranches cutting branches
	 * @return the z-matrix
	 */
	private Complex[][] buildEquivZMtrix(BaseCuttingBranch<Complex>[] cuttingBranches)  throws IpssNumericException {
		int nCutBranches = cuttingBranches.length;
		Complex[][] matrix = new Complex[nCutBranches][nCutBranches];
	  	
		/*
		 * first add the cutting branch [Zl] part
		 */
		for ( int i = 0; i < nCutBranches; i++) {
  			AclfBranch branch = parentNet.getBranch(cuttingBranches[i].getBranchId());
  			for (int j = 0; j < nCutBranches; j++) {
                matrix[i][j] = i == j? cutImpedance(branch) : new Complex(0.0,0.0);
  			}
		}
		
		/*
		 * process the transpose[Mi]x[Zi]x[M] part.
		 */
		for (TSub subarea : this.subAreaNetList) {
			/*
			 * form Mi matrix. Mi is the connection relationship matrix for
			 * the subarea interface bus and the cutting branch for SubArea i 
			 */
            // A tap changes both the voltage drop and the terminal current ratio.
            // Use the two port weights separately; phase shifting taps need not
            // give a symmetric Y matrix. The stored current is the from current.
            for (int i = 0; i < nCutBranches; i++) {
                AclfBranch rowBranch = parentNet.getBranch(cuttingBranches[i].getBranchId());
                for (int j = 0; j < nCutBranches; j++) {
                    AclfBranch colBranch = parentNet.getBranch(cuttingBranches[j].getBranchId());
                    for (int r = 0; r < subarea.getInterfaceBusIdList().size(); r++) {
                        Complex left = portWeight(rowBranch, subarea.getInterfaceBusIdList().get(r), true);
                        for (int c = 0; c < subarea.getInterfaceBusIdList().size(); c++) {
                            Complex right = portWeight(colBranch, subarea.getInterfaceBusIdList().get(c), false);
                            matrix[i][j] = matrix[i][j].add(left.multiply(subarea.getZMatrix()[r][c]).multiply(right));
                        }
                    }
                }
            }
		}	
		
		return matrix;
	}
	
    private static Complex cutImpedance(AclfBranch branch) {
        double fromTap = branch.isXfr() || branch.isPSXfr() ? branch.getFromTurnRatio() : 1.0;
        return branch.getAdjustedZ().multiply(fromTap * fromTap);
    }

    private static Complex toPortWeight(AclfBranch branch, boolean voltage) {
        if (!branch.isXfr() && !branch.isPSXfr()) return Complex.ONE.negate();
        Complex from = branch.isPSXfr() ? branch.toPSXfr().getComplexFromTurnRatio()
                : branch.toXfr().getComplexFromTurnRatio();
        Complex to = branch.isPSXfr() ? branch.toPSXfr().getComplexToTurnRatio()
                : branch.toXfr().getComplexToTurnRatio();
        Complex denominator = voltage ? from.conjugate().multiply(to)
                : from.multiply(branch.isPSXfr() ? to.conjugate() : to);
        return new Complex(-branch.getFromTurnRatio() * branch.getFromTurnRatio()).divide(denominator);
    }

    private static Complex portWeight(AclfBranch branch, String busId, boolean voltage) {
        if (branch.getFromBus().getId().equals(busId)) return Complex.ONE;
        if (branch.getToBus().getId().equals(busId))
            return toPortWeight(branch, voltage);
        return Complex.ZERO;
    }

	@Override
	public void calcuateSubAreaNetVoltage(BaseCuttingBranch<Complex>[] cuttingBranches)  throws IpssNumericException {
		for(TSub subarea : this.subAreaNetList)
			calcuateSubAreaVoltage(subarea, cuttingBranches);  		
	}
	
	/**
	 * calculate the bus voltage for the subarea based on the cutting branch current and the bus open circuit voltage,
	 * according to the superposition principle.
	 * 
	 * @param subArea subarea
	 * @param cuttingBranches cutting branch storing the branch current
	 * @throws IpssNumericException
	 */
	private void calcuateSubAreaVoltage(TSub subArea, BaseCuttingBranch<Complex>[] cuttingBranches)  throws IpssNumericException {
  		// calculate the cutting branch current injection
		ISparseEqnComplex yMatrix = subArea.getYSparseEqn();
		yMatrix.setB2Zero();
  		for (int cnt = 0; cnt < cuttingBranches.length; cnt++) {
  			AclfBranch branch = parentNet.getBranch(cuttingBranches[cnt].getBranchId());
  			// current into the network as the positive direction
  			if (branch.getFromBus().getSubAreaFlag() == subArea.getFlag()) {
  				yMatrix.addToB(cuttingBranches[cnt].getCurrent().multiply(-1.0), branch.getFromBus().getSortNumber());
  			}
  			else if (branch.getToBus().getSubAreaFlag() == subArea.getFlag()) {
                yMatrix.addToB(cuttingBranches[cnt].getCurrent().multiply(toPortWeight(branch, false)).negate(), branch.getToBus().getSortNumber());
  			}
  		}
  		//System.out.println(yMatrix);
  		
  		// calculate sub-area bus voltage due to the cutting branch current injection
  		subArea.getYSparseEqn().solveEqn();
  		//System.out.println(ySubArea);
  		
  		// update the bus voltage based on the superposition principle
  		for (int i = 0; i < yMatrix.getDimension(); i++) {
  			String id = yMatrix.getBusId(i);
  			Complex v = subArea.getBusVoltage().get(id).add(yMatrix.getX(i));
  			//System.out.println("area1 voltage update -- " + id + ", " + netVoltage.get(id) + ", " + yAreaNet1.getX(i) + ", " + v.abs());
  			subArea.getBusVoltage().put(id, v);
  		}		
	}	
}

