import com.interpss.core.AclfAdjustObjectFactory
import com.interpss.core.CoreObjectFactory
import com.interpss.core.aclf.ShuntCompensatorType
import com.interpss.core.aclf.adj.AclfAdjustControlMode
import com.interpss.core.aclf.adj.AclfAdjustControlType
import org.interpss.numeric.datatype.LimitType

def requireBus = { String busId ->
	def bus = aclfnet.getBus(busId)
	if (bus == null) {
		throw new IllegalStateException("Bus not found: " + busId)
	}
	return bus
}

def addSwitchedBank = { String busId, String name, double bPu, ShuntCompensatorType type ->
	double baseMva = aclfnet.getBaseMva()
	def bus = requireBus(busId)
	def shunt = AclfAdjustObjectFactory.createSwitchedShunt(bus,
			AclfAdjustControlMode.FIXED, AclfAdjustControlType.POINT_CONTROL)
			.orElseThrow({ new IllegalStateException("Cannot create SwitchedShunt on " + busId) })
	shunt.setId(name)
	shunt.setName(name)
	shunt.setStatus(false)
	shunt.setControlStatus(false)
	shunt.setBInit(bPu)

	def bank1 = CoreObjectFactory.createShuntCompensator(shunt, type)
	bank1.setName(name + "1")
	bank1.setSteps(2)
	bank1.setUnitQMvar(0.25 * bPu * baseMva)
	bank1.setStatus(false)

	def bank2 = CoreObjectFactory.createShuntCompensator(shunt, type)
	bank2.setName(name + "2")
	bank2.setSteps(2)
	bank2.setUnitQMvar(0.25 * bPu * baseMva)
	bank2.setStatus(false)
}

def addSwitchedCapacitor = { String busId, String name, double bPu ->
	addSwitchedBank(busId, name, bPu, ShuntCompensatorType.CAPACITOR)
}

def addSwitchedReactor = { String busId, String name, double bPu ->
	addSwitchedBank(busId, name, bPu, ShuntCompensatorType.INDUCTOR)
}

def addStaticVarCompensator = { String busId, String name, double qMaxPu, double qMinPu ->
	def bus = requireBus(busId)
	def svc = AclfAdjustObjectFactory.createStaticVarCompensator(bus,
			AclfAdjustControlMode.FIXED, AclfAdjustControlType.POINT_CONTROL)
			.orElseThrow({ new IllegalStateException("Cannot create StaticVarCompensator on " + busId) })
	svc.setId(name)
	svc.setName(name)
	svc.setStatus(false)
	svc.setControlStatus(false)
	svc.setBInit(qMaxPu)
	svc.setBLimit(new LimitType(qMaxPu, qMinPu))
	svc.setVSpecified(1.0)
	return svc
}

// FIXED switched capacitors / reactors (start OFF) + FIXED SVCs
addSwitchedCapacitor("Bus7", "SwithedBank7-1", 0.60)
addSwitchedCapacitor("Bus8", "SwithedBank8-1", 0.70)
addSwitchedCapacitor("Bus8", "SwithedBank8-2", 0.50)
addSwitchedCapacitor("Bus20", "SwithedBank20-1", 0.60)
addSwitchedCapacitor("Bus20", "SwithedBank20-2", 0.40)

addSwitchedReactor("Bus24", "SwithedBank24-1", -0.50)
addSwitchedReactor("Bus24", "SwithedBank24-2", -0.40)
addSwitchedReactor("Bus26", "SwithedBank26-1", -0.40)

addStaticVarCompensator("Bus12", "SVC-12", 0.40, -0.20)
addStaticVarCompensator("Bus25", "SVC-25", 0.50, -0.95)
