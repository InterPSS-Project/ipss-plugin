package org.interpss.fadapter.psse;

import com.interpss.dstab.renewable.Reeca1Model;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.apache.commons.math3.complex.Complex;

import com.interpss.dstab.dynLoad.LD1PAC;
import com.interpss.dstab.dynLoad.CompressorLoad;
import org.interpss.dstab.dynLoad.Perc1Data;
import com.interpss.dstab.dynLoad.Cmldznu2Data;
import com.interpss.dstab.dynLoad.IeelLoadData;
import com.interpss.dstab.dynLoad.IeelLoadCharacteristic;
import org.interpss.dstab.dynLoad.impl.Perc1Model;
import com.interpss.dstab.dynLoad.impl.Cmldznu2Model;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.dyr.DynamicModelCatalog;
import org.interpss.fadapter.psse.dyr.DynamicModelImportReport;
import org.interpss.fadapter.psse.dyr.DynamicModelImportStatus;
import org.interpss.fadapter.psse.dyr.DynamicModelSupportStatus;
import org.interpss.fadapter.psse.dyr.PsseDyrRecord;
import org.interpss.fadapter.psse.dyr.PsseDyrRecordReader;
import org.interpss.fadapter.psse.PsseGnetIdvProcessor.GeneratorKey;
import com.interpss.dstab.renewable.Reecb1Data;
import com.interpss.dstab.renewable.Reecc1Data;
import com.interpss.dstab.renewable.Reecd1Data;
import com.interpss.dstab.renewable.Reece1Data;
import com.interpss.dstab.renewable.Regfmb1Data;
import com.interpss.dstab.renewable.Reeca1Data;
import com.interpss.dstab.renewable.Dera1Data;
import com.interpss.dstab.renewable.Regca1Data;
import com.interpss.dstab.renewable.Regcb1Data;
import com.interpss.dstab.renewable.Regfma1Data;
import com.interpss.dstab.renewable.Repca1Data;
import com.interpss.dstab.renewable.Wtara1Data;
import com.interpss.dstab.renewable.Wtdta1Data;
import com.interpss.dstab.renewable.Wtdtb1Data;
import com.interpss.dstab.renewable.Wtpta1Data;
import com.interpss.dstab.renewable.Wtptb1Data;
import com.interpss.dstab.renewable.WtgwgoaData;
import com.interpss.dstab.renewable.WtgibffraData;
import com.interpss.dstab.renewable.Wttqa1Data;
import com.interpss.dstab.svc.Csvgn5Data;
import com.interpss.dstab.svc.Svsmo1t2Data;
import com.interpss.dstab.svc.Svsmo1t2Data.MssDevice;
import com.interpss.dstab.mach.model.GenqecData;
import com.interpss.dstab.mach.model.Cimtr4Data;
import com.interpss.dstab.mach.model.GenqejData;
import com.interpss.dstab.mach.model.Gentpj1Data;
import com.interpss.dstab.mach.model.GentraData;
import com.interpss.dstab.mach.ieeevc.IeeeVcData;
import com.interpss.dstab.mach.model.Wt1g1Data;
import com.interpss.dstab.mach.model.Wt2g1Data;
import com.interpss.dstab.mach.model.Wt2e1Data;
import com.interpss.dstab.mach.model.Wt3g1Data;
import com.interpss.dstab.mach.model.Gewtgcu1Data;
import com.interpss.dstab.mach.model.Gewtecu1Data;
import com.interpss.dstab.mach.model.Gewt2mu1Data;
import com.interpss.dstab.mach.model.Gewtaru1Data;
import com.interpss.dstab.mach.model.Gewtgdu1Data;
import com.interpss.dstab.mach.model.Gewtptu1Data;
import com.interpss.dstab.mach.model.Reaxbu1Data;
import com.interpss.dstab.mach.model.Plntbu1Data;
import com.interpss.dstab.mach.model.Wt3g2Data;
import com.interpss.dstab.mach.model.Wt4g1Data;
import com.interpss.dstab.mach.model.Wt4e1Data;
import com.interpss.dstab.mach.model.Wt3e1Data;
import com.interpss.dstab.mach.model.Wt3t1Data;
import com.interpss.dstab.mach.model.Wt3p1Data;
import com.interpss.dstab.mach.model.Wt12t1Data;
import com.interpss.dstab.mach.model.Wt12a1Data;
import com.interpss.dstab.mach.model.Wt12a1bData;
import org.interpss.dstab.relay.FrqtpatRelayModel;
import org.interpss.dstab.relay.GeneratorTripRelayData;
import org.interpss.dstab.relay.Lds3blRelayModel;
import com.interpss.dstab.relay.model.LoadSheddingStage;
import org.interpss.dstab.relay.Lvs3blRelayModel;
import com.interpss.dstab.relay.model.StagedLoadSheddingRelayData;
import org.interpss.dstab.relay.VtgtpatRelayModel;
import com.interpss.dstab.controller.pss.st2cut.St2cutData;
import com.interpss.dstab.controller.pss.st2cut.St2cutStabilizer;
import com.interpss.dstab.controller.pss.ieeest.IeeestData;
import com.interpss.dstab.controller.pss.ieeest.IeeestStabilizer;
import com.interpss.dstab.controller.gov.ggov1.PsseGgov1GovernorData;
import com.interpss.dstab.controller.gov.h6e.PsseH6eGovernorData;
import com.interpss.dstab.controller.gov.hyg3.PsseHyg3GovernorData;
import com.interpss.dstab.controller.gov.hygov.PsseHygovGovernorData;
import com.interpss.dstab.controller.gov.lcfb1.Lcfb1Data;
import com.interpss.dstab.controller.uel.uel1.Uel1Data;
import com.interpss.dstab.controller.uel.uel2c.Uel2cData;
import com.interpss.dstab.controller.oel.oel2c.Oel2cData;
import com.interpss.dstab.controller.exc.ieee2005st4b.IEEE2005ST4BExciterData;
import com.interpss.dstab.controller.exc.scrx.ScrxData;
import com.interpss.dstab.controller.exc.sexs.SexsData;
import com.interpss.dstab.controller.exc.esac5a.Esac5aData;
import com.interpss.dstab.controller.exc.ac1c.Ac1cData;
import com.interpss.dstab.controller.exc.ac2c.Ac2cData;
import com.interpss.dstab.controller.exc.ac3c.Ac3cData;
import com.interpss.dstab.controller.exc.ac4c.Ac4cData;
import com.interpss.dstab.controller.exc.ac5c.Ac5cData;
import com.interpss.dstab.controller.exc.ac6c.Ac6cData;
import com.interpss.dstab.controller.exc.exac1.Exac1Data;
import com.interpss.dstab.controller.exc.esurry.EsurryData;
import com.interpss.dstab.controller.exc.exac1a.Exac1aData;
import com.interpss.dstab.controller.exc.exac2.Exac2Data;
import com.interpss.dstab.controller.exc.esac1a.Esac1aData;
import com.interpss.dstab.controller.exc.esac2a.Esac2aData;
import com.interpss.dstab.controller.exc.esac3a.Esac3aData;
import com.interpss.dstab.controller.exc.esac8b.Esac8bData;
import com.interpss.dstab.controller.exc.esac6a.Esac6aData;
import com.interpss.dstab.controller.exc.esac4a.Esac4aData;
import com.interpss.dstab.controller.exc.st1c.St1cData;
import com.interpss.dstab.controller.exc.st2c.St2cData;
import com.interpss.dstab.controller.exc.st3c.St3cData;
import com.interpss.dstab.controller.exc.st4c.St4cData;
import com.interpss.dstab.controller.exc.st5c.St5cData;
import com.interpss.dstab.controller.exc.exac4.Exac4Data;
import com.interpss.dstab.controller.exc.dc4b.Dc4bData;
import com.interpss.dstab.controller.exc.dc4c.Dc4cData;
import com.interpss.dstab.controller.exc.dc3a.Dc3aData;
import com.interpss.dstab.controller.exc.st6b.St6bData;
import com.interpss.dstab.controller.exc.st6c.St6cData;
import com.interpss.dstab.controller.exc.exeli.ExeliData;
import com.interpss.dstab.controller.exc.st7b.St7bData;
import com.interpss.dstab.controller.exc.st7c.St7cData;
import com.interpss.dstab.controller.exc.st8c.St8cData;
import com.interpss.dstab.controller.exc.st9c.St9cData;
import com.interpss.dstab.controller.exc.st10c.St10cData;
import com.interpss.dstab.controller.exc.esst2a.Esst2aData;
import com.interpss.dstab.controller.exc.exst2.Exst2Data;
import com.interpss.dstab.controller.exc.exst3.Exst3Data;
import com.interpss.dstab.controller.exc.st5b.St5bData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.interpss.common.exp.InterpssException;
import com.interpss.dstab.BaseDStabBus;
import com.interpss.dstab.BaseDStabNetwork;
import com.interpss.core.aclf.AclfBranch;
import com.interpss.core.aclf.AclfLoad;
import com.interpss.dstab.DStabGen;

/**
 * Direct PSS/E dynamic data file parser that bypasses the ODM XML intermediate layer.
 * Reads PSS/E dynamic model data and populates a BaseDStabNetwork via DStabNetworkBuilder.
 *
 * PSS/E dynamic data file format:
 *   Each record: IBUS 'TYPE' ID DATALIST /
 *   Records may span multiple lines; the '/' terminates a record.
 *   Lines starting with '/' or '//' are comments.
 */
public class PSSEDStabDirectParser {
    private static final Logger log = LoggerFactory.getLogger(PSSEDStabDirectParser.class);
    private static final String BUS_ID_PREFIX = "Bus";

    private final DStabNetworkBuilder builder;
    private final List<PsseDyrRecord> pendingWsieg1 = new ArrayList<>();
    private final List<PendingSt2cut> pendingSt2cut = new ArrayList<>();
    private final List<PendingIeeest> pendingIeeest = new ArrayList<>();
    private final List<PendingRepca1> pendingRepca1 = new ArrayList<>();
    private final List<PsseDyrRecord> pendingWtdtb1 = new ArrayList<>();
    private final List<PsseDyrRecord> pendingWtptb1 = new ArrayList<>();
    private final List<PsseDyrRecord> pendingWtgwgoa = new ArrayList<>();
    private final List<PsseDyrRecord> pendingWtgibffra = new ArrayList<>();
    private final List<PsseDyrRecord> pendingReece = new ArrayList<>();
    private final List<PsseDyrRecord> pendingRepcgfmc1 = new ArrayList<>();
    private final List<PsseDyrRecord> pendingRepcc = new ArrayList<>();
    private final List<PendingLcfb1> pendingLcfb1 = new ArrayList<>();
    private final List<PendingIeeeVc> pendingIeeeVc = new ArrayList<>();
    private final List<PendingUel1> pendingUel1 = new ArrayList<>();
    private final List<PendingUel2c> pendingUel2c = new ArrayList<>();
    private final List<PendingOel2c> pendingOel2c = new ArrayList<>();
    private final List<PsseDyrRecord> pendingOel3c = new ArrayList<>();
    private final List<PsseDyrRecord> pendingBasoel2 = new ArrayList<>();
    /** Declared documented model contract; loadability does not assert reference-tool parity. */
    public static final com.interpss.dstab.controller.oel.basoel2.Basoel2Kernel.TimerSemantics BASOEL2_TIMER_POLICY =
            com.interpss.dstab.controller.oel.basoel2.Basoel2Kernel.TimerSemantics.POWERWORLD_DOCUMENTED;
    private boolean strictImport;
    /** Pin a known native schema when legacy cardinality inference is not appropriate. */
    public enum Regfma1RecordFormat { AUTO_COMPATIBLE, NATIVE_PSSE_36_7, TEXAS2K_LEGACY }
    private Regfma1RecordFormat regfma1RecordFormat = Regfma1RecordFormat.AUTO_COMPATIBLE;
    private final Set<GeneratorKey> gnetRemovedGenerators = new HashSet<>();
    private final Set<GeneratorKey> modelRemovedGenerators = new HashSet<>();
    private final java.util.Map<GeneratorKey, Set<Integer>> modelRemovalTypes = new java.util.HashMap<>();
    private final Set<GeneratorKey> declaredElectricalGenerators = new java.util.HashSet<>();
    private DynamicModelImportReport lastImportReport = DynamicModelImportReport.empty();

    public PSSEDStabDirectParser(DStabNetworkBuilder builder) {
        this.builder = builder;
    }

    /** Enable or disable fail-fast coverage checking after a complete DYR import. */
    public PSSEDStabDirectParser setStrictImport(boolean strictImport) {
        this.strictImport = strictImport;
        return this;
    }

    private java.util.function.Function<PsseDyrRecord, java.util.Map<Integer,String>> parameterOverrides =
            record -> java.util.Map.of();
    private boolean ignoreMissingHosts=true;

    /** Retain a skip diagnostic for absent hosts; false restores coverage-failure reporting. */
    public PSSEDStabDirectParser setIgnoreMissingHosts(boolean ignore) {ignoreMissingHosts=ignore;return this;}

    /**
     * Explicit source-data corrections, indexed in {@link PsseDyrRecord#parameters()}.
     * The default preserves all entered data. Corrections cannot change identity,
     * allocation, or cardinality; normal validation still runs on effective data.
     * Every changed value is retained in the source-located import diagnostic.
     */
    public PSSEDStabDirectParser setDynamicModelParameterOverrides(
            java.util.function.Function<PsseDyrRecord, java.util.Map<Integer,String>> overrides) {
        parameterOverrides=java.util.Objects.requireNonNull(overrides,"overrides");return this;
    }

    private PsseDyrRecord applyParameterOverrides(PsseDyrRecord record,
            DynamicModelImportReport.Builder report) {
        var overrides=java.util.Objects.requireNonNull(parameterOverrides.apply(record),"parameter overrides");
        if(overrides.isEmpty())return record;
        String wrapper=record.fields().get(1).toUpperCase(Locale.ROOT);
        if(wrapper.startsWith("USR")&&!wrapper.equals("USRMDL")&&!wrapper.equals("USRBUS"))
            throw new IllegalArgumentException("Parameter overrides are not supported for wrapper "+wrapper);
        var fields=new ArrayList<>(record.fields());
        for(var entry:overrides.entrySet()) {
            int index=entry.getKey();
            if(index<0||index>=record.parameterCount())throw new IllegalArgumentException("Override parameter index out of range: "+index);
            // Wrapped records include allocation fields in parameters(); do
            // not allow an override to reinterpret the wrapper or its sizes.
            int firstData=record.fields().get(1).equalsIgnoreCase("USRMDL")?10:
                    record.fields().get(1).equalsIgnoreCase("USRBUS")?9:record.parameterOffset();
            if(record.parameterOffset()+index<firstData)throw new IllegalArgumentException("Cannot override wrapper allocation");
            String value=java.util.Objects.requireNonNull(entry.getValue(),"override value").trim();
            if(value.isEmpty()||!Double.isFinite(Double.parseDouble(value)))
                throw new IllegalArgumentException("Override must be a finite numeric parameter");
            fields.set(record.parameterOffset()+index,value);
        }
        var effective=new PsseDyrRecord(record.source(),record.startLine(),record.endLine(),record.rawText(),
                record.busNumber(),record.sourceModelName(),record.canonicalModelName(),record.deviceId(),fields,record.parameterOffset());
        report.recordParameterOverrides(record,effective);
        log.warn("Explicit dynamic parameter overrides at {}:{}",record.source(),record.startLine());
        return effective;
    }

    /** Normalize the documented active-power range before constructing REECA1.
     * This exchanges the entered bounds, without changing their magnitudes or
     * expanding them to the operating point. Runtime initialization owns that
     * separate accommodation. Preserve source text and report both values.
     */
    private PsseDyrRecord autoCorrectReeca1Limits(PsseDyrRecord record,
            DynamicModelImportReport.Builder report) {
        if(!record.canonicalModelName().equals("REECA1")
                ||record.parameterOffset()!=3||record.parameterCount()!=51)return record;
        double maximum=record.doubleParameter(31),minimum=record.doubleParameter(32);
        if(!Double.isFinite(maximum)||!Double.isFinite(minimum))
            throw new IllegalArgumentException("REECA1 Pmax/Pmin must be finite");
        if(maximum>=minimum)return record;
        var fields=new ArrayList<>(record.fields());
        fields.set(record.parameterOffset()+31,record.parameter(32));
        fields.set(record.parameterOffset()+32,record.parameter(31));
        var effective=new PsseDyrRecord(record.source(),record.startLine(),record.endLine(),record.rawText(),
                record.busNumber(),record.sourceModelName(),record.canonicalModelName(),record.deviceId(),fields,record.parameterOffset());
        report.recordAutomaticParameterCorrections(record,effective);
        log.warn("REECA1 at {}:{}: automatically swapped Pmax={} and Pmin={}",
                record.source(),record.startLine(),maximum,minimum);
        return effective;
    }

    /** AUTO retains existing Texas2k imports but identifies their distinct layout in the report. */
    public PSSEDStabDirectParser setRegfma1RecordFormat(Regfma1RecordFormat format) {
        regfma1RecordFormat = java.util.Objects.requireNonNull(format,"format");
        return this;
    }

    /** Identify generator records made intentionally non-applicable by GNET. */
    public PSSEDStabDirectParser setGnetRemovedGenerators(Collection<GeneratorKey> keys) {
        gnetRemovedGenerators.clear();
        if (keys != null) gnetRemovedGenerators.addAll(keys);
        return this;
    }

    /** Identify complete dynamic stacks removed by BAT_PLMOD_REMOVE type 1. */
    public PSSEDStabDirectParser setModelRemovedGenerators(Collection<GeneratorKey> keys) {
        modelRemovedGenerators.clear();
        if (keys != null) modelRemovedGenerators.addAll(keys);
        return this;
    }

    /** Apply slot-specific preprocessing without removing the generator or its other controls. */
    public PSSEDStabDirectParser setModelRemovalDirectives(
            Collection<PsseModelRemoveIdvProcessor.Directive> directives) {
        modelRemovalTypes.clear();
        if (directives != null) for (var directive : directives)
            modelRemovalTypes.computeIfAbsent(directive.generator(), ignored -> new HashSet<>())
                    .add(directive.modelType());
        return this;
    }

    /** Report for the most recent import, including source line and disposition per record. */
    public DynamicModelImportReport getLastImportReport() {
        return lastImportReport;
    }

    public BaseDStabNetwork<?, ?> parseDynFile(String dynFilePath) throws InterpssException {
        String fileName = Path.of(dynFilePath).getFileName().toString()
                .toLowerCase(Locale.ROOT);
        if (fileName.endsWith(".dyd")) {
            throw new InterpssException("GE PSLF .dyd is not PSS/E DYR input: "
                    + dynFilePath);
        }
        try {
            parseDynData(PsseDyrRecordReader.read(Path.of(dynFilePath)), dynFilePath);
        } catch (IOException e) {
            throw new InterpssException("Error reading dynamic file: " + dynFilePath + " - " + e.toString());
        } catch (IllegalArgumentException e) {
            throw new InterpssException("Invalid dynamic file: " + dynFilePath + " - " + e.getMessage());
        }
        return builder.getBaseDStabNetwork();
    }

    private void parseDynData(List<PsseDyrRecord> records, String source) throws InterpssException {
        declaredElectricalGenerators.clear();
        for (var record : records) {
            if (record.canonicalModelName().startsWith("REEC")
                    || DynamicModelCatalog.find(record.canonicalModelName()).map(model -> model.category()
                    == org.interpss.fadapter.psse.dyr.DynamicModelCategory.ELECTRICAL_CONTROLLER).orElse(false))
                declaredElectricalGenerators.add(targetGeneratorKey(record));
        }
        pendingWsieg1.clear();
        pendingSt2cut.clear();
        pendingIeeest.clear();
        pendingRepca1.clear();
        pendingWtdtb1.clear();
        pendingWtptb1.clear();
        pendingWtgwgoa.clear();
        pendingWtgibffra.clear();
        pendingReece.clear();
        pendingLcfb1.clear();
        pendingRepcgfmc1.clear();
        pendingRepcc.clear();
        pendingIeeeVc.clear();
        pendingUel1.clear();
        pendingUel2c.clear();
        pendingOel2c.clear();
        pendingOel3c.clear();
        pendingBasoel2.clear();
        shadowedLoadDefaults.clear();inactiveLoadRelays.clear();loadScopeDiagnostics.clear();
        DynamicModelImportReport.Builder report = DynamicModelImportReport.builder(source);
        if(ignoreMissingHosts)report.ignoreMissingHosts(this::missingRequiredHost);
        var hybridRecords=new ArrayList<PsseDyrRecord>();
        var removedHybrid=new java.util.LinkedHashMap<PsseDyrRecord,DynamicModelImportStatus>();
        // Establish converter/electrical hosts before mechanical and auxiliary
        // controllers. Resolve specific load characteristics before zone defaults,
        // then area defaults. DYR order must never let a broad assignment claim
        // an explicitly modeled source or create two injections for one load.
        // Stable sorting preserves order within each remaining family.
        var orderedRecords=new ArrayList<>(records);
        orderedRecords.sort(java.util.Comparator.comparingInt(r->(r.canonicalModelName().equals("REGCA1")||r.canonicalModelName().equals("REGCB1")
                || r.canonicalModelName().equals("REGCAU2") || r.canonicalModelName().equals("REGCC"))?0:
                r.canonicalModelName().equals("REECA1")?1:r.canonicalModelName().equals("CMLDZNU2")?3:
                r.canonicalModelName().equals("IEELAR")?4:2));
        for (PsseDyrRecord record : orderedRecords) {
            try {
                String type = record.canonicalModelName();
                GeneratorKey key = targetGeneratorKey(record);
                boolean generatorTarget = !record.hasNamedTarget() && !type.equals("HPLNTDU") && DynamicModelCatalog.find(type)
                        .map(model -> model.category() != org.interpss.fadapter.psse.dyr.DynamicModelCategory.LOAD_CHARACTERISTIC
                                && model.category() != org.interpss.fadapter.psse.dyr.DynamicModelCategory.LOAD_PROTECTION
                                && model.category() != org.interpss.fadapter.psse.dyr.DynamicModelCategory.SWITCHED_SHUNT)
                        .orElse(true);
                if (generatorTarget && gnetRemovedGenerators.contains(key)) {
                    if(type.equals("REAXDU"))removedHybrid.put(record,DynamicModelImportStatus.SKIPPED_GNET);
                    report.add(record, DynamicModelImportStatus.SKIPPED_GNET,
                            "generator intentionally removed by GNET preprocessing");
                    continue;
                }
                Set<Integer> removedSlots = modelRemovalTypes.getOrDefault(key, Set.of());
                if (generatorTarget && (modelRemovedGenerators.contains(key) || removedSlots.contains(1))) {
                    if(type.equals("REAXDU"))removedHybrid.put(record,DynamicModelImportStatus.SKIPPED_MODEL_REMOVE);
                    report.add(record, DynamicModelImportStatus.SKIPPED_MODEL_REMOVE,
                            "dynamic stack intentionally removed by BAT_PLMOD_REMOVE type 1");
                    continue;
                }
                int removalType = PsseModelRemoveIdvProcessor.modelType(record);
                if (generatorTarget && removalType != 0 && removedSlots.contains(removalType)) {
                    report.add(record, DynamicModelImportStatus.SKIPPED_MODEL_REMOVE,
                            "model intentionally removed by BAT_PLMOD_REMOVE type " + removalType);
                    continue;
                }
                if(org.interpss.fadapter.psse.dyr.HplntdImporter.recognizes(record)){
                    hybridRecords.add(record);continue;
                }
                if (type.equals("CHVDC2") || type.equals("CHVDC2U1")) {
                    try {
                        var parameters = org.interpss.fadapter.psse.dyr.Chvdc2RecordMapper.prepare(record);
                        com.interpss.dstab.hvdc.model.Chvdc2DyrModel.attach(builder.getBaseDStabNetwork(), parameters);
                        report.add(record, DynamicModelImportStatus.ATTACHED,
                                "Named-link runtime retained; solved-network preparation occurs at dynamic initialization; general trajectory qualification remains open");
                    } catch (IllegalArgumentException invalid) {
                        report.add(record, DynamicModelImportStatus.REJECTED, invalid.getMessage());
                    }
                    continue;
                }
                if (record.hasNamedTarget() && record.fields().get(1).equalsIgnoreCase("USRDCL")) {
                    report.add(record, DynamicModelImportStatus.UNSUPPORTED,
                            "User DC-link model requires an exact named-link runtime; generator aliases cannot be used");
                    continue;
                }
                if (!hasExpectedParameterCount(record)) {
                    report.add(record, DynamicModelImportStatus.REJECTED,
                            rejectionMessage(type, record));
                    continue;
                }
                String missingTarget = missingCatalogTarget(record);
                if (missingTarget != null) {
                    report.add(record, DynamicModelImportStatus.MISSING_TARGET, missingTarget);
                    continue;
                }
                record=applyParameterOverrides(record,report);
                record=autoCorrectReeca1Limits(record,report);
                // IEEET1 Switch=1 selects IEEET2 in the reference model
                // library. Preserve record cardinality, but never discard a
                // selector and attach different equations under the same name.
                if (type.equals("IEEET1")) {
                    double selector;
                    try { selector = record.doubleParameter(9); }
                    catch (IllegalArgumentException invalid) {
                        report.add(record, DynamicModelImportStatus.REJECTED, invalid.getMessage());
                        continue;
                    }
                    if (!Double.isFinite(selector)) {
                        report.add(record, DynamicModelImportStatus.REJECTED, "IEEET1 Switch must be finite");
                        continue;
                    }
                    if (selector != 0) {
                        report.add(record, DynamicModelImportStatus.UNSUPPORTED,
                                "IEEET1 requires Switch=0; Switch=1 selects unsupported IEEET2; other nonzero selectors are unqualified");
                        continue;
                    }
                }
                boolean deferred = type.equals("WSIEG1") || type.equals("ST2CUT") || type.equals("IEEEST")
                        || type.equals("REPCA1") || type.equals("REPCC") || type.equals("REPCGFMC1U") || type.equals("REECE") || type.equals("LCFB1")
                        || type.equals("IEEEVC") || type.equals("UEL1")
                        || type.equals("OEL2C") || type.equals("UEL2C") || type.equals("OEL3C") || type.equals("BASOEL2")
                        || type.equals("WTDTB1") || type.equals("WTPTB1") || type.equals("WTGWGOA") || type.equals("WTGIBFFRA");
                if (processModelRecord(type, record.fields().toArray(String[]::new), record)) {
                    if (!deferred) report.add(record, attachedStatus(record),
                            attachedMessage(record));
                } else {
                    report.addAttachment(record, rejectedStatus(type), rejectionMessage(type, record));
                }
            } catch (Exception e) {
                log.warn("Error processing dynamic record at {}:{}: {}",
                        record.source(), record.startLine(), e.getMessage());
                report.add(record, DynamicModelImportStatus.ERROR, e.getMessage());
            }
        }
        for(PsseDyrRecord record:pendingWsieg1) {
            try {
                boolean attached=procGovWsieg1(BUS_ID_PREFIX+record.busNumber(),record.deviceId(),record);
                report.addAttachment(record,attached?DynamicModelImportStatus.ATTACHED:DynamicModelImportStatus.REJECTED,
                        attached?"Exact extended steam governor with resolved shaft ownership":"WSIEG1 requires valid curves and available shaft machines");
            } catch(RuntimeException invalid) {report.add(record,DynamicModelImportStatus.REJECTED,invalid.getMessage());}
        }
        pendingWsieg1.clear();
        // Electrical controls must attach after their converter but before
        // deferred plant controls, regardless of source-record ordering.
        for(PsseDyrRecord record:pendingReece) {
            try {
                boolean attached=procReece(BUS_ID_PREFIX+record.busNumber(),record.deviceId(),record);
                report.addAttachment(record,attached?DynamicModelImportStatus.ATTACHED:DynamicModelImportStatus.REJECTED,
                        attached?"PSS/E 36.7 standard REECE: eight ICONs/79 CONs; no inferred legacy aliases"
                                :"REECE requires standard native schema and active REGCA1/REGCB1 with an unused electrical-controller port");
            } catch(IllegalArgumentException failure) {
                report.add(record,DynamicModelImportStatus.REJECTED,failure.getMessage());
            } catch(RuntimeException failure) {
                report.add(record,DynamicModelImportStatus.ERROR,failure.getMessage());
            }
        }
        pendingReece.clear();
        // Attach after REGCA/REECA and mechanical auxiliary records, regardless
        // of the drivetrain record's position. Report the actual final outcome.
        for (PsseDyrRecord record : pendingWtdtb1) {
            try {
                boolean attached = procWtdtb1(BUS_ID_PREFIX + record.busNumber(),
                        record.deviceId(), record);
                report.addAttachment(record, attached ? DynamicModelImportStatus.ATTACHED
                        : DynamicModelImportStatus.REJECTED, attached
                        ? "PSS/E 36.7 WTDTB1 convention; native six-CON or exact legacy allocation"
                        : "WTDTB1 requires an exact schema, REGCA1/REECA1 host and no existing drive train");
            } catch (RuntimeException failure) {
                report.add(record, DynamicModelImportStatus.ERROR, failure.getMessage());
            }
        }
        pendingWtdtb1.clear();
        for(PsseDyrRecord record:pendingWtptb1) {
            try {
                boolean attached=procWtptb1(BUS_ID_PREFIX+record.busNumber(),record.deviceId(),record);
                report.addAttachment(record,attached?DynamicModelImportStatus.ATTACHED:DynamicModelImportStatus.REJECTED,
                        attached?"PSS/E 36.7 WTPTB1 fourteen-CON or exact legacy allocation"
                                :"WTPTB1 requires an exact schema and complete compatible wind stack with no existing pitch controller");
            } catch(RuntimeException failure) {
                report.add(record,DynamicModelImportStatus.ERROR,failure.getMessage());
            }
        }
        pendingWtptb1.clear();
        for (PendingSt2cut pending : pendingSt2cut) {
            boolean attached = procPssSt2cut(pending.busId(), pending.genId(), pending.fields());
            report.addAttachment(pending.record(), attached ? DynamicModelImportStatus.ATTACHED
                    : DynamicModelImportStatus.REJECTED,
                    attached ? "" : "ST2CUT prerequisites or signal mode are unsupported");
        }
        pendingSt2cut.clear();
        for (PendingIeeest pending : pendingIeeest) {
            boolean attached = procPssIeeest(pending.busId(), pending.genId(), pending.fields());
            report.addAttachment(pending.record(), attached ? DynamicModelImportStatus.ATTACHED
                    : DynamicModelImportStatus.REJECTED,
                    attached ? "" : "IEEEST prerequisites, remote bus, or signal mode are unsupported");
        }
        pendingIeeest.clear();
        for (PendingRepca1 pending : pendingRepca1) {
            // Deferred validation must preserve the source-located report just
            // as immediate records do. Strict import still rejects this report.
            try {
                boolean attached = procRepca1(pending.busId(), pending.genId(), pending.fields());
                report.addAttachment(pending.record(), attached ? DynamicModelImportStatus.ATTACHED
                        : DynamicModelImportStatus.REJECTED,
                        attached ? attachedMessage(pending.record()) : "REPCA1 requires REGCA1/REEC or REGFMA1 on the same generator");
            } catch (IllegalArgumentException failure) {
                report.add(pending.record(), DynamicModelImportStatus.REJECTED, failure.getMessage());
            } catch (RuntimeException failure) {
                report.add(pending.record(), DynamicModelImportStatus.ERROR, failure.toString());
            }
        }
        pendingRepca1.clear();
        for(PsseDyrRecord record:pendingRepcgfmc1){
            try {
                boolean attached=procRepcgfmc1(BUS_ID_PREFIX+record.busNumber(),record.deviceId(),record);
                report.addAttachment(record,attached?DynamicModelImportStatus.ATTACHED:DynamicModelImportStatus.REJECTED,
                        attached?"Exact hybrid-plant wrapper; four references on REGFMC1U":"REPCGFMC1U requires exact allocation and an unused REGFMC1U plant port");
            } catch(RuntimeException failure){report.add(record,DynamicModelImportStatus.REJECTED,failure.getMessage());}
        }
        pendingRepcgfmc1.clear();
        for(PsseDyrRecord record:pendingRepcc){
            try{
                boolean attached=procRepcc(BUS_ID_PREFIX+record.busNumber(),record.deviceId(),record);
                report.addAttachment(record,attached?DynamicModelImportStatus.ATTACHED:DynamicModelImportStatus.REJECTED,
                        attached?"Exact standard REPCC schema and dedicated plant reference port"
                                :"REPCC requires REGCA1/REECA1, an unused plant port, positive integral gains, enabled control loops and disabled automatic shunt switching");
            }catch(RuntimeException failure){report.add(record,DynamicModelImportStatus.REJECTED,failure.getMessage());}
        }
        pendingRepcc.clear();
        for (PsseDyrRecord record : pendingWtgwgoa) {
            try {
                boolean attached = procWtgwgoa(BUS_ID_PREFIX + record.busNumber(), record.deviceId(), record);
                report.addAttachment(record, attached ? DynamicModelImportStatus.ATTACHED : DynamicModelImportStatus.REJECTED,
                        attached ? "PSS/E 36.7 WTGWGOA eight-CON or exact legacy allocation; native recovery convention"
                                : "WTGWGOA requires an exact schema and REGCA1/REGCB1 plus REEC host without an existing weak-grid option");
            } catch (RuntimeException failure) {
                report.add(record, DynamicModelImportStatus.ERROR, failure.getMessage());
            }
        }
        pendingWtgwgoa.clear();
        for (PsseDyrRecord record : pendingWtgibffra) {
            try {
                boolean attached = procWtgibffra(BUS_ID_PREFIX + record.busNumber(), record.deviceId(), record);
                report.addAttachment(record, attached ? DynamicModelImportStatus.ATTACHED : DynamicModelImportStatus.REJECTED,
                        attached ? "WTGIBFFRA native one-ICON/45-CON schema; published WECC recovery equation"
                                : "WTGIBFFRA requires standard native schema and REGCA1/REGCB1 with an unused REECD Paux host");
            } catch (RuntimeException failure) {
                report.add(record, DynamicModelImportStatus.ERROR, failure.getMessage());
            }
        }
        pendingWtgibffra.clear();
        for (PendingLcfb1 pending : pendingLcfb1) {
            boolean attached = procLcfb1(pending.busId(), pending.genId(), pending.fields());
            report.addAttachment(pending.record(), attached ? DynamicModelImportStatus.ATTACHED
                    : DynamicModelImportStatus.REJECTED,
                    attached ? "" : "LCFB1 requires a loaded machine and turbine governor");
        }
        pendingLcfb1.clear();
        for (PendingIeeeVc pending : pendingIeeeVc) {
            boolean attached = procIeeeVc(pending.busId(), pending.genId(), pending.fields());
            report.addAttachment(pending.record(), attached ? DynamicModelImportStatus.ATTACHED
                    : DynamicModelImportStatus.REJECTED,
                    attached ? "" : "IEEEVC requires a compatible loaded machine");
        }
        pendingIeeeVc.clear();
        for (PendingUel1 pending : pendingUel1) {
            boolean attached = procUel1(pending.busId(), pending.genId(), pending.fields());
            report.addAttachment(pending.record(), attached ? DynamicModelImportStatus.ATTACHED
                    : DynamicModelImportStatus.REJECTED,
                    attached ? "" : "UEL1 requires a compatible loaded exciter");
        }
        pendingUel1.clear();
        for (PendingUel2c pending : pendingUel2c) {
            try {
                boolean attached = procUel2c(pending.busId(), pending.genId(), pending.fields());
                report.addAttachment(pending.record(), attached ? DynamicModelImportStatus.ATTACHED
                        : DynamicModelImportStatus.REJECTED,
                        attached ? "" : "UEL2C requires a compatible loaded exciter");
            } catch (IllegalArgumentException failure) {
                report.add(pending.record(), DynamicModelImportStatus.REJECTED, failure.getMessage());
            } catch (RuntimeException failure) {
                report.add(pending.record(), DynamicModelImportStatus.ERROR, failure.toString());
            }
        }
        pendingUel2c.clear();
        for (PendingOel2c pending : pendingOel2c) {
            boolean attached = procOel2c(pending.busId(), pending.genId(), pending.fields());
            report.addAttachment(pending.record(), attached ? DynamicModelImportStatus.ATTACHED
                    : DynamicModelImportStatus.REJECTED,
                    attached ? "" : "OEL2C requires a compatible loaded exciter");
        }
        pendingOel2c.clear();
        org.interpss.fadapter.psse.dyr.HplntdImporter.attach(builder,hybridRecords,removedHybrid,report);
        for(PsseDyrRecord pending:pendingOel3c) {
            try {
                boolean attached=procOel3c(pending);
                report.add(pending,attached?DynamicModelImportStatus.ATTACHED:DynamicModelImportStatus.REJECTED,
                    attached?"Exact OEL3C standard record with compatible summation port":
                        "OEL3C requires an unoccupied compatible summation-point exciter; takeover/disabled ports are rejected");
            }catch(IllegalArgumentException failure){report.add(pending,DynamicModelImportStatus.REJECTED,failure.getMessage());}
            catch(RuntimeException failure){report.add(pending,DynamicModelImportStatus.ERROR,failure.getMessage());}
        }
        pendingOel3c.clear();
        for(PsseDyrRecord pending:pendingBasoel2) {
            try {
                boolean attached=procBasoel2(pending);
                report.add(pending,attached?DynamicModelImportStatus.ATTACHED:DynamicModelImportStatus.REJECTED,
                    attached?"BASOEL2 3-selector/12-constant record; timer policy "+BASOEL2_TIMER_POLICY+
                        "; documented implementation is loadable, reference-tool/coupled trajectory acceptance remains open":
                        "BASOEL2 requires an unoccupied compatible AC1C summation port; takeover/disabled ports are rejected");
            }catch(IllegalArgumentException failure){report.add(pending,DynamicModelImportStatus.REJECTED,failure.getMessage());}
            catch(RuntimeException failure){report.add(pending,DynamicModelImportStatus.ERROR,failure.getMessage());}
        }
        pendingBasoel2.clear();
        lastImportReport = report.build();
        log.info("Dynamic model import: {}", lastImportReport.failureSummary());
        if (strictImport && !lastImportReport.isStrictlyComplete()) {
            throw new InterpssException("Strict DYR import failed: " + lastImportReport.failureSummary());
        }
    }

    private boolean hasExpectedParameterCount(PsseDyrRecord record) {
        if (record.sourceModelName().equals("H6E1")) return record.parameterCount() == 63;
        if (record.sourceModelName().equals("OEL3CU")) return record.parameterCount() == 18;
        if (record.sourceModelName().equals("OEL3C")) return record.parameterCount() == 12;
        if (record.canonicalModelName().equals("REGFMA1")) {
            if (regfma1RecordFormat == Regfma1RecordFormat.NATIVE_PSSE_36_7)
                return record.parameterCount() == 20;
            if (regfma1RecordFormat == Regfma1RecordFormat.TEXAS2K_LEGACY)
                return record.parameterCount() == 19;
        }
        return DynamicModelCatalog.find(record.canonicalModelName())
                .map(model -> model.recordSchema().accepts(record.parameterCount()))
                .orElse(true);
    }

    @SuppressWarnings("unchecked")
    /** Identify genuinely absent parents after all deferred attachment passes.
     * A present but unsupported controller/port remains a rejection to fix,
     * rather than being mislabeled as an absent host.
     */
    private String missingRequiredHost(PsseDyrRecord record) {
        try {
            if(!hasExpectedParameterCount(record))return null;
            String missing=missingCatalogTarget(record);if(missing!=null)return missing;
            if(record.hasNamedTarget())return null;
            var net=builder.getBaseDStabNetwork();String type=record.canonicalModelName();
            if(type.equals("PLNTBU1")) {
                int remote=record.intParameter(6);
                if(remote!=0&&net.getDStabBus(BUS_ID_PREFIX+Math.abs(remote))==null)
                    return "regulated bus "+Math.abs(remote)+" is absent";
                int from=record.intParameter(7),to=record.intParameter(8);
                if((from!=0||to!=0)&&relayBranch(net,from,to,record.parameter(9))==null)
                    return "monitored branch "+from+"/"+to+"/"+record.parameter(9).trim()+" is absent";
                return null;
            }
            var descriptor=DynamicModelCatalog.find(type);if(descriptor.isEmpty())return null;
            var bus=net.getDStabBus(BUS_ID_PREFIX+record.busNumber());
            DStabGen gen=bus==null?null:(DStabGen)bus.getContributeGen(record.deviceId());
            if(gen==null)return null; // Physical absence was handled by the target mapper above.
            var machine=gen.getMach();var category=descriptor.get().category();
            switch(category) {
                case EXCITER,GOVERNOR,STABILIZER,COMPENSATOR,UNDER_EXCITATION_LIMITER,OVER_EXCITATION_LIMITER -> {
                    if(machine==null)return "loaded synchronous-machine host is absent at "+bus.getId()+"/"+gen.getId();
                    if((category==org.interpss.fadapter.psse.dyr.DynamicModelCategory.UNDER_EXCITATION_LIMITER
                            ||category==org.interpss.fadapter.psse.dyr.DynamicModelCategory.OVER_EXCITATION_LIMITER)
                            &&machine.getExciter()==null)return "loaded exciter host is absent at "+bus.getId()+"/"+gen.getId();
                }
                default -> { }
            }
            if(type.equals("LCFB1")&&(machine==null||machine.getGovernor()==null))
                return "loaded machine/turbine-governor host is absent at "+bus.getId()+"/"+gen.getId();
            if(category==org.interpss.fadapter.psse.dyr.DynamicModelCategory.ELECTRICAL_CONTROLLER
                    ||category==org.interpss.fadapter.psse.dyr.DynamicModelCategory.PLANT_CONTROLLER
                    ||category==org.interpss.fadapter.psse.dyr.DynamicModelCategory.DRIVE_TRAIN
                    ||category==org.interpss.fadapter.psse.dyr.DynamicModelCategory.PITCH_CONTROLLER
                    ||category==org.interpss.fadapter.psse.dyr.DynamicModelCategory.TORQUE_CONTROLLER
                    ||category==org.interpss.fadapter.psse.dyr.DynamicModelCategory.AERODYNAMIC_CONTROLLER) {
                var device=gen.getDynamicGenDevice();
                if(device==null)return "loaded converter/machine host is absent at "+bus.getId()+"/"+gen.getId();
                com.interpss.dstab.renewable.RenewableElectricalController electrical=
                        device instanceof com.interpss.dstab.renewable.Regca1Model r?r.getActiveElectricalController():
                        device instanceof com.interpss.dstab.renewable.Regcb1Model r?r.getActiveElectricalController():
                        device instanceof com.interpss.dstab.renewable.RegccModel r?r.getActiveElectricalController():null;
                if(device instanceof com.interpss.dstab.renewable.RenewableConverterHost&&!type.startsWith("REEC")
                        &&(electrical==null||electrical instanceof com.interpss.dstab.renewable.ConverterCurrentCommands))
                    return "loaded electrical-controller host is absent at "+bus.getId()+"/"+gen.getId();
            }
            return null;
        }catch(IllegalArgumentException invalid) {return null;}
    }

    private String missingCatalogTarget(PsseDyrRecord record) {
        var descriptor = DynamicModelCatalog.find(record.canonicalModelName());
        if (descriptor.isEmpty()) return null;
        // Named FACTS identity and remote-bus validation are atomic with builder
        // attachment. A bus-number lookup would invent an invalid Bus0 owner.
        if (record.hasNamedTarget() || record.canonicalModelName().equals("CDC6T")) return null;
        if (record.canonicalModelName().equals("TIOCR1")) {
            int loadBus=Integer.parseInt(record.fields().get(6));
            String loadId=record.fields().get(7);
            if(loadBus!=0 && (loadId.equals("*") || loadId.equals("#"))) {
                var host=builder.getBaseDStabNetwork().getDStabBus(BUS_ID_PREFIX+loadBus);
                if(host==null || host.getContributeLoad(loadId)==null)
                    return "TIOCR1 exact load target does not exist; native import does not expand wildcard load IDs";
            }
            return relayBranch(builder.getBaseDStabNetwork(),record.busNumber(),
                    Integer.parseInt(record.fields().get(2)),record.fields().get(3)) == null
                    ? "TIOCR1 monitored branch does not exist" : null;
        }
        if (record.canonicalModelName().equals("IEELAR")) {
            return ieelTargets(record).isEmpty()
                    ? "no active load matches IEELAR area " + record.busNumber()
                            + " and load id " + record.deviceId()
                    : null;
        }
        if (record.canonicalModelName().equals("CMLDZNU2")) {
            return cmldznu2Targets(record).isEmpty()
                    ? "no active load matches CMLDZNU2 zone " + record.busNumber()
                            + " and load id " + record.deviceId()
                    : null;
        }
        if (record.canonicalModelName().equals("PLNTBU1")) {
            String busId = BUS_ID_PREFIX + record.busNumber();
            return builder.getBaseDStabNetwork().getDStabBus(busId) == null
                    ? "target bus " + busId + " does not exist" : null;
        }
        if (descriptor.get().category()
                == org.interpss.fadapter.psse.dyr.DynamicModelCategory.GENERATOR_PROTECTION) {
            String monitoredBusId = BUS_ID_PREFIX + Math.abs(Integer.parseInt(record.deviceId()));
            BaseDStabBus<?, ?> monitoredBus = builder.getBaseDStabNetwork().getDStabBus(monitoredBusId);
            if (monitoredBus == null) return "monitoring bus " + monitoredBusId + " does not exist";
            String targetBusId = BUS_ID_PREFIX + Math.abs(record.intParameter(0));
            BaseDStabBus<?, ?> targetBus = builder.getBaseDStabNetwork().getDStabBus(targetBusId);
            if (targetBus == null) return "target bus " + targetBusId + " does not exist";
            // Embedded quoted IDs use the same padding-free identity as the
            // generator's main record ID. Keep the source spelling in metadata.
            String targetId = record.parameter(1).trim();
            return targetBus.getContributeGen(targetId) == null
                    ? "target generator " + targetBusId + "/" + targetId + " does not exist" : null;
        }
        String busId = BUS_ID_PREFIX + record.busNumber();
        BaseDStabBus<?, ?> bus = builder.getBaseDStabNetwork().getDStabBus(busId);
        if (bus == null) return "target bus " + busId + " does not exist";
        if (record.canonicalModelName().equals("WT12A1B") && record.deviceId().equals("*")) {
            return bus.getContributeGenList().size() == 1 ? null
                    : "WT12A1B requires exactly one generator at " + busId;
        }
        if (descriptor.get().category() == org.interpss.fadapter.psse.dyr.DynamicModelCategory.LOAD_CHARACTERISTIC
                || descriptor.get().category() == org.interpss.fadapter.psse.dyr.DynamicModelCategory.LOAD_PROTECTION) {
            boolean wildcard = record.deviceId().equals("*") || record.deviceId().equals("#");
            return (!wildcard && bus.getContributeLoad(record.deviceId()) == null)
                    || (wildcard && bus.getContributeLoadList().isEmpty())
                    ? "target load " + busId + "/" + record.deviceId() + " does not exist" : null;
        }
        if (descriptor.get().category()
                == org.interpss.fadapter.psse.dyr.DynamicModelCategory.SWITCHED_SHUNT) {
            if (record.sourceModelName().equals("SVSMO1T2")) {
                return bus.getFirstSwitchedShunt(true) == null
                        ? "target bus " + busId + " has no active switched shunt" : null;
            }
            boolean found = bus.getSwitchedShuntList().stream()
                    .anyMatch(shunt -> record.deviceId().equals(shunt.getId()));
            return found ? null : "target switched shunt " + busId + "/"
                    + record.deviceId() + " does not exist";
        }
        DStabGen gen = (DStabGen) bus.getContributeGen(record.deviceId());
        return gen == null ? "target generator " + busId + "/" + record.deviceId()
                + " does not exist" : null;
    }

    private boolean processModelRecord(String type, String[] fields, PsseDyrRecord record)
            throws InterpssException {
        if (fields.length < 3) return false;

        String busId = BUS_ID_PREFIX + record.busNumber();
        String genId = record.deviceId();
        if (type.equals("WT12A1B") && genId.equals("*")) {
            BaseDStabBus<?, ?> bus = builder.getBaseDStabNetwork().getDStabBus(busId);
            if (bus == null || bus.getContributeGenList().size() != 1) return false;
            genId = ((DStabGen) bus.getContributeGenList().get(0)).getId();
        }

        switch (type) {
            case "CDC6T":
                return builder.addCdc6t(org.interpss.fadapter.psse.dyr.Cdc6tRecordMapper.prepare(record)) != null;
            case "SVSMO3T2":
                return procSvsmo3t2(record);
            case "IEELBL":
            case "IEELAR":
                return procIeel(type, record);
            case "PERC1":
                return procPerc1(busId, genId, fields);
            case "TIOCR1":
                return procTiocr1(record);
            case "CMLDBLU1":
                return procCmldblu1(record);
            case "CMLDZNU2":
                return procCmldznu2(record);
            case "IEEEVC":
                pendingIeeeVc.add(new PendingIeeeVc(busId, genId, fields.clone(), record));
                return true;
            case "UEL1":
                pendingUel1.add(new PendingUel1(busId, genId, fields.clone(), record));
                return true;
            case "UEL2C":
                pendingUel2c.add(new PendingUel2c(busId, genId, fields.clone(), record));
                return true;
            case "OEL2C":
                pendingOel2c.add(new PendingOel2c(busId, genId, fields.clone(), record));
                return true;
            case "OEL3C":
                pendingOel3c.add(record);return true;
            case "BASOEL2":
                pendingBasoel2.add(record);return true;
            case "GENCLS":
                return procGencls(busId, genId, fields);
            case "GENROU":
            case "GENROE":
                return procGenrou(busId, genId, fields, record.sourceModelName().equals("GENROE"));
            case "GENQEC":
                return procGenqec(busId, genId, record);
            case "GENQEJ":
                return procGenqej(busId, genId, record);
            case "GENTPJ1":
                return procGentpj1(busId, genId, fields);
            case "GENTRA":
                return procGentra(busId, genId, fields);
            case "CIMTR4":
                return procCimtr4(busId, genId, fields);
            case "WT1G1":
                return procWt1g1(busId, genId, fields);
            case "WT2G1":
                return procWt2g1(busId, genId, fields);
            case "WT2E1":
                return procWt2e1(busId, genId, fields);
            case "WT3G1":
                return procWt3g1(busId, genId, fields);
            case "GEWTGCU1":
                return procGewtgcu1(busId, genId, fields);
            case "GEWTECU1":
                return procGewtecu1(busId, genId, fields);
            case "GEWT2MU1":
                return procGewt2mu1(busId, genId, fields);
            case "GEWTARU1":
                return procGewtaru1(busId, genId, fields);
            case "GEWTGDU1":
                return procGewtgdu1(busId, genId, fields);
            case "GEWTPTU1":
                return procGewtptu1(busId, genId, fields);
            case "REAX3BU1":
                return procReax3bu1(busId, genId, fields);
            case "REAX4BU1":
                return procReax4bu1(busId, genId, fields);
            case "PLNTBU1":
                return procPlntbu1(busId, fields);
            case "WT3G2":
                return procWt3g2(busId, genId, fields);
            case "WT4G1":
                return procWt4g1(busId, genId, fields);
            case "WT4E1":
                return procWt4e1(busId, genId, fields);
            case "WT3E1":
                return procWt3e1(busId, genId, fields);
            case "WT3T1":
                return procWt3t1(busId, genId, fields);
            case "WT3P1":
                return procWt3p1(busId, genId, fields);
            case "WT12T1":
                return procWt12t1(busId, genId, fields);
            case "WT12A1":
                return procWt12a1(busId, genId, fields);
            case "WT12A1B":
                return procWt12a1b(busId, genId, record);
            case "GENSAL":
            case "GENSAE":
                return procGensal(busId, genId, fields, record.sourceModelName().equals("GENSAE"));
            case "IEEET1":
                return procExcIeeet1(busId, genId, fields);
            case "IEEEX1":
                return procExcIeeex1(busId, genId, fields);
            case "IEEEX2":
                return procExcIeeex2(busId, genId, fields);
            case "EXDC2":
                return procExcExdc2(busId, genId, fields);
            case "AC8B":
                return procExcAc8b(busId, genId, fields);
            case "ESAC8B":
                return procExcEsac8b(busId, genId, fields);
            case "AC8C":
                return procExcAc8c(busId, genId, fields);
            case "AC9C":
                return procExcAc9c(busId, genId, fields);
            case "AC11C":
                return procExcAc11c(busId, genId, fields);
            case "BBSEX1":
                return procExcBbsex1(busId, genId, fields);
            case "ESAC4A":
                return procExcEsac4a(busId, genId, fields);
            case "EXAC4":
                return procExcExac4(busId, genId, fields);
            case "DC4B":
                return procExcDc4b(record.sourceModelName(),busId,genId,fields);
            case "DC4C":
                return procExcDc4c(busId,genId,fields);
            case "DC3A":
                return procExcDc3a(record.sourceModelName(),busId,genId,fields);
            case "ST6B":
                return procExcSt6b(record.sourceModelName(),busId,genId,fields);
            case "ST6C":
                return procExcSt6c(busId,genId,fields);
            case "EXELI":
                return procExcExeli(busId, genId, fields);
            case "ST1C":
                return procExcSt1c(busId, genId, fields);
            case "ST2C":
                return procExcSt2c(busId, genId, fields);
            case "ST3C":
                return procExcSt3c(busId,genId,fields);
            case "ST4C":
                return procExcSt4c(busId, genId, fields);
            case "ST5C":
                return procExcSt5c(busId,genId,fields);
            case "ST7B":
                return procExcSt7b(busId,genId,fields);
            case "ST7C":
                return procExcSt7c(busId,genId,fields);
            case "ST8C":
                return procExcSt8c(busId,genId,fields);
            case "ST9C":
                return procExcSt9c(busId, genId, fields);
            case "ST10C":
                return procExcSt10c(busId, genId, fields);
            case "AC7B":
                return procExcAc7b(record.sourceModelName(), busId, genId, fields);
            case "REXSYS":
                return procExcRexsys(busId, genId, fields);
            case "IEEET4":
            case "EXDC4":
                return procExcIeeet4(type, busId, genId, fields);
            case "EXST1":
                return procExcExst1(busId, genId, fields);
            case "ESST1A":
                return procExcEsst1a(busId, genId, fields);
            case "ESST2A":
                return procExcEsst2a(busId, genId, fields);
            case "EXST2":
                return procExcExst2(busId, genId, fields);
            case "EXST3":
                return procExcExst3(busId, genId, fields);
            case "ST5B":
                return procExcSt5b(record.sourceModelName(), busId, genId, fields);
            case "EXPIC1": {
                double[] constants = new double[24];
                for (int i=0;i<constants.length;i++) constants[i]=record.doubleParameter(i);
                return builder.addExcExpic1(busId, genId,
                        com.interpss.dstab.controller.exc.expic1.Expic1Data.fromNativeParameters(constants)) != null;
            }
            case "EXAC1":
                return procExcExac1(busId, genId, fields);
            case "ESURRY":
            case "EXAC1M":
                return procExcEsurry(busId, genId, fields);
            case "EXAC1A":
                return procExcExac1a(busId, genId, fields);
            case "EXAC2":
                return procExcExac2(busId, genId, fields);
            case "ESAC1A":
                return procExcEsac1a(busId, genId, fields);
            case "AC1C":
                return procExcAc1c(busId, genId, fields);
            case "AC2C":
                return procExcAc2c(busId, genId, fields);
            case "AC3C":
                return procExcAc3c(busId, genId, fields);
            case "AC4C":
                return procExcAc4c(busId, genId, fields);
            case "AC5C":
                return procExcAc5c(busId, genId, fields);
            case "AC6C":
                return procExcAc6c(busId, genId, fields);
            case "AC7C":
                return procExcAc7c(busId, genId, fields);
            case "ESAC2A":
                return procExcEsac2a(busId, genId, fields);
            case "ESAC3A":
                return procExcEsac3a(busId, genId, fields);
            case "ESAC6A":
                return procExcEsac6a(busId, genId, fields);
            case "ESDC2A":
                return procExcEsdc2a(busId, genId, fields);
            case "ESDC1A":
                return procExcEsdc1a(busId, genId, fields);
            case "DC1C":
                return procExcDc1c(busId, genId, fields);
            case "DC2C":
                return procExcDc2c(busId, genId, fields);
            case "ESAC5A":
                return procExcEsac5a(busId, genId, fields);
            case "ESST3A":
                return procExcEsst3a(busId, genId, fields);
            case "ESST4B":
                return procExcEsst4b(busId, genId, fields);
            case "SCRX":
                return procExcScrx(busId, genId, fields);
            case "SEXS":
                return procExcSexs(busId, genId, fields);

            case "WSIEG1":
                pendingWsieg1.add(record);return true;
            case "IEEEG1":
                return procGovIeeeg1(busId, genId, fields);
            case "IEEEG1D":
            case "IEEEG1SDU":
                return procGovIeeeg1d(busId, genId, fields);
            case "TGOV1":
                return procGovTgov1(busId, genId, fields);
            case "TGOV1D":
            case "TGOV1DU":
                return procGovTgov1d(busId, genId, fields);
            case "GAST":
                return procGovGast(busId, genId, fields);
            case "URGS3T":
                if (fields.length != 36 || !"URGS3T".equalsIgnoreCase(fields[1])) return false;
                double[] urgs3t = new double[33];
                for (int i = 0; i < urgs3t.length; i++) urgs3t[i] = getDouble(fields, i+3, Double.NaN);
                return builder.addGovUrgs3t(busId, genId, urgs3t) != null;
            case "GASTD":
            case "GASTDU":
                return procGovGastd(busId, genId, fields);
            case "IEESGO":
                return procGovIeesgo(busId, genId, fields);
            case "IEESGOD":
            case "IEESGODU":
                return procGovIeesgod(busId, genId, fields);
            case "GGOV1":
                return procGovGgov1(busId, genId, fields, false);
            case "GGOV1D":
            case "GGOV1DU":
                return procGovGgov1(busId, genId, fields, true);
            case "HYGOV":
                return procGovHygov(busId, genId, fields, false);
            case "HYGOVD":
            case "HYGOVDU":
                return procGovHygov(busId, genId, fields, true);
            case "HYGOVR":
                return procGovHygovr1(busId, genId, fields);
            case "HYG3":
                return procGovHyg3(busId, genId, fields);
            case "H6E":
                return procGovH6e(busId, genId, fields, record);
            case "IEEEG3":
                return procGovIeeeg3(busId, genId, fields);
            case "IEEEG3D":
            case "IEEEG3DU":
                return procGovIeeeg3d(busId, genId, fields);
            case "WESGOVD":
            case "WESGOVDU":
                return procGovWesgovd(busId, genId, fields);
            case "DEGOV1D":
            case "DEGOV1DU":
                return procGovDegov1d(busId, genId, fields);
            case "PIDGOV":
                return procGovPidgov(busId, genId, fields);
            case "PIDGOVD":
            case "PIDGOVDU":
                return procGovPidgovd(busId, genId, fields);
            case "TGOV3D":
            case "TGOV3DU":
                return procGovTgov3d(busId, genId, fields);
            case "HYGOV2D":
            case "HYGOV2DU":
                return procGovHygov2d(busId, genId, fields);
            case "WPIDHYD":
            case "WPIDHYDU":
                return procGovWpidhyd(busId, genId, fields);
            case "WSHYGP":
                return procGovWshygp(busId, genId, fields);
            case "WSHYDD":
                return procGovWshydd(busId, genId, fields);
            case "GASTWDD":
            case "GASTWDDU":
                return procGovGastwdd(busId, genId, fields);
            case "GAST2AD":
            case "GAST2ADU":
                return procGovGast2ad(busId, genId, fields);
            case "LCFB1":
                pendingLcfb1.add(new PendingLcfb1(busId, genId, fields.clone(), record));
                return true;

            case "ST2CUT":
                pendingSt2cut.add(new PendingSt2cut(busId, genId, fields.clone(), record));
                return true;
            case "IEEEST":
                pendingIeeest.add(new PendingIeeest(busId, genId, fields.clone(), record));
                return true;
            case "PSS2A":
                return procPss2a(busId, genId, fields);
            case "PSS2B":
                return procPss2b(busId, genId, fields);
            case "PSS2C":
                return procPss2c(busId, genId, fields);
            case "PSS3B":
                return procPss3b(busId, genId, fields);
            case "PSS4B":
                return procPss4b(busId, genId, fields);
            case "PSS3C":
                return procPss3c(busId, genId, fields);
            case "PSS4C":
                return procPss4c(busId, genId, fields);
            case "PSS5C":
                return procPss5c(busId, genId, fields);
            case "PSS6C":
                return procPss6c(busId, genId, fields);
            case "PSS7C":
                return procPss7c(busId, genId, fields);

            case "CMPLDW":
            case "CIM6BL":
            case "CMLDBLU2":
                log.debug("Dynamic load/relay model {} at bus {} - skipped in direct parser", type, busId);
                return false;
            case "LDS3BL":
                return procLds3bl(busId, genId, record);
            case "LVS3BL":
                return procLvs3bl(busId, genId, record);
            case "FRQTPAT":
            case "VTGTPAT":
                return procGeneratorTripRelay(type, record);

            case "ACMTBLU1":
                return procAcmtblu1(record);

            case "REGCA1":
            case "REGCAU1":
                return procRegca1(busId, genId, fields);
            case "REGCAU2":
                return procRegcau2(busId, genId, fields);
            case "REGCB1":
            case "REGCBU1":
                return procRegcb1(busId, genId, fields);
            case "REGCC":
                return procRegcc(busId, genId, fields);
            case "DERA1":
                return procDera1(busId, genId, fields);
            case "REGFMA1":
                return procRegfma1(busId, genId, record);
            case "REGFMB1U":
                return procRegfmb1(busId,genId,record);
            case "REGFMC1U":
                return procRegfmc1(busId,genId,record);
            case "REPCGFMC1U":
                pendingRepcgfmc1.add(record);return true;
            case "REPCC":
                pendingRepcc.add(record);return true;
            case "CSVGN5":
                return procCsvgn5(busId, genId, fields);
            case "SVSMO1T2":
                boolean explicitSvsmoId = record.sourceModelName().equals("SVSMO1T3");
                return procSvsmo1t2(busId, explicitSvsmoId ? genId : null,
                        fields, explicitSvsmoId);
            case "REECB1":
            case "REECBU1":
                return procReecb1(busId, genId, fields);
            case "REECC1":
            case "REECCU1":
                return procReecc1(busId, genId, fields);
            case "REECD":
            case "REECD1":
            case "REECDU1":
                return procReecd1(busId, genId, fields);
            case "REECE":
                pendingReece.add(record);
                return true;
            case "REECA1":
            case "REECAU1":
                return procReeca1(busId, genId, fields);
            case "WTDTA1":
            case "WTDTAU1":
            case "WTDAT1":
                return procWtdta1(busId, genId, fields);
            case "WTDTB1":
                pendingWtdtb1.add(record);
                return true;
            case "WTPTB1":
                pendingWtptb1.add(record);
                return true;
            case "WTGWGOA":
                pendingWtgwgoa.add(record);
                return true;
            case "WTGIBFFRA":
                pendingWtgibffra.add(record);
                return true;
            case "WTARA1":
            case "WTARAU1":
                return procWtara1(busId, genId, fields);
            case "WTPTA1":
            case "WTPTAU1":
                return procWtpta1(busId, genId, fields);
            case "WTTQA1":
            case "WTTQAU1":
                return procWttqa1(busId, genId, record);
            case "REPCA1":
            case "REPCAU1":
                pendingRepca1.add(new PendingRepca1(busId, genId, fields.clone(), record));
                return true;

            default:
                log.debug("Unsupported dynamic model type: {} at bus {}", type, busId);
                return false;
        }
    }

    // One exact bus/load record: seven allocation fields followed by 35 constants.
    private boolean procAcmtblu1(PsseDyrRecord record) {
        if (!record.fields().get(1).equalsIgnoreCase("USRLOD") || record.parameterCount() != 42) return false;
        int[] allocation = {12, 1, 0, 35, 9, 29, 16};
        for (int i = 0; i < allocation.length; i++) if (record.intParameter(i) != allocation[i]) return false;
        double[] c = new double[35];
        for (int i = 0; i < c.length; i++) {
            c[i] = record.doubleParameter(7 + i);
            if (!Double.isFinite(c[i])) return false;
        }
        if (c[4] == 0 || c[4] > 1) c[4] = 1;
        if (!(c[4] > 0) || !(c[5] > 0 && c[5] <= 1)
                || c[7] < 0 || c[8] < 0 || c[7] + c[8] == 0 || c[27] < 0) return false;
        if (c[5] == 1 && c[22] != 0) return false;
        var bus = builder.getBaseDStabNetwork().getDStabBus(BUS_ID_PREFIX + record.busNumber());
        var targets = new ArrayList<LoadTarget>();
        boolean wildcard = record.deviceId().equals("*");
        addMatchingLoads(targets, bus, record.deviceId(), wildcard);
        if (targets.isEmpty()) return false;
        for (var target : targets) {
            Complex power = target.load().getLoad(bus.getVoltageMag());
            if (power == null || !Double.isFinite(power.getReal()) || !Double.isFinite(power.getImaginary()) || power.getReal() <= 0) return false;
            if (bus.getInfoOnlyDynModel() instanceof Cmldznu2Model composite && composite.getSourceModels().stream().anyMatch(m->m.getTargetLoadIds().contains(target.load().getId()))) return false;
            for (var existing : target.bus().getDynLoadModelList())
                if (existing.isActive() && existing.getId().equals(target.load().getId())) return false;
        }
        double totalP = 0;
        for (Object object : bus.getContributeLoadList()) {
            var load = (AclfLoad) object;
            if (load.isActive()) totalP += load.getLoad(bus.getVoltageMag()).getReal();
        }
        if (!(totalP > 0)) return false;
        for (var target : targets) {
            var acMotor = com.interpss.dstab.dynLoad.family.Ld1pacModels.createAcmtblu1(
                    com.interpss.dstab.controller.equation.DynModelSelector.fromSystemProperty(),target.bus(),target.load().getId());
            acMotor.setParentLoad(target.load());
            acMotor.setCharacteristic(CompressorLoad.Characteristic.LEGACY_COMPOSITE);
            acMotor.configureAcceptedTimerPrecision(CompressorLoad.TimerPrecision.BINARY32);
            acMotor.configureFrequencyInput(CompressorLoad.FrequencyInput.TERMINAL_PHASE_BINARY32);
            acMotor.configureElectricalInput(CompressorLoad.ElectricalInput.ACCEPTED_ENDPOINT);
            acMotor.setLoadPercent(100 * target.load().getLoad(bus.getVoltageMag()).getReal() / totalP);
            acMotor.setTstall(c[0]);
            acMotor.setTrst(c[1]);
            acMotor.setTv(c[2]);
            acMotor.setTf(c[3]);
            acMotor.setLoadFactor(c[4]);
            acMotor.setPowerFactor(c[5]);
            acMotor.setVstall(c[6]);
            acMotor.setRstall(c[7]);
            acMotor.setXstall(c[8]);
            acMotor.setLFadj(c[9]);
            acMotor.setKp1(c[10]);
            acMotor.setNp1(c[11]);
            acMotor.setKq1(c[12]);
            acMotor.setNq1(c[13]);
            acMotor.setKp2(c[14]);
            acMotor.setNp2(c[15]);
            acMotor.setKq2(c[16]);
            acMotor.setNq2(c[17]);
            acMotor.setVbrk(c[18]);
            acMotor.setFrst(c[19]);
            acMotor.setVrst(c[20]);
            acMotor.setCmpKpf(c[21]);
            acMotor.setCmpKqf(c[22]);
            acMotor.setVc1off(c[23]);
            acMotor.setVc2off(c[24]);
            acMotor.setVc1on(c[25]);
            acMotor.setVc2on(c[26]);
            acMotor.setTth(c[27]);
            acMotor.setTh1t(c[28]);
            acMotor.setTh2t(c[29]);
            acMotor.setFuvr(c[30]);
            acMotor.setUVtr1(c[31]);
            acMotor.setTtr1(c[32]);
            acMotor.setUVtr2(c[33]);
            acMotor.setTtr2(c[34]);
        }
        return true;
    }

    // ==================== Generator Model Parsers ====================

    // GENCLS: IBUS 'GENCLS' ID H D
    //         idx:  0    1    2  3 4
    private boolean procGencls(String busId, String genId, String[] f) throws InterpssException {
        double h = getDouble(f, 3, 0);
        double d = getDouble(f, 4, 0);
        double[] rating = getGenRating(busId, genId);

        double ra = 0, xd1 = 0;
        BaseDStabNetwork<?, ?> net = builder.getBaseDStabNetwork();
        var bus = net.getDStabBus(busId);
        if (bus != null) {
            DStabGen gen = (DStabGen) bus.getContributeGen(genId);
            if (gen != null && gen.getSourceZ() != null) {
                ra = gen.getSourceZ().getReal();
                xd1 = gen.getSourceZ().getImaginary();
            }
        }
        if (xd1 == 0 && h > 99999) {
            xd1 = 0.00001;
        }

        return builder.addGencls(busId, genId, rating[0], rating[1], h, d, ra, xd1) != null;
    }

    // GENROU: IBUS 'GENROU' ID T'do T''do T'qo T''qo H D Xd Xq X'd X'q X''d Xl S(1.0) S(1.2)
    //         idx:  0    1    2   3    4    5    6   7 8  9  10  11  12  13  14   15     16
    private boolean procGenrou(String busId, String genId, String[] f, boolean exponential) throws InterpssException {
        double td10 = getDouble(f, 3, 0);
        double td110 = getDouble(f, 4, 0);
        double tq10 = getDouble(f, 5, 0);
        double tq110 = getDouble(f, 6, 0);
        double h = getDouble(f, 7, 0);
        double d = getDouble(f, 8, 0);
        double xd = getDouble(f, 9, 0);
        double xq = getDouble(f, 10, 0);
        double xd1 = getDouble(f, 11, 0);
        double xq1 = getDouble(f, 12, 0);
        double xd11 = getDouble(f, 13, 0);
        double xl = getDouble(f, 14, 0);
        double s100 = getDouble(f, 15, 0) * 100;
        double s120 = getDouble(f, 16, 0) * 100;
        double[] rating = getGenRating(busId, genId);
        var machine = builder.addGenrou(busId, genId, rating[0], rating[1],
                td10, td110, tq10, tq110, h, d, xd, xq, xd1, xq1, xd11, xl,
                s100, s120);
        if (machine == null) return false;
        ((com.interpss.dstab.mach.ieeevc.IeeeVcRoundRotorMachine)machine).setExponentialSaturation(exponential);
        if (exponential) machine.setName("GENROE");
        return true;
    }

    // GENSAL: IBUS 'GENSAL' ID T'do T''do T''qo H D Xd Xq X'd X''d Xl S(1.0) S(1.2)
    //         idx:  0    1   2   3    4     5   6 7  8  9  10  11  12   13     14
    private boolean procGensal(String busId, String genId, String[] f, boolean exponential) throws InterpssException {
        double td10 = getDouble(f, 3, 0);
        double td110 = getDouble(f, 4, 0);
        double tq110 = getDouble(f, 5, 0);
        double h = getDouble(f, 6, 0);
        double d = getDouble(f, 7, 0);
        double xd = getDouble(f, 8, 0);
        double xq = getDouble(f, 9, 0);
        double xd1 = getDouble(f, 10, 0);
        double xd11 = getDouble(f, 11, 0);
        double xl = getDouble(f, 12, 0);
        double s100 = getDouble(f, 13, 0) * 100;
        double s120 = getDouble(f, 14, 0) * 100;
        double[] rating = getGenRating(busId, genId);
        return (exponential?builder.addGensae(busId,genId,rating[0],rating[1],
                td10,td110,tq110,h,d,xd,xq,xd1,xd11,xl,s100,s120):
                builder.addGensal(busId,genId,rating[0],rating[1],
                td10,td110,tq110,h,d,xd,xq,xd1,xd11,xl,s100,s120))!=null;
    }

    // ==================== Exciter Model Parsers ====================

    // IEEET1: IBUS 'IEEET1' ID TR KA TA VRMAX VRMIN KE TE KF TF1 Switch E1 SE(E1) E2 SE(E2)
    //         idx:  0    1    2  3  4  5   6     7   8  9  10 11   12    13  14    15   16
    private boolean procExcIeeet1(String busId, String genId, String[] f) throws InterpssException {
        double tr = getDouble(f, 3, 0);
        double ka = getDouble(f, 4, 0);
        double ta = getDouble(f, 5, 0);
        double vrmax = getDouble(f, 6, 0);
        double vrmin = getDouble(f, 7, 0);
        double ke = getDouble(f, 8, 0);
        double te = getDouble(f, 9, 0);
        double kf = getDouble(f, 10, 0);
        double tf = getDouble(f, 11, 0);
        double e1 = getDouble(f, 13, 0);
        double seE1 = getDouble(f, 14, 0);
        double e2 = getDouble(f, 15, 0);
        double seE2 = getDouble(f, 16, 0);
        double spdmlt = getDouble(f, 17, 0);
        builder.addExcIeeet1(busId, genId, tr, ka, ta, vrmax, vrmin,
                ke, te, kf, tf, e1, seE1, e2, seE2, spdmlt);
        return true;
    }

    // IEEEX1: IBUS 'IEEEX1' ID TR KA TA TB TC VRMAX VRMIN KE TE KF TF SWITCH E1 SE1 E2 SE2
    private boolean procExcIeeex1(String busId, String genId, String[] f) throws InterpssException {
        double tr = getDouble(f, 3, 0);
        double ka = getDouble(f, 4, 0);
        double ta = getDouble(f, 5, 0);
        double tb = getDouble(f, 6, 0);
        double tc = getDouble(f, 7, 0);
        double vrmax = getDouble(f, 8, 0);
        double vrmin = getDouble(f, 9, 0);
        double ke = getDouble(f, 10, 0);
        double te = getDouble(f, 11, 0);
        double kf = getDouble(f, 12, 0);
        double tf = getDouble(f, 13, 0);
        double switchValue = getDouble(f, 14, 0);
        double e1 = getDouble(f, 15, 0);
        double seE1 = getDouble(f, 16, 0);
        double e2 = getDouble(f, 17, 0);
        double seE2 = getDouble(f, 18, 0);
        return builder.addExcIeeex1(busId, genId, tr, ka, ta, tb, tc,
                vrmax, vrmin, ke, te, kf, tf, switchValue,
                e1, seE1, e2, seE2) != null;
    }

    // IEEEX2: IBUS MODEL ID TR KA TA TB TC VRMAX VRMIN KE TE KF TF1 TF2 E1 SE1 E2 SE2
    private boolean procExcIeeex2(String busId, String genId, String[] f) {
        if (f.length != 19) {
            log.warn("Invalid IEEEX2 record at bus {}: expected 19 fields, found {}",
                    busId, f.length);
            return false;
        }
        return builder.addExcIeeex2(busId, genId,
                getDouble(f, 3, 0), getDouble(f, 4, 0), getDouble(f, 5, 0),
                getDouble(f, 6, 0), getDouble(f, 7, 0), getDouble(f, 8, 0),
                getDouble(f, 9, 0), getDouble(f, 10, 0), getDouble(f, 11, 0),
                getDouble(f, 12, 0), getDouble(f, 13, 0), getDouble(f, 14, 0),
                getDouble(f, 15, 0), getDouble(f, 16, 0), getDouble(f, 17, 0),
                getDouble(f, 18, 0)) != null;
    }

    // EXDC2: IBUS 'EXDC2' ID TR KA TA TB TC VRMAX VRMIN KE TE KF TF SWITCH E1 SE1 E2 SE2
    private boolean procExcExdc2(String busId, String genId, String[] f) {
        return builder.addExcExdc2(busId, genId,
                getDouble(f, 3, 0), getDouble(f, 4, 0), getDouble(f, 5, 0),
                getDouble(f, 6, 0), getDouble(f, 7, 0), getDouble(f, 8, 0),
                getDouble(f, 9, 0), getDouble(f, 10, 0), getDouble(f, 11, 0),
                getDouble(f, 12, 0), getDouble(f, 13, 0), getDouble(f, 14, 0),
                getDouble(f, 15, 0), getDouble(f, 16, 0), getDouble(f, 17, 0),
                getDouble(f, 18, 0)) != null;
    }

    // AC8B's native 21-CON layout is selected by the source model identity.
    // It is not the alternate export layout with VR/VFE limits before KA/TA.
    // IBUS 'AC8B' ID TR KPR KIR KDR TDR VPIDMAX VPIDMIN KA TA VRMAX VRMIN
    //                 KC KD KE TE VFEMAX VEMIN E1 SE1 E2 SE2
    private boolean procExcAc8b(String busId, String genId, String[] f) {
        if (f.length < 24) return false;
        com.interpss.dstab.controller.exc.ac8b.Ac8bData d =
                new com.interpss.dstab.controller.exc.ac8b.Ac8bData();
        d.setTr(getDouble(f,3,0)); d.setKpr(getDouble(f,4,0));
        d.setKir(getDouble(f,5,0)); d.setKdr(getDouble(f,6,0));
        d.setTdr(getDouble(f,7,0)); d.setVpidmax(getDouble(f,8,0));
        d.setVpidmin(getDouble(f,9,0)); d.setKa(getDouble(f,10,0));
        d.setTa(getDouble(f,11,0)); d.setVrmax(getDouble(f,12,0));
        d.setVrmin(getDouble(f,13,0)); d.setKc(getDouble(f,14,0));
        d.setKd(getDouble(f,15,0)); d.setKe(getDouble(f,16,0));
        d.setTe(getDouble(f,17,0)); d.setVfemax(getDouble(f,18,0));
        d.setVemin(getDouble(f,19,0)); d.setE1(getDouble(f,20,0));
        d.setSe1(getDouble(f,21,0)); d.setE2(getDouble(f,22,0));
        d.setSe2(getDouble(f,23,0));
        return builder.addExcAc8b(busId,genId,d) != null;
    }

    // Native PSS/E ESAC8B (15 CONs), not positionally interchangeable with AC8B.
    // IBUS 'ESAC8B' ID TR KPR KIR KDR TD KA TA VRMAX VRMIN TE KE E1 SE1 E2 SE2
    private boolean procExcEsac8b(String busId,String genId,String[] f) {
        if (f.length < 18) return false;
        Esac8bData d=new Esac8bData();
        d.setTr(getDouble(f,3,0));d.setKpr(getDouble(f,4,0));d.setKir(getDouble(f,5,0));
        d.setKdr(getDouble(f,6,0));d.setTdr(getDouble(f,7,0));d.setKa(getDouble(f,8,0));
        d.setTa(getDouble(f,9,0));d.setVrmax(getDouble(f,10,0));d.setVrmin(getDouble(f,11,0));
        d.setTe(getDouble(f,12,0));d.setKe(getDouble(f,13,0));d.setE1(getDouble(f,14,0));
        d.setSe1(getDouble(f,15,0));d.setE2(getDouble(f,16,0));d.setSe2(getDouble(f,17,0));
        return builder.addExcEsac8b(busId,genId,d)!=null;
    }

    // IEEE 421.5-2016/PSS/E AC8C flat interchange dialect (31 values; SCL and
    // Spdmlt are typed inputs), or the native AC8CU1 USRMDL wrapper with five
    // ICONs, 27 CONs, five STATEs, and three VARs.
    // IBUS 'AC8C' ID OEL UEL VOS SW1 TR KPR KIR KDR TDR VPIDMAX VPIDMIN
    // KA TA VRMAX VRMIN KC KD KE TE VFEMAX VEMIN E1 SE1 E2 SE2
    // KP KI XL THETAP KC1 VBMAX
    private boolean procExcAc8c(String busId,String genId,String[] f){
        if(f.length==35&&!"USRMDL".equalsIgnoreCase(f[1])) {
            // Current flat records carry five ICONs (including SCL), then
            // 27 CONs. Reuse the exact wrapper mapper rather than shifting
            // these fields into the legacy four-ICON interpretation.
            String[] wrapped=new String[42];
            System.arraycopy(new String[]{f[0],"USRMDL",f[2],"AC8CU1","2","0","5","27","5","3"},0,wrapped,0,10);
            System.arraycopy(f,3,wrapped,10,32);
            return procExcAc8c(busId,genId,wrapped);
        }
        if("USRMDL".equalsIgnoreCase(f[1])){
            if(f.length!=42||getInt(f,4,-1)!=2||getInt(f,5,-1)!=0
                    ||getInt(f,6,-1)!=5||getInt(f,7,-1)!=27
                    ||getInt(f,8,-1)!=5||getInt(f,9,-1)!=3){
                log.warn("Invalid native AC8CU1 allocation at bus {}",busId);return false;
            }
            com.interpss.dstab.controller.exc.ac8c.Ac8cData d=
                    new com.interpss.dstab.controller.exc.ac8c.Ac8cData();
            d.setOelLocation(getInt(f,10,0));d.setUelLocation(getInt(f,11,0));
            d.setSclLocation(getInt(f,12,0));d.setVosLocation(getInt(f,13,1));
            d.setSw1(getInt(f,14,1));int c=15;
            d.setTr(getDouble(f,c,0));d.setKpr(getDouble(f,c+1,0));d.setKir(getDouble(f,c+2,0));
            d.setKdr(getDouble(f,c+3,0));d.setTdr(getDouble(f,c+4,0));
            d.setVpidmax(getDouble(f,c+5,0));d.setVpidmin(getDouble(f,c+6,0));
            d.setKa(getDouble(f,c+7,0));d.setTa(getDouble(f,c+8,0));
            d.setVrmax(getDouble(f,c+9,0));d.setVrmin(getDouble(f,c+10,0));
            d.setKc(getDouble(f,c+11,0));d.setKd(getDouble(f,c+12,0));
            d.setKe(getDouble(f,c+13,0));d.setTe(getDouble(f,c+14,0));
            d.setVfemax(getDouble(f,c+15,0));d.setVemin(getDouble(f,c+16,0));
            d.setE1(getDouble(f,c+17,0));d.setSe1(getDouble(f,c+18,0));
            d.setE2(getDouble(f,c+19,0));d.setSe2(getDouble(f,c+20,0));
            d.setKp(getDouble(f,c+21,0));d.setKi(getDouble(f,c+22,0));
            d.setXl(getDouble(f,c+23,0));d.setThetaP(getDouble(f,c+24,0));
            d.setKc1(getDouble(f,c+25,0));d.setVbmax(getDouble(f,c+26,0));
            return builder.addExcAc8c(busId,genId,d)!=null;
        }
        if(f.length<34)return false;
        com.interpss.dstab.controller.exc.ac8c.Ac8cData d=
                new com.interpss.dstab.controller.exc.ac8c.Ac8cData();
        d.setOelLocation(getInt(f,3,0));d.setUelLocation(getInt(f,4,0));
        d.setVosLocation(getInt(f,5,1));d.setSw1(getInt(f,6,1));d.setTr(getDouble(f,7,0));
        d.setKpr(getDouble(f,8,0));d.setKir(getDouble(f,9,0));d.setKdr(getDouble(f,10,0));
        d.setTdr(getDouble(f,11,0));d.setVpidmax(getDouble(f,12,0));d.setVpidmin(getDouble(f,13,0));
        d.setKa(getDouble(f,14,0));d.setTa(getDouble(f,15,0));d.setVrmax(getDouble(f,16,0));
        d.setVrmin(getDouble(f,17,0));d.setKc(getDouble(f,18,0));d.setKd(getDouble(f,19,0));
        d.setKe(getDouble(f,20,0));d.setTe(getDouble(f,21,0));d.setVfemax(getDouble(f,22,0));
        d.setVemin(getDouble(f,23,0));d.setE1(getDouble(f,24,0));d.setSe1(getDouble(f,25,0));
        d.setE2(getDouble(f,26,0));d.setSe2(getDouble(f,27,0));d.setKp(getDouble(f,28,0));
        d.setKi(getDouble(f,29,0));d.setXl(getDouble(f,30,0));d.setThetaP(getDouble(f,31,0));
        d.setKc1(getDouble(f,32,0));d.setVbmax(getDouble(f,33,0));
        return builder.addExcAc8c(busId,genId,d)!=null;
    }

    // IEEE 421.5-2016/PSS/E AC9C (45 values; SCL and Spdmlt are typed inputs).
    // IBUS 'AC9C' ID OEL UEL SW1 TR KPR KIR KDR TDR VPIDMAX VPIDMIN
    // KPA KIA VAMAX VAMIN KA TA VRMAX VRMIN KF TF KFW VFWMAX VFWMIN SCT
    // KC KD KE TE VFEMAX VEMIN E1 SE1 E2 SE2 KP KI1 KI2 KC1 KC2 XL
    // THETAP VBMAX1 VBMAX2 VLIM1 VLIM2
    private boolean procExcAc9c(String busId,String genId,String[] f){
        if(f.length<48)return false;
        com.interpss.dstab.controller.exc.ac9c.Ac9cData d=
                new com.interpss.dstab.controller.exc.ac9c.Ac9cData();
        d.setOelLocation(getInt(f,3,0));d.setUelLocation(getInt(f,4,0));
        d.setSw1(getInt(f,5,1));d.setTr(getDouble(f,6,0));d.setKpr(getDouble(f,7,0));
        d.setKir(getDouble(f,8,0));d.setKdr(getDouble(f,9,0));d.setTdr(getDouble(f,10,0));
        d.setVpidmax(getDouble(f,11,0));d.setVpidmin(getDouble(f,12,0));
        d.setKpa(getDouble(f,13,0));d.setKia(getDouble(f,14,0));
        d.setVamax(getDouble(f,15,0));d.setVamin(getDouble(f,16,0));
        d.setKa(getDouble(f,17,0));d.setTa(getDouble(f,18,0));
        d.setVrmax(getDouble(f,19,0));d.setVrmin(getDouble(f,20,0));
        d.setKf(getDouble(f,21,0));d.setTf(getDouble(f,22,0));d.setKfw(getDouble(f,23,0));
        d.setVfwmax(getDouble(f,24,0));d.setVfwmin(getDouble(f,25,0));d.setSct(getInt(f,26,0));
        d.setKc(getDouble(f,27,0));d.setKd(getDouble(f,28,0));d.setKe(getDouble(f,29,0));
        d.setTe(getDouble(f,30,0));d.setVfemax(getDouble(f,31,0));d.setVemin(getDouble(f,32,0));
        d.setE1(getDouble(f,33,0));d.setSe1(getDouble(f,34,0));
        d.setE2(getDouble(f,35,0));d.setSe2(getDouble(f,36,0));d.setKp(getDouble(f,37,0));
        d.setKi1(getDouble(f,38,0));d.setKi2(getDouble(f,39,0));
        d.setKc1(getDouble(f,40,0));d.setKc2(getDouble(f,41,0));d.setXl(getDouble(f,42,0));
        d.setThetaP(getDouble(f,43,0));d.setVbmax1(getDouble(f,44,0));
        d.setVbmax2(getDouble(f,45,0));d.setVlim1(getDouble(f,46,0));d.setVlim2(getDouble(f,47,0));
        return builder.addExcAc9c(busId,genId,d)!=null;
    }

    // IEEE 421.5-2016/PSS/E AC11C (40 values; SCL is a typed input).
    // IBUS 'AC11C' ID OEL UEL VOS SW1 TR KPA TIA KPU TIU KB TB KPO TIO
    // VRSMAX VRSMIN VRMAX VRMIN VAMAX VAMIN TE KC KD KE VFEMAX VEMIN
    // E1 SE1 E2 SE2 KP KI XL THETAP KC1 VBMAX1 KI2 KC2 VBMAX2 KBOOST VBOOST
    private boolean procExcAc11c(String busId,String genId,String[] f){
        if(f.length<43)return false;
        com.interpss.dstab.controller.exc.ac11c.Ac11cData d=
                new com.interpss.dstab.controller.exc.ac11c.Ac11cData();
        d.setOelLocation(getInt(f,3,0));d.setUelLocation(getInt(f,4,0));
        d.setVosLocation(getInt(f,5,1));d.setSw1(getInt(f,6,1));d.setTr(getDouble(f,7,0));
        d.setKpa(getDouble(f,8,0));d.setTia(getDouble(f,9,0));
        d.setKpu(getDouble(f,10,0));d.setTiu(getDouble(f,11,0));
        d.setKb(getDouble(f,12,0));d.setTb(getDouble(f,13,0));
        d.setKpo(getDouble(f,14,0));d.setTio(getDouble(f,15,0));
        d.setVrsmax(getDouble(f,16,0));d.setVrsmin(getDouble(f,17,0));
        d.setVrmax(getDouble(f,18,0));d.setVrmin(getDouble(f,19,0));
        d.setVamax(getDouble(f,20,0));d.setVamin(getDouble(f,21,0));
        d.setTe(getDouble(f,22,0));d.setKc(getDouble(f,23,0));
        d.setKd(getDouble(f,24,0));d.setKe(getDouble(f,25,0));
        d.setVfemax(getDouble(f,26,0));d.setVemin(getDouble(f,27,0));
        d.setE1(getDouble(f,28,0));d.setSe1(getDouble(f,29,0));
        d.setE2(getDouble(f,30,0));d.setSe2(getDouble(f,31,0));
        d.setKp(getDouble(f,32,0));d.setKi(getDouble(f,33,0));d.setXl(getDouble(f,34,0));
        d.setThetaP(getDouble(f,35,0));d.setKc1(getDouble(f,36,0));
        d.setVbmax1(getDouble(f,37,0));d.setKi2(getDouble(f,38,0));
        d.setKc2(getDouble(f,39,0));d.setVbmax2(getDouble(f,40,0));
        d.setKboost(getDouble(f,41,0));d.setVboost(getDouble(f,42,0));
        return builder.addExcAc11c(busId,genId,d)!=null;
    }

    // Native PSS/E BBSEX1 (11 values):
    // IBUS 'BBSEX1' ID Tf K T1 T2 T3 T4 Vrmax Vrmin Efdmax Efdmin Switch
    private boolean procExcBbsex1(String busId, String genId, String[] f) {
        if (f.length < 14) return false;
        com.interpss.dstab.controller.exc.bbsex1.Bbsex1Data d =
                new com.interpss.dstab.controller.exc.bbsex1.Bbsex1Data();
        d.setTf(getDouble(f, 3, 0.0));
        d.setK(getDouble(f, 4, 0.0));
        d.setT1(getDouble(f, 5, 0.0));
        d.setT2(getDouble(f, 6, 0.0));
        d.setT3(getDouble(f, 7, 0.0));
        d.setT4(getDouble(f, 8, 0.0));
        d.setVrmax(getDouble(f, 9, 0.0));
        d.setVrmin(getDouble(f, 10, 0.0));
        d.setEfdmax(getDouble(f, 11, 0.0));
        d.setEfdmin(getDouble(f, 12, 0.0));
        d.setSwitchLocation(getInt(f, 13, 0));
        return builder.addExcBbsex1(busId, genId, d) != null;
    }

    // DC4B: OEL UEL Tr Kp Ki Kd Td Vrmax Vrmin Ka Ta Ke Te Kf Tf Vemin E1 SE1 E2 SE2
    // ESDC4B: Tr Ka Ta Kp Ki Kd Td Vrmax Vrmin Ke Te Kf Tf E1 SE1 E2 SE2 Vemin OEL UEL Spdmlt
    private boolean procExcDc4b(String sourceName,String busId,String genId,String[] f) {
        if(("ESDC4B".equalsIgnoreCase(sourceName)&&f.length<24)
                ||(!"ESDC4B".equalsIgnoreCase(sourceName)&&f.length<23))return false;
        Dc4bData d=new Dc4bData();
        if("ESDC4B".equalsIgnoreCase(sourceName)){
            d.setTr(getDouble(f,3,0));d.setKa(getDouble(f,4,0));d.setTa(getDouble(f,5,0));
            d.setKp(getDouble(f,6,0));d.setKi(getDouble(f,7,0));d.setKd(getDouble(f,8,0));
            d.setTd(getDouble(f,9,0));d.setVrmax(getDouble(f,10,0));d.setVrmin(getDouble(f,11,0));
            d.setKe(getDouble(f,12,0));d.setTe(getDouble(f,13,0));d.setKf(getDouble(f,14,0));
            d.setTf(getDouble(f,15,0));d.setE1(getDouble(f,16,0));d.setSe1(getDouble(f,17,0));
            d.setE2(getDouble(f,18,0));d.setSe2(getDouble(f,19,0));d.setVemin(getDouble(f,20,0));
            d.setOel(getInt(f,21,0));d.setUel(getInt(f,22,0));d.setSpdmlt(getDouble(f,23,0));
        } else {
            d.setOel(getInt(f,3,0));d.setUel(getInt(f,4,0));d.setTr(getDouble(f,5,0));
            d.setKp(getDouble(f,6,0));d.setKi(getDouble(f,7,0));d.setKd(getDouble(f,8,0));
            d.setTd(getDouble(f,9,0));d.setVrmax(getDouble(f,10,0));d.setVrmin(getDouble(f,11,0));
            d.setKa(getDouble(f,12,0));d.setTa(getDouble(f,13,0));d.setKe(getDouble(f,14,0));
            d.setTe(getDouble(f,15,0));d.setKf(getDouble(f,16,0));d.setTf(getDouble(f,17,0));
            d.setVemin(getDouble(f,18,0));d.setE1(getDouble(f,19,0));d.setSe1(getDouble(f,20,0));
            d.setE2(getDouble(f,21,0));d.setSe2(getDouble(f,22,0));
        }
        return builder.addExcDc4b(busId,genId,sourceName,d)!=null;
    }

    // DC4C flat interchange form, or the DC4CU1 USRMDL wrapper with four ICONs,
    // 24 CONs, six STATEs, and six VARs.
    // DC4C: OEL UEL SCL SW1 Tr Kpr Kir Kdr Tdr Vrmax Vrmin Ka Ta Ke Te Kf Tf
    //        Vemin E1 SE1 E2 SE2 Kp Ki XL ThetaP KC1 Vbmax.
    private boolean procExcDc4c(String busId,String genId,String[] f) {
        if("USRMDL".equalsIgnoreCase(f[1])){
            if(f.length!=38||getInt(f,4,-1)!=2||getInt(f,5,-1)!=0
                    ||getInt(f,6,-1)!=4||getInt(f,7,-1)!=24
                    ||getInt(f,8,-1)!=6||getInt(f,9,-1)!=6){
                log.warn("Invalid native DC4CU1 allocation at bus {}",busId);return false;
            }
            Dc4cData d=new Dc4cData();
            d.setOel(getInt(f,10,0));d.setUel(getInt(f,11,0));d.setScl(getInt(f,12,0));
            d.setSw1(getInt(f,13,1));d.setTr(getDouble(f,14,0));d.setKpr(getDouble(f,15,0));
            d.setKir(getDouble(f,16,0));d.setKdr(getDouble(f,17,0));d.setTdr(getDouble(f,18,0));
            d.setVrmax(getDouble(f,19,0));d.setVrmin(getDouble(f,20,0));d.setKa(getDouble(f,21,0));
            d.setTa(getDouble(f,22,0));d.setKe(getDouble(f,23,0));d.setTe(getDouble(f,24,0));
            d.setKf(getDouble(f,25,0));d.setTf(getDouble(f,26,0));d.setVemin(getDouble(f,27,0));
            d.setE1(getDouble(f,28,0));d.setSe1(getDouble(f,29,0));d.setE2(getDouble(f,30,0));
            d.setSe2(getDouble(f,31,0));d.setKp(getDouble(f,32,0));d.setKi(getDouble(f,33,0));
            d.setXl(getDouble(f,34,0));d.setThetaP(getDouble(f,35,0));d.setKc1(getDouble(f,36,0));
            d.setVbmax(getDouble(f,37,0));return builder.addExcDc4c(busId,genId,d)!=null;
        }
        if(f.length<31)return false;Dc4cData d=new Dc4cData();
        d.setOel(getInt(f,3,0));d.setUel(getInt(f,4,0));d.setScl(getInt(f,5,0));
        d.setSw1(getInt(f,6,1));d.setTr(getDouble(f,7,0));d.setKpr(getDouble(f,8,0));
        d.setKir(getDouble(f,9,0));d.setKdr(getDouble(f,10,0));d.setTdr(getDouble(f,11,0));
        d.setVrmax(getDouble(f,12,0));d.setVrmin(getDouble(f,13,0));d.setKa(getDouble(f,14,0));
        d.setTa(getDouble(f,15,0));d.setKe(getDouble(f,16,0));d.setTe(getDouble(f,17,0));
        d.setKf(getDouble(f,18,0));d.setTf(getDouble(f,19,0));d.setVemin(getDouble(f,20,0));
        d.setE1(getDouble(f,21,0));d.setSe1(getDouble(f,22,0));d.setE2(getDouble(f,23,0));
        d.setSe2(getDouble(f,24,0));d.setKp(getDouble(f,25,0));d.setKi(getDouble(f,26,0));
        d.setXl(getDouble(f,27,0));d.setThetaP(getDouble(f,28,0));d.setKc1(getDouble(f,29,0));
        d.setVbmax(getDouble(f,30,0));return builder.addExcDc4c(busId,genId,d)!=null;
    }

    // ESAC4A: Tr Vimax Vimin Tc Tb Ka Ta Vrmax Vrmin Kc.
    private boolean procExcEsac4a(String busId,String genId,String[] f) {
        if(f.length<13)return false;Esac4aData d=new Esac4aData();
        d.setTr(getDouble(f,3,0));d.setVimax(getDouble(f,4,0));d.setVimin(getDouble(f,5,0));
        d.setTc(getDouble(f,6,0));d.setTb(getDouble(f,7,0));d.setKa(getDouble(f,8,0));
        d.setTa(getDouble(f,9,0));d.setVrmax(getDouble(f,10,0));d.setVrmin(getDouble(f,11,0));
        d.setKc(getDouble(f,12,0));return builder.addExcEsac4a(busId,genId,d)!=null;
    }

    // EXAC4: Tr Vimax Vimin Tc Tb Ka Ta Vrmax Vrmin Kc.
    private boolean procExcExac4(String busId,String genId,String[] f) {
        if(f.length<13)return false;Exac4Data d=new Exac4Data();
        d.setTr(getDouble(f,3,0));d.setVimax(getDouble(f,4,0));d.setVimin(getDouble(f,5,0));
        d.setTc(getDouble(f,6,0));d.setTb(getDouble(f,7,0));d.setKa(getDouble(f,8,0));
        d.setTa(getDouble(f,9,0));d.setVrmax(getDouble(f,10,0));d.setVrmin(getDouble(f,11,0));
        d.setKc(getDouble(f,12,0));return builder.addExcExac4(busId,genId,d)!=null;
    }

    // DC3A: Tr Kv Vrmax Vrmin Trh Te Ke Vemin E1 SE1 E2 SE2
    // ESDC3A: Tr Trh Kv Vrmax Vrmin Te Ke E1 SE1 E2 SE2 Spdmlt exclim
    private boolean procExcDc3a(String sourceName,String busId,String genId,String[] f) {
        boolean es="ESDC3A".equalsIgnoreCase(sourceName);
        if((es&&f.length<16)||(!es&&f.length<15))return false;
        Dc3aData d=new Dc3aData();d.setTr(getDouble(f,3,0));
        if(es){
            d.setTrh(getDouble(f,4,0));d.setKv(getDouble(f,5,0));d.setVrmax(getDouble(f,6,0));
            d.setVrmin(getDouble(f,7,0));d.setTe(getDouble(f,8,0));d.setKe(getDouble(f,9,0));
            d.setE1(getDouble(f,10,0));d.setSe1(getDouble(f,11,0));d.setE2(getDouble(f,12,0));
            d.setSe2(getDouble(f,13,0));d.setSpdmlt(getDouble(f,14,0));d.setExclim(getInt(f,15,0));
        }else{
            d.setKv(getDouble(f,4,0));d.setVrmax(getDouble(f,5,0));d.setVrmin(getDouble(f,6,0));
            d.setTrh(getDouble(f,7,0));d.setTe(getDouble(f,8,0));d.setKe(getDouble(f,9,0));
            d.setVemin(getDouble(f,10,0));d.setE1(getDouble(f,11,0));d.setSe1(getDouble(f,12,0));
            d.setE2(getDouble(f,13,0));d.setSe2(getDouble(f,14,0));
        }
        return builder.addExcDc3a(busId,genId,sourceName,d)!=null;
    }

    // ST6B: OEL Tr Kpa Kia Kda Tda VaMax VaMin Kff Km Kcl Klr Ilr Vrmax Vrmin Kg Tg
    // ESST6B: Tr Kpa Kia VaMax VaMin Kff Km Kg Tg Vrmax Vrmin VRMult OEL Ilr Kcl Klr Ts
    private boolean procExcSt6b(String sourceName,String busId,String genId,String[] f){
        if(f.length<20)return false;St6bData d=new St6bData();
        if("ESST6B".equalsIgnoreCase(sourceName)){
            d.setTr(getDouble(f,3,0));d.setKpa(getDouble(f,4,0));d.setKia(getDouble(f,5,0));
            d.setVamax(getDouble(f,6,0));d.setVamin(getDouble(f,7,0));d.setKff(getDouble(f,8,0));
            d.setKm(getDouble(f,9,0));d.setKg(getDouble(f,10,0));d.setTg(getDouble(f,11,0));
            d.setVrmax(getDouble(f,12,0));d.setVrmin(getDouble(f,13,0));d.setVrmult(getInt(f,14,0));
            d.setOel(getInt(f,15,0));d.setIlr(getDouble(f,16,0));d.setKcl(getDouble(f,17,0));
            d.setKlr(getDouble(f,18,0));d.setTs(getDouble(f,19,0));
        }else{
            // IEEE ST6B has no VRMult selector; its published output is always
            // multiplied by terminal voltage.  VRMult is an ESST6B-only ICON.
            d.setVrmult(1);
            d.setOel(getInt(f,3,0));d.setTr(getDouble(f,4,0));d.setKpa(getDouble(f,5,0));
            d.setKia(getDouble(f,6,0));d.setKda(getDouble(f,7,0));d.setTda(getDouble(f,8,0));
            d.setVamax(getDouble(f,9,0));d.setVamin(getDouble(f,10,0));d.setKff(getDouble(f,11,0));
            d.setKm(getDouble(f,12,0));d.setKcl(getDouble(f,13,0));d.setKlr(getDouble(f,14,0));
            d.setIlr(getDouble(f,15,0));d.setVrmax(getDouble(f,16,0));d.setVrmin(getDouble(f,17,0));
            d.setKg(getDouble(f,18,0));d.setTg(getDouble(f,19,0));
        }
        return builder.addExcSt6b(busId,genId,sourceName,d)!=null;
    }

    // ST6C flat interchange form, or the ST6CU1 USRMDL wrapper with four ICONs,
    // 25 CONs, five STATEs, and three VARs.
    // ST6C: OEL UEL SCL SW1, then the 25 CONs in PSS/E 36 Model Library 6.83.
    private boolean procExcSt6c(String busId,String genId,String[] f){
        int offset=3;
        if("USRMDL".equalsIgnoreCase(f[1])){
            if(f.length!=39||getInt(f,4,-1)!=4||getInt(f,5,-1)!=0
                    ||getInt(f,6,-1)!=4||getInt(f,7,-1)!=25
                    ||getInt(f,8,-1)!=5||getInt(f,9,-1)!=3){
                log.warn("Invalid native ST6CU1 allocation at bus {}",busId);return false;
            }
            offset=10;
        } else if(f.length<32)return false;
        St6cData d=new St6cData();
        d.setOel(getInt(f,offset,0));d.setUel(getInt(f,offset+1,0));d.setScl(getInt(f,offset+2,0));d.setSw1(getInt(f,offset+3,0));
        d.setTr(getDouble(f,offset+4,0));d.setKpa(getDouble(f,offset+5,0));d.setKia(getDouble(f,offset+6,0));
        d.setKda(getDouble(f,offset+7,0));d.setTda(getDouble(f,offset+8,0));d.setVamax(getDouble(f,offset+9,0));
        d.setVamin(getDouble(f,offset+10,0));d.setKff(getDouble(f,offset+11,0));d.setKm(getDouble(f,offset+12,0));
        d.setKci(getDouble(f,offset+13,0));d.setKlr(getDouble(f,offset+14,0));d.setIlr(getDouble(f,offset+15,0));
        d.setVrmax(getDouble(f,offset+16,0));d.setVrmin(getDouble(f,offset+17,0));d.setKg(getDouble(f,offset+18,0));
        d.setTg(getDouble(f,offset+19,0));d.setVmmax(getDouble(f,offset+20,0));d.setVmmin(getDouble(f,offset+21,0));
        d.setTa(getDouble(f,offset+22,0));d.setKp(getDouble(f,offset+23,0));d.setKi(getDouble(f,offset+24,0));
        d.setXl(getDouble(f,offset+25,0));d.setThetaP(getDouble(f,offset+26,0));d.setKc(getDouble(f,offset+27,0));
        d.setVbmax(getDouble(f,offset+28,0));return builder.addExcSt6c(busId,genId,d)!=null;
    }

    // EXELI: Tfv Tfi Tnu Vpu Vpi Vpnf Dpnf Efdmin Efdmax Xe Tw Ks1 Ks2 Ts1 Ts2 Smax
    private boolean procExcExeli(String busId, String genId, String[] f) {
        if (f.length < 19) return false;
        ExeliData d = new ExeliData();
        d.setTfv(getDouble(f, 3, 0)); d.setTfi(getDouble(f, 4, 0));
        d.setTnu(getDouble(f, 5, 0)); d.setVpu(getDouble(f, 6, 0));
        d.setVpi(getDouble(f, 7, 0)); d.setVpnf(getDouble(f, 8, 0));
        d.setDpnf(getDouble(f, 9, 0)); d.setEfdmin(getDouble(f, 10, 0));
        d.setEfdmax(getDouble(f, 11, 0)); d.setXe(getDouble(f, 12, 0));
        d.setTw(getDouble(f, 13, 0)); d.setKs1(getDouble(f, 14, 0));
        d.setKs2(getDouble(f, 15, 0)); d.setTs1(getDouble(f, 16, 0));
        d.setTs2(getDouble(f, 17, 0)); d.setSmax(getDouble(f, 18, 0));
        return builder.addExcExeli(busId, genId, d) != null;
    }

    // ST1C: UEL VOS OEL, then the 18 CONs in PSS/E 36 Model Library 6.76.
    private boolean procExcSt1c(String busId, String genId, String[] f) {
        if (f.length < 24) return false;
        St1cData d = new St1cData();
        d.setUel(getInt(f,3,1)); d.setVos(getInt(f,4,1)); d.setOel(getInt(f,5,1));
        d.setTr(getDouble(f,6,0)); d.setVimax(getDouble(f,7,0)); d.setVimin(getDouble(f,8,0));
        d.setTc(getDouble(f,9,0)); d.setTb(getDouble(f,10,0)); d.setTc1(getDouble(f,11,0));
        d.setTb1(getDouble(f,12,0)); d.setKa(getDouble(f,13,0)); d.setTa(getDouble(f,14,0));
        d.setVamax(getDouble(f,15,0)); d.setVamin(getDouble(f,16,0)); d.setVrmax(getDouble(f,17,0));
        d.setVrmin(getDouble(f,18,0)); d.setKc(getDouble(f,19,0)); d.setKf(getDouble(f,20,0));
        d.setTf(getDouble(f,21,0)); d.setKlr(getDouble(f,22,0)); d.setIlr(getDouble(f,23,0));
        var exciter = builder.addExcSt1c(busId, genId, d);
        if (exciter == null) return false;
        exciter.useNativeAlgebraicSampling();
        return true;
    }

    // ST4C flat interchange form, or the ST4CU1 USRMDL wrapper with five ICONs,
    // 21 CONs, five STATEs, and no VARs.
    // ST4C: VOS OEL UEL SCL SW1, then the 21 CONs in PSS/E 36 Model Library 6.79.
    private boolean procExcSt4c(String busId, String genId, String[] f) {
        if ("USRMDL".equalsIgnoreCase(f[1])) {
            if (f.length != 36 || getInt(f,4,-1) != 4 || getInt(f,5,-1) != 0
                    || getInt(f,6,-1) != 5 || getInt(f,7,-1) != 21
                    || getInt(f,8,-1) != 5 || getInt(f,9,-1) != 0) {
                log.warn("Invalid native ST4CU1 allocation at bus {}", busId);
                return false;
            }
            St4cData d = new St4cData();
            d.setVos(getInt(f,10,1)); d.setOel(getInt(f,11,1)); d.setUel(getInt(f,12,1));
            d.setScl(getInt(f,13,1)); d.setSw1(getInt(f,14,1)); d.setTr(getDouble(f,15,0));
            d.setKpr(getDouble(f,16,0)); d.setKir(getDouble(f,17,0));
            d.setVrmax(getDouble(f,18,0)); d.setVrmin(getDouble(f,19,0));
            d.setKpm(getDouble(f,20,0)); d.setKim(getDouble(f,21,0));
            d.setVmmax(getDouble(f,22,0)); d.setVmmin(getDouble(f,23,0));
            d.setTa(getDouble(f,24,0)); d.setVamax(getDouble(f,25,0)); d.setVamin(getDouble(f,26,0));
            d.setKg(getDouble(f,27,0)); d.setTg(getDouble(f,28,0)); d.setVgmax(getDouble(f,29,0));
            d.setKp(getDouble(f,30,0)); d.setKi(getDouble(f,31,0)); d.setXl(getDouble(f,32,0));
            d.setThetaP(getDouble(f,33,0)); d.setKc(getDouble(f,34,0)); d.setVbmax(getDouble(f,35,0));
            return builder.addExcSt4c(busId,genId,d)!=null;
        }
        if (f.length < 29) return false;
        St4cData d = new St4cData();
        d.setVos(getInt(f,3,1)); d.setOel(getInt(f,4,1)); d.setUel(getInt(f,5,1));
        d.setScl(getInt(f,6,1)); d.setSw1(getInt(f,7,1)); d.setTr(getDouble(f,8,0));
        d.setKpr(getDouble(f,9,0)); d.setKir(getDouble(f,10,0));
        d.setVrmax(getDouble(f,11,0)); d.setVrmin(getDouble(f,12,0));
        d.setKpm(getDouble(f,13,0)); d.setKim(getDouble(f,14,0));
        d.setVmmax(getDouble(f,15,0)); d.setVmmin(getDouble(f,16,0));
        d.setTa(getDouble(f,17,0)); d.setVamax(getDouble(f,18,0)); d.setVamin(getDouble(f,19,0));
        d.setKg(getDouble(f,20,0)); d.setTg(getDouble(f,21,0)); d.setVgmax(getDouble(f,22,0));
        d.setKp(getDouble(f,23,0)); d.setKi(getDouble(f,24,0)); d.setXl(getDouble(f,25,0));
        d.setThetaP(getDouble(f,26,0)); d.setKc(getDouble(f,27,0)); d.setVbmax(getDouble(f,28,0));
        return builder.addExcSt4c(busId,genId,d)!=null;
    }

    // ST2C: OEL UEL SCL, then the 22 CONs in PSS/E 36 Model Library 6.77.
    private boolean procExcSt2c(String busId,String genId,String[] f){
        if(f.length<28)return false;St2cData d=new St2cData();
        d.setOel(getInt(f,3,1));d.setUel(getInt(f,4,1));d.setScl(getInt(f,5,0));
        d.setTr(getDouble(f,6,0));d.setKpr(getDouble(f,7,0));d.setKir(getDouble(f,8,0));
        d.setKdr(getDouble(f,9,0));d.setTdr(getDouble(f,10,0));
        d.setVpidmax(getDouble(f,11,0));d.setVpidmin(getDouble(f,12,0));
        d.setKa(getDouble(f,13,0));d.setTa(getDouble(f,14,0));
        d.setVrmax(getDouble(f,15,0));d.setVrmin(getDouble(f,16,0));
        d.setTe(getDouble(f,17,0));d.setEfdmax(getDouble(f,18,0));d.setKe(getDouble(f,19,0));
        d.setKf(getDouble(f,20,0));d.setTf(getDouble(f,21,0));
        d.setKp(getDouble(f,22,0));d.setKi(getDouble(f,23,0));d.setXl(getDouble(f,24,0));
        d.setThetaP(getDouble(f,25,0));d.setKc(getDouble(f,26,0));d.setVbmax(getDouble(f,27,0));
        return builder.addExcSt2c(busId,genId,d)!=null;
    }

    // ST3C: OEL UEL SCL SW1, then the 27 CONs in PSS/E 36 Model Library 6.78.
    private boolean procExcSt3c(String busId,String genId,String[] f){
        if(f.length<34)return false;St3cData d=new St3cData();
        d.setOel(getInt(f,3,1));d.setUel(getInt(f,4,1));d.setScl(getInt(f,5,0));d.setSw1(getInt(f,6,2));
        d.setTr(getDouble(f,7,0));d.setVimax(getDouble(f,8,0));d.setVimin(getDouble(f,9,0));
        d.setKpr(getDouble(f,10,0));d.setKir(getDouble(f,11,0));d.setKdr(getDouble(f,12,0));d.setTdr(getDouble(f,13,0));
        d.setVpidmax(getDouble(f,14,0));d.setVpidmin(getDouble(f,15,0));d.setTc(getDouble(f,16,0));d.setTb(getDouble(f,17,0));
        d.setKa(getDouble(f,18,0));d.setTa(getDouble(f,19,0));d.setVrmax(getDouble(f,20,0));d.setVrmin(getDouble(f,21,0));
        d.setKm(getDouble(f,22,0));d.setTm(getDouble(f,23,0));d.setVmmax(getDouble(f,24,0));d.setVmmin(getDouble(f,25,0));
        d.setKg(getDouble(f,26,0));d.setVgmax(getDouble(f,27,0));d.setKp(getDouble(f,28,0));d.setKi(getDouble(f,29,0));
        d.setXl(getDouble(f,30,0));d.setThetaP(getDouble(f,31,0));d.setKc(getDouble(f,32,0));d.setVbmax(getDouble(f,33,0));
        return builder.addExcSt3c(busId,genId,d)!=null;
    }

    // Native PSS/E ST7B: OEL UEL Tr Tg Tf Vmax Vmin Kpa Vrmax Vrmin Kh Kl Tc Tb Kia Tia.
    private boolean procExcSt7b(String busId,String genId,String[] f){
        if(f.length<19)return false;St7bData d=new St7bData();
        d.setOel(getInt(f,3,0));d.setUel(getInt(f,4,0));d.setTr(getDouble(f,5,0));d.setTg(getDouble(f,6,0));
        d.setTf(getDouble(f,7,0));d.setVmax(getDouble(f,8,0));d.setVmin(getDouble(f,9,0));d.setKpa(getDouble(f,10,0));
        d.setVrmax(getDouble(f,11,0));d.setVrmin(getDouble(f,12,0));d.setKh(getDouble(f,13,0));d.setKl(getDouble(f,14,0));
        d.setTc(getDouble(f,15,0));d.setTb(getDouble(f,16,0));d.setKia(getDouble(f,17,0));d.setTia(getDouble(f,18,0));
        return builder.addExcSt7b(busId,genId,d)!=null;
    }

    // ST7C: OEL UEL, then the 15 CONs in PSS/E 36 Model Library 6.85.
    private boolean procExcSt7c(String busId,String genId,String[] f){
        if(f.length<20)return false;St7cData d=new St7cData();
        d.setOel(getInt(f,3,1));d.setUel(getInt(f,4,1));d.setTr(getDouble(f,5,0));
        d.setTg(getDouble(f,6,0));d.setTf(getDouble(f,7,0));d.setVmax(getDouble(f,8,0));d.setVmin(getDouble(f,9,0));
        d.setKpa(getDouble(f,10,0));d.setVrmax(getDouble(f,11,0));d.setVrmin(getDouble(f,12,0));
        d.setKh(getDouble(f,13,0));d.setKl(getDouble(f,14,0));d.setTc(getDouble(f,15,0));d.setTb(getDouble(f,16,0));
        d.setKia(getDouble(f,17,0));d.setTia(getDouble(f,18,0));d.setTa(getDouble(f,19,0));
        return builder.addExcSt7c(busId,genId,d)!=null;
    }

    // ST8C: OEL UEL SCL SW1, then the 24 CONs in PSS/E 36 Model Library 6.86.
    private boolean procExcSt8c(String busId,String genId,String[] f){
        if(f.length<31)return false;St8cData d=new St8cData();
        d.setOel(getInt(f,3,1));d.setUel(getInt(f,4,1));d.setScl(getInt(f,5,1));d.setSw1(getInt(f,6,1));
        d.setTr(getDouble(f,7,0));d.setKpr(getDouble(f,8,0));d.setKir(getDouble(f,9,0));
        d.setVpimax(getDouble(f,10,0));d.setVpimin(getDouble(f,11,0));d.setKpa(getDouble(f,12,0));
        d.setKia(getDouble(f,13,0));d.setVamax(getDouble(f,14,0));d.setVamin(getDouble(f,15,0));
        d.setKa(getDouble(f,16,0));d.setTa(getDouble(f,17,0));d.setVrmax(getDouble(f,18,0));
        d.setVrmin(getDouble(f,19,0));d.setKf(getDouble(f,20,0));d.setTf(getDouble(f,21,0));
        d.setKc1(getDouble(f,22,0));d.setKp(getDouble(f,23,0));d.setKi1(getDouble(f,24,0));
        d.setXl(getDouble(f,25,0));d.setThetaP(getDouble(f,26,0));d.setVb1max(getDouble(f,27,0));
        d.setKc2(getDouble(f,28,0));d.setKi2(getDouble(f,29,0));d.setVb2max(getDouble(f,30,0));
        return builder.addExcSt8c(busId,genId,d)!=null;
    }

    // ST9C: OEL UEL SCL SW1, then the 18 CONs in the native PSS/E record.
    private boolean procExcSt9c(String busId, String genId, String[] f) {
        if (f.length < 25) return false;
        St9cData d = new St9cData();
        d.setOel(getInt(f, 3, 1)); d.setUel(getInt(f, 4, 1));
        d.setScl(getInt(f, 5, 1)); d.setSw1(getInt(f, 6, 1));
        d.setTr(getDouble(f, 7, 0)); d.setTcd(getDouble(f, 8, 0));
        d.setTbd(getDouble(f, 9, 0)); d.setZa(getDouble(f, 10, 0));
        d.setKa(getDouble(f, 11, 0)); d.setKu(getDouble(f, 12, 0));
        d.setTa(getDouble(f, 13, 0)); d.setTauel(getDouble(f, 14, 0));
        d.setVrmax(getDouble(f, 15, 0)); d.setVrmin(getDouble(f, 16, 0));
        d.setKas(getDouble(f, 17, 0)); d.setTas(getDouble(f, 18, 0));
        d.setKp(getDouble(f, 19, 0)); d.setThetaP(getDouble(f, 20, 0));
        d.setKi(getDouble(f, 21, 0)); d.setXl(getDouble(f, 22, 0));
        d.setKc(getDouble(f, 23, 0)); d.setVbmax(getDouble(f, 24, 0));
        return builder.addExcSt9c(busId, genId, d) != null;
    }

    // ST10C: PSS OEL UEL SCL SW1, then the 25 CONs in the native PSS/E record.
    private boolean procExcSt10c(String busId, String genId, String[] f) {
        if (f.length < 33) return false;
        St10cData d = new St10cData();
        d.setPss(getInt(f, 3, 1)); d.setOel(getInt(f, 4, 1));
        d.setUel(getInt(f, 5, 1)); d.setScl(getInt(f, 6, 1));
        d.setSw1(getInt(f, 7, 1)); d.setTr(getDouble(f, 8, 0));
        d.setKr(getDouble(f, 9, 0)); d.setTc1(getDouble(f, 10, 0));
        d.setTb1(getDouble(f, 11, 0)); d.setTc2(getDouble(f, 12, 0));
        d.setTb2(getDouble(f, 13, 0)); d.setTuc1(getDouble(f, 14, 0));
        d.setTub1(getDouble(f, 15, 0)); d.setTuc2(getDouble(f, 16, 0));
        d.setTub2(getDouble(f, 17, 0)); d.setToc1(getDouble(f, 18, 0));
        d.setTob1(getDouble(f, 19, 0)); d.setToc2(getDouble(f, 20, 0));
        d.setTob2(getDouble(f, 21, 0)); d.setVrsmax(getDouble(f, 22, 0));
        d.setVrsmin(getDouble(f, 23, 0)); d.setVrmax(getDouble(f, 24, 0));
        d.setVrmin(getDouble(f, 25, 0)); d.setT1(getDouble(f, 26, 0));
        d.setKp(getDouble(f, 27, 0)); d.setKc(getDouble(f, 28, 0));
        d.setKi(getDouble(f, 29, 0)); d.setXl(getDouble(f, 30, 0));
        d.setThetaP(getDouble(f, 31, 0)); d.setVbmax(getDouble(f, 32, 0));
        return builder.addExcSt10c(busId, genId, d) != null;
    }

    // ESST2A: Tr Ka Ta Vrmax Vrmin Ke Te Kf Tf Kp Ki Kc Efdmax.
    // PSS/E fixes PowerWorld's optional UEL, Tb, and Tc extensions at zero.
    private boolean procExcEsst2a(String busId, String genId, String[] f) {
        if (f.length < 16) return false;
        Esst2aData d = new Esst2aData();
        d.setTr(getDouble(f, 3, 0)); d.setKa(getDouble(f, 4, 0));
        d.setTa(getDouble(f, 5, 0)); d.setVrmax(getDouble(f, 6, 0));
        d.setVrmin(getDouble(f, 7, 0)); d.setKe(getDouble(f, 8, 0));
        d.setTe(getDouble(f, 9, 0)); d.setKf(getDouble(f, 10, 0));
        d.setTf(getDouble(f, 11, 0)); d.setKp(getDouble(f, 12, 0));
        d.setKi(getDouble(f, 13, 0)); d.setKc(getDouble(f, 14, 0));
        d.setEfdmax(getDouble(f, 15, 0));
        return builder.addExcEsst2a(busId, genId, d) != null;
    }

    // EXST2: Tr Ka Ta Vrmax Vrmin Ke Te Kf Tf Kp Ki Kc Efdmax.
    // PSS/E omits PowerWorld/PSLF's optional Tb and Tc fields.
    private boolean procExcExst2(String busId, String genId, String[] f) {
        if (f.length < 16) return false;
        Exst2Data d = new Exst2Data();
        d.setTr(getDouble(f, 3, 0)); d.setKa(getDouble(f, 4, 0));
        d.setTa(getDouble(f, 5, 0)); d.setVrmax(getDouble(f, 6, 0));
        d.setVrmin(getDouble(f, 7, 0)); d.setKe(getDouble(f, 8, 0));
        d.setTe(getDouble(f, 9, 0)); d.setKf(getDouble(f, 10, 0));
        d.setTf(getDouble(f, 11, 0)); d.setKp(getDouble(f, 12, 0));
        d.setKi(getDouble(f, 13, 0)); d.setKc(getDouble(f, 14, 0));
        d.setEfdmax(getDouble(f, 15, 0));
        return builder.addExcExst2(busId, genId, d) != null;
    }

    // EXST3: native PSS/E 18-CON record. Spdmlt is not a PTI field.
    private boolean procExcExst3(String busId, String genId, String[] f) {
        if (f.length < 21) return false;
        Exst3Data d = new Exst3Data();
        d.setTr(getDouble(f,3,0));d.setVimax(getDouble(f,4,0));d.setVimin(getDouble(f,5,0));
        d.setKj(getDouble(f,6,0));d.setTc(getDouble(f,7,0));d.setTb(getDouble(f,8,0));
        d.setKa(getDouble(f,9,0));d.setTa(getDouble(f,10,0));d.setVrmax(getDouble(f,11,0));
        d.setVrmin(getDouble(f,12,0));d.setKg(getDouble(f,13,0));d.setKp(getDouble(f,14,0));
        d.setKi(getDouble(f,15,0));d.setEfdmax(getDouble(f,16,0));d.setKc(getDouble(f,17,0));
        d.setXl(getDouble(f,18,0));d.setVgmax(getDouble(f,19,0));d.setThetaP(getDouble(f,20,0));
        return builder.addExcExst3(busId,genId,d)!=null;
    }

    // ST5B: Tr Tc1 Tb1 Tc2 Tb2 Kr Vrmax Vrmin T1 Kc Tuc1 Tub1 Tuc2 Tub2 Toc1 Tob1 Toc2 Tob2
    // ESST5B: Tr Kr T1 Kc Vrmax Vrmin Tc1 Tb1 Tc2 Tb2 Toc1 Tob1 Toc2 Tob2 Tuc1 Tub1 Tuc2 Tub2
    private boolean procExcSt5b(String sourceName, String busId, String genId, String[] f) {
        if (f.length < 21) return false;
        St5bData d = new St5bData(); d.setTr(getDouble(f, 3, 0));
        if ("ESST5B".equalsIgnoreCase(sourceName)) {
            d.setKr(getDouble(f,4,0));d.setT1(getDouble(f,5,0));d.setKc(getDouble(f,6,0));
            d.setVrmax(getDouble(f,7,0));d.setVrmin(getDouble(f,8,0));
            d.setTc1(getDouble(f,9,0));d.setTb1(getDouble(f,10,0));
            d.setTc2(getDouble(f,11,0));d.setTb2(getDouble(f,12,0));
            d.setToc1(getDouble(f,13,0));d.setTob1(getDouble(f,14,0));
            d.setToc2(getDouble(f,15,0));d.setTob2(getDouble(f,16,0));
            d.setTuc1(getDouble(f,17,0));d.setTub1(getDouble(f,18,0));
            d.setTuc2(getDouble(f,19,0));d.setTub2(getDouble(f,20,0));
        } else {
            d.setTc1(getDouble(f,4,0));d.setTb1(getDouble(f,5,0));
            d.setTc2(getDouble(f,6,0));d.setTb2(getDouble(f,7,0));
            d.setKr(getDouble(f,8,0));d.setVrmax(getDouble(f,9,0));
            d.setVrmin(getDouble(f,10,0));d.setT1(getDouble(f,11,0));d.setKc(getDouble(f,12,0));
            d.setTuc1(getDouble(f,13,0));d.setTub1(getDouble(f,14,0));
            d.setTuc2(getDouble(f,15,0));d.setTub2(getDouble(f,16,0));
            d.setToc1(getDouble(f,17,0));d.setTob1(getDouble(f,18,0));
            d.setToc2(getDouble(f,19,0));d.setTob2(getDouble(f,20,0));
        }
        return builder.addExcSt5b(busId, genId, sourceName, d) != null;
    }

    // ST5C: OEL UEL, then the 18 CONs in PSS/E 36 Model Library 6.81.
    private boolean procExcSt5c(String busId,String genId,String[] f){
        if(f.length<23)return false;St5cData d=new St5cData();
        d.setOel(getInt(f,3,1));d.setUel(getInt(f,4,1));d.setTr(getDouble(f,5,0));
        d.setTc1(getDouble(f,6,0));d.setTb1(getDouble(f,7,0));d.setTc2(getDouble(f,8,0));d.setTb2(getDouble(f,9,0));
        d.setKr(getDouble(f,10,0));d.setVrmax(getDouble(f,11,0));d.setVrmin(getDouble(f,12,0));d.setT1(getDouble(f,13,0));
        d.setKc(getDouble(f,14,0));d.setTuc1(getDouble(f,15,0));d.setTub1(getDouble(f,16,0));
        d.setTuc2(getDouble(f,17,0));d.setTub2(getDouble(f,18,0));d.setToc1(getDouble(f,19,0));d.setTob1(getDouble(f,20,0));
        d.setToc2(getDouble(f,21,0));d.setTob2(getDouble(f,22,0));return builder.addExcSt5c(busId,genId,d)!=null;
    }

    // AC7B (27 values): TR KPR KIR KDR TDR VRMAX VRMIN KPA KIA VAMAX VAMIN
    // KP KL KF1 KF2 KF3 TF KC KD KE TE VFEMAX VEMIN E1 SE1 E2 SE2
    // ESAC7B (28 values) moves TE,VFEMAX,VEMIN,KE,KC,KD before KF1..TF and
    // appends SPDMLT. The source name therefore selects the record layout.
    private boolean procExcAc7b(String modelName, String busId, String genId, String[] f) {
        int required = modelName.equals("ESAC7B") ? 31 : 30;
        if (f.length < required) return false;
        com.interpss.dstab.controller.exc.ac7b.Ac7bData d =
                new com.interpss.dstab.controller.exc.ac7b.Ac7bData();
        d.setTr(getDouble(f,3,0)); d.setKpr(getDouble(f,4,0));
        d.setKir(getDouble(f,5,0)); d.setKdr(getDouble(f,6,0));
        d.setTdr(getDouble(f,7,0)); d.setVrmax(getDouble(f,8,0));
        d.setVrmin(getDouble(f,9,0)); d.setKpa(getDouble(f,10,0));
        d.setKia(getDouble(f,11,0)); d.setVamax(getDouble(f,12,0));
        d.setVamin(getDouble(f,13,0)); d.setKp(getDouble(f,14,0));
        d.setKl(getDouble(f,15,0));
        if (modelName.equals("ESAC7B")) {
            d.setTe(getDouble(f,16,0)); d.setVfemax(getDouble(f,17,0));
            d.setVemin(getDouble(f,18,0)); d.setKe(getDouble(f,19,0));
            d.setKc(getDouble(f,20,0)); d.setKd(getDouble(f,21,0));
            d.setKf1(getDouble(f,22,0)); d.setKf2(getDouble(f,23,0));
            d.setKf3(getDouble(f,24,0)); d.setTf(getDouble(f,25,0));
            d.setE1(getDouble(f,26,0)); d.setSe1(getDouble(f,27,0));
            d.setE2(getDouble(f,28,0)); d.setSe2(getDouble(f,29,0));
            d.setSpdmlt(getDouble(f,30,0));
        } else {
            d.setKf1(getDouble(f,16,0)); d.setKf2(getDouble(f,17,0));
            d.setKf3(getDouble(f,18,0)); d.setTf(getDouble(f,19,0));
            d.setKc(getDouble(f,20,0)); d.setKd(getDouble(f,21,0));
            d.setKe(getDouble(f,22,0)); d.setTe(getDouble(f,23,0));
            d.setVfemax(getDouble(f,24,0)); d.setVemin(getDouble(f,25,0));
            d.setE1(getDouble(f,26,0)); d.setSe1(getDouble(f,27,0));
            d.setE2(getDouble(f,28,0)); d.setSe2(getDouble(f,29,0));
        }
        return builder.addExcAc7b(busId, genId, modelName, d) != null;
    }

    // REXSYS: TR KVP KVI VIMAX TA TB1 TC1 TB2 TC2 VRMAX VRMIN KF TF TF1 TF2
    //         FBF KIP KII TP VFMAX VFMIN KH KE TE KC KD E1 SE1 E2 SE2 FLIMF
    private boolean procExcRexsys(String busId,String genId,String[] f) {
        if (f.length < 34) return false;
        com.interpss.dstab.controller.exc.rexsys.RexsysData d =
                new com.interpss.dstab.controller.exc.rexsys.RexsysData();
        d.setTr(getDouble(f,3,0));d.setKvp(getDouble(f,4,0));d.setKvi(getDouble(f,5,0));
        d.setVimax(getDouble(f,6,0));d.setTa(getDouble(f,7,0));d.setTb1(getDouble(f,8,0));
        d.setTc1(getDouble(f,9,0));d.setTb2(getDouble(f,10,0));d.setTc2(getDouble(f,11,0));
        d.setVrmax(getDouble(f,12,0));d.setVrmin(getDouble(f,13,0));d.setKf(getDouble(f,14,0));
        d.setTf(getDouble(f,15,0));d.setTf1(getDouble(f,16,0));d.setTf2(getDouble(f,17,0));
        d.setFbf(getIntegralConstant(f,18,0));d.setKip(getDouble(f,19,0));d.setKii(getDouble(f,20,0));
        d.setTp(getDouble(f,21,0));d.setVfmax(getDouble(f,22,0));d.setVfmin(getDouble(f,23,0));
        d.setKh(getDouble(f,24,0));d.setKe(getDouble(f,25,0));d.setTe(getDouble(f,26,0));
        d.setKc(getDouble(f,27,0));d.setKd(getDouble(f,28,0));d.setE1(getDouble(f,29,0));
        d.setSe1(getDouble(f,30,0));d.setE2(getDouble(f,31,0));d.setSe2(getDouble(f,32,0));
        d.setFlimf(getIntegralConstant(f,33,0));
        return builder.addExcRexsys(busId,genId,d)!=null;
    }

    // IEEET4/EXDC4: IBUS MODEL ID KR TRH KV VRMAX VRMIN TE KE E1 SE1 E2 SE2
    private boolean procExcIeeet4(String modelName, String busId, String genId, String[] f) {
        return builder.addExcIeeet4(busId, genId, modelName,
                getDouble(f, 3, 0), getDouble(f, 4, 0), getDouble(f, 5, 0),
                getDouble(f, 6, 0), getDouble(f, 7, 0), getDouble(f, 8, 0),
                getDouble(f, 9, 0), getDouble(f, 10, 0), getDouble(f, 11, 0),
                getDouble(f, 12, 0), getDouble(f, 13, 0)) != null;
    }

    // EXST1: IBUS 'EXST1' ID TR VIMAX VIMIN TC TB KA TA VRMAX VRMIN KC KF TF
    //        idx:  0   1   2  3   4     5    6  7  8  9   10    11   12 13 14
    private boolean procExcExst1(String busId, String genId, String[] f) throws InterpssException {
        double tr = getDouble(f, 3, 0);
        double ka = getDouble(f, 8, 0);
        double ta = getDouble(f, 9, 0);
        double tc = getDouble(f, 6, 0);
        double tb = getDouble(f, 7, 0);
        double vrmax = getDouble(f, 10, 0);
        double vrmin = getDouble(f, 11, 0);
        double kf = getDouble(f, 13, 0);
        double tf = getDouble(f, 14, 0);
        double kc = getDouble(f, 12, 0);
        double vimax = getDouble(f, 4, 0);
        double vimin = getDouble(f, 5, 0);
        var exciter = builder.addExcIeee1981St1(busId, genId, tr, ka, ta, tc, tb,
                vrmax, vrmin, kf, tf, kc, vimax, vimin);
        if (exciter == null) return false;
        exciter.getData().setFieldVoltageLimitConvention(
                com.interpss.dstab.controller.exc.ieee1981st1.IEEE1981ST1ExciterData
                        .FieldVoltageLimitConvention.EXST1);
        return true;
    }

    // Native PSS/E EXAC1: exactly 17 CONs; PowerWorld's Spdmlt is not a DYR field.
    private boolean procExcExac1(String busId,String genId,String[] f) {
        if (f.length<20) return false;
        Exac1Data d=new Exac1Data();
        d.setTr(getDouble(f,3,0)); d.setTb(getDouble(f,4,0)); d.setTc(getDouble(f,5,0));
        d.setKa(getDouble(f,6,0)); d.setTa(getDouble(f,7,0)); d.setVrmax(getDouble(f,8,0));
        d.setVrmin(getDouble(f,9,0)); d.setTe(getDouble(f,10,0)); d.setKf(getDouble(f,11,0));
        d.setTf(getDouble(f,12,0)); d.setKc(getDouble(f,13,0)); d.setKd(getDouble(f,14,0));
        d.setKe(getDouble(f,15,0)); d.setE1(getDouble(f,16,0)); d.setSe1(getDouble(f,17,0));
        d.setE2(getDouble(f,18,0)); d.setSe2(getDouble(f,19,0));
        return builder.addExcExac1(busId,genId,d)!=null;
    }

    // ESURRY/EXAC1M: Tr Ta Tb Tc Td K10 T1 K16 Kf Tf Vrmax Vrmin Te E1 SE1 E2 SE2 Kc Kd Ke
    private boolean procExcEsurry(String busId,String genId,String[] f) {
        if (f.length<23) return false;
        EsurryData d=new EsurryData();
        d.setTr(getDouble(f,3,0)); d.setTa(getDouble(f,4,0));
        d.setTb(getDouble(f,5,0)); d.setTc(getDouble(f,6,0));
        d.setTd(getDouble(f,7,0)); d.setK10(getDouble(f,8,0));
        d.setT1(getDouble(f,9,0)); d.setK16(getDouble(f,10,0));
        d.setKf(getDouble(f,11,0)); d.setTf(getDouble(f,12,0));
        d.setVrmax(getDouble(f,13,0)); d.setVrmin(getDouble(f,14,0));
        d.setTe(getDouble(f,15,0)); d.setE1(getDouble(f,16,0));
        d.setSe1(getDouble(f,17,0)); d.setE2(getDouble(f,18,0));
        d.setSe2(getDouble(f,19,0)); d.setKc(getDouble(f,20,0));
        d.setKd(getDouble(f,21,0)); d.setKe(getDouble(f,22,0));
        return builder.addExcEsurry(busId,genId,d)!=null;
    }

    // Native PSS/E EXAC1A: 17 CONs, with EFD rather than VFE driving the washout feedback.
    // PowerWorld's Spdmlt is a typed extension and is not an 18th PSS/E value.
    private boolean procExcExac1a(String busId,String genId,String[] f) {
        if (f.length<20) return false;
        Exac1aData d=new Exac1aData();
        d.setTr(getDouble(f,3,0)); d.setTb(getDouble(f,4,0)); d.setTc(getDouble(f,5,0));
        d.setKa(getDouble(f,6,0)); d.setTa(getDouble(f,7,0)); d.setVrmax(getDouble(f,8,0));
        d.setVrmin(getDouble(f,9,0)); d.setTe(getDouble(f,10,0)); d.setKf(getDouble(f,11,0));
        d.setTf(getDouble(f,12,0)); d.setKc(getDouble(f,13,0)); d.setKd(getDouble(f,14,0));
        d.setKe(getDouble(f,15,0)); d.setE1(getDouble(f,16,0)); d.setSe1(getDouble(f,17,0));
        d.setE2(getDouble(f,18,0)); d.setSe2(getDouble(f,19,0));
        return builder.addExcExac1a(busId,genId,d)!=null;
    }

    // Native PSS/E EXAC2: 23 CONs; PowerWorld's Spdmlt is not a DYR field.
    // IBUS MODEL ID Tr Tb Tc Ka Ta VaMax VaMin Kb VrMax VrMin Te Kl Kh Kf Tf Kc Kd Ke VLr E1 SE1 E2 SE2
    private boolean procExcExac2(String busId,String genId,String[] f) {
        if(f.length<26)return false;
        Exac2Data d=new Exac2Data();
        d.setTr(getDouble(f,3,0));d.setTb(getDouble(f,4,0));d.setTc(getDouble(f,5,0));
        d.setKa(getDouble(f,6,0));d.setTa(getDouble(f,7,0));d.setVamax(getDouble(f,8,0));
        d.setVamin(getDouble(f,9,0));d.setKb(getDouble(f,10,0));d.setVrmax(getDouble(f,11,0));
        d.setVrmin(getDouble(f,12,0));d.setTe(getDouble(f,13,0));d.setKl(getDouble(f,14,0));
        d.setKh(getDouble(f,15,0));d.setKf(getDouble(f,16,0));d.setTf(getDouble(f,17,0));
        d.setKc(getDouble(f,18,0));d.setKd(getDouble(f,19,0));d.setKe(getDouble(f,20,0));
        d.setVlr(getDouble(f,21,0));d.setE1(getDouble(f,22,0));d.setSe1(getDouble(f,23,0));
        d.setE2(getDouble(f,24,0));d.setSe2(getDouble(f,25,0));
        return builder.addExcExac2(busId,genId,d)!=null;
    }

    // Native PSS/E ESAC1A: 19 CONs, with no PowerWorld-only Spdmlt field.
    // IBUS 'ESAC1A' ID Tr Tb Tc Ka Ta VaMax VaMin Te Kf Tf Kc Kd Ke E1 SE1 E2 SE2 VrMax VrMin
    private boolean procExcEsac1a(String busId,String genId,String[] f) {
        if (f.length<22) return false;
        Esac1aData d=new Esac1aData();
        d.setTr(getDouble(f,3,0)); d.setTb(getDouble(f,4,0)); d.setTc(getDouble(f,5,0));
        d.setKa(getDouble(f,6,0)); d.setTa(getDouble(f,7,0)); d.setVamax(getDouble(f,8,0));
        d.setVamin(getDouble(f,9,0)); d.setTe(getDouble(f,10,0)); d.setKf(getDouble(f,11,0));
        d.setTf(getDouble(f,12,0)); d.setKc(getDouble(f,13,0)); d.setKd(getDouble(f,14,0));
        d.setKe(getDouble(f,15,0)); d.setE1(getDouble(f,16,0)); d.setSe1(getDouble(f,17,0));
        d.setE2(getDouble(f,18,0)); d.setSe2(getDouble(f,19,0)); d.setVrmax(getDouble(f,20,0));
        d.setVrmin(getDouble(f,21,0));
        return builder.addExcEsac1a(busId,genId,d)!=null;
    }

    // AC1C: IBUS 'AC1C' ID OEL UEL Tr Tb Tc Ka Ta VaMax VaMin Te Kf Tf
    //       Kc Kd Ke E1 SE1 E2 SE2 EfeMax EfeMin VfeMax VeMin
    // PSS/E exposes OEL/UEL locations; the IEEE SCL location remains available
    // through the typed API and defaults to unused for DYR records.
    private boolean procExcAc1c(String busId,String genId,String[] f) {
        if (f.length<26) return false;
        Ac1cData d=new Ac1cData();
        d.setOelLocation(getInt(f,3,0));d.setUelLocation(getInt(f,4,0));
        d.setTr(getDouble(f,5,0));d.setTb(getDouble(f,6,0));d.setTc(getDouble(f,7,0));
        d.setKa(getDouble(f,8,0));d.setTa(getDouble(f,9,0));
        d.setVamax(getDouble(f,10,0));d.setVamin(getDouble(f,11,0));
        d.setTe(getDouble(f,12,0));d.setKf(getDouble(f,13,0));d.setTf(getDouble(f,14,0));
        d.setKc(getDouble(f,15,0));d.setKd(getDouble(f,16,0));d.setKe(getDouble(f,17,0));
        d.setE1(getDouble(f,18,0));d.setSe1(getDouble(f,19,0));
        d.setE2(getDouble(f,20,0));d.setSe2(getDouble(f,21,0));
        d.setEfemax(getDouble(f,22,0));d.setEfemin(getDouble(f,23,0));
        d.setVfemax(getDouble(f,24,0));d.setVemin(getDouble(f,25,0));
        return builder.addExcAc1c(busId,genId,d)!=null;
    }

    // AC2C: IBUS 'AC2C' ID OEL UEL Tr Tb Tc Ka Ta VaMax VaMin Kb EfeMax
    //       EfeMin Te VfeMax Kh Kf Tf Kc Kd Ke E1 SE1 E2 SE2 VeMin
    // The IEEE SCL location is typed-only because it is absent from PSS/E DYR.
    private boolean procExcAc2c(String busId,String genId,String[] f) {
        if (f.length<28) return false;
        Ac2cData d=new Ac2cData();
        d.setOelLocation(getInt(f,3,0));d.setUelLocation(getInt(f,4,0));
        d.setTr(getDouble(f,5,0));d.setTb(getDouble(f,6,0));d.setTc(getDouble(f,7,0));
        d.setKa(getDouble(f,8,0));d.setTa(getDouble(f,9,0));
        d.setVamax(getDouble(f,10,0));d.setVamin(getDouble(f,11,0));d.setKb(getDouble(f,12,0));
        d.setEfemax(getDouble(f,13,0));d.setEfemin(getDouble(f,14,0));
        d.setTe(getDouble(f,15,0));d.setVfemax(getDouble(f,16,0));d.setKh(getDouble(f,17,0));
        d.setKf(getDouble(f,18,0));d.setTf(getDouble(f,19,0));d.setKc(getDouble(f,20,0));
        d.setKd(getDouble(f,21,0));d.setKe(getDouble(f,22,0));
        d.setE1(getDouble(f,23,0));d.setSe1(getDouble(f,24,0));
        d.setE2(getDouble(f,25,0));d.setSe2(getDouble(f,26,0));d.setVemin(getDouble(f,27,0));
        return builder.addExcAc2c(busId,genId,d)!=null;
    }

    // AC3C: IBUS 'AC3C' ID OEL UEL Tr Tb Tc Ka Ta VaMax VaMin Te VeMin Kr
    //       Kf Tf Kn Efdn Kc Kd Ke VfeMax E1 SE1 E2 SE2 Kpr Kir Kdr Tdr
    //       VpidMax VpidMin. SCL and Spdmlt are not PSS/E DYR fields.
    private boolean procExcAc3c(String busId,String genId,String[] f) {
        if (f.length<33) return false;
        Ac3cData d=new Ac3cData();d.setOelLocation(getInt(f,3,0));d.setUelLocation(getInt(f,4,0));
        d.setTr(getDouble(f,5,0));d.setTb(getDouble(f,6,0));d.setTc(getDouble(f,7,0));
        d.setKa(getDouble(f,8,0));d.setTa(getDouble(f,9,0));d.setVamax(getDouble(f,10,0));d.setVamin(getDouble(f,11,0));
        d.setTe(getDouble(f,12,0));d.setVemin(getDouble(f,13,0));d.setKr(getDouble(f,14,0));
        d.setKf(getDouble(f,15,0));d.setTf(getDouble(f,16,0));d.setKn(getDouble(f,17,0));d.setEfdn(getDouble(f,18,0));
        d.setKc(getDouble(f,19,0));d.setKd(getDouble(f,20,0));d.setKe(getDouble(f,21,0));d.setVfemax(getDouble(f,22,0));
        d.setE1(getDouble(f,23,0));d.setSe1(getDouble(f,24,0));d.setE2(getDouble(f,25,0));d.setSe2(getDouble(f,26,0));
        d.setKpr(getDouble(f,27,0));d.setKir(getDouble(f,28,0));d.setKdr(getDouble(f,29,0));d.setTdr(getDouble(f,30,0));
        d.setVpidmax(getDouble(f,31,0));d.setVpidmin(getDouble(f,32,0));
        return builder.addExcAc3c(busId,genId,d)!=null;
    }

    // AC4C: IBUS 'AC4C' ID OEL UEL Tr ViMax ViMin Tc Tb Ka Ta VrMax VrMin Kc.
    // SCL is an IEEE/PowerWorld typed input and is not a PSS/E DYR field.
    private boolean procExcAc4c(String busId,String genId,String[] f) {
        if(f.length<15)return false;
        Ac4cData d=new Ac4cData();d.setOelLocation(getInt(f,3,0));d.setUelLocation(getInt(f,4,0));
        d.setTr(getDouble(f,5,0));d.setVimax(getDouble(f,6,0));d.setVimin(getDouble(f,7,0));
        d.setTc(getDouble(f,8,0));d.setTb(getDouble(f,9,0));d.setKa(getDouble(f,10,0));
        d.setTa(getDouble(f,11,0));d.setVrmax(getDouble(f,12,0));d.setVrmin(getDouble(f,13,0));
        d.setKc(getDouble(f,14,0));return builder.addExcAc4c(busId,genId,d)!=null;
    }

    // AC5C: IBUS 'AC5C' ID OEL UEL Tr Ka Ta VaMax VaMin Ke Te Kf Tf1 Tf2
    //       Tf3 E1 SE1 E2 SE2 Kc Kd VfeMax VeMin.
    // SCL and Spdmlt are typed PowerWorld/IEEE inputs, not PSS/E DYR fields.
    private boolean procExcAc5c(String busId,String genId,String[] f){
        if(f.length<24)return false;
        Ac5cData d=new Ac5cData();d.setOelLocation(getInt(f,3,0));d.setUelLocation(getInt(f,4,0));
        d.setTr(getDouble(f,5,0));d.setKa(getDouble(f,6,0));d.setTa(getDouble(f,7,0));
        d.setVamax(getDouble(f,8,0));d.setVamin(getDouble(f,9,0));d.setKe(getDouble(f,10,0));
        d.setTe(getDouble(f,11,0));d.setKf(getDouble(f,12,0));d.setTf1(getDouble(f,13,0));
        d.setTf2(getDouble(f,14,0));d.setTf3(getDouble(f,15,0));d.setE1(getDouble(f,16,0));
        d.setSe1(getDouble(f,17,0));d.setE2(getDouble(f,18,0));d.setSe2(getDouble(f,19,0));
        d.setKc(getDouble(f,20,0));d.setKd(getDouble(f,21,0));d.setVfemax(getDouble(f,22,0));
        d.setVemin(getDouble(f,23,0));return builder.addExcAc5c(busId,genId,d)!=null;
    }

    // AC6C: IBUS 'AC6C' ID OEL UEL Tr Ka Ta Tk Tb Tc VaMax VaMin EFEmax
    //       EFEmin Te Vfelim Kh Vhmax Th Tj Kc Kd Ke E1 SE1 E2 SE2 Vfemax Vemin.
    // SCL and Spdmlt are typed PowerWorld/IEEE inputs, not PSS/E DYR fields.
    private boolean procExcAc6c(String busId,String genId,String[] f){
        if(f.length<30)return false;
        Ac6cData d=new Ac6cData();d.setOelLocation(getInt(f,3,0));d.setUelLocation(getInt(f,4,0));
        d.setTr(getDouble(f,5,0));d.setKa(getDouble(f,6,0));d.setTa(getDouble(f,7,0));
        d.setTk(getDouble(f,8,0));d.setTb(getDouble(f,9,0));d.setTc(getDouble(f,10,0));
        d.setVamax(getDouble(f,11,0));d.setVamin(getDouble(f,12,0));
        d.setEfemax(getDouble(f,13,0));d.setEfemin(getDouble(f,14,0));d.setTe(getDouble(f,15,0));
        d.setVfelim(getDouble(f,16,0));d.setKh(getDouble(f,17,0));d.setVhmax(getDouble(f,18,0));
        d.setTh(getDouble(f,19,0));d.setTj(getDouble(f,20,0));d.setKc(getDouble(f,21,0));
        d.setKd(getDouble(f,22,0));d.setKe(getDouble(f,23,0));d.setE1(getDouble(f,24,0));
        d.setSe1(getDouble(f,25,0));d.setE2(getDouble(f,26,0));d.setSe2(getDouble(f,27,0));
        d.setVfemax(getDouble(f,28,0));d.setVemin(getDouble(f,29,0));
        return builder.addExcAc6c(busId,genId,d)!=null;
    }

    // AC7C (38 values): OEL UEL VOS SW1 SW2 TR KPR KIR KDR TDR VRMAX VRMIN
    // KPA KIA VAMAX VAMIN KP KL KF1 KF2 KF3 TF KC KD KE TE VFEMAX VEMIN
    // E1 SE1 E2 SE2 KI XL THETAP KC1 VBMAX KR. SCL and Spdmlt are typed-only.
    private boolean procExcAc7c(String busId,String genId,String[] f){
        if(f.length<41)return false;
        com.interpss.dstab.controller.exc.ac7c.Ac7cData d=
                new com.interpss.dstab.controller.exc.ac7c.Ac7cData();
        d.setOelLocation(getInt(f,3,0));d.setUelLocation(getInt(f,4,0));
        d.setVosLocation(getInt(f,5,1));d.setSw1(getInt(f,6,1));d.setSw2(getInt(f,7,1));
        d.setTr(getDouble(f,8,0));d.setKpr(getDouble(f,9,0));d.setKir(getDouble(f,10,0));
        d.setKdr(getDouble(f,11,0));d.setTdr(getDouble(f,12,0));d.setVrmax(getDouble(f,13,0));
        d.setVrmin(getDouble(f,14,0));d.setKpa(getDouble(f,15,0));d.setKia(getDouble(f,16,0));
        d.setVamax(getDouble(f,17,0));d.setVamin(getDouble(f,18,0));d.setKp(getDouble(f,19,0));
        d.setKl(getDouble(f,20,0));d.setKf1(getDouble(f,21,0));d.setKf2(getDouble(f,22,0));
        d.setKf3(getDouble(f,23,0));d.setTf(getDouble(f,24,0));d.setKc(getDouble(f,25,0));
        d.setKd(getDouble(f,26,0));d.setKe(getDouble(f,27,0));d.setTe(getDouble(f,28,0));
        d.setVfemax(getDouble(f,29,0));d.setVemin(getDouble(f,30,0));d.setE1(getDouble(f,31,0));
        d.setSe1(getDouble(f,32,0));d.setE2(getDouble(f,33,0));d.setSe2(getDouble(f,34,0));
        d.setKi(getDouble(f,35,0));d.setXl(getDouble(f,36,0));d.setThetaP(getDouble(f,37,0));
        d.setKc1(getDouble(f,38,0));d.setVbmax(getDouble(f,39,0));d.setKr(getDouble(f,40,0));
        return builder.addExcAc7c(busId,genId,d)!=null;
    }

    // Native PSS/E ESAC2A: 22 CONs; PowerWorld/PSLF Spdmlt is not a DYR field.
    // IBUS MODEL ID Tr Tb Tc Ka Ta VaMax VaMin Kb VrMax VrMin Te VfeMax Kh Kf Tf Kc Kd Ke E1 SE1 E2 SE2
    private boolean procExcEsac2a(String busId,String genId,String[] f) {
        if (f.length<25) return false;
        Esac2aData d=new Esac2aData();
        d.setTr(getDouble(f,3,0));d.setTb(getDouble(f,4,0));d.setTc(getDouble(f,5,0));
        d.setKa(getDouble(f,6,0));d.setTa(getDouble(f,7,0));d.setVamax(getDouble(f,8,0));
        d.setVamin(getDouble(f,9,0));d.setKb(getDouble(f,10,0));d.setVrmax(getDouble(f,11,0));
        d.setVrmin(getDouble(f,12,0));d.setTe(getDouble(f,13,0));d.setVfemax(getDouble(f,14,0));
        d.setKh(getDouble(f,15,0));d.setKf(getDouble(f,16,0));d.setTf(getDouble(f,17,0));
        d.setKc(getDouble(f,18,0));d.setKd(getDouble(f,19,0));d.setKe(getDouble(f,20,0));
        d.setE1(getDouble(f,21,0));d.setSe1(getDouble(f,22,0));d.setE2(getDouble(f,23,0));
        d.setSe2(getDouble(f,24,0));
        return builder.addExcEsac2a(busId,genId,d)!=null;
    }

    // Native PSS/E ESAC3A: 22 CONs. EXAC3A is a PowerWorld/PSLF cross-catalog
    // name, not a second PSS/E DYR model or alias.
    // IBUS MODEL ID Tr Tb Tc Ka Ta VaMax VaMin Te VeMin Kr Kf Tf Kn Efdn
    //               Kc Kd Ke VfeMax E1 SE1 E2 SE2
    private boolean procExcEsac3a(String busId,String genId,String[] f) {
        if (f.length<25) return false;
        Esac3aData d=new Esac3aData();
        d.setTr(getDouble(f,3,0));d.setTb(getDouble(f,4,0));d.setTc(getDouble(f,5,0));
        d.setKa(getDouble(f,6,0));d.setTa(getDouble(f,7,0));d.setVamax(getDouble(f,8,0));
        d.setVamin(getDouble(f,9,0));d.setTe(getDouble(f,10,0));d.setVemin(getDouble(f,11,0));
        d.setKr(getDouble(f,12,0));d.setKf(getDouble(f,13,0));d.setTf(getDouble(f,14,0));
        d.setKn(getDouble(f,15,0));d.setEfdn(getDouble(f,16,0));d.setKc(getDouble(f,17,0));
        d.setKd(getDouble(f,18,0));d.setKe(getDouble(f,19,0));d.setVfemax(getDouble(f,20,0));
        d.setE1(getDouble(f,21,0));d.setSe1(getDouble(f,22,0));d.setE2(getDouble(f,23,0));
        d.setSe2(getDouble(f,24,0));
        return builder.addExcEsac3a(busId,genId,d)!=null;
    }

    // ESAC6A: IBUS MODEL ID Tr Ka Ta Tk Tb Tc VaMax VaMin VrMax VrMin Te
    //          VfeLim Kh VhMax Th Tj Kc Kd Ke E1 SE1 E2 SE2
    // Spdmlt is a typed PowerWorld property, not a native PSS/E DYR parameter.
    private boolean procExcEsac6a(String busId,String genId,String[] f) {
        if (f.length<26) return false;
        Esac6aData d=new Esac6aData();
        d.setTr(getDouble(f,3,0));d.setKa(getDouble(f,4,0));d.setTa(getDouble(f,5,0));
        d.setTk(getDouble(f,6,0));d.setTb(getDouble(f,7,0));d.setTc(getDouble(f,8,0));
        d.setVamax(getDouble(f,9,0));d.setVamin(getDouble(f,10,0));
        d.setVrmax(getDouble(f,11,0));d.setVrmin(getDouble(f,12,0));
        d.setTe(getDouble(f,13,0));d.setVfelim(getDouble(f,14,0));
        d.setKh(getDouble(f,15,0));d.setVhmax(getDouble(f,16,0));
        d.setTh(getDouble(f,17,0));d.setTj(getDouble(f,18,0));
        d.setKc(getDouble(f,19,0));d.setKd(getDouble(f,20,0));d.setKe(getDouble(f,21,0));
        d.setE1(getDouble(f,22,0));d.setSe1(getDouble(f,23,0));
        d.setE2(getDouble(f,24,0));d.setSe2(getDouble(f,25,0));
        return builder.addExcEsac6a(busId,genId,d)!=null;
    }

    // ==================== Governor Model Parsers ====================

    private boolean procPssSt2cut(String busId, String genId, String[] f) {
        if (f.length < 23) return false;
        int mode1 = getInt(f, 3, 0);
        int mode2 = getInt(f, 5, 0);
        int remoteBus1 = getInt(f, 4, 0);
        int remoteBus2 = getInt(f, 6, 0);
        BaseDStabBus<?, ?> firstBus = resolveSt2cutBus(busId, remoteBus1);
        BaseDStabBus<?, ?> secondBus = resolveSt2cutBus(busId, remoteBus2);
        if (!isSupportedSt2cutMode(mode1) || !isSupportedSt2cutMode(mode2)
                || firstBus == null || secondBus == null) {
            log.warn("ST2CUT remote or unsupported signal mode at bus {}", busId);
            return false;
        }
        var machine = builder.getBaseDStabNetwork().getMachine(busId + "-mach" + genId);
        if (machine == null || machine.getExciter() == null) {
            log.warn("ST2CUT at bus {} requires a loaded exciter", busId);
            return false;
        }
        St2cutData data = new St2cutData(
                mode1, remoteBus1, mode2, remoteBus2,
                getDouble(f, 7, 0), getDouble(f, 8, 0),
                getDouble(f, 9, 0), getDouble(f, 10, 0),
                getDouble(f, 11, 0), getDouble(f, 12, 0),
                getDouble(f, 13, 0), getDouble(f, 14, 0),
                getDouble(f, 15, 0), getDouble(f, 16, 0),
                getDouble(f, 17, 0), getDouble(f, 18, 0),
                getDouble(f, 19, 0), getDouble(f, 20, 0),
                getDouble(f, 21, 0), getDouble(f, 22, 0));
        St2cutStabilizer stabilizer =
                new St2cutStabilizer(busId + "-st2cut" + genId, data, machine);
        stabilizer.setInputSignalBuses(firstBus, secondBus);
        return true;
    }

    // ESST1A: IBUS 'ESST1A' ID UEL VOS TR VIMAX VIMIN TC TB TC1 TB1 KA TA
    //         VAMAX VAMIN VRMAX VRMIN KC KF TF KLR ILR
    private boolean procExcEsst1a(String busId, String genId, String[] f) throws InterpssException {
        int uel = getInt(f, 3, 1);
        int vos = getInt(f, 4, 1);
        double tr = getDouble(f, 5, 0);
        double vimax = getDouble(f, 6, 0);
        double vimin = getDouble(f, 7, 0);
        double tc = getDouble(f, 8, 0);
        double tb = getDouble(f, 9, 0);
        double tc1 = getDouble(f, 10, 0);
        double tb1 = getDouble(f, 11, 0);
        double ka = getDouble(f, 12, 0);
        double ta = getDouble(f, 13, 0);
        double vamax = getDouble(f, 14, 0);
        double vamin = getDouble(f, 15, 0);
        double vrmax = getDouble(f, 16, 0);
        double vrmin = getDouble(f, 17, 0);
        double kc = getDouble(f, 18, 0);
        double kf = getDouble(f, 19, 0);
        double tf = getDouble(f, 20, 0);
        double klr = getDouble(f, 21, 0);
        double ilr = getDouble(f, 22, 0);
        builder.addExcEsst1a(busId, genId, uel, vos, tr, vimax, vimin,
                tc, tb, tc1, tb1, ka, ta, vamax, vamin, vrmax, vrmin,
                kc, kf, tf, klr, ilr);
        return true;
    }

    // ESDC2A: Tr Ka Ta Tb Tc Vrmax Vrmin Ke Te Kf Tf1 Switch E1 SE1 E2 SE2
    private boolean procExcEsdc2a(String busId, String genId, String[] f) {
        if (f.length < 19) return false;
        return builder.addExcEsdc2a(busId, genId,
                getDouble(f, 3, 0), getDouble(f, 4, 0), getDouble(f, 5, 0),
                getDouble(f, 7, 0), getDouble(f, 6, 0),
                getDouble(f, 8, 0), getDouble(f, 9, 0),
                getDouble(f, 10, 0), getDouble(f, 11, 0),
                getDouble(f, 12, 0), getDouble(f, 13, 0),
                getDouble(f, 14, 0),
                getDouble(f, 15, 0), getDouble(f, 16, 0),
                getDouble(f, 17, 0), getDouble(f, 18, 0)) != null;
    }

    // ESDC1A: Tr Ka Ta Tb Tc Vrmax Vrmin Ke Te Kf Tf1 Switch E1 SE1 E2 SE2
    private boolean procExcEsdc1a(String busId, String genId, String[] f) {
        if (f.length < 19) return false;
        return builder.addExcEsdc1a(busId, genId,
                getDouble(f, 3, 0), getDouble(f, 4, 0), getDouble(f, 5, 0),
                getDouble(f, 7, 0), getDouble(f, 6, 0),
                getDouble(f, 8, 0), getDouble(f, 9, 0),
                getDouble(f, 10, 0), getDouble(f, 11, 0),
                getDouble(f, 12, 0), getDouble(f, 13, 0), getDouble(f, 14, 0),
                getDouble(f, 15, 0), getDouble(f, 16, 0),
                getDouble(f, 17, 0), getDouble(f, 18, 0)) != null;
    }

    // DC1C/DC2C: OEL UEL Tr Ka Ta Tb Tc Vrmax Vrmin Ke Te Kf Tf1
    //             E1 SE1 E2 SE2 Vemax Vemin. SCL/Spdmlt are typed-only.
    private boolean procExcDc1c(String busId, String genId, String[] f) {
        if (f.length < 22) return false;
        return builder.addExcDc1c(busId, genId,
                getInt(f, 3, 0), getInt(f, 4, 0),
                getDouble(f, 5, 0), getDouble(f, 6, 0), getDouble(f, 7, 0),
                getDouble(f, 8, 0), getDouble(f, 9, 0),
                getDouble(f, 10, 0), getDouble(f, 11, 0),
                getDouble(f, 12, 0), getDouble(f, 13, 0),
                getDouble(f, 14, 0), getDouble(f, 15, 0),
                getDouble(f, 16, 0), getDouble(f, 17, 0),
                getDouble(f, 18, 0), getDouble(f, 19, 0),
                getDouble(f, 20, 0), getDouble(f, 21, 0)) != null;
    }

    private boolean procExcDc2c(String busId, String genId, String[] f) {
        if (f.length < 22) return false;
        return builder.addExcDc2c(busId, genId,
                getInt(f, 3, 0), getInt(f, 4, 0),
                getDouble(f, 5, 0), getDouble(f, 6, 0), getDouble(f, 7, 0),
                getDouble(f, 8, 0), getDouble(f, 9, 0),
                getDouble(f, 10, 0), getDouble(f, 11, 0),
                getDouble(f, 12, 0), getDouble(f, 13, 0),
                getDouble(f, 14, 0), getDouble(f, 15, 0),
                getDouble(f, 16, 0), getDouble(f, 17, 0),
                getDouble(f, 18, 0), getDouble(f, 19, 0),
                getDouble(f, 20, 0), getDouble(f, 21, 0)) != null;
    }

    // ESAC5A: IBUS 'ESAC5A' ID Tr Ka Ta Vrmax Vrmin Ke Te Kf Tf1 Tf2 Tf3 E1 SE1 E2 SE2.
    // PowerWorld Spdmlt is a typed-only extension, not a native PSS/E DYR field.
    private boolean procExcEsac5a(String busId, String genId, String[] f) {
        if (f.length < 18) return false;
        Esac5aData data = new Esac5aData();
        data.setTr(getDouble(f, 3, 0)); data.setKa(getDouble(f, 4, 0));
        data.setTa(getDouble(f, 5, 0)); data.setVrmax(getDouble(f, 6, 0));
        data.setVrmin(getDouble(f, 7, 0)); data.setKe(getDouble(f, 8, 0));
        data.setTe(getDouble(f, 9, 0)); data.setKf(getDouble(f, 10, 0));
        data.setTf1(getDouble(f, 11, 0)); data.setTf2(getDouble(f, 12, 0));
        data.setTf3(getDouble(f, 13, 0)); data.setE1(getDouble(f, 14, 0));
        data.setSe1(getDouble(f, 15, 0)); data.setE2(getDouble(f, 16, 0));
        data.setSe2(getDouble(f, 17, 0));
        return builder.addExcEsac5a(busId, genId, data) != null;
    }

    private boolean procExcEsst3a(String busId, String genId, String[] f) {
        if (f.length < 24) return false;
        return builder.addExcEsst3a(busId, genId,
                getDouble(f, 3, 0), getDouble(f, 4, 0), getDouble(f, 5, 0),
                getDouble(f, 6, 0), getDouble(f, 7, 0), getDouble(f, 8, 0),
                getDouble(f, 9, 0), getDouble(f, 10, 0),
                getDouble(f, 11, 0), getDouble(f, 12, 0),
                getDouble(f, 13, 0), getDouble(f, 14, 0), getDouble(f, 15, 0),
                getDouble(f, 16, 0), getDouble(f, 17, 0), getDouble(f, 18, 0),
                getDouble(f, 19, 0), getDouble(f, 20, 0), getDouble(f, 21, 0),
                getDouble(f, 22, 0), getDouble(f, 23, 0)) != null;
    }

    private boolean procExcEsst4b(String busId, String genId, String[] f) {
        if (f.length < 20) return false;
        IEEE2005ST4BExciterData d = new IEEE2005ST4BExciterData();
        d.setIntegralStateLimits(true);
        d.setTr(getDouble(f, 3, 0)); d.setKpr(getDouble(f, 4, 0));
        d.setKir(getDouble(f, 5, 0)); d.setVrmax(getDouble(f, 6, 0));
        d.setVrmin(getDouble(f, 7, 0)); d.setTa(getDouble(f, 8, 0));
        d.setKpm(getDouble(f, 9, 0)); d.setKim(getDouble(f, 10, 0));
        d.setVmmax(getDouble(f, 11, 0)); d.setVmmin(getDouble(f, 12, 0));
        d.setKg(getDouble(f, 13, 0)); d.setKp(getDouble(f, 14, 0));
        d.setKi(getDouble(f, 15, 0)); d.setVbmax(getDouble(f, 16, 0));
        d.setKc(getDouble(f, 17, 0)); d.setXl(getDouble(f, 18, 0));
        d.setAngKp(getDouble(f, 19, 0));
        if (f.length > 20) d.setVgmax(getDouble(f, 20, d.getVgmax()));
        return builder.addExcEsst4b(busId, genId, d) != null;
    }

    // SCRX: IBUS 'SCRX' ID Ta/Tb Tb K Te Efdmin Efdmax Cswitch Rc/Rfd
    private boolean procExcScrx(String busId, String genId, String[] f) {
        if (f.length < 11) return false;
        ScrxData data = new ScrxData();
        data.setTaOverTb(getDouble(f, 3, 0));
        data.setTb(getDouble(f, 4, 0));
        data.setK(getDouble(f, 5, 0));
        data.setTe(getDouble(f, 6, 0));
        data.setEfdmin(getDouble(f, 7, 0));
        data.setEfdmax(getDouble(f, 8, 0));
        data.setCswitch(getIntegralConstant(f, 9, 0));
        data.setRcOverRfd(getDouble(f, 10, 0));
        return builder.addExcScrx(busId, genId, data) != null;
    }

    // SEXS: IBUS 'SEXS' ID Ta/Tb Tb K Te Emin Emax
    private boolean procExcSexs(String busId, String genId, String[] f) {
        if (f.length < 9) return false;
        SexsData data = new SexsData();
        data.setTaOverTb(getDouble(f, 3, 0));
        data.setTb(getDouble(f, 4, 0));
        data.setK(getDouble(f, 5, 0));
        data.setTe(getDouble(f, 6, 0));
        data.setEmin(getDouble(f, 7, 0));
        data.setEmax(getDouble(f, 8, 0));
        return builder.addExcSexs(busId, genId, data) != null;
    }

    private static boolean isSupportedSt2cutMode(int mode) {
        return mode >= 0 && mode <= 6;
    }

    private BaseDStabBus<?, ?> resolveSt2cutBus(String localBusId, int remoteBus) {
        String signalBusId = remoteBus == 0 ? localBusId : BUS_ID_PREFIX + remoteBus;
        return builder.getBaseDStabNetwork().getDStabBus(signalBusId);
    }

    private record PendingSt2cut(String busId, String genId, String[] fields,
            PsseDyrRecord record) {}

    // IEEEST: IBUS 'IEEEST' ID MODE BUSR A1 A2 A3 A4 A5 A6
    //          T1 T2 T3 T4 T5 T6 KS LSMAX LSMIN VCU VCL
    private boolean procPssIeeest(String busId, String genId, String[] f) {
        if (f.length < 22) return false;
        int mode = getInt(f, 3, 0);
        int remoteBus = getInt(f, 4, 0);
        if (mode < 1 || mode > 6 || remoteBus < 0
                || (remoteBus != 0 && mode != 2 && mode != 5 && mode != 6)) {
            log.warn("IEEEST remote-bus or unsupported signal mode {} at bus {}", mode, busId);
            return false;
        }
        if (remoteBus != 0) {
            var measuredBus = builder.getBaseDStabNetwork().getBus("Bus" + remoteBus);
            if (measuredBus == null || !measuredBus.isActive()) {
                log.warn("IEEEST at bus {} requires an active measurement bus {}", busId, remoteBus);
                return false;
            }
        }
        var machine = builder.getBaseDStabNetwork().getMachine(busId + "-mach" + genId);
        if (machine == null || machine.getExciter() == null) {
            log.warn("IEEEST at bus {} requires a loaded exciter", busId);
            return false;
        }
        IeeestData data = new IeeestData(mode, remoteBus,
                getDouble(f, 5, 0), getDouble(f, 6, 0),
                getDouble(f, 7, 0), getDouble(f, 8, 0),
                getDouble(f, 9, 0), getDouble(f, 10, 0),
                getDouble(f, 11, 0), getDouble(f, 12, 0),
                getDouble(f, 13, 0), getDouble(f, 14, 0),
                getDouble(f, 15, 0), getDouble(f, 16, 0),
                getDouble(f, 17, 0), getDouble(f, 18, 0),
                getDouble(f, 19, 0), getDouble(f, 20, 0),
                getDouble(f, 21, 0));
        new IeeestStabilizer(busId + "-ieeest" + genId, data, machine);
        return true;
    }

    private record PendingIeeest(String busId, String genId, String[] fields,
            PsseDyrRecord record) {}

    private record PendingRepca1(String busId, String genId, String[] fields,
            PsseDyrRecord record) {}

    private record PendingLcfb1(String busId, String genId, String[] fields,
            PsseDyrRecord record) {}

    private record PendingIeeeVc(String busId, String genId, String[] fields,
            PsseDyrRecord record) {}

    // UEL1: KUR KUC KUF VURMAX VUCMAX KUI KUL VUIMAX VUIMIN
    //       TU1 TU2 TU3 TU4 VULMAX VULMIN.
    private boolean procUel1(String busId, String genId, String[] f) {
        if (f.length < 18) return false;
        Uel1Data data = new Uel1Data(
                getDouble(f, 3, 0), getDouble(f, 4, 0), getDouble(f, 5, 0),
                getDouble(f, 6, 0), getDouble(f, 7, 0),
                getDouble(f, 8, 0), getDouble(f, 9, 0),
                getDouble(f, 10, 0), getDouble(f, 11, 0),
                getDouble(f, 12, 0), getDouble(f, 13, 0),
                getDouble(f, 14, 0), getDouble(f, 15, 0),
                getDouble(f, 16, 0), getDouble(f, 17, 0));
        return builder.addUel1(busId, genId, data) != null;
    }

    private record PendingUel1(String busId, String genId, String[] fields,
            PsseDyrRecord record) {}

    // UEL2C flat form, or UEL2CU1 wrapper with four ICONs, 47 CONs,
    // nine STATEs, and two VARs.
    private boolean procUel2c(String busId,String genId,String[] f){
        int offset=3;
        if("USRMDL".equalsIgnoreCase(f[1])){
            if(f.length!=61||getInt(f,4,-1)!=9||getInt(f,5,-1)!=0
                    ||getInt(f,6,-1)!=4||getInt(f,7,-1)!=47
                    ||getInt(f,8,-1)!=9||getInt(f,9,-1)!=2){
                log.warn("Invalid native UEL2CU1 allocation at bus {}",busId);return false;
            }
            offset=10;
        }else if(f.length!=54)return false;
        Uel2cData d=new Uel2cData(getInt(f,offset,0),getInt(f,offset+1,0),getInt(f,offset+2,0),getInt(f,offset+3,1),
                getDouble(f,offset+4,0),getDouble(f,offset+5,0),getDouble(f,offset+6,0),getDouble(f,offset+7,0),
                getDouble(f,offset+8,0),getDouble(f,offset+9,0),getDouble(f,offset+10,0),getDouble(f,offset+11,0),
                getDouble(f,offset+12,0),getDouble(f,offset+13,0),getDouble(f,offset+14,0),getDouble(f,offset+15,0),
                getDouble(f,offset+16,0),getDouble(f,offset+17,0),getDouble(f,offset+18,0),getDouble(f,offset+19,0),
                getDouble(f,offset+20,0),getDouble(f,offset+21,0),getDouble(f,offset+22,0),getDouble(f,offset+23,0),
                getDouble(f,offset+24,0),getDouble(f,offset+25,0),getDouble(f,offset+26,0),getDouble(f,offset+27,0),
                getDouble(f,offset+28,0),getDouble(f,offset+29,0),getDouble(f,offset+30,0),getDouble(f,offset+31,0),
                getDouble(f,offset+32,0),getDouble(f,offset+33,0),getDouble(f,offset+34,0),getDouble(f,offset+35,0),
                getDouble(f,offset+36,0),getDouble(f,offset+37,0),getDouble(f,offset+38,0),getDouble(f,offset+39,0),
                getDouble(f,offset+40,0),getDouble(f,offset+41,0),getDouble(f,offset+42,0),getDouble(f,offset+43,0),
                getDouble(f,offset+44,0),getDouble(f,offset+45,0),getDouble(f,offset+46,0),getDouble(f,offset+47,0),
                getDouble(f,offset+48,0),getDouble(f,offset+49,0),getDouble(f,offset+50,1));
        return builder.addUel2c(busId,genId,d)!=null;
    }

    private record PendingUel2c(String busId,String genId,String[] fields,PsseDyrRecord record){}

    // OEL2C flat form, or OEL2CU1 wrapper with two ICONs, 41 CONs,
    // eight STATEs, and eight VARs.
    private boolean procOel2c(String busId, String genId, String[] f) {
        int offset=3;
        if ("USRMDL".equalsIgnoreCase(f[1])) {
            if (f.length!=53 || getInt(f,4,-1)!=10 || getInt(f,5,-1)!=0
                    || getInt(f,6,-1)!=2 || getInt(f,7,-1)!=41
                    || getInt(f,8,-1)!=8 || getInt(f,9,-1)!=8) {
                log.warn("Invalid native OEL2CU1 allocation at bus {}",busId);return false;
            }
            offset=10;
        } else if (f.length!=46) return false;
        Oel2cData d=new Oel2cData(getInt(f,offset,1),getInt(f,offset+1,1),
                getDouble(f,offset+2,0),getDouble(f,offset+3,0),getDouble(f,offset+4,0),getDouble(f,offset+5,0),
                getDouble(f,offset+6,0),getDouble(f,offset+7,0),getDouble(f,offset+8,0),getDouble(f,offset+9,0),
                getDouble(f,offset+10,0),getDouble(f,offset+11,0),getDouble(f,offset+12,0),getDouble(f,offset+13,0),
                getDouble(f,offset+14,0),getDouble(f,offset+15,0),getDouble(f,offset+16,0),getDouble(f,offset+17,0),
                getDouble(f,offset+18,0),getDouble(f,offset+19,0),getDouble(f,offset+20,0),getDouble(f,offset+21,0),
                getDouble(f,offset+22,0),getDouble(f,offset+23,0),getDouble(f,offset+24,0),getDouble(f,offset+25,0),
                getDouble(f,offset+26,0),getDouble(f,offset+27,0),getDouble(f,offset+28,0),getDouble(f,offset+29,0),
                getDouble(f,offset+30,0),getDouble(f,offset+31,0),getDouble(f,offset+32,0),getDouble(f,offset+33,0),
                getDouble(f,offset+34,0),getDouble(f,offset+35,0),getDouble(f,offset+36,0),getDouble(f,offset+37,0),
                getDouble(f,offset+38,0),getDouble(f,offset+39,0),getDouble(f,offset+40,0),getDouble(f,offset+41,0),
                getDouble(f,offset+42,1));
        return builder.addOel2c(busId,genId,d)!=null;
    }

    private record PendingOel2c(String busId,String genId,String[] fields,
            PsseDyrRecord record) {}

    private boolean procOel3c(PsseDyrRecord record) {
        int offset = 0;
        if (record.sourceModelName().equals("OEL3CU")) {
            if (!record.fields().get(1).equalsIgnoreCase("USRMDL") || record.parameterCount() != 18)
                throw new IllegalArgumentException("OEL3CU requires its exact user-model wrapper");
            int[] allocation = {10, 0, 2, 10, 2, 4};
            for (int i = 0; i < allocation.length; i++)
                if (record.intParameter(i) != allocation[i])
                    throw new IllegalArgumentException("Incorrect OEL3CU allocation field " + (i + 1));
            offset = allocation.length;
        } else if (!record.sourceModelName().equals("OEL3C") || record.parameterCount() != 12) return false;
        var d=new com.interpss.dstab.controller.oel.oel3c.Oel3cData(record.intParameter(offset),record.intParameter(offset+1),
            record.doubleParameter(offset+2),record.doubleParameter(offset+3),record.doubleParameter(offset+4),record.doubleParameter(offset+5),
            record.doubleParameter(offset+6),record.doubleParameter(offset+7),record.doubleParameter(offset+8),record.doubleParameter(offset+9),
            record.doubleParameter(offset+10),record.doubleParameter(offset+11));
        return builder.addOel3c(BUS_ID_PREFIX+record.busNumber(),record.deviceId(),d)!=null;
    }

    private boolean procBasoel2(PsseDyrRecord record) {
        if(!record.sourceModelName().equals("BASOEL2")||record.parameterCount()!=15)return false;
        var d=new com.interpss.dstab.controller.oel.basoel2.Basoel2Data(
            record.intParameter(0),record.intParameter(1),record.intParameter(2),
            record.doubleParameter(3),record.doubleParameter(4),record.doubleParameter(5),
            record.doubleParameter(6),record.doubleParameter(7),record.doubleParameter(8),
            record.doubleParameter(9),record.doubleParameter(10),record.doubleParameter(11),
            record.doubleParameter(12),record.doubleParameter(13),record.doubleParameter(14));
        return builder.addBasoel2(BUS_ID_PREFIX+record.busNumber(),record.deviceId(),d,BASOEL2_TIMER_POLICY)!=null;
    }

    private record LoadTarget(BaseDStabBus<?, ?> bus, AclfLoad load) {}

    private record CompositeLoadTarget(BaseDStabBus<?, ?> bus, Set<String> loadIds,
            Complex power) {}

    // LCFB1: fbf pbf Fb Tpelec db emax Kp Ki Lrmax
    private boolean procLcfb1(String busId, String genId, String[] f) {
        if (f.length < 12) return false;
        Lcfb1Data data = new Lcfb1Data(
                getInt(f, 3, 0), getInt(f, 4, 0),
                getDouble(f, 5, 0), getDouble(f, 6, 0),
                getDouble(f, 7, 0), getDouble(f, 8, 0),
                getDouble(f, 9, 0), getDouble(f, 10, 0),
                getDouble(f, 11, 0));
        return builder.addLcfb1(busId, genId, data) != null;
    }

    // PSS2A: IBUS 'PSS2A' ID ICS1 REMBUS1 ICS2 REMBUS2 M N
    //         Tw1 Tw2 T6 Tw3 Tw4 T7 Ks2 Ks3 T8 T9 Ks1 T1 T2 T3 T4 VSTMAX VSTMIN
    private boolean procPss2a(String busId, String genId, String[] f) {
        var stabilizer = builder.addPss2a(busId, genId,
                getInt(f, 3, 0), getInt(f, 4, 0),
                getInt(f, 5, 0), getInt(f, 6, 0),
                getInt(f, 7, 0), getInt(f, 8, 0),
                getDouble(f, 9, 0), getDouble(f, 10, 0), getDouble(f, 11, 0),
                getDouble(f, 12, 0), getDouble(f, 13, 0), getDouble(f, 14, 0),
                getDouble(f, 15, 0), getDouble(f, 16, 0),
                getDouble(f, 17, 0), getDouble(f, 18, 0), getDouble(f, 19, 0),
                getDouble(f, 20, 0), getDouble(f, 21, 0),
                getDouble(f, 22, 0), getDouble(f, 23, 0),
                getDouble(f, 24, 0), getDouble(f, 25, 0));
        if (stabilizer == null) {
            return false;
        }
        stabilizer.useTerminalElectricalPowerInput();
        return true;
    }

    // PSS2B: IBUS 'PSS2B' ID ICS1 ICS2 M N Tw1 Tw2 T6 Tw3 Tw4 T7 Ks2 Ks3
    //         T8 T9 Ks1 T1 T2 T3 T4 T10 T11 VSI1MAX VSI1MIN VSI2MAX VSI2MIN
    //         VSTMAX VSTMIN A Ta Tb Ks4
    private boolean procPss2b(String busId, String genId, String[] f) {
        // The standard record and the two existing typed layouts have distinct cardinalities.
        if (f.length != 30 && f.length != 32 && f.length != 34) return false;
        if (f.length == 32) {
            int first = Integer.parseInt(f[3]), remote1 = Integer.parseInt(f[4]);
            int second = Integer.parseInt(f[5]), remote2 = Integer.parseInt(f[6]);
            // An explicit reference to the owning bus is still a local machine signal.
            int ownBus=Integer.parseInt(busId.substring(BUS_ID_PREFIX.length()));
            if ((remote1 != 0 && remote1 != ownBus && (first == 1 || first == 3 || first == 4))
                    || (remote2 != 0 && remote2 != ownBus && (second == 1 || second == 3 || second == 4))) return false;
            var network = builder.getBaseDStabNetwork();
            BaseDStabBus<?, ?> b1 = network.getDStabBus(remote1 == 0 ? busId : BUS_ID_PREFIX + remote1);
            BaseDStabBus<?, ?> b2 = network.getDStabBus(remote2 == 0 ? busId : BUS_ID_PREFIX + remote2);
            if (b1 == null || b2 == null) return false;
            int m = Integer.parseInt(f[7]), n = Integer.parseInt(f[8]);
            if ((long) m * n > 8) return false;
            var pss = builder.addPss2b(busId, genId, first, second,
                    m, n,
                    getDouble(f,9,0),getDouble(f,10,0),getDouble(f,11,0),
                    getDouble(f,12,0),getDouble(f,13,0),getDouble(f,14,0),
                    getDouble(f,15,0),getDouble(f,16,0),getDouble(f,17,0),getDouble(f,18,0),
                    getDouble(f,19,0),getDouble(f,20,0),getDouble(f,21,0),
                    getDouble(f,22,0),getDouble(f,23,0),getDouble(f,24,0),getDouble(f,25,0),
                    getDouble(f,26,0),getDouble(f,27,0),getDouble(f,28,0),getDouble(f,29,0),
                    getDouble(f,30,0),getDouble(f,31,0),1.0,0.0,0.0,1.0);
            if (pss == null) return false;
            pss.getData().setStandardInputLagPreparation(true);
            pss.getData().setSampledInputPathOutputs(true);
            pss.setInputSignalBuses(b1, b2);
            pss.useTerminalElectricalPowerInput();
            return true;
        }
        var pss = builder.addPss2b(busId, genId,
                getInt(f, 3, 0), getInt(f, 4, 0), getInt(f, 5, 0), getInt(f, 6, 0),
                getDouble(f, 7, 0), getDouble(f, 8, 0), getDouble(f, 9, 0),
                getDouble(f, 10, 0), getDouble(f, 11, 0), getDouble(f, 12, 0),
                getDouble(f, 13, 0), getDouble(f, 14, 0),
                getDouble(f, 15, 0), getDouble(f, 16, 0), getDouble(f, 17, 0),
                getDouble(f, 18, 0), getDouble(f, 19, 0), getDouble(f, 20, 0),
                getDouble(f, 21, 0), getDouble(f, 22, 0), getDouble(f, 23, 0),
                getDouble(f, 24, 0), getDouble(f, 25, 0), getDouble(f, 26, 0),
                getDouble(f, 27, 0), getDouble(f, 28, 0), getDouble(f, 29, 0),
                getDouble(f, 30, 1), getDouble(f, 31, 0), getDouble(f, 32, 0),
                getDouble(f, 33, 1));
        if (pss == null) return false;
        if (f.length == 30) pss.useTerminalElectricalPowerInput();
        return true;
    }

    // PSS2C: IBUS 'PSS2C' ID ICS1 REMBUS1 ICS2 REMBUS2 M N
    //         Tw1 Tw2 T6 Tw3 Tw4 T7 Ks2 Ks3 T8 T9 Ks1 T1 T2 T3 T4 T10 T11
    //         VSI1MAX VSI1MIN VSI2MAX VSI2MIN VSTMAX VSTMIN T12 T13
    //         PSSActivation PSSDeactivation Xcomp Tcomp
    private boolean procPss2c(String busId, String genId, String[] f) {
        int offset=3;
        if("USRMDL".equalsIgnoreCase(f[1])){
            if(f.length!=45||getInt(f,4,-1)!=3||getInt(f,5,-1)!=0
                    ||getInt(f,6,-1)!=6||getInt(f,7,-1)!=29
                    ||getInt(f,8,-1)!=19||getInt(f,9,-1)!=14){
                log.warn("Invalid native PSS2CU1 allocation at bus {}",busId);return false;
            }
            offset=10;
        } else if(f.length<38)return false;
        var pss = builder.addPss2c(busId, genId,
                getInt(f,offset,0),getInt(f,offset+1,0),getInt(f,offset+2,0),getInt(f,offset+3,0),
                getInt(f,offset+4,0),getInt(f,offset+5,0),
                getDouble(f,offset+6,0),getDouble(f,offset+7,0),getDouble(f,offset+8,0),
                getDouble(f,offset+9,0),getDouble(f,offset+10,0),getDouble(f,offset+11,0),
                getDouble(f,offset+12,0),getDouble(f,offset+13,0),getDouble(f,offset+14,0),
                getDouble(f,offset+15,0),getDouble(f,offset+16,0),getDouble(f,offset+17,0),
                getDouble(f,offset+18,0),getDouble(f,offset+19,0),getDouble(f,offset+20,0),
                getDouble(f,offset+21,0),getDouble(f,offset+22,0),getDouble(f,offset+23,0),
                getDouble(f,offset+24,0),getDouble(f,offset+25,0),getDouble(f,offset+26,0),
                getDouble(f,offset+27,0),getDouble(f,offset+28,0),getDouble(f,offset+29,0),
                getDouble(f,offset+30,0),getDouble(f,offset+31,0),getDouble(f,offset+32,0),
                0.0,getDouble(f,offset+33,0),getDouble(f,offset+34,0));
        if (pss == null) return false;
        pss.setUseTerminalElectricalPowerInput(true);
        return true;
    }

    // PSS3B: IBUS 'PSS3B' ID ICS1 REMBUS1 ICS2 REMBUS2 Ks1 T1 Tw1 Ks2 T2 Tw2 Tw3
    //         A1 A2 A3 A4 A5 A6 A7 A8 VSTMAX VSTMIN
    private boolean procPss3b(String busId, String genId, String[] f) {
        return builder.addPss3b(busId, genId,
                getInt(f, 3, 0), getInt(f, 4, 0),
                getInt(f, 5, 0), getInt(f, 6, 0),
                getDouble(f, 7, 0), getDouble(f, 8, 0), getDouble(f, 9, 0),
                getDouble(f, 10, 0), getDouble(f, 11, 0), getDouble(f, 12, 0),
                getDouble(f, 13, 0), getDouble(f, 14, 0), getDouble(f, 15, 0),
                getDouble(f, 16, 0), getDouble(f, 17, 0), getDouble(f, 18, 0),
                getDouble(f, 19, 0), getDouble(f, 20, 0), getDouble(f, 21, 0),
                getDouble(f, 22, 0), getDouble(f, 23, 0)) != null;
    }

    // PSS4B: IBUS 'PSS4B' ID followed by the 75 IEEE/PSS/E parameters.
    private boolean procPss4b(String busId, String genId, String[] f) {
        if (f.length < 78) return false;
        double[] parameters = new double[75];
        for (int i = 0; i < parameters.length; i++) {
            parameters[i] = getDouble(f, i + 3, 0.0);
        }
        return builder.addPss4b(busId, genId, parameters) != null;
    }

    // PSS3C: IBUS 'PSS3C' ID followed by four ICONs and 22 CONs.
    private boolean procPss3c(String busId, String genId, String[] f) {
        if (f.length < 29) return false;
        double[] parameters = new double[26];
        for (int i = 0; i < 4; i++) {
            parameters[i] = getInt(f, i + 3, 0);
        }
        for (int i = 4; i < parameters.length; i++) {
            parameters[i] = getDouble(f, i + 3, 0.0);
        }
        return builder.addPss3c(busId, genId, parameters) != null;
    }

    // PowerWorld DYR extension: PSS4C has no native PSS/E entry in the WECC
    // cross-software table. The serialized form interleaves remote-bus object
    // references after CLI and DLI; the model itself has 94 numeric parameters.
    private boolean procPss4c(String busId, String genId, String[] f) {
        if (f.length < 97) return false;
        double[] parameters = new double[94];
        parameters[0] = getDouble(f, 3, 0.0);
        parameters[1] = getDouble(f, 5, 0.0);
        for (int i = 2; i < 92; i++) {
            parameters[i] = getDouble(f, i + 5, 0.0);
        }
        // Simulator 24's 94-slot DYR form omits these two model fields.
        parameters[92] = 0.01;
        parameters[93] = -0.01;
        return builder.addPss4c(busId, genId, parameters) != null;
    }

    // Native PSS5C: thirty constants; its internal ICON is not a record selector.
    private boolean procPss5c(String busId, String genId, String[] f) {
        if (f.length != 33) return false;
        double[] parameters = new double[30];
        for (int i = 0; i < parameters.length; i++) {
            parameters[i] = getDouble(f, i + 3, 0.0);
        }
        return builder.addPss5cNative(busId, genId, parameters) != null;
    }

    // Native PSS6C: four selectors and 30 constants; no inferred vendor filter.
    private boolean procPss6c(String busId, String genId, String[] f) {
        if (f.length != 37) return false;
        double[] parameters = new double[34];
        for (int i = 0; i < parameters.length; i++) {
            parameters[i] = getDouble(f, i + 3, 0.0);
        }
        return builder.addPss6c(busId, genId, parameters) != null;
    }

    // Native PSS7C: six selectors and 32 constants; no inferred vendor filter.
    private boolean procPss7c(String busId, String genId, String[] f) {
        if (f.length != 41) return false;
        double[] parameters = new double[38];
        for (int i = 0; i < parameters.length; i++) {
            parameters[i] = getDouble(f, i + 3, 0.0);
        }
        return builder.addPss7c(busId, genId, parameters) != null;
    }

    private boolean procGovWsieg1(String busId, String genId, PsseDyrRecord record) {
        double[] constants = new double[34];
        for (int i = 0; i < constants.length; i++) constants[i] = record.doubleParameter(i + 2);
        var bus = builder.getBaseDStabNetwork().getDStabBus(busId);
        DStabGen generator = bus == null ? null : (DStabGen) bus.getContributeGen(genId);
        if (generator == null || !(generator.getDynamicGenDevice() instanceof com.interpss.dstab.mach.Machine machine)) return false;
        com.interpss.dstab.mach.Machine secondary=null;
        int secondaryBus=record.intParameter(0);
        if(secondaryBus!=0) {
            var secondBus=builder.getBaseDStabNetwork().getDStabBus(BUS_ID_PREFIX+secondaryBus);
            DStabGen second=secondBus==null?null:(DStabGen)secondBus.getContributeGen(record.parameter(1));
            if(second==null || !(second.getDynamicGenDevice() instanceof com.interpss.dstab.mach.Machine other)
                    || other==machine || other.getGovernor()!=null)return false;
            secondary=other;
        }
        var governor = new com.interpss.dstab.controller.gov.weccwsieg1.Wsieg1Governor(machine.getId()+"_Gov", constants);
        governor.setMachine(machine);
        if(secondary!=null)governor.attachSecondaryShaft(secondary);
        return true;
    }

    // IEEEG1: IBUS 'IEEEG1' ID JBUS M K T1 T2 T3 Uo Uc PMAX PMIN T4 K1 K2 T5 K3 K4 T6 K5 K6 T7 K7 K8
    //         idx:  0    1    2   3  4  5  6  7  8  9 10  11   12  13 14 15 16 17 18 19 20 21 22 23 24
    private boolean procGovIeeeg1(String busId, String genId, String[] f) throws InterpssException {
        double k = getDouble(f, 5, 0);
        double t1 = getDouble(f, 6, 0);
        double t2 = getDouble(f, 7, 0);
        double t3 = getDouble(f, 8, 0);
        double uo = getDouble(f, 9, 0);
        double uc = getDouble(f, 10, 0);
        double pmax = getDouble(f, 11, 0);
        double pmin = getDouble(f, 12, 0);
        double t4 = getDouble(f, 13, 0);   // Tch
        double k1 = getDouble(f, 14, 0);   // Fvhp
        double k2 = getDouble(f, 15, 0);
        double t5 = getDouble(f, 16, 0);   // Trh1
        double k3 = getDouble(f, 17, 0);   // Fhp
        double k4 = getDouble(f, 18, 0);
        double t6 = getDouble(f, 19, 0);   // Trh2
        double k5 = getDouble(f, 20, 0);   // Fip
        double k6 = getDouble(f, 21, 0);
        double t7 = getDouble(f, 22, 0);   // Tco
        double k7 = getDouble(f, 23, 0);   // Flp
        double k8 = getDouble(f, 24, 0);

        if (k2 != 0 || k4 != 0 || k6 != 0 || k8 != 0) {
            log.warn("IEEEG1 with dual PMech outputs not supported. Bus: {}", busId);
            return false;
        }

        builder.addGovIeeeg1(busId, genId, k, t1, t2, t3,
                k1, k3, t4, k5, t5, k7, t6, t7, uc, uo, pmax, pmin);
        return true;
    }

    // TGOV1: IBUS 'TGOV1' ID R T1 VMAX VMIN T2 T3 Dt
    //        idx:  0   1   2  3 4   5    6    7  8  9
    private boolean procGovTgov1(String busId, String genId, String[] f) throws InterpssException {
        double r = getDouble(f, 3, 0);
        double t1 = getDouble(f, 4, 0);
        double vmax = getDouble(f, 5, 0);
        double vmin = getDouble(f, 6, 0);
        double t2 = getDouble(f, 7, 0);
        double t3 = getDouble(f, 8, 0);
        double dt = getDouble(f, 9, 0);
        return builder.addGovTgov1(busId, genId, r, t1, vmax, vmin, t2, t3, dt) != null;
    }

    // TGOV1D: IBUS 'TGOV1D' ID R T1 VMAX VMIN T2 T3 Dt dbH dbL Trate
    private boolean procGovTgov1d(String busId, String genId, String[] f) {
        if (f.length < 13) return false;
        return builder.addGovTgov1d(busId, genId,
                getDouble(f, 3, 0), getDouble(f, 4, 0),
                getDouble(f, 5, 0), getDouble(f, 6, 0),
                getDouble(f, 7, 0), getDouble(f, 8, 0),
                getDouble(f, 9, 0), getDouble(f, 10, 0),
                getDouble(f, 11, 0), getDouble(f, 12, 0)) != null;
    }

    // GAST: IBUS 'GAST' ID R T1 T2 T3 AT KT VMAX VMIN Dturb
    //       idx:  0   1  2  3 4  5  6  7  8   9   10   11
    private boolean procGovGast(String busId, String genId, String[] f) throws InterpssException {
		if (f.length < 12) return false;
        double r = getDouble(f, 3, 0);
        double t1 = getDouble(f, 4, 0);
        double t2 = getDouble(f, 5, 0);
        double t3 = getDouble(f, 6, 0);
        double at = getDouble(f, 7, 0);
        double kt = getDouble(f, 8, 0);
        double vmax = getDouble(f, 9, 0);
        double vmin = getDouble(f, 10, 0);
        double dturb = getDouble(f, 11, 0);
		return builder.addGovGast(busId, genId, r, t1, t2, t3,
		        at, kt, vmax, vmin, dturb) != null;
	}

    // GASTD: IBUS 'GASTD' ID R T1 T2 T3 AT KT VMAX VMIN Dturb dbH dbL Trate
    private boolean procGovGastd(String busId, String genId, String[] f) throws InterpssException {
        if (f.length < 15) return false;
        return builder.addGovGastd(busId, genId,
                getDouble(f, 3, 0), getDouble(f, 4, 0), getDouble(f, 5, 0),
                getDouble(f, 6, 0), getDouble(f, 7, 0), getDouble(f, 8, 0),
                getDouble(f, 9, 0), getDouble(f, 10, 0), getDouble(f, 11, 0),
                getDouble(f, 12, 0), getDouble(f, 13, 0), getDouble(f, 14, 0)) != null;
    }

    // IEEEG1D: K T1 T2 T3 Uo Uc Pmax Pmin T4 K1 K2 T5 K3 K4 T6 K5 K6 T7 K7 K8 dbH dbL Trate
    private boolean procGovIeeeg1d(String busId, String genId, String[] f) throws InterpssException {
        if (f.length < 26) return false;
        return builder.addGovIeeeg1d(busId, genId,
                getDouble(f, 3, 0), getDouble(f, 4, 0), getDouble(f, 5, 0),
                getDouble(f, 6, 0), getDouble(f, 7, 0), getDouble(f, 8, 0),
                getDouble(f, 9, 0), getDouble(f, 10, 0), getDouble(f, 11, 0),
                getDouble(f, 12, 0), getDouble(f, 13, 0), getDouble(f, 14, 0),
                getDouble(f, 15, 0), getDouble(f, 16, 0), getDouble(f, 17, 0),
                getDouble(f, 18, 0), getDouble(f, 19, 0), getDouble(f, 20, 0),
                getDouble(f, 21, 0), getDouble(f, 22, 0), getDouble(f, 23, 0),
                getDouble(f, 24, 0), getDouble(f, 25, 0)) != null;
    }

    // IEEEG3: Tg Tp Uo Uc Pmax Pmin Rperm Rtemp Tr Tw A11 A13 A21 A23
    private boolean procGovIeeeg3(String busId, String genId, String[] f) {
        if (f.length < 17) return false;
        return builder.addGovIeeeg3(busId, genId,
                getDouble(f, 3, 0), getDouble(f, 4, 0), getDouble(f, 5, 0),
                getDouble(f, 6, 0), getDouble(f, 7, 0), getDouble(f, 8, 0),
                getDouble(f, 9, 0), getDouble(f, 10, 0), getDouble(f, 11, 0),
                getDouble(f, 12, 0), getDouble(f, 13, 0), getDouble(f, 14, 0),
                getDouble(f, 15, 0), getDouble(f, 16, 0)) != null;
    }

    // IEEEG3D: IEEEG3 fields followed by dbH dbL Trate
    private boolean procGovIeeeg3d(String busId, String genId, String[] f) {
        if (f.length < 20) return false;
        return builder.addGovIeeeg3d(busId, genId,
                getDouble(f, 3, 0), getDouble(f, 4, 0), getDouble(f, 5, 0),
                getDouble(f, 6, 0), getDouble(f, 7, 0), getDouble(f, 8, 0),
                getDouble(f, 9, 0), getDouble(f, 10, 0), getDouble(f, 11, 0),
                getDouble(f, 12, 0), getDouble(f, 13, 0), getDouble(f, 14, 0),
                getDouble(f, 15, 0), getDouble(f, 16, 0), getDouble(f, 17, 0),
                getDouble(f, 18, 0), getDouble(f, 19, 0)) != null;
    }

    // WESGOVD: DeltaTC DeltaTP Droop Kp Ti T1 T2 Alim Tpe dbH dbL Trate
    private boolean procGovWesgovd(String busId, String genId, String[] f) {
        if (f.length < 15) return false;
        return builder.addGovWesgovd(busId, genId,
                getDouble(f, 3, 0), getDouble(f, 4, 0), getDouble(f, 5, 0),
                getDouble(f, 6, 0), getDouble(f, 7, 0), getDouble(f, 8, 0),
                getDouble(f, 9, 0), getDouble(f, 10, 0), getDouble(f, 11, 0),
                getDouble(f, 12, 0), getDouble(f, 13, 0), getDouble(f, 14, 0)) != null;
    }

    // DEGOV1D: DroopControl T1 T2 T3 K T4 T5 T6 Td Tmax Tmin Droop Te dbH dbL Trate
    private boolean procGovDegov1d(String busId, String genId, String[] f) {
        if (f.length < 19) return false;
        return builder.addGovDegov1d(busId, genId, getInt(f, 3, -1),
                getDouble(f, 4, 0), getDouble(f, 5, 0), getDouble(f, 6, 0),
                getDouble(f, 7, 0), getDouble(f, 8, 0), getDouble(f, 9, 0),
                getDouble(f, 10, 0), getDouble(f, 11, 0), getDouble(f, 12, 0),
                getDouble(f, 13, 0), getDouble(f, 14, 0), getDouble(f, 15, 0),
                getDouble(f, 16, 0), getDouble(f, 17, 0), getDouble(f, 18, 0)) != null;
    }

    // PIDGOV: Feedback Rperm Treg Kp Ki Kd Ta Tb Dturb G0 G1 P1 G2 P2 P3
    //         Gmax Gmin Atw Tw Velmax Velmin
    private boolean procGovPidgov(String busId, String genId, String[] f) {
        if (f.length < 24) return false;
        return builder.addGovPidgov(busId, genId, getInt(f, 3, -1),
                getDouble(f, 4, 0), getDouble(f, 5, 0), getDouble(f, 6, 0),
                getDouble(f, 7, 0), getDouble(f, 8, 0), getDouble(f, 9, 0),
                getDouble(f, 10, 0), getDouble(f, 11, 0), getDouble(f, 12, 0),
                getDouble(f, 13, 0), getDouble(f, 14, 0), getDouble(f, 15, 0),
                getDouble(f, 16, 0), getDouble(f, 17, 0), getDouble(f, 18, 0),
                getDouble(f, 19, 0), getDouble(f, 20, 0), getDouble(f, 21, 0),
                getDouble(f, 22, 0), getDouble(f, 23, 0)) != null;
    }

    // PIDGOVD: Feedback Rperm Treg Kp Ki Kd Ta Tb Dturb G0 G1 P1 G2 P2 P3
    //           Gmax Gmin Atw Tw Velmax Velmin dbH dbL Trate
    private boolean procGovPidgovd(String busId, String genId, String[] f) {
        if (f.length < 27) return false;
        return builder.addGovPidgovd(busId, genId, getInt(f, 3, -1),
                getDouble(f, 4, 0), getDouble(f, 5, 0), getDouble(f, 6, 0),
                getDouble(f, 7, 0), getDouble(f, 8, 0), getDouble(f, 9, 0),
                getDouble(f, 10, 0), getDouble(f, 11, 0), getDouble(f, 12, 0),
                getDouble(f, 13, 0), getDouble(f, 14, 0), getDouble(f, 15, 0),
                getDouble(f, 16, 0), getDouble(f, 17, 0), getDouble(f, 18, 0),
                getDouble(f, 19, 0), getDouble(f, 20, 0), getDouble(f, 21, 0),
                getDouble(f, 22, 0), getDouble(f, 23, 0), getDouble(f, 24, 0),
                getDouble(f, 25, 0), getDouble(f, 26, 0)) != null;
    }

    // TGOV3D: K T1 T2 T3 Uo Uc Pmax Pmin T4 K1 T5 K2 T6 K3 Ta Tb Tc
    //         Prmax dbH dbL Trate
    private boolean procGovTgov3d(String busId, String genId, String[] f) {
        if (f.length < 24) return false;
        return builder.addGovTgov3d(busId, genId,
                getDouble(f, 3, 0), getDouble(f, 4, 0), getDouble(f, 5, 0),
                getDouble(f, 6, 0), getDouble(f, 7, 0), getDouble(f, 8, 0),
                getDouble(f, 9, 0), getDouble(f, 10, 0), getDouble(f, 11, 0),
                getDouble(f, 12, 0), getDouble(f, 13, 0), getDouble(f, 14, 0),
                getDouble(f, 15, 0), getDouble(f, 16, 0), getDouble(f, 17, 0),
                getDouble(f, 18, 0), getDouble(f, 19, 0), getDouble(f, 20, 0),
                getDouble(f, 21, 0), getDouble(f, 22, 0), getDouble(f, 23, 0)) != null;
    }

    // HYGOV2D: Kp Ki Ka T1 T2 T3 T4 T5 T6 Tr Rtemp R Vgmax Gmax Gmin
    //           Pmax dbH dbL Trate
    private boolean procGovHygov2d(String busId, String genId, String[] f) {
        if (f.length < 22) return false;
        return builder.addGovHygov2d(busId, genId,
                getDouble(f, 3, 0), getDouble(f, 4, 0), getDouble(f, 5, 0),
                getDouble(f, 6, 0), getDouble(f, 7, 0), getDouble(f, 8, 0),
                getDouble(f, 9, 0), getDouble(f, 10, 0), getDouble(f, 11, 0),
                getDouble(f, 12, 0), getDouble(f, 13, 0), getDouble(f, 14, 0),
                getDouble(f, 15, 0), getDouble(f, 16, 0), getDouble(f, 17, 0),
                getDouble(f, 18, 0), getDouble(f, 19, 0), getDouble(f, 20, 0),
                getDouble(f, 21, 0)) != null;
    }

    // WPIDHYD: Treg Reg Kp Ki Kd Ta Tb Velmax Velmin Gmax Gmin Tw Pmax
    //            Pmin D G0 G1 P1 G2 P2 P3 dbH dbL Trate
    private boolean procGovWpidhyd(String busId, String genId, String[] f) {
        if (f.length < 27) return false;
        return builder.addGovWpidhyd(busId, genId,
                getDouble(f, 3, 0), getDouble(f, 4, 0), getDouble(f, 5, 0),
                getDouble(f, 6, 0), getDouble(f, 7, 0), getDouble(f, 8, 0),
                getDouble(f, 9, 0), getDouble(f, 10, 0), getDouble(f, 11, 0),
                getDouble(f, 12, 0), getDouble(f, 13, 0), getDouble(f, 14, 0),
                getDouble(f, 15, 0), getDouble(f, 16, 0), getDouble(f, 17, 0),
                getDouble(f, 18, 0), getDouble(f, 19, 0), getDouble(f, 20, 0),
                getDouble(f, 21, 0), getDouble(f, 22, 0), getDouble(f, 23, 0),
                getDouble(f, 24, 0), getDouble(f, 25, 0), getDouble(f, 26, 0)) != null;
    }

    private boolean procGovWshygp(String busId, String genId, String[] f) {
        if (f.length != 33) return false;
        double[] constants = new double[30];
        for (int index = 0; index < constants.length; index++) {
            constants[index] = getDouble(f, index + 3, 0.0);
        }
        return builder.addGovWshygp(busId, genId, constants) != null;
    }

    private boolean procGovWshydd(String busId, String genId, String[] f) {
        if (f.length != 33) return false;
        double[] constants = new double[30];
        for (int index = 0; index < constants.length; index++) {
            constants[index] = getDouble(f, index + 3, 0.0);
        }
        return builder.addGovWshydd(busId, genId, constants) != null;
    }

    // GASTWDD: Kdroop Kp Ki Kd Etd Tcd Trate T Max Min Ecr K3 A B C
    //           TauF Kf K5 K4 T3 T4 TauT T5 Af1 Bf1 Af2 Bf2 Cf2 Tr K6 Tc Td dbH dbL
    private boolean procGovGastwdd(String busId, String genId, String[] f) {
        if (f.length < 37) return false;
        var d = new com.interpss.dstab.controller.gov.gastwd.PsseGastwddGovernorData();
        d.setKdroop(getDouble(f,3,0)); d.setKp(getDouble(f,4,0)); d.setKi(getDouble(f,5,0));
        d.setKd(getDouble(f,6,0)); d.setEtd(getDouble(f,7,0)); d.setTcd(getDouble(f,8,0));
        d.setTrate(getDouble(f,9,0)); d.setT(getDouble(f,10,0)); d.setMaxLimit(getDouble(f,11,0));
        d.setMinLimit(getDouble(f,12,0)); d.setEcr(getDouble(f,13,0)); d.setK3(getDouble(f,14,0));
        d.setA(getDouble(f,15,0)); d.setB(getDouble(f,16,0)); d.setC(getDouble(f,17,0));
        d.setTauF(getDouble(f,18,0)); d.setKf(getDouble(f,19,0)); d.setK5(getDouble(f,20,0));
        d.setK4(getDouble(f,21,0)); d.setT3(getDouble(f,22,0)); d.setT4(getDouble(f,23,0));
        d.setTauT(getDouble(f,24,0)); d.setT5(getDouble(f,25,0)); d.setAf1(getDouble(f,26,0));
        d.setBf1(getDouble(f,27,0)); d.setAf2(getDouble(f,28,0)); d.setBf2(getDouble(f,29,0));
        d.setCf2(getDouble(f,30,0)); d.setTr(getDouble(f,31,0)); d.setK6(getDouble(f,32,0));
        d.setTc(getDouble(f,33,0)); d.setTd(getDouble(f,34,0)); d.setDbH(getDouble(f,35,0));
        d.setDbL(getDouble(f,36,0));
        return builder.addGovGastwdd(busId, genId, d) != null;
    }

    // GAST2AD: W X Y Z Etd Tcd Trate T Max Min Ecr K3 A B C TauF Kf
    //           K5 K4 T3 T4 TauT T5 Af1 Bf1 Af2 Bf2 Cf2 Tr K6 Tc dbH dbL
    private boolean procGovGast2ad(String busId, String genId, String[] f) {
        if (f.length < 36) return false;
        var d = new com.interpss.dstab.controller.gov.gast2a.PsseGast2adGovernorData();
        d.setW(getDouble(f, 3, 0)); d.setX(getDouble(f, 4, 0));
        d.setY(getDouble(f, 5, 0)); d.setZ(getInt(f, 6, 0));
        d.setEtd(getDouble(f, 7, 0)); d.setTcd(getDouble(f, 8, 0));
        d.setTrate(getDouble(f, 9, 0)); d.setT(getDouble(f, 10, 0));
        d.setMaxLimit(getDouble(f, 11, 0)); d.setMinLimit(getDouble(f, 12, 0));
        d.setEcr(getDouble(f, 13, 0)); d.setK3(getDouble(f, 14, 0));
        d.setA(getDouble(f, 15, 0)); d.setB(getDouble(f, 16, 0));
        d.setC(getDouble(f, 17, 0)); d.setTauF(getDouble(f, 18, 0));
        d.setKf(getDouble(f, 19, 0)); d.setK5(getDouble(f, 20, 0));
        d.setK4(getDouble(f, 21, 0)); d.setT3(getDouble(f, 22, 0));
        d.setT4(getDouble(f, 23, 0)); d.setTauT(getDouble(f, 24, 0));
        d.setT5(getDouble(f, 25, 0)); d.setAf1(getDouble(f, 26, 0));
        d.setBf1(getDouble(f, 27, 0)); d.setAf2(getDouble(f, 28, 0));
        d.setBf2(getDouble(f, 29, 0)); d.setCf2(getDouble(f, 30, 0));
        d.setTr(getDouble(f, 31, 0)); d.setK6(getDouble(f, 32, 0));
        d.setTc(getDouble(f, 33, 0)); d.setDbH(getDouble(f, 34, 0));
        d.setDbL(getDouble(f, 35, 0));
        return builder.addGovGast2ad(busId, genId, d) != null;
    }

    // GGOV1 PSS/E record order.  Trate is field 30 in the data list even though
    // PowerWorld's model parameter table presents it first.
    private boolean procGovGgov1(String busId, String genId, String[] f, boolean deadbandVariant) {
        if (f.length < (deadbandVariant ? 40 : 38)) return false;
        PsseGgov1GovernorData d = new PsseGgov1GovernorData();
        d.setUseDeclaredValveRates(true);
        d.setUseDeclaredValveLimits(true);
        d.setRselect(getInt(f, 3, 0)); d.setFlag(getInt(f, 4, 0));
        d.setR(getDouble(f, 5, 0)); d.setTpelec(getDouble(f, 6, 0));
        d.setMaxerr(getDouble(f, 7, 0)); d.setMinerr(getDouble(f, 8, 0));
        d.setKpgov(getDouble(f, 9, 0)); d.setKigov(getDouble(f, 10, 0));
        d.setKdgov(getDouble(f, 11, 0)); d.setTdgov(getDouble(f, 12, 0));
        d.setVmax(getDouble(f, 13, 0)); d.setVmin(getDouble(f, 14, 0));
        d.setTact(getDouble(f, 15, 0)); d.setKturb(getDouble(f, 16, 0));
        d.setWfnl(getDouble(f, 17, 0)); d.setTb(getDouble(f, 18, 0));
        d.setTc(getDouble(f, 19, 0)); d.setTeng(getDouble(f, 20, 0));
        d.setTfload(getDouble(f, 21, 0)); d.setKpload(getDouble(f, 22, 0));
        d.setKiload(getDouble(f, 23, 0)); d.setLdref(getDouble(f, 24, 0));
        d.setDm(getDouble(f, 25, 0)); d.setRopen(getDouble(f, 26, 0));
        d.setRclose(getDouble(f, 27, 0)); d.setKimw(getDouble(f, 28, 0));
        d.setAset(getDouble(f, 29, 0)); d.setKa(getDouble(f, 30, 0));
        d.setTa(getDouble(f, 31, 0)); d.setTrate(getDouble(f, 32, 0));
        d.setDb(getDouble(f, 33, 0)); d.setTsa(getDouble(f, 34, 0));
        d.setTsb(getDouble(f, 35, 0)); d.setRup(getDouble(f, 36, 0));
        d.setRdown(getDouble(f, 37, 0));
        if (deadbandVariant) {
            d.setDbH(getDouble(f, 38, 0));
            d.setDbL(getDouble(f, 39, 0));
            return builder.addGovGgov1d(busId, genId, d) != null;
        }
        return builder.addGovGgov1(busId, genId, d) != null;
    }

    private boolean procGovHygov(String busId, String genId, String[] f, boolean deadbandVariant) {
        if (f.length < (deadbandVariant ? 18 : 15)) return false;
        PsseHygovGovernorData d = new PsseHygovGovernorData();
        d.setR(getDouble(f, 3, 0)); d.setRtemp(getDouble(f, 4, 0));
        d.setTr(getDouble(f, 5, 0)); d.setTf(getDouble(f, 6, 0));
        d.setTg(getDouble(f, 7, 0)); d.setVelm(getDouble(f, 8, 0));
        d.setGmax(getDouble(f, 9, 0)); d.setGmin(getDouble(f, 10, 0));
        d.setTw(getDouble(f, 11, 0)); d.setAt(getDouble(f, 12, 0));
        d.setDturb(getDouble(f, 13, 0)); d.setQnl(getDouble(f, 14, 0));
        if (deadbandVariant) {
            d.setDbH(getDouble(f, 15, 0)); d.setDbL(getDouble(f, 16, 0));
            d.setTrate(getDouble(f, 17, 0));
            return builder.addGovHygovd(busId, genId, d) != null;
        }
        return builder.addGovHygov(busId, genId, d) != null;
    }

    // Native PSS/E HYGOVR1 order: 26 CONs, no ICONs.
    private boolean procGovHygovr1(String busId, String genId, String[] f) {
        if (f.length < 29) return false;
        com.interpss.dstab.controller.gov.hygovr.PsseHygovrGovernorData d =
                new com.interpss.dstab.controller.gov.hygovr.PsseHygovrGovernorData();
        int p = 3;
        d.setDb1(getDouble(f, p++, 0)); d.setErr(getDouble(f, p++, 0));
        d.setTd(getDouble(f, p++, 0)); d.setT1(getDouble(f, p++, 0));
        d.setT2(getDouble(f, p++, 0)); d.setT3(getDouble(f, p++, 0));
        d.setT4(getDouble(f, p++, 0)); d.setT5(getDouble(f, p++, 0));
        d.setT6(getDouble(f, p++, 0)); d.setT7(getDouble(f, p++, 0));
        d.setT8(getDouble(f, p++, 0)); d.setKp(getDouble(f, p++, 0));
        d.setR(getDouble(f, p++, 0)); d.setTt(getDouble(f, p++, 0));
        d.setKg(getDouble(f, p++, 0)); d.setTp(getDouble(f, p++, 0));
        d.setVelopen(getDouble(f, p++, 0)); d.setVelclose(getDouble(f, p++, 0));
        d.setPmax(getDouble(f, p++, 0)); d.setPmin(getDouble(f, p++, 0));
        d.setDb2(getDouble(f, p++, 0)); d.setTw(getDouble(f, p++, 0));
        d.setAt(getDouble(f, p++, 0)); d.setDturb(getDouble(f, p++, 0));
        d.setQnl(getDouble(f, p++, 0)); d.setTrate(getDouble(f, p, 0));
        return builder.addGovHygovr1(busId, genId, d) != null;
    }

    // PSS/E HYG3U1 conversion order: one controller ICON followed by 36 CONs.
    // ICON 1 selects PID and ICON 0 selects the double-derivative branch.
    private boolean procGovHyg3(String busId, String genId, String[] f) {
        if ("USRMDL".equalsIgnoreCase(f[1])) {
            int[] allocation = {5, 0, 2, 36, 9, 5};
            if (f.length != 48) return false;
            for (int i = 0; i < allocation.length; i++)
                if (Integer.parseInt(f[4+i]) != allocation[i]) return false;
            // The second allocated ICON is internal storage, initialized to zero.
            if (Integer.parseInt(f[11]) != 0) return false;
            String[] normalized = new String[40];
            System.arraycopy(f, 0, normalized, 0, 3);
            normalized[3] = f[10];
            System.arraycopy(f, 12, normalized, 4, 36);
            f = normalized;
        }
        if (f.length != 40) return false;
        PsseHyg3GovernorData d = new PsseHyg3GovernorData();
        d.setFrequencyDeadbandConvention(PsseHyg3GovernorData.FrequencyDeadbandConvention.PER_UNIT_SCALED_ERROR);
        d.setBacklashConvention(PsseHyg3GovernorData.BacklashConvention.PER_UNIT_GATE);
        d.setZeroDerivativeFilterConvention(PsseHyg3GovernorData.ZeroDerivativeFilterConvention.FOUR_OUTER_INTERVALS);
        d.setControlFlag(getInt(f, 3, 0));
        d.setRgate(getDouble(f, 4, 0)); d.setRelec(getDouble(f, 5, 0));
        d.setTt(getDouble(f, 6, 0)); d.setTd(getDouble(f, 7, 0));
        d.setK2(getDouble(f, 8, 0)); d.setKi(getDouble(f, 9, 0));
        d.setK1(getDouble(f, 10, 0)); d.setTf(getDouble(f, 11, 0));
        d.setKg(getDouble(f, 12, 0)); d.setTp(getDouble(f, 13, 0));
        d.setVelopen(getDouble(f, 14, 0)); d.setVelclose(getDouble(f, 15, 0));
        d.setPmax(getDouble(f, 16, 0)); d.setPmin(getDouble(f, 17, 0));
        d.setDb2(getDouble(f, 18, 0));
        for (int i = 0; i < 6; i++) {
            d.setGv(i, getDouble(f, 19 + 2 * i, 0));
            d.setPgv(i, getDouble(f, 20 + 2 * i, 0));
        }
        d.setH0(getDouble(f, 31, 1)); d.setQnl(getDouble(f, 32, 0));
        d.setTw(getDouble(f, 33, 0)); d.setAt(getDouble(f, 34, 1));
        d.setDturb(getDouble(f, 35, 0)); d.setTrate(getDouble(f, 36, 0));
        d.setDbH(getDouble(f, 37, 0)); d.setEps(getDouble(f, 38, 0));
        d.setDbL(getDouble(f, 39, 0));
        return builder.addGovHyg3(busId, genId, d) != null;
    }

    /** Parse native PowerWorld H6E or PSS/E H6EU1 (flat or USRMDL-wrapped). */
    private boolean procGovH6e(String busId, String genId, String[] f, PsseDyrRecord record) {
        PsseH6eGovernorData d = new PsseH6eGovernorData();
        boolean wrapped = "USRMDL".equalsIgnoreCase(f[1]);
        boolean nativeH6e1 = record.sourceModelName().equals("H6E1");
        d.setNativeH6e1Derivative(nativeH6e1);
        if (nativeH6e1 && wrapped) throw new IllegalArgumentException("H6E1 requires the standard native header");
        if (wrapped || nativeH6e1 || "H6EU1".equalsIgnoreCase(record.sourceModelName())) {
            int icon = wrapped ? 10 : 3;
            int c = icon + 1;
            if (f.length < c + 62) return false;
            d.setFd(getInt(f, icon, 1));
            d.setRe(getDouble(f, c, 0)); d.setRg(getDouble(f, c + 1, 0));
            d.setTpe(getDouble(f, c + 2, 0)); d.setTsp(getDouble(f, c + 3, 0));
            d.setKp(getDouble(f, c + 4, 0)); d.setKi(getDouble(f, c + 5, 0));
            d.setKd(getDouble(f, c + 6, 0)); d.setTd(getDouble(f, c + 7, 0));
            d.setVelm(getDouble(f, c + 8, 0)); d.setGmax(getDouble(f, c + 9, 0));
            d.setGmin(getDouble(f, c + 10, 0)); d.setBuf(getDouble(f, c + 11, 0));
            d.setBuv(getDouble(f, c + 12, 0)); d.setKg(getDouble(f, c + 13, 0));
            d.setTg(getDouble(f, c + 14, 0)); d.setBlg(getDouble(f, c + 15, 0));
            d.setDbbd(getDouble(f, c + 16, 0)); d.setTbd(getDouble(f, c + 17, 0));
            d.setBlb(getDouble(f, c + 18, 0)); d.setDbbs(getDouble(f, c + 19, 0));
            d.setTbs(getDouble(f, c + 20, 0)); d.setBgvmin(getDouble(f, c + 21, 0));
            d.setBlv(getDouble(f, c + 22, 0)); d.setDturb(getDouble(f, c + 23, 0));
            d.setPgc(getDouble(f, c + 24, 0)); d.setDeff(getDouble(f, c + 25, 0));
            d.setHdam(getDouble(f, c + 26, 1));
            // Native H6E1 puts Tw after all three curves. H6EU1 puts it before
            // them. The source model identity, not the RAW revision or plausible
            // curve values, determines the layout even though both have 63 fields.
            boolean currentNativeOrder = nativeH6e1;
            if (currentNativeOrder && (getDouble(f, c + 59, 0) != 0 || getDouble(f, c + 60, 0) != 0))
                throw new IllegalArgumentException("Native H6E1 asymmetric speed deadband is not qualified by the H6E runtime; zero bounds required");
            int curve = currentNativeOrder ? 27 : 28;
            d.setTw(getDouble(f, c + (currentNativeOrder ? 57 : 27), 0));
            for (int i = 0; i < 10; i++) d.setGv(i, getDouble(f, c + curve + i, 0));
            for (int i = 0; i < 10; i++) d.setPgv(i, getDouble(f, c + curve + 10 + i, 0));
            for (int i = 0; i < 10; i++) d.setBgv(i, getDouble(f, c + curve + 20 + i, 0));
            d.setSprate(getDouble(f, c + 58, 0)); d.setDb1(getDouble(f, c + 59, 0));
            d.setEps(getDouble(f, c + 60, 0)); d.setTrate(getDouble(f, c + 61, 0));
        } else {
            // PowerWorld display order: Fd, Trate, scalar controls, then three curves.
            if (f.length < 64) return false;
            int p = 3;
            d.setFd(getInt(f, p++, 1)); d.setTrate(getDouble(f, p++, 0));
            d.setRe(getDouble(f, p++, 0)); d.setRg(getDouble(f, p++, 0));
            d.setTpe(getDouble(f, p++, 0)); d.setTsp(getDouble(f, p++, 0));
            d.setKp(getDouble(f, p++, 0)); d.setKi(getDouble(f, p++, 0));
            d.setKd(getDouble(f, p++, 0)); d.setTd(getDouble(f, p++, 0));
            d.setVelm(getDouble(f, p++, 0)); d.setGmax(getDouble(f, p++, 0));
            d.setGmin(getDouble(f, p++, 0)); d.setBuf(getDouble(f, p++, 0));
            d.setBuv(getDouble(f, p++, 0)); d.setKg(getDouble(f, p++, 0));
            d.setTg(getDouble(f, p++, 0)); d.setBlg(getDouble(f, p++, 0));
            d.setDbbd(getDouble(f, p++, 0)); d.setTbd(getDouble(f, p++, 0));
            d.setBlb(getDouble(f, p++, 0)); d.setDbbs(getDouble(f, p++, 0));
            d.setTbs(getDouble(f, p++, 0)); d.setBgvmin(getDouble(f, p++, 0));
            d.setBlv(getDouble(f, p++, 0)); d.setDturb(getDouble(f, p++, 0));
            d.setPgc(getDouble(f, p++, 0)); d.setDeff(getDouble(f, p++, 0));
            d.setHdam(getDouble(f, p++, 1)); d.setTw(getDouble(f, p++, 0));
            d.setSprate(getDouble(f, p++, 0));
            for (int i = 0; i < 10; i++) d.setGv(i, getDouble(f, p++, 0));
            for (int i = 0; i < 10; i++) d.setPgv(i, getDouble(f, p++, 0));
            for (int i = 0; i < 10; i++) d.setBgv(i, getDouble(f, p++, 0));
        }
        return builder.addGovH6e(busId, genId, d) != null;
    }

    // Ra comes from the RAW generator source impedance. Compensation and
    // acceleration remain typed properties, not native record fields.
    /** Native standard GENQEC: one ICON followed by sixteen CON values.
     * Wrapper allocation precedes the same ICON/CON vector. Typed three-way
     * saturation and acceleration settings are not native record fields. */
    private int nativeGenqecSelectorOffset(PsseDyrRecord record, boolean allowStandard) {
        if ("USRMDL".equalsIgnoreCase(record.fields().get(1))) {
            int[] allocation = {1, 1, 1, 16, 6, 1};
            if (record.parameterCount() != 23) return -1;
            for (int i = 0; i < allocation.length; i++) {
                if (record.intParameter(i) != allocation[i]) return -1;
            }
            return 6;
        }
        return allowStandard && record.parameterCount() == 17 ? 0 : -1;
    }

    private double[] nativeGenqecConstants(PsseDyrRecord record, int selectorOffset) {
        double[] constants = new double[16];
        for (int i = 0; i < constants.length; i++) {
            constants[i] = record.doubleParameter(selectorOffset + 1 + i);
            if (!Double.isFinite(constants[i])) {
                throw new IllegalArgumentException("Generator constant must be finite: " + (i + 1));
            }
        }
        return constants;
    }

    private boolean procGenqec(String busId, String genId, PsseDyrRecord record) throws InterpssException {
        int selectorOffset = nativeGenqecSelectorOffset(record, true);
        if (selectorOffset < 0) return false;
        // Every nonzero native ICON means scaled quadratic, including 2/-1.
        int saturation = record.intParameter(selectorOffset) == 0 ? 0 : 1;
        double[] c = nativeGenqecConstants(record, selectorOffset);
        GenqecData data = new GenqecData(c[4], c[5], 0.0,
                c[6], c[7], c[8], c[9], c[10], c[11], c[12],
                c[0], c[2], c[1], c[3], c[13], c[14],
                0.0, 0.0, 0.0, c[15], saturation);
        double[] rating = getGenRating(busId, genId);
        builder.addGenqec(busId, genId, rating[0], rating[1], data);
        return true;
    }

    /** This library contract supplies GENQEJU only through its exact wrapper. */
    private boolean procGenqej(String busId, String genId, PsseDyrRecord record) throws InterpssException {
        int selectorOffset = nativeGenqecSelectorOffset(record, false);
        if (selectorOffset < 0) return false;
        int saturation = record.intParameter(selectorOffset) == 0 ? 0 : 1;
        double[] c = nativeGenqecConstants(record, selectorOffset);
        GenqejData data = new GenqejData(c[4], c[5], 0.0,
                c[6], c[7], c[8], c[9], c[10], c[11], c[12],
                c[0], c[2], c[1], c[3], c[13], c[14],
                0.0, 0.0, 0.0, c[15], saturation);
        double[] rating = getGenRating(busId, genId);
        builder.addGenqej(busId, genId, rating[0], rating[1], data);
        return true;
    }

    // PSS/E 36.7 Model Library: IBUS 'GENTPJ1' ID T'do T''do T'qo T''qo
    // H D Xd Xq X'd X'q X''d X''q Xl S(1.0) S(1.2) Kis
    private boolean procGentpj1(String busId, String genId, String[] f) throws InterpssException {
        if (f.length < 19) {
            log.warn("Incomplete GENTPJ1 record at bus {}: expected 19 fields, found {}",
                    busId, f.length);
            return false;
        }
        Gentpj1Data data = new Gentpj1Data(
                getDouble(f, 3, 0.0), getDouble(f, 4, 0.0),
                getDouble(f, 5, 0.0), getDouble(f, 6, 0.0),
                getDouble(f, 7, 0.0), getDouble(f, 8, 0.0),
                getDouble(f, 9, 0.0), getDouble(f, 10, 0.0),
                getDouble(f, 11, 0.0), getDouble(f, 12, 0.0),
                getDouble(f, 13, 0.0), getDouble(f, 14, 0.0),
                getDouble(f, 15, 0.0), getDouble(f, 16, 0.0),
                getDouble(f, 17, 0.0), getDouble(f, 18, 0.0));
        double[] rating = getGenRating(busId, genId);
        builder.addGentpj1(busId, genId, rating[0], rating[1], data);
        return true;
    }

    // PSS/E 36.7: IBUS 'CIMTR4' ID T' T'' H X X' X'' Xl E1 S(E1) E2 S(E2) D SYN-TOR
    private boolean procCimtr4(String busId, String genId, String[] f) throws InterpssException {
        if (f.length < 16) {
            log.warn("Incomplete CIMTR4 record at bus {}: expected 16 fields, found {}",
                    busId, f.length);
            return false;
        }
        Cimtr4Data data = new Cimtr4Data(
                getDouble(f, 3, 0.0), getDouble(f, 4, 0.0), getDouble(f, 5, 0.0),
                getDouble(f, 6, 0.0), getDouble(f, 7, 0.0), getDouble(f, 8, 0.0),
                getDouble(f, 9, 0.0), getDouble(f, 10, 0.0), getDouble(f, 11, 0.0),
                getDouble(f, 12, 0.0), getDouble(f, 13, 0.0), getDouble(f, 14, 0.0),
                getDouble(f, 15, 0.0));
        double[] rating = getGenRating(busId, genId);
        return builder.addCimtr4(busId, genId, rating[0], rating[1], data) != null;
    }

    // PSS/E 36.7: IBUS 'WT1G1' ID T' T'' X X' X'' Xl E1 S(E1) E2 S(E2)
    private boolean procWt1g1(String busId, String genId, String[] f) throws InterpssException {
        if (f.length != 13) {
            log.warn("Invalid WT1G1 record at bus {}: expected 13 fields, found {}",
                    busId, f.length);
            return false;
        }
        Wt1g1Data data = new Wt1g1Data(
                getDouble(f, 3, 0.0), getDouble(f, 4, 0.0),
                getDouble(f, 5, 0.0), getDouble(f, 6, 0.0),
                getDouble(f, 7, 0.0), getDouble(f, 8, 0.0),
                getDouble(f, 9, 0.0), getDouble(f, 10, 0.0),
                getDouble(f, 11, 0.0), getDouble(f, 12, 0.0));
        double[] rating = getGenRating(busId, genId);
        return builder.addWt1g1(busId, genId, rating[0], rating[1], data) != null;
    }

    // PSS/E 36.7: IBUS 'WT2G1' ID XA XM X1 R_ROT_MACH R_ROT_MAX E1 SE1 E2 SE2
    //              POWER_REF_1..5 SLIP_1..5
    private boolean procWt2g1(String busId, String genId, String[] f) throws InterpssException {
        if (f.length != 22) {
            log.warn("Invalid WT2G1 record at bus {}: expected 22 fields, found {}",
                    busId, f.length);
            return false;
        }
        double[] power = new double[5];
        double[] slip = new double[5];
        for (int i = 0; i < 5; i++) {
            power[i] = getDouble(f, 12 + i, 0.0);
            slip[i] = getDouble(f, 17 + i, 0.0);
        }
        Wt2g1Data data = new Wt2g1Data(
                getDouble(f, 3, 0.0), getDouble(f, 4, 0.0),
                getDouble(f, 5, 0.0), getDouble(f, 6, 0.0),
                getDouble(f, 7, 0.0), getDouble(f, 8, 0.0),
                getDouble(f, 9, 0.0), getDouble(f, 10, 0.0),
                getDouble(f, 11, 0.0), power, slip);
        double[] rating = getGenRating(busId, genId);
        return builder.addWt2g1(busId, genId, rating[0], rating[1], data) != null;
    }

    // Published schema: IBUS 'WT2E1' ID TsP Tpe Ti Kp ROTRV_MAX ROTRV_MIN
    private boolean procWt2e1(String busId, String genId, String[] f) {
        if (f.length != 9) {
            log.warn("Invalid WT2E1 record at bus {}: expected 9 fields, found {}",
                    busId, f.length);
            return false;
        }
        return builder.addWt2e1Source(busId, genId, new Wt2e1Data(
                getDouble(f, 3, 0.0), getDouble(f, 4, 0.0),
                getDouble(f, 5, 0.0), getDouble(f, 6, 0.0),
                getDouble(f, 7, 0.0), getDouble(f, 8, 0.0))) != null;
    }

    // PSS/E 36.7: IBUS 'WT3G1' ID ICON(M) Xeq Kpll KIpll Pllmax Prated
    private boolean procWt3g1(String busId, String genId, String[] f) {
        if (f.length != 9) {
            log.warn("Invalid WT3G1 record at bus {}: expected 9 fields, found {}",
                    busId, f.length);
            return false;
        }
        return builder.addWt3g1(busId, genId, new Wt3g1Data(
                getInt(f, 3, 0), getDouble(f, 4, 0.0),
                getDouble(f, 5, 0.0), getDouble(f, 6, 0.0),
                getDouble(f, 7, 0.0), getDouble(f, 8, 0.0))) != null;
    }

    // Native wrapper: 101 1 2 18 3 3, two ICONs, then eighteen CONs.
    private boolean procGewtgcu1(String busId, String genId, String[] f) {
        if (f.length != 30 || !"USRMDL".equalsIgnoreCase(f[1])
                || getInt(f, 4, -1) != 101 || getInt(f, 5, -1) != 1
                || getInt(f, 6, -1) != 2 || getInt(f, 7, -1) != 18
                || getInt(f, 8, -1) != 3 || getInt(f, 9, -1) != 3) {
            log.warn("Invalid GEWTGCU1 allocation at bus {}", busId);
            return false;
        }
        int o = 10;
        return builder.addGewtgcu1Source(busId, genId, new Gewtgcu1Data(
                getInt(f, o, 0), getInt(f, o + 1, -1),
                getDouble(f, o + 2, 0.0), getDouble(f, o + 3, 0.0),
                getDouble(f, o + 4, 0.0), getDouble(f, o + 5, 0.0),
                getDouble(f, o + 6, 0.0), getDouble(f, o + 7, 0.0),
                getDouble(f, o + 8, 0.0), getDouble(f, o + 9, 0.0),
                getDouble(f, o + 10, 0.0), getDouble(f, o + 11, 0.0),
                getDouble(f, o + 12, 0.0), getDouble(f, o + 13, 0.0),
                getDouble(f, o + 14, 0.0), getDouble(f, o + 15, 0.0),
                getDouble(f, o + 16, 0.0), getDouble(f, o + 17, 0.0),
                getDouble(f, o + 18, 0.0), getDouble(f, o + 19, 0.0))) != null;
    }

    // Native wrapper: 102 0 9 67 18 16, nine ICONs, then sixty-seven CONs.
    private boolean procGewtecu1(String busId, String genId, String[] f) {
        if (f.length != 86 || !"USRMDL".equalsIgnoreCase(f[1])
                || getInt(f, 4, -1) != 102 || getInt(f, 5, -1) != 0
                || getInt(f, 6, -1) != 9 || getInt(f, 7, -1) != 67
                || getInt(f, 8, -1) != 18 || getInt(f, 9, -1) != 16) {
            log.warn("Invalid GEWTECU1 allocation at bus {}", busId);
            return false;
        }
        int o = 10;
        return builder.addGewtecu1Source(busId, genId, new Gewtecu1Data(
                getInt(f,o,0),getInt(f,o+1,0),getInt(f,o+2,0),getInt(f,o+3,0),
                getInt(f,o+4,0),getInt(f,o+5,0),getInt(f,o+6,0),f[o+7],getInt(f,o+8,0),
                getDouble(f,o+9,0),getDouble(f,o+10,0),getDouble(f,o+11,0),
                getDouble(f,o+12,0),getDouble(f,o+13,0),getDouble(f,o+14,0),
                getDouble(f,o+15,0),getDouble(f,o+16,0),getDouble(f,o+17,0),
                getDouble(f,o+18,0),getDouble(f,o+19,0),getDouble(f,o+20,0),
                getDouble(f,o+21,0),getDouble(f,o+22,0),getDouble(f,o+23,0),
                getDouble(f,o+24,0),getDouble(f,o+25,0),getDouble(f,o+26,0),
                getDouble(f,o+27,0),getDouble(f,o+28,0),getDouble(f,o+29,0),
                getDouble(f,o+30,0),getDouble(f,o+31,0),getDouble(f,o+32,0),
                getDouble(f,o+33,0),getDouble(f,o+34,0),getDouble(f,o+35,0),
                getDouble(f,o+36,0),getDouble(f,o+37,0),getDouble(f,o+38,0),
                getDouble(f,o+39,0),getDouble(f,o+40,0),getDouble(f,o+41,0),
                getDouble(f,o+42,0),getDouble(f,o+43,0),getDouble(f,o+44,0),
                getDouble(f,o+45,0),getDouble(f,o+46,0),getDouble(f,o+47,0),
                getDouble(f,o+48,0),getDouble(f,o+49,0),getDouble(f,o+50,0),
                getDouble(f,o+51,0),getDouble(f,o+52,0),getDouble(f,o+53,0),
                getDouble(f,o+54,0),getDouble(f,o+55,0),getDouble(f,o+56,0),
                getDouble(f,o+57,0),getDouble(f,o+58,0),getDouble(f,o+59,0),
                getDouble(f,o+60,0),getDouble(f,o+61,0),getDouble(f,o+62,0),
                getDouble(f,o+63,0),getDouble(f,o+64,0),getDouble(f,o+65,0),
                getDouble(f,o+66,0),getDouble(f,o+67,0),getDouble(f,o+68,0),
                getDouble(f,o+69,0),getDouble(f,o+70,0),getDouble(f,o+71,0),
                getDouble(f,o+72,0),getDouble(f,o+73,0),getDouble(f,o+74,0),
                getDouble(f,o+75,0))) != null;
    }

    // Published schema: IBUS 'WT3G2' ID, one ICON, then 13 CONs.
    private boolean procWt3g2(String busId, String genId, String[] f) {
        if (f.length != 17) {
            log.warn("Invalid WT3G2 record at bus {}: expected 17 fields, found {}",
                    busId, f.length);
            return false;
        }
        return builder.addWt3g2Source(busId, genId, new Wt3g2Data(
                getInt(f, 3, 0), getDouble(f, 4, 0.0), getDouble(f, 5, 0.0),
                getDouble(f, 6, 0.0), getDouble(f, 7, 0.0), getDouble(f, 8, 0.0),
                getDouble(f, 9, 0.0), getDouble(f, 10, 0.0), getDouble(f, 11, 0.0),
                getDouble(f, 12, 0.0), getDouble(f, 13, 0.0), getDouble(f, 14, 0.0),
                getDouble(f, 15, 0.0), getDouble(f, 16, 0.0))) != null;
    }

    // Published schema: IBUS 'WT4G1' ID, then nine CONs.
    private boolean procWt4g1(String busId, String genId, String[] f) {
        if (f.length != 12) {
            log.warn("Invalid WT4G1 record at bus {}: expected 12 fields, found {}",
                    busId, f.length);
            return false;
        }
        return builder.addWt4g1Source(busId, genId, new Wt4g1Data(
                getDouble(f, 3, 0.0), getDouble(f, 4, 0.0),
                getDouble(f, 5, 0.0), getDouble(f, 6, 0.0),
                getDouble(f, 7, 0.0), getDouble(f, 8, 0.0),
                getDouble(f, 9, 0.0), getDouble(f, 10, 0.0),
                getDouble(f, 11, 0.0))) != null;
    }

    // Published schema: IBUS 'WT4E1' ID, four ICONs, then 23 CONs.
    private boolean procWt4e1(String busId, String genId, String[] f) {
        if (f.length != 30) {
            log.warn("Invalid WT4E1 record at bus {}: expected 30 fields, found {}", busId, f.length);
            return false;
        }
        return builder.addWt4e1Source(busId, genId, new Wt4e1Data(
                getInt(f, 3, 0), getInt(f, 4, 0), getInt(f, 5, 0), getInt(f, 6, 0),
                getDouble(f, 7, 0), getDouble(f, 8, 0), getDouble(f, 9, 0),
                getDouble(f, 10, 0), getDouble(f, 11, 0), getDouble(f, 12, 0),
                getDouble(f, 13, 0), getDouble(f, 14, 0), getDouble(f, 15, 0),
                getDouble(f, 16, 0), getDouble(f, 17, 0), getDouble(f, 18, 0),
                getDouble(f, 19, 0), getDouble(f, 20, 0), getDouble(f, 21, 0),
                getDouble(f, 22, 0), getDouble(f, 23, 0), getDouble(f, 24, 0),
                getDouble(f, 25, 0), getDouble(f, 26, 0), getDouble(f, 27, 0),
                getDouble(f, 28, 0), getDouble(f, 29, 0))) != null;
    }

    // Native record: IBUS 'WT3E1' ID, six ICONs, then 31 CONs.
    private boolean procWt3e1(String busId, String genId, String[] f) {
        if (f.length != 40) {
            log.warn("Invalid WT3E1 record at bus {}: expected 40 fields, found {}", busId, f.length);
            return false;
        }
        return builder.addWt3e1Source(busId, genId, new Wt3e1Data(
                getInt(f,3,0), getInt(f,4,0), getInt(f,5,0), getInt(f,6,0), getInt(f,7,0), getInt(f,8,0),
                getDouble(f,9,0), getDouble(f,10,0), getDouble(f,11,0), getDouble(f,12,0),
                getDouble(f,13,0), getDouble(f,14,0), getDouble(f,15,0), getDouble(f,16,0), getDouble(f,17,0),
                getDouble(f,18,0), getDouble(f,19,0), getDouble(f,20,0), getDouble(f,21,0),
                getDouble(f,22,0), getDouble(f,23,0), getDouble(f,24,0), getDouble(f,25,0),
                getDouble(f,26,0), getDouble(f,27,0), getDouble(f,28,0), getDouble(f,29,0), getDouble(f,30,0),
                getDouble(f,31,0), getDouble(f,32,0), getDouble(f,33,0), getDouble(f,34,0), getDouble(f,35,0),
                getDouble(f,36,0), getDouble(f,37,0), getDouble(f,38,0), getDouble(f,39,0))) != null;
    }

    // Published schema: IBUS 'WT3T1' ID, then eight CONs.
    private boolean procWt3t1(String busId, String genId, String[] f) {
        if (f.length != 11) {
            log.warn("Invalid WT3T1 record at bus {}: expected 11 fields, found {}",
                    busId, f.length);
            return false;
        }
        return builder.addWt3t1Source(busId, genId, new Wt3t1Data(
                getDouble(f, 3, 0.0), getDouble(f, 4, 0.0),
                getDouble(f, 5, 0.0), getDouble(f, 6, 0.0),
                getDouble(f, 7, 0.0), getDouble(f, 8, 0.0),
                getDouble(f, 9, 0.0), getDouble(f, 10, 0.0))) != null;
    }

    // Published schema: IBUS 'WT3P1' ID, then nine CONs.
    private boolean procWt3p1(String busId, String genId, String[] f) {
        if (f.length != 12) {
            log.warn("Invalid WT3P1 record at bus {}: expected 12 fields, found {}",
                    busId, f.length);
            return false;
        }
        return builder.addWt3p1Source(busId, genId, new Wt3p1Data(
                getDouble(f, 3, 0.0), getDouble(f, 4, 0.0),
                getDouble(f, 5, 0.0), getDouble(f, 6, 0.0),
                getDouble(f, 7, 0.0), getDouble(f, 8, 0.0),
                getDouble(f, 9, 0.0), getDouble(f, 10, 0.0),
                getDouble(f, 11, 0.0))) != null;
    }

    // PSS/E 36.7: IBUS 'WT12T1' ID H DAMP Htfrac Freq1 Dshaft
    private boolean procWt12t1(String busId, String genId, String[] f) {
        if (f.length != 8) {
            log.warn("Invalid WT12T1 record at bus {}: expected 8 fields, found {}",
                    busId, f.length);
            return false;
        }
        Wt12t1Data data = new Wt12t1Data(
                getDouble(f, 3, 0.0), getDouble(f, 4, 0.0),
                getDouble(f, 5, 0.0), getDouble(f, 6, 0.0),
                getDouble(f, 7, 0.0));
        return builder.addWt12t1(busId, genId, data) != null;
    }

    // PSS/E 36.7: IBUS 'WT12A1' ID Droop Kp Ti T1 T2 Tp Limmax Limmin
    private boolean procWt12a1(String busId, String genId, String[] f) {
        if (f.length != 11) return false;
        return builder.addWt12a1(busId, genId, new Wt12a1Data(
                getDouble(f, 3, 0), getDouble(f, 4, 0), getDouble(f, 5, 0),
                getDouble(f, 6, 0), getDouble(f, 7, 0), getDouble(f, 8, 0),
                getDouble(f, 9, 0), getDouble(f, 10, 0))) != null;
    }

    // Built-in 14-CON form or WT12A1U_B wrapper: 105 0 1 14 3 2.
    private boolean procWt12a1b(String busId,String genId,PsseDyrRecord record) {
        boolean wrapped = "USRMDL".equalsIgnoreCase(record.fields().get(1));
        int offset;
        int icon;
        if (wrapped) {
            if (record.parameterCount()!=21 || record.intParameter(0)!=105 || record.intParameter(1)!=0
                    || record.intParameter(2)!=1 || record.intParameter(3)!=14
                    || record.intParameter(4)!=3 || record.intParameter(5)!=2) {
                log.warn("Invalid WT12A1U_B allocation at bus {}", busId);
                return false;
            }
            icon = record.intParameter(6);
            offset = 7;
        } else {
            if (record.parameterCount()!=14) return false;
            icon = 0;
            offset = 0;
        }
        var reference=record.deviceId().equals("*")?com.interpss.dstab.mach.model.Wt12a1bModel.Specification.PUBLISHED
                :com.interpss.dstab.mach.model.Wt12a1bModel.Specification.NATIVE_STANDARD;
        return builder.addWt12a1b(busId, genId, new Wt12a1bData(icon,
                record.doubleParameter(offset),record.doubleParameter(offset+1),
                record.doubleParameter(offset+2),record.doubleParameter(offset+3),
                record.doubleParameter(offset+4),record.doubleParameter(offset+5),
                record.doubleParameter(offset+6),record.doubleParameter(offset+7),
                record.doubleParameter(offset+8),record.doubleParameter(offset+9),
                record.doubleParameter(offset+10),record.doubleParameter(offset+11),
                record.doubleParameter(offset+12),record.doubleParameter(offset+13)),reference) != null;
    }

    // PSS/E 36.7: IBUS 'GENTRA' ID T'do H D Xd Xq X'd S(1.0) S(1.2) AF
    private boolean procGentra(String busId, String genId, String[] f) throws InterpssException {
        if (f.length != 12) {
            log.warn("Invalid GENTRA record at bus {}: expected 12 fields, found {}",
                    busId, f.length);
            return false;
        }
        GentraData data = new GentraData(
                getDouble(f, 3, 0.0), getDouble(f, 4, 0.0), getDouble(f, 5, 0.0),
                getDouble(f, 6, 0.0), getDouble(f, 7, 0.0), getDouble(f, 8, 0.0),
                getDouble(f, 9, 0.0), getDouble(f, 10, 0.0), getDouble(f, 11, 0.0));
        double[] rating = getGenRating(busId, genId);
        return builder.addGentra(busId, genId, rating[0], rating[1], data) != null;
    }

    // PSS/E 36.7: IBUS 'IEEEVC' ID RC XC
    private boolean procIeeeVc(String busId, String genId, String[] f) {
        if (f.length != 5) {
            log.warn("Invalid IEEEVC record at bus {}: expected 5 fields, found {}",
                    busId, f.length);
            return false;
        }
        return builder.addIeeeVc(busId, genId,
                new IeeeVcData(getDouble(f, 3, 0.0), getDouble(f, 4, 0.0))) != null;
    }

    // REGCA1: IBUS MODEL ID LVPLSW Tg Rrpwr Brkpt Zerox Lvpl1 Volim
    //         Lvpnt1 Lvpnt0 Iolim Tfltr Khv Iqrmax Iqrmin Accel
    private boolean procRegca1(String busId, String genId, String[] f) {
        if (f.length != 18) return false;
        Regca1Data data = new Regca1Data(
                getInt(f, 3, 1), getDouble(f, 4, 0.02), getDouble(f, 5, 10.0),
                getDouble(f, 6, 0.9), getDouble(f, 7, 0.4), getDouble(f, 8, 1.22),
                getDouble(f, 9, 1.2), getDouble(f, 10, 0.9), getDouble(f, 11, 0.5),
                getDouble(f, 12, -1.3), getDouble(f, 13, 0.02), getDouble(f, 14, 0.0),
                getDouble(f, 15, 100.0), getDouble(f, 16, -100.0), getDouble(f, 17, 0.7));
        var converter = builder.addRegca1(busId, genId, data);
        if (converter != null && !declaredElectricalGenerators.contains(new GeneratorKey(busId, genId)))
            converter.setActiveElectricalController(new com.interpss.dstab.renewable.ConverterCurrentCommands());
        return converter != null;
    }

    private boolean procRegcau2(String busId, String genId, String[] f) {
        if (f.length != 26 || !"USRMDL".equalsIgnoreCase(f[1])
                || getInt(f,4,-1)!=101 || getInt(f,5,-1)!=1
                || getInt(f,6,-1)!=1 || getInt(f,7,-1)!=15
                || getInt(f,8,-1)!=3 || getInt(f,9,-1)!=4) return false;
        var controls = new Regca1Data(getInt(f,10,1),getDouble(f,11,0.),getDouble(f,12,0.),
                getDouble(f,13,0.),getDouble(f,14,0.),getDouble(f,15,0.),getDouble(f,16,0.),
                getDouble(f,17,0.),getDouble(f,18,0.),getDouble(f,19,0.),getDouble(f,20,0.),
                getDouble(f,21,0.),getDouble(f,22,0.),getDouble(f,23,0.),getDouble(f,24,0.));
        var converter = builder.addRegcau2(busId,genId,
                new com.interpss.dstab.renewable.Regcau2Data(controls,getDouble(f,25,0.)));
        if (converter != null && !declaredElectricalGenerators.contains(new GeneratorKey(busId,genId)))
            converter.setActiveElectricalController(new com.interpss.dstab.renewable.ConverterCurrentCommands());
        return converter != null;
    }

    // REGCB1 flat form, or REGCBU1 wrapper with two ICONs, seven CONs,
    // five STATEs, and eight VARs.
    private boolean procRegcb1(String busId, String genId, String[] f) {
        int offset = 3;
        if ("USRMDL".equalsIgnoreCase(f[1])) {
            if (f.length != 19 || getInt(f, 4, -1) != 101 || getInt(f, 5, -1) != 1
                    || getInt(f, 6, -1) != 2 || getInt(f, 7, -1) != 7
                    || getInt(f, 8, -1) != 5 || getInt(f, 9, -1) != 8) {
                log.warn("Invalid native REGCBU1 allocation at bus {}", busId);
                return false;
            }
            offset = 10;
        } else if (f.length != 12) {
            return false;
        }
        Regcb1Data data = new Regcb1Data(
                getInt(f, offset, 0), getInt(f, offset + 1, 0),
                getDouble(f, offset + 2, 0.0), getDouble(f, offset + 3, 0.0),
                getDouble(f, offset + 4, 0.0), getDouble(f, offset + 5, 0.0),
                getDouble(f, offset + 6, 0.0), getDouble(f, offset + 7, 0.0),
                getDouble(f, offset + 8, 0.0));
        return builder.addRegcb1(busId, genId, data) != null;
    }

    private boolean procRegcc(String busId,String genId,String[] f) {
        if(f.length!=18 || "USRMDL".equalsIgnoreCase(f[1]))return false;
        int rate=Integer.parseInt(f[3]),priority=Integer.parseInt(f[4]);
        double[] c=new double[13];
        for(int i=0;i<c.length;i++)c[i]=Double.parseDouble(f[i+5].replace('D','E').replace('d','e'));
        return builder.addRegcc(busId,genId,new com.interpss.dstab.renewable.RegccData(rate,priority,
                c[0],c[1],c[2],c[3],c[4],c[5],c[6],c[7],c[8],c[9],c[10],c[11],c[12]))!=null;
    }

    // DERA1 flat form, or DERAU1 wrapper with six ICONs, 41 CONs,
    // ten STATEs, and 23 VARs.
    private boolean procDera1(String busId,String genId,String[] f) {
        int offset=3;
        if("USRMDL".equalsIgnoreCase(f[1])){
            if(f.length!=57||getInt(f,4,-1)!=101||getInt(f,5,-1)!=1
                    ||getInt(f,6,-1)!=6||getInt(f,7,-1)!=41
                    ||getInt(f,8,-1)!=10||getInt(f,9,-1)!=23){
                log.warn("Invalid native DERAU1 allocation at bus {}",busId);return false;
            }
            offset=10;
        }else if(f.length!=50)return false;
        Dera1Data d=new Dera1Data(
                getInt(f,offset,0),getInt(f,offset+1,0),getInt(f,offset+2,0),
                getInt(f,offset+3,1),getInt(f,offset+4,0),getInt(f,offset+5,0),
                getDouble(f,offset+6,0),getDouble(f,offset+7,0),getDouble(f,offset+8,0),
                getDouble(f,offset+9,0),getDouble(f,offset+10,0),getDouble(f,offset+11,0),
                getDouble(f,offset+12,0),getDouble(f,offset+13,0),getDouble(f,offset+14,0),
                getDouble(f,offset+15,0),getDouble(f,offset+16,0),getDouble(f,offset+17,0),
                getDouble(f,offset+18,0),getDouble(f,offset+19,0),getDouble(f,offset+20,0),
                getDouble(f,offset+21,0),getDouble(f,offset+22,0),getDouble(f,offset+23,0),
                getDouble(f,offset+24,0),getDouble(f,offset+25,0),getDouble(f,offset+26,0),
                getDouble(f,offset+27,0),getDouble(f,offset+28,0),getDouble(f,offset+29,0),
                getDouble(f,offset+30,0),getDouble(f,offset+31,0),getDouble(f,offset+32,0),
                getDouble(f,offset+33,0),getDouble(f,offset+34,0),getDouble(f,offset+35,0),
                getDouble(f,offset+36,0),getDouble(f,offset+37,0),getDouble(f,offset+38,0),
                getDouble(f,offset+39,0),getDouble(f,offset+40,0),getDouble(f,offset+41,0),
                getDouble(f,offset+42,0),getDouble(f,offset+43,0),getDouble(f,offset+44,0),
                getDouble(f,offset+45,0),getDouble(f,offset+46,0));
        return builder.addDera1(busId,genId,d)!=null;
    }

    private boolean procRegfma1(String busId, String genId, PsseDyrRecord record) {
        boolean nativeLayout = record.parameterCount() == 20;
        if (!nativeLayout && record.parameterCount() != 19) return false;
        int offset = nativeLayout ? 2 : 1;
        int vflag = record.intParameter(0);
        double[] constants = new double[18];
        for (int i=0;i<constants.length;i++) constants[i]=record.doubleParameter(offset+i);
        Regfma1Data data;
        if (nativeLayout) {
            var bus = builder.getBaseDStabNetwork().getDStabBus(busId);
            DStabGen gen = (DStabGen)bus.getContributeGen(genId);
            if (gen.getXfrZ() != null && gen.getXfrZ().abs() != 0.0)
                throw new IllegalArgumentException("Native REGFMA1 must not have an implicit RAW transformer (RTRAN/XTRAN)");
            data = Regfma1Data.nativePsse(vflag,record.intParameter(1),gen.getSourceZ(),constants);
        } else {
            data = new Regfma1Data(vflag,constants[0],constants[1],constants[2],constants[3],
                    constants[4],constants[5],constants[6],constants[7],constants[8],constants[9],
                    constants[10],constants[11],constants[12],constants[13],constants[14],constants[15],
                    constants[16],constants[17]);
        }
        return builder.addRegfma1(busId, genId, data) != null;
    }

    private boolean procRegfmc1(String busId,String genId,PsseDyrRecord record) {
        if(record.parameterOffset()!=4||!record.fields().get(1).equalsIgnoreCase("USRMDL")||record.parameterCount()!=43)return false;
        int[] allocation={101,1,3,34,11,27};
        for(int i=0;i<6;i++)if(record.intParameter(i)!=allocation[i])return false;
        var bus=builder.getBaseDStabNetwork().getDStabBus(busId);
        DStabGen gen=bus==null?null:(DStabGen)bus.getContributeGen(genId);if(gen==null)return false;
        int[] flags=new int[3];double[] constants=new double[34];
        for(int i=0;i<3;i++)flags[i]=record.intParameter(6+i);
        for(int i=0;i<34;i++)constants[i]=record.doubleParameter(9+i);
        return builder.addRegfmc1(busId,genId,com.interpss.dstab.renewable.Regfmc1Data.nativePsse(gen.getSourceZ(),flags,constants))!=null;
    }

    private boolean procRepcc(String busId,String genId,PsseDyrRecord r){
        if(r.parameterOffset()!=3||r.parameterCount()!=92)return false;
        var matcher=java.util.regex.Pattern.compile("'(?:[^']|'')*'|[^\\s,]+").matcher(r.rawText());
        var tokens=new java.util.ArrayList<String>();while(matcher.find())tokens.add(matcher.group());
        var character=new java.util.HashSet<Integer>(java.util.List.of(3,12));
        for(int i=0;i<10;i++)character.add(14+2*i);
        for(int index:character){
            boolean unused=index>=14&&r.intParameter(index-1)==0&&r.parameter(index).equals("0");
            if(!unused&&!tokens.get(r.parameterOffset()+index).startsWith("'"))return false;
        }
        for(int i=0;i<35;i++)if(!character.contains(i))r.intParameter(i);
        var shunts=new java.util.ArrayList<com.interpss.dstab.renewable.RepccData.Shunt>();
        for(int i=0;i<10;i++)shunts.add(new com.interpss.dstab.renewable.RepccData.Shunt(r.intParameter(13+2*i),r.parameter(14+2*i)));
        double[] c=new double[57];for(int i=0;i<57;i++)c[i]=r.doubleParameter(35+i);
        var d=new com.interpss.dstab.renewable.RepccData(r.intParameter(0),
                new com.interpss.dstab.renewable.RepccData.Branch(r.intParameter(1),r.intParameter(2),r.parameter(3)),
                r.intParameter(4),r.intParameter(5),r.intParameter(6),r.intParameter(7),r.intParameter(8),r.intParameter(9),
                new com.interpss.dstab.renewable.RepccData.Branch(r.intParameter(10),r.intParameter(11),r.parameter(12)),
                shunts,r.intParameter(33),r.intParameter(34),c);
        return builder.addRepcc(busId,genId,d)!=null;
    }

    private boolean procRepcgfmc1(String busId,String genId,PsseDyrRecord record){
        if(record.parameterOffset()!=4||!record.fields().get(1).equalsIgnoreCase("USRMDL")||record.parameterCount()!=67)return false;
        int[] allocation={107,0,7,54,15,20};for(int i=0;i<6;i++)if(record.intParameter(i)!=allocation[i])return false;
        var tokens=java.util.regex.Pattern.compile("'(?:[^']|'')*'|[^\\s,]+").matcher(record.rawText());
        for(int i=0;i<=record.parameterOffset()+9;i++)if(!tokens.find())return false;
        if(!tokens.group().startsWith("'"))return false;
        double[] constants=new double[54];for(int i=0;i<54;i++)constants[i]=record.doubleParameter(13+i);
        var data=new com.interpss.dstab.renewable.Repcgfmc1Data(record.intParameter(6),record.intParameter(7),record.intParameter(8),record.parameter(9),
                record.intParameter(10),record.intParameter(11),record.intParameter(12),constants);
        return builder.addRepcgfmc1(busId,genId,data)!=null;
    }

    private boolean procRegfmb1(String busId,String genId,PsseDyrRecord record) {
        if(record.parameterOffset()!=4||!record.fields().get(1).equalsIgnoreCase("USRMDL")||record.parameterCount()!=37)return false;
        int[] allocation={101,1,6,25,14,17};
        for(int i=0;i<6;i++)if(record.intParameter(i)!=allocation[i])return false;
        var bus=builder.getBaseDStabNetwork().getDStabBus(busId);
        DStabGen gen=bus==null?null:(DStabGen)bus.getContributeGen(genId);if(gen==null)return false;
        int[] flags=new int[6];double[] constants=new double[25];
        for(int i=0;i<6;i++)flags[i]=record.intParameter(6+i);
        for(int i=0;i<25;i++)constants[i]=record.doubleParameter(12+i);
        return builder.addRegfmb1(busId,genId,Regfmb1Data.nativePsse(gen.getSourceZ(),flags,constants))!=null;
    }

    // PSS/E 36.7 CSVGN5: IBUS MODEL ID IB TS1 VEMAX TS2 TS3 TS4 TS5
    // KSVS KSD BMAX B'MAX B'MIN BMIN TS6 DV
    private boolean procCsvgn5(String busId, String genId, String[] f) {
        if (f.length != 18) return false;
        Csvgn5Data data = new Csvgn5Data(
                getInt(f, 3, 0), getDouble(f, 4, 0.0), getDouble(f, 5, 0.0),
                getDouble(f, 6, 0.0), getDouble(f, 7, 0.0),
                getDouble(f, 8, 0.0), getDouble(f, 9, 0.0),
                getDouble(f, 10, 0.0), getDouble(f, 11, 0.0),
                getDouble(f, 12, 0.0), getDouble(f, 13, 0.0),
                getDouble(f, 14, 0.0), getDouble(f, 15, 0.0),
                getDouble(f, 16, 0.0), getDouble(f, 17, 0.0));
        return builder.addCsvgn5(busId, genId, data) != null;
    }

    // SVSMO1T2 has no target ID and applies to the first switched shunt; T3
    // adds that ID. Both then carry 19 ICONs and the same 47 CONs.
    private boolean procSvsmo1t2(String busId, String shuntId, String[] f,
            boolean explicitShuntId) {
        int shift = explicitShuntId ? 1 : 0;
        if (f.length != 68 + shift) return false;
        List<MssDevice> devices = new ArrayList<>(8);
        for (int index = 0; index < 8; index++) {
            devices.add(new MssDevice(getInt(f, 5 + shift + 2 * index, 0),
                    f[6 + shift + 2 * index]));
        }
        Svsmo1t2Data data = new Svsmo1t2Data(
                getInt(f, 2 + shift, 0), devices,
                getInt(f, 3 + shift, 0), getInt(f, 4 + shift, 0),
                getDouble(f, 21 + shift, 0), getDouble(f, 22 + shift, 0),
                getDouble(f, 23 + shift, 0), getDouble(f, 24 + shift, 0),
                getDouble(f, 25 + shift, 0), getDouble(f, 26 + shift, 0),
                getDouble(f, 27 + shift, 0), getDouble(f, 28 + shift, 0),
                getDouble(f, 29 + shift, 0), getDouble(f, 30 + shift, 0),
                getDouble(f, 31 + shift, 0), getDouble(f, 32 + shift, 0),
                getDouble(f, 33 + shift, 0), getDouble(f, 34 + shift, 0),
                getDouble(f, 35 + shift, 0), getDouble(f, 36 + shift, 0),
                getDouble(f, 37 + shift, 0), getDouble(f, 38 + shift, 0),
                getDouble(f, 39 + shift, 0), getDouble(f, 40 + shift, 0),
                getDouble(f, 41 + shift, 0), getDouble(f, 42 + shift, 0),
                getDouble(f, 43 + shift, 0), getDouble(f, 44 + shift, 0),
                getDouble(f, 45 + shift, 0), getDouble(f, 46 + shift, 0),
                getDouble(f, 47 + shift, 0), getDouble(f, 48 + shift, 0),
                getDouble(f, 49 + shift, 0), getDouble(f, 50 + shift, 0),
                getDouble(f, 51 + shift, 0), getDouble(f, 52 + shift, 0),
                getDouble(f, 53 + shift, 0), getDouble(f, 54 + shift, 0),
                getDouble(f, 55 + shift, 0), getDouble(f, 56 + shift, 0),
                getDouble(f, 57 + shift, 0), getDouble(f, 58 + shift, 0),
                getDouble(f, 59 + shift, 0), getDouble(f, 60 + shift, 0),
                getDouble(f, 61 + shift, 0), getDouble(f, 62 + shift, 0),
                getDouble(f, 63 + shift, 0), getDouble(f, 64 + shift, 0),
                getDouble(f, 65 + shift, 0), getDouble(f, 66 + shift, 0),
                getDouble(f, 67 + shift, 0));
        return builder.addSvsmo1t2(busId, shuntId, data) != null;
    }

    // REECB1: IBUS MODEL ID BUSR PFFLAG VFLAG QFLAG PQFLAG followed by
    // voltage, reactive-control, active-control, and current-limit parameters.
    private boolean procReecb1(String busId, String genId, String[] f) {
        if (f.length < 33) return false;
        Reecb1Data data = new Reecb1Data(
                getInt(f, 3, 0), getInt(f, 4, 0), getInt(f, 5, 0), getInt(f, 6, 0), getInt(f, 7, 0),
                getDouble(f, 8, -99), getDouble(f, 9, 99), getDouble(f, 10, 0.02),
                getDouble(f, 11, 0), getDouble(f, 12, 0), getDouble(f, 13, 0),
                getDouble(f, 14, 1.1), getDouble(f, 15, -1.1), getDouble(f, 16, 0),
                getDouble(f, 17, 0.02), getDouble(f, 18, 99), getDouble(f, 19, -99),
                getDouble(f, 20, 1.1), getDouble(f, 21, -1.1), getDouble(f, 22, 0),
                getDouble(f, 23, 0.01), getDouble(f, 24, 10), getDouble(f, 25, 60),
                getDouble(f, 26, 0.02), getDouble(f, 27, 99), getDouble(f, 28, -99),
                getDouble(f, 29, 1), getDouble(f, 30, 0), getDouble(f, 31, 1.1),
                getDouble(f, 32, 0.02));
        return builder.addReecb1Source(busId, genId, data) != null;
    }

    // REECC1 flat form, or REECCU1 wrapper with five ICONs, 45 CONs,
    // seven STATEs, and six VARs.
    private boolean procReecc1(String busId, String genId, String[] f) {
        int offset = 3;
        if ("USRMDL".equalsIgnoreCase(f[1])) {
            if (f.length != 60 || getInt(f, 4, -1) != 102 || getInt(f, 5, -1) != 0
                    || getInt(f, 6, -1) != 5 || getInt(f, 7, -1) != 45
                    || getInt(f, 8, -1) != 7 || getInt(f, 9, -1) != 6) {
                log.warn("Invalid native REECCU1 allocation at bus {}", busId);
                return false;
            }
            offset = 10;
        } else if (f.length != 53) {
            return false;
        }
        Reecc1Data data = new Reecc1Data(
                getInt(f, offset, 0), getInt(f, offset + 1, 0),
                getInt(f, offset + 2, 0), getInt(f, offset + 3, 0),
                getInt(f, offset + 4, 0),
                getDouble(f, offset + 5, 0), getDouble(f, offset + 6, 0),
                getDouble(f, offset + 7, 0), getDouble(f, offset + 8, 0),
                getDouble(f, offset + 9, 0), getDouble(f, offset + 10, 0),
                getDouble(f, offset + 11, 0), getDouble(f, offset + 12, 0),
                getDouble(f, offset + 13, 0), getDouble(f, offset + 14, 0),
                getDouble(f, offset + 15, 0), getDouble(f, offset + 16, 0),
                getDouble(f, offset + 17, 0), getDouble(f, offset + 18, 0),
                getDouble(f, offset + 19, 0), getDouble(f, offset + 20, 0),
                getDouble(f, offset + 21, 0), getDouble(f, offset + 22, 0),
                getDouble(f, offset + 23, 0), getDouble(f, offset + 24, 0),
                getDouble(f, offset + 25, 0), getDouble(f, offset + 26, 0),
                getDouble(f, offset + 27, 0), getDouble(f, offset + 28, 0),
                getDouble(f, offset + 29, 0), getDouble(f, offset + 30, 0),
                getDouble(f, offset + 31, 0), getDouble(f, offset + 32, 0),
                getDouble(f, offset + 33, 0), getDouble(f, offset + 34, 0),
                getDouble(f, offset + 35, 0), getDouble(f, offset + 36, 0),
                getDouble(f, offset + 37, 0), getDouble(f, offset + 38, 0),
                getDouble(f, offset + 39, 0), getDouble(f, offset + 40, 0),
                getDouble(f, offset + 41, 0), getDouble(f, offset + 42, 0),
                getDouble(f, offset + 43, 0), getDouble(f, offset + 44, 0),
                getDouble(f, offset + 45, 0), getDouble(f, offset + 46, 0),
                getDouble(f, offset + 47, 0), getDouble(f, offset + 48, 0),
                getDouble(f, offset + 49, 0));
        return builder.addReecc1Source(busId, genId, data) != null;
    }

    // Native wrapper: 103 0 1 5 4 3, one ICON, then five CONs.
    private boolean procGewt2mu1(String busId, String genId, String[] f) {
        if (f.length != 16 || !"USRMDL".equalsIgnoreCase(f[1])
                || getInt(f, 4, -1) != 103 || getInt(f, 5, -1) != 0
                || getInt(f, 6, -1) != 1 || getInt(f, 7, -1) != 5
                || getInt(f, 8, -1) != 4 || getInt(f, 9, -1) != 3
                || getInt(f, 10, -1) != 0) {
            log.warn("Invalid GEWT2MU1 allocation at bus {}", busId);
            return false;
        }
        return builder.addGewt2mu1Source(busId, genId, new Gewt2mu1Data(
                getDouble(f, 11, 0.0), getDouble(f, 12, 0.0),
                getDouble(f, 13, 0.0), getDouble(f, 14, 0.0),
                getDouble(f, 15, 0.0))) != null;
    }

    // Native wrapper: 105 0 1 9 1 4, one ICON, then nine CONs.
    private boolean procGewtaru1(String busId, String genId, String[] f) {
        if (f.length != 20 || !"USRMDL".equalsIgnoreCase(f[1])
                || getInt(f, 4, -1) != 105 || getInt(f, 5, -1) != 0
                || getInt(f, 6, -1) != 1 || getInt(f, 7, -1) != 9
                || getInt(f, 8, -1) != 1 || getInt(f, 9, -1) != 4
                || getInt(f, 10, -1) != 0) {
            log.warn("Invalid GEWTARU1 allocation at bus {}", busId);
            return false;
        }
        return builder.addGewtaru1Source(busId, genId, new Gewtaru1Data(
                getDouble(f,11,0), getDouble(f,12,0), getDouble(f,13,0),
                getDouble(f,14,0), getDouble(f,15,0), getDouble(f,16,0),
                getDouble(f,17,0), getDouble(f,18,0), getDouble(f,19,0))) != null;
    }

    // Native wrapper: 106 0 1 6 0 4, one ICON, then six CONs.
    private boolean procGewtgdu1(String busId, String genId, String[] f) {
        if (f.length != 17 || !"USRMDL".equalsIgnoreCase(f[1])
                || getInt(f, 4, -1) != 106 || getInt(f, 5, -1) != 0
                || getInt(f, 6, -1) != 1 || getInt(f, 7, -1) != 6
                || getInt(f, 8, -1) != 0 || getInt(f, 9, -1) != 4
                || getInt(f, 10, -1) != 0) {
            log.warn("Invalid GEWTGDU1 allocation at bus {}", busId);
            return false;
        }
        return builder.addGewtgdu1Source(busId, genId, new Gewtgdu1Data(
                getDouble(f,11,0), getDouble(f,12,0), getDouble(f,13,0),
                getDouble(f,14,0), getDouble(f,15,0), getDouble(f,16,0))) != null;
    }

    // Native wrapper: 104 0 2 10 3 3, two ICONs, then ten CONs.
    private boolean procGewtptu1(String busId, String genId, String[] f) {
        if (f.length != 22 || !"USRMDL".equalsIgnoreCase(f[1])
                || getInt(f, 4, -1) != 104 || getInt(f, 5, -1) != 0
                || getInt(f, 6, -1) != 2 || getInt(f, 7, -1) != 10
                || getInt(f, 8, -1) != 3 || getInt(f, 9, -1) != 3
                || getInt(f, 10, -1) != 0 || getInt(f, 11, -1) != 0) {
            log.warn("Invalid GEWTPTU1 allocation at bus {}", busId);
            return false;
        }
        return builder.addGewtptu1Source(busId, genId, new Gewtptu1Data(
                getDouble(f,12,0), getDouble(f,13,0), getDouble(f,14,0),
                getDouble(f,15,0), getDouble(f,16,0), getDouble(f,17,0),
                getDouble(f,18,0), getDouble(f,19,0), getDouble(f,20,0),
                getDouble(f,21,0))) != null;
    }

    // Native wrapper: 107 0 1 7 2 4, one plant-bus ICON, then seven CONs.
    private boolean procReax3bu1(String busId, String genId, String[] f) {
        if (f.length != 18 || !"USRMDL".equalsIgnoreCase(f[1])
                || getInt(f,4,-1)!=107 || getInt(f,5,-1)!=0
                || getInt(f,6,-1)!=1 || getInt(f,7,-1)!=7
                || getInt(f,8,-1)!=2 || getInt(f,9,-1)!=4) {
            log.warn("Invalid REAX3BU1 allocation at bus {}", busId); return false;
        }
        return builder.addReax3bu1Source(busId,genId,new Reaxbu1Data(getInt(f,10,0),
                getDouble(f,11,0),getDouble(f,12,0),getDouble(f,13,0),
                getDouble(f,14,0),getDouble(f,15,0),getDouble(f,16,0),
                getDouble(f,17,0)))!=null;
    }

    private boolean procReax4bu1(String busId, String genId, String[] f) {
        if (f.length != 18 || !"USRMDL".equalsIgnoreCase(f[1])
                || getInt(f,4,-1)!=107 || getInt(f,5,-1)!=0
                || getInt(f,6,-1)!=1 || getInt(f,7,-1)!=7
                || getInt(f,8,-1)!=2 || getInt(f,9,-1)!=4) {
            log.warn("Invalid REAX4BU1 allocation at bus {}", busId); return false;
        }
        return builder.addReax4bu1Source(busId,genId,new Reaxbu1Data(getInt(f,10,0),
                getDouble(f,11,0),getDouble(f,12,0),getDouble(f,13,0),
                getDouble(f,14,0),getDouble(f,15,0),getDouble(f,16,0),
                getDouble(f,17,0)))!=null;
    }

    // Native bus wrapper: 504 0 7 28 7 15, seven ICONs, then 28 CONs.
    private boolean procPlntbu1(String busId, String[] f) {
        if (f.length != 44 || !"USRBUS".equalsIgnoreCase(f[1])
                || getInt(f,3,-1)!=504 || getInt(f,4,-1)!=0
                || getInt(f,5,-1)!=7 || getInt(f,6,-1)!=28
                || getInt(f,7,-1)!=7 || getInt(f,8,-1)!=15) {
            log.warn("Invalid PLNTBU1 allocation at bus {}", busId);
            return false;
        }
        return builder.addPlntbu1Source(busId, new Plntbu1Data(
                getInt(f,9,0), getInt(f,10,0), getInt(f,11,0), trimQuote(f[12]),
                getInt(f,13,0), getInt(f,14,0), getInt(f,15,0),
                getDouble(f,16,0), getDouble(f,17,0), getDouble(f,18,0),
                getDouble(f,19,0), getDouble(f,20,0), getDouble(f,21,0),
                getDouble(f,22,0), getDouble(f,23,0), getDouble(f,24,0),
                getDouble(f,25,0), getDouble(f,26,0), getDouble(f,27,0),
                getDouble(f,28,0), getDouble(f,29,0), getDouble(f,30,0),
                getDouble(f,31,0), getDouble(f,32,0), getDouble(f,33,0),
                getDouble(f,34,0), getDouble(f,35,0), getDouble(f,36,0),
                getDouble(f,37,0), getDouble(f,38,0), getDouble(f,39,0),
                getDouble(f,40,0), getDouble(f,41,0), getDouble(f,42,0),
                getDouble(f,43,0))) != null;
    }

    // REECD1 flat form, or the native REECDU1 wrapper with six ICONs,
    // 77 CONs, seven STATEs, and 20 VARs.
    private boolean procReecd1(String busId, String genId, String[] f) {
        int offset = 3;
        if ("USRMDL".equalsIgnoreCase(f[1])) {
            if (f.length != 93 || getInt(f, 4, -1) != 102 || getInt(f, 5, -1) != 0
                    || getInt(f, 6, -1) != 6 || getInt(f, 7, -1) != 77
                    || getInt(f, 8, -1) != 7 || getInt(f, 9, -1) != 20) {
                log.warn("Invalid native REECDU1 allocation at bus {}", busId);
                return false;
            }
            offset = 10;
        } else if (f.length != 86) {
            return false;
        }

        int con = offset + 6;
        double[] reactiveVoltage = new double[10];
        double[] reactiveCurrent = new double[10];
        double[] activeVoltage = new double[10];
        double[] activeCurrent = new double[10];
        for (int point = 0; point < 10; point++) {
            reactiveVoltage[point] = getDouble(f, con + 29 + 2 * point, 0.0);
            reactiveCurrent[point] = getDouble(f, con + 30 + 2 * point, 0.0);
            activeVoltage[point] = getDouble(f, con + 49 + 2 * point, 0.0);
            activeCurrent[point] = getDouble(f, con + 50 + 2 * point, 0.0);
        }
        Reecd1Data data = new Reecd1Data(
                getInt(f, offset, 0), getInt(f, offset + 1, 0),
                getInt(f, offset + 2, 0), getInt(f, offset + 3, 0),
                getInt(f, offset + 4, 0), getInt(f, offset + 5, 0),
                getDouble(f, con, .8), getDouble(f, con + 1, 1.2),
                getDouble(f, con + 2, .02), getDouble(f, con + 3, -.02),
                getDouble(f, con + 4, .02), getDouble(f, con + 5, 0.0),
                getDouble(f, con + 6, 999.0), getDouble(f, con + 7, -999.0),
                getDouble(f, con + 8, 0.0), getDouble(f, con + 9, 0.0),
                getDouble(f, con + 10, 0.0), getDouble(f, con + 11, 0.0),
                getDouble(f, con + 12, .02), getDouble(f, con + 13, 999.0),
                getDouble(f, con + 14, -999.0), getDouble(f, con + 15, 999.0),
                getDouble(f, con + 16, -999.0), getDouble(f, con + 17, 0.0),
                getDouble(f, con + 18, 0.0), getDouble(f, con + 19, 0.0),
                getDouble(f, con + 20, 0.0), getDouble(f, con + 21, 0.0),
                getDouble(f, con + 22, .02), getDouble(f, con + 23, 999.0),
                getDouble(f, con + 24, -999.0), getDouble(f, con + 25, 1.0),
                getDouble(f, con + 26, 0.0), getDouble(f, con + 27, 1.1),
                getDouble(f, con + 28, .02), getDouble(f, con + 69, 0.0),
                getDouble(f, con + 70, 0.0), getDouble(f, con + 71, 0.0),
                getDouble(f, con + 72, 0.0), getDouble(f, con + 73, 0.0),
                getDouble(f, con + 74, 0.0), getDouble(f, con + 75, 2.0),
                getDouble(f, con + 76, 0.0), reactiveVoltage, reactiveCurrent,
                activeVoltage, activeCurrent);
        return builder.addReecd1(busId, genId, data) != null;
    }

    private boolean procReece(String busId,String genId,PsseDyrRecord record) {
        if(record.parameterOffset()!=3||!record.fields().get(1).equalsIgnoreCase("REECE")
                ||record.parameterCount()!=Reece1Data.ICON_COUNT+Reece1Data.CON_COUNT)return false;
        int[] icons=new int[Reece1Data.ICON_COUNT];double[] constants=new double[Reece1Data.CON_COUNT];
        for(int i=0;i<icons.length;i++)icons[i]=record.intParameter(i);
        for(int i=0;i<constants.length;i++)constants[i]=record.doubleParameter(icons.length+i);
        return builder.addReece(busId,genId,Reece1Data.fromNativeParameters(icons,constants))!=null;
    }

    // REECA1: IBUS MODEL ID BUSR PFFLAG VFLAG QFLAG PFLAG PQFLAG followed by
    // voltage-dip, reactive-control, active-control, current-limit, and VDL data.
    private boolean procReeca1(String busId, String genId, String[] f) {
        if (f.length < 54) return false;
        Reeca1Data data = new Reeca1Data(
                getInt(f, 3, 0), getInt(f, 4, 0), getInt(f, 5, 0),
                getInt(f, 6, 0), getInt(f, 7, 0), getInt(f, 8, 0),
                getDouble(f, 9, .8), getDouble(f, 10, 1.2), getDouble(f, 11, .02),
                getDouble(f, 12, -.02), getDouble(f, 13, .02), getDouble(f, 14, 0),
                getDouble(f, 15, 999), getDouble(f, 16, -999), getDouble(f, 17, 0),
                getDouble(f, 18, 0), getDouble(f, 19, 0), getDouble(f, 20, 0),
                getDouble(f, 21, .02), getDouble(f, 22, 999), getDouble(f, 23, -999),
                getDouble(f, 24, 999), getDouble(f, 25, -999),
                getDouble(f, 26, 0), getDouble(f, 27, 0),
                getDouble(f, 28, 0), getDouble(f, 29, 0), getDouble(f, 30, 0),
                getDouble(f, 31, .02), getDouble(f, 32, 999), getDouble(f, 33, -999),
                getDouble(f, 34, 1), getDouble(f, 35, 0),
                getDouble(f, 36, 1.1), getDouble(f, 37, .02),
                getDouble(f, 38, 0), getDouble(f, 39, 0),
                getDouble(f, 40, 0), getDouble(f, 41, 0),
                getDouble(f, 42, 0), getDouble(f, 43, 0),
                getDouble(f, 44, 0), getDouble(f, 45, 0),
                getDouble(f, 46, 0), getDouble(f, 47, 0),
                getDouble(f, 48, 0), getDouble(f, 49, 0),
                getDouble(f, 50, 0), getDouble(f, 51, 0),
                getDouble(f, 52, 0), getDouble(f, 53, 0));
        var model = builder.addReeca1(busId, genId, data);
        if (model == null) return false;
        model.setWindSpeedConvention(Reeca1Model.WindSpeedConvention.PSSE_GENERATOR_SPEED);
        return true;
    }

    private boolean procWtara1(String busId, String genId, String[] f) {
        if (f.length < 5) return false;
        return builder.addWtara1Source(busId, genId,
                new Wtara1Data(getDouble(f, 3, 0), getDouble(f, 4, 0))) != null;
    }

    // PSS/E WTDTA1: IBUS MODEL ID H DAMP Htfrac Freq1 Dshaft.
    private boolean procWtdta1(String busId, String genId, String[] f) {
        if (f.length < 8) return false;
        Wtdta1Data data = new Wtdta1Data(
                getDouble(f, 3, 3.0), getDouble(f, 4, 0.0),
                getDouble(f, 5, 0.5), getDouble(f, 6, 1.0),
                getDouble(f, 7, 1.0));
        return builder.addWtdta1Source(busId, genId, data) != null;
    }

    private boolean procWtdtb1(String busId, String genId, PsseDyrRecord record) {
        int con;
        if (record.fields().get(1).equalsIgnoreCase("USRMDL")) {
            if (!record.sourceModelName().equals("WTDTBU1") || record.parameterCount() != 12)
                return false;
            int[] allocation = {103, 0, 0, 6, 5, 3};
            for (int i = 0; i < allocation.length; i++)
                if (record.intParameter(i) != allocation[i]) return false;
            con = 6;
        } else {
            // The installed native record proves WTDTB1, not a guessed flat
            // WTDTBU1 alias or a PowerWorld eight-parameter WTGT_B record.
            if (!record.fields().get(1).equalsIgnoreCase("WTDTB1")
                    || !record.sourceModelName().equals("WTDTB1") || record.parameterCount() != 6)
                return false;
            con = 0;
        }
        return builder.addWtdtb1Source(busId, genId, new Wtdtb1Data(
                record.doubleParameter(con), record.doubleParameter(con + 1),
                record.doubleParameter(con + 2), record.doubleParameter(con + 3),
                record.doubleParameter(con + 4), record.doubleParameter(con + 5))) != null;
    }

    private boolean procWtptb1(String busId,String genId,PsseDyrRecord record) {
        int con;
        if(record.fields().get(1).equalsIgnoreCase("USRMDL")) {
            if(!record.sourceModelName().equals("WTPTBU1") || record.parameterCount()!=20)return false;
            int[] allocation={104,0,0,14,3,1};
            for(int i=0;i<allocation.length;i++)if(record.intParameter(i)!=allocation[i])return false;
            con=6;
        } else {
            if(!record.fields().get(1).equalsIgnoreCase("WTPTB1")
                    || !record.sourceModelName().equals("WTPTB1") || record.parameterCount()!=14)return false;
            con=0;
        }
        return builder.addWtptb1Source(busId,genId,new Wtptb1Data(record.doubleParameter(con),record.doubleParameter(con+1),
                record.doubleParameter(con+2),record.doubleParameter(con+3),record.doubleParameter(con+4),
                record.doubleParameter(con+5),record.doubleParameter(con+6),record.doubleParameter(con+7),
                record.doubleParameter(con+8),record.doubleParameter(con+9),record.doubleParameter(con+10),
                record.doubleParameter(con+11),record.doubleParameter(con+12),record.doubleParameter(con+13)))!=null;
    }

    private boolean procWtgwgoa(String busId, String genId, PsseDyrRecord record) {
        int con;
        if (record.fields().get(1).equalsIgnoreCase("USRMDL")) {
            if (!record.sourceModelName().equals("WTGWGOAU") || record.parameterCount() != 14) return false;
            int[] allocation = {109, 0, 0, 8, 3, 3};
            for (int i = 0; i < allocation.length; i++)
                if (record.intParameter(i) != allocation[i]) return false;
            con = 6;
        } else {
            if (!record.fields().get(1).equalsIgnoreCase("WTGWGOA")
                    || !record.sourceModelName().equals("WTGWGOA") || record.parameterCount() != 8) return false;
            con = 0;
        }
        return builder.addWtgwgoaSource(busId, genId, new WtgwgoaData(record.doubleParameter(con),
                record.doubleParameter(con+1), record.doubleParameter(con+2), record.doubleParameter(con+3),
                record.doubleParameter(con+4), record.doubleParameter(con+5), record.doubleParameter(con+6),
                record.doubleParameter(con+7))) != null;
    }

    private boolean procWtgibffra(String busId, String genId, PsseDyrRecord record) {
        // No guessed USRMDL allocation or cross-tool aliases.
        if (!record.fields().get(1).equalsIgnoreCase("WTGIBFFRA")
                || !record.sourceModelName().equals("WTGIBFFRA") || record.parameterCount() != 46) return false;
        int frequencyBus = record.intParameter(0);
        double[] constants = new double[45];
        for (int i = 0; i < constants.length; i++) constants[i] = record.doubleParameter(i + 1);
        return builder.addWtgibffraSource(busId, genId,
                WtgibffraData.fromNativeParameters(frequencyBus, constants)) != null;
    }

    private boolean procWtpta1(String busId, String genId, String[] f) {
        if (f.length < 13) return false;
        Wtpta1Data data = new Wtpta1Data(
                getDouble(f, 3, 0.1), getDouble(f, 4, 0),
                getDouble(f, 5, 0.1), getDouble(f, 6, 0), getDouble(f, 7, 0),
                getDouble(f, 8, .3), getDouble(f, 9, 30), getDouble(f, 10, 0),
                getDouble(f, 11, 5), getDouble(f, 12, -5));
        return builder.addWtpta1Source(busId, genId, data) != null;
    }

    // PSS/E order starts with TFLAG, followed by Kpp, Kip, Tp, and Twref.
    private boolean procWttqa1(String busId, String genId, PsseDyrRecord record) {
        Wttqa1Data data = new Wttqa1Data(
                record.intParameter(0),record.doubleParameter(1),record.doubleParameter(2),
                record.doubleParameter(3),record.doubleParameter(4),record.doubleParameter(5),record.doubleParameter(6),
                record.doubleParameter(7),record.doubleParameter(8),record.doubleParameter(9),record.doubleParameter(10),
                record.doubleParameter(11),record.doubleParameter(12),record.doubleParameter(13),record.doubleParameter(14),record.doubleParameter(15));
        return builder.addWttqa1Source(busId, genId, data) != null;
    }

    // REPCA1: IBUS MODEL ID IBRANCH JBUS KBus ID VCFlag RefFlag FFlag ...
    private boolean procRepca1(String busId, String genId, String[] f) {
        if (f.length < 37) return false;
        Repca1Data data = new Repca1Data(
                getInt(f, 3, 0), getInt(f, 4, 0), getInt(f, 5, 0), trimQuote(f[6]),
                getInt(f, 7, 0), getInt(f, 8, 0), getInt(f, 9, 0),
                getDouble(f, 10, 0.02), getDouble(f, 11, 1), getDouble(f, 12, 0.1),
                getDouble(f, 13, 0), getDouble(f, 14, 0.05), getDouble(f, 15, 0),
                getDouble(f, 16, 0), getDouble(f, 17, 0), getDouble(f, 18, 0),
                getDouble(f, 19, 99), getDouble(f, 20, -99), getDouble(f, 21, -0.1),
                getDouble(f, 22, 0.1), getDouble(f, 23, 1), getDouble(f, 24, -1),
                getDouble(f, 25, 1), getDouble(f, 26, 0.05), getDouble(f, 27, 0.25),
                getDouble(f, 28, -1), getDouble(f, 29, 1), getDouble(f, 30, 99),
                getDouble(f, 31, -99), getDouble(f, 32, 1), getDouble(f, 33, 0),
                getDouble(f, 34, 0.1), getDouble(f, 35, 0), getDouble(f, 36, 0),
                // The 34-parameter PSS/E REPCA1 layout ends at Dup. PowerWorld
                // imports the omitted optional PUflag as 1 (model-MVA base), as
                // shown by its TSFlag export. Retain an explicitly supplied
                // extension at field 37, but use the reference-tool default.
                getInt(f, 37, 1));
        return builder.addRepca1Source(busId, genId, data) != null;
    }

    // IEESGO: IBUS 'IEESGO' ID T1 T2 T3 T4 T5 T6 K1 K2 K3 PMAX PMIN
    //         idx:  0    1   2  3  4  5  6  7  8  9 10 11  12   13
    private boolean procGovIeesgo(String busId, String genId, String[] f) throws InterpssException {
        double t1 = getDouble(f, 3, 0);
        double t2 = getDouble(f, 4, 0);
        double t3 = getDouble(f, 5, 0);
        double t4 = getDouble(f, 6, 0);
        double t5 = getDouble(f, 7, 0);
        double t6 = getDouble(f, 8, 0);
        double k1 = getDouble(f, 9, 0);
        double k2 = getDouble(f, 10, 0);
        double k3 = getDouble(f, 11, 0);
        double pmax = getDouble(f, 12, 0);
        double pmin = getDouble(f, 13, 0);
        builder.addGovIeesgo(busId, genId, t1, t2, t3, t4, t5, t6, k1, k2, k3, pmax, pmin);
        return true;
    }

    private boolean procGovIeesgod(String busId, String genId, String[] f) throws InterpssException {
        if (f.length < 17) return false;
        return builder.addGovIeesgod(busId, genId,
                getDouble(f, 3, 0), getDouble(f, 4, 0), getDouble(f, 5, 0),
                getDouble(f, 6, 0), getDouble(f, 7, 0), getDouble(f, 8, 0),
                getDouble(f, 9, 0), getDouble(f, 10, 0), getDouble(f, 11, 0),
                getDouble(f, 12, 0), getDouble(f, 13, 0), getDouble(f, 14, 0),
                getDouble(f, 15, 0), getDouble(f, 16, 0)) != null;
    }

    @SuppressWarnings("unchecked")
    private boolean procPerc1(String busId, String loadId, String[] f) {
        BaseDStabBus<?,?> bus=builder.getBaseDStabNetwork().getDStabBus(busId);
        if(bus==null)return false;
        var load=bus.getContributeLoad(loadId);if(load==null)return false;
        Perc1Data d=new Perc1Data(
                getDouble(f,3,.8),getDouble(f,4,.66),getDouble(f,5,0),getDouble(f,6,0),getDouble(f,7,0),
                getDouble(f,8,0),getDouble(f,9,.1),getDouble(f,10,0),getDouble(f,11,.1),
                getDouble(f,12,0),getDouble(f,13,0),getDouble(f,14,0),getDouble(f,15,0),
                getDouble(f,16,0),getDouble(f,17,1),getDouble(f,18,1),getDouble(f,19,0),
                getDouble(f,20,.66),getDouble(f,21,-.66),getDouble(f,22,1),getDouble(f,23,.5),
                getDouble(f,24,.01),getDouble(f,25,0),getDouble(f,26,.6),getDouble(f,27,.05),
                getDouble(f,28,1),getDouble(f,29,1),getDouble(f,30,.02),getDouble(f,31,.02),getDouble(f,32,.02));
        new Perc1Model(bus,load,loadId,d);return true;
    }

    private boolean procIeel(String type, PsseDyrRecord record) {
        IeelLoadData data = new IeelLoadData(
                record.doubleParameter(0), record.doubleParameter(1), record.doubleParameter(2),
                record.doubleParameter(3), record.doubleParameter(4), record.doubleParameter(5),
                record.doubleParameter(6), record.doubleParameter(7),
                record.doubleParameter(8), record.doubleParameter(9), record.doubleParameter(10),
                record.doubleParameter(11), record.doubleParameter(12), record.doubleParameter(13));
        List<LoadTarget> matched = ieelTargets(record);
        List<LoadTarget> targets = matched;
        if(type.equals("IEELAR")) {
            // A subsystem default fills only unassigned loads. Explicit load
            // characteristics retain ownership regardless of DYR record order.
            targets=matched.stream().filter(t->!hasSpecificLoadCharacteristic(t)).toList();
            int skipped=matched.size()-targets.size();
            loadScopeDiagnostics.put(record,"Area default attached to "+targets.size()+" loads; "+skipped
                    +" targets retained their more-specific characteristic models");
            if(!matched.isEmpty()&&targets.isEmpty())shadowedLoadDefaults.add(record);
        }
        // Validate the whole target set before installing any characteristic.
        // Two explicit characteristics are conflicting input, not two parallel loads.
        if(type.equals("IEELBL"))for(var target:targets)if(hasSpecificLoadCharacteristic(target))
            throw new IllegalArgumentException("Duplicate explicit characteristic at "+target.bus().getId()+"/"+target.load().getId());
        for (LoadTarget target : targets) {
            if(target.bus().getDynLoadModelList().stream().anyMatch(d->d instanceof IeelLoadCharacteristic existing
                    &&existing.getSourceModelName().equals(type)&&existing.getParentLoad()==target.load()))
                throw new IllegalArgumentException("Duplicate overlapping "+type+" load assignment at "+target.bus().getId()+"/"+target.load().getId());
            builder.addIeelLoadSource(type, target.bus(), target.load(), data);
        }
        return !matched.isEmpty();
    }

    private boolean hasSpecificLoadCharacteristic(LoadTarget target) {
        var bus=target.bus();var id=target.load().getId();
        if(bus.getInfoOnlyDynModel() instanceof com.interpss.dstab.dynLoad.impl.Cmldznu2Model composite
                &&composite.getSourceModels().stream().anyMatch(m->m.getTargetLoadIds().contains(id)))return true;
        return bus.getDynLoadModelList().stream().anyMatch(d->d.isActive()&&d.getId().equals(id)
                &&(!(d instanceof IeelLoadCharacteristic existing)||!existing.getSourceModelName().equals("IEELAR")));
    }

    private boolean procCmldblu1(PsseDyrRecord record) {
        if(!record.fields().get(1).equalsIgnoreCase("USRLOD")) return false;
        int[] allocation={12,1,0,132,27,146,48};
        for(int i=0;i<allocation.length;i++)if(record.intParameter(i)!=allocation[i])return false;
        var bus=builder.getBaseDStabNetwork().getDStabBus(BUS_ID_PREFIX+record.busNumber());
        if(bus==null || (bus.getInfoOnlyDynModel()!=null
                && !(bus.getInfoOnlyDynModel() instanceof Cmldznu2Model)))return false;
        var targets=new ArrayList<LoadTarget>();
        addMatchingLoads(targets,bus,record.deviceId(),record.deviceId().equals("*")||record.deviceId().equals("#"));
        if(targets.isEmpty())return false;
        for(var target:targets)for(var existing:bus.getDynLoadModelList())
            if(existing.isActive()&&existing.getId().equals(target.load().getId()))return false;
        var ids=new java.util.LinkedHashSet<String>();Complex power=Complex.ZERO;
        for(var target:targets){ids.add(target.load().getId());power=power.add(target.load().getLoad(bus.getVoltageMag()));}
        double[] constants=new double[132];
        for(int i=0;i<132;i++)constants[i]=record.doubleParameter(i+7);
        var previous=bus.getInfoOnlyDynModel();
        // Distinct explicit load IDs may share a bus. Validate overlap before
        // constructing a model: construction installs its preparation owner.
        if(previous instanceof Cmldznu2Model first)
            for(var owner:first.getSourceModels())if(!java.util.Collections.disjoint(owner.getTargetLoadIds(),ids))
                throw new IllegalArgumentException("Duplicate explicit composite source at "+bus.getId()+"/"+ids);
        var selector=com.interpss.dstab.controller.equation.DynModelSelector.fromSystemProperty();
        var model=com.interpss.dstab.dynLoad.family.NamedCompositeModels.legacy(selector,"CMLDBLU1_"+record.deviceId(),bus,ids,power,constants);
        if(previous instanceof Cmldznu2Model first){first.addSourceModel(model);bus.setInfoOnlyDynModel(first);}
        return true;
    }

    private boolean procCmldznu2(PsseDyrRecord record) {
        int[] allocation = {12, 3, 2, 133, 27, 146, 48, 0, 0};
        for (int i = 0; i < allocation.length; i++) {
            if (record.intParameter(i) != allocation[i]) {
                log.warn("Invalid CMLDZNU2 allocation field {} at {}:{}", i + 1,
                        record.source(), record.startLine());
                return false;
            }
        }
        double[] constants = new double[Cmldznu2Data.PARAMETER_COUNT];
        for (int i = 0; i < constants.length; i++) constants[i] = record.doubleParameter(i + 9);
        Cmldznu2Data data = new Cmldznu2Data(constants);
        List<CompositeLoadTarget> matched = cmldznu2Targets(record);
        List<CompositeLoadTarget> targets = new ArrayList<>();
        for(var target:matched) {
            String loadId=target.loadIds().iterator().next();
            var bus=target.bus();
            if(bus.getInfoOnlyDynModel() instanceof Cmldznu2Model first)
                for(var owner:first.getSourceModels())if(owner.getTargetLoadIds().contains(loadId)
                        && !(owner instanceof com.interpss.dstab.dynLoad.impl.Cmldblu1Model))
                    throw new IllegalArgumentException("Duplicate overlapping zone composite at "+bus.getId()+"/"+loadId);
            var load=new LoadTarget(bus,bus.getContributeLoad(loadId));
            if(!hasSpecificLoadCharacteristic(load))targets.add(target);
        }
        loadScopeDiagnostics.put(record,"Zone default attached to "+targets.size()+" loads; "+(matched.size()-targets.size())
                +" targets retained their more-specific characteristic models");
        if(!matched.isEmpty()&&targets.isEmpty())shadowedLoadDefaults.add(record);
        int sequence = 0;
        for (CompositeLoadTarget target : targets) {
            String id = "CMLDZNU2_" + record.busNumber() + "_" + (++sequence);
            // A subsystem record shares constants, not differential states or
            // source identity. Keep each load's own feeder/motors so its relay
            // never has to shed an unrelated load from an aggregate.
            var previous=target.bus().getInfoOnlyDynModel();
            var selector=com.interpss.dstab.controller.equation.DynModelSelector.fromSystemProperty();
            var model=com.interpss.dstab.dynLoad.family.NamedCompositeModels.zone(selector,id,target.bus(),target.loadIds(),target.power(),data);
            if(previous instanceof Cmldznu2Model first) {
                first.addSourceModel(model);
                target.bus().setInfoOnlyDynModel(first);
            }
        }
        return !matched.isEmpty();
    }

    @SuppressWarnings("unchecked")
    private List<CompositeLoadTarget> cmldznu2Targets(PsseDyrRecord record) {
        List<CompositeLoadTarget> targets = new ArrayList<>();
        boolean wildcard = record.deviceId().equals("*") || record.deviceId().equals("#");
        for (Object object : builder.getBaseDStabNetwork().getBusList()) {
            BaseDStabBus<?, ?> bus = (BaseDStabBus<?, ?>) object;
            if (!bus.isActive()) continue;
            for (Object loadObject : bus.getContributeLoadList()) {
                AclfLoad load = (AclfLoad) loadObject;
                if (!load.isActive() || load.getCode()==com.interpss.core.aclf.AclfLoadCode.NON_LOAD
                        || (!wildcard && !record.deviceId().equals(load.getId()))) continue;
                if (loadZoneNumber(bus, load) != record.busNumber()) continue;
                Complex loadPower = load.getLoad(bus.getVoltageMag());
                if (loadPower == null) continue;
                targets.add(new CompositeLoadTarget(bus, Set.of(load.getId()), loadPower));
            }
        }
        return targets;
    }

    @SuppressWarnings("unchecked")
    private List<LoadTarget> ieelTargets(PsseDyrRecord record) {
        List<LoadTarget> targets = new ArrayList<>();
        boolean wildcard = record.deviceId().equals("*") || record.deviceId().equals("#");
        if (record.canonicalModelName().equals("IEELBL")) {
            BaseDStabBus<?, ?> bus = builder.getBaseDStabNetwork()
                    .getDStabBus(BUS_ID_PREFIX + record.busNumber());
            addMatchingLoads(targets, bus, record.deviceId(), wildcard);
            return targets;
        }
        for (Object object : builder.getBaseDStabNetwork().getBusList()) {
            BaseDStabBus<?, ?> bus = (BaseDStabBus<?, ?>) object;
            if (!bus.isActive()) continue;
            addMatchingLoads(targets, bus, record.deviceId(), wildcard,
                    record.busNumber());
        }
        return targets;
    }

    private void addMatchingLoads(List<LoadTarget> targets, BaseDStabBus<?, ?> bus,
            String loadId, boolean wildcard) {
        addMatchingLoads(targets, bus, loadId, wildcard, null);
    }

    private void addMatchingLoads(List<LoadTarget> targets, BaseDStabBus<?, ?> bus,
            String loadId, boolean wildcard, Integer areaNumber) {
        if (bus == null) return;
        for (Object object : bus.getContributeLoadList()) {
            AclfLoad load = (AclfLoad) object;
            // A subsystem characteristic may include active placeholder loads
            // whose aggregate bus is NON_LOAD. They carry no ZIP power and the
            // core deliberately has no dynamic-load list for them. Skip those
            // records rather than partially attaching an area before an NPE.
            if (load.isActive() && load.getCode() != com.interpss.core.aclf.AclfLoadCode.NON_LOAD
                    && (wildcard || load.getId().equals(loadId))
                    && (areaNumber == null || loadAreaNumber(bus, load) == areaNumber)) {
                targets.add(new LoadTarget(bus, load));
            }
        }
    }

    private int loadAreaNumber(BaseDStabBus<?, ?> bus, AclfLoad load) {
        PsseLoadScopeMetadata.Scope scope = PsseLoadScopeMetadata.find(
                builder.getBaseDStabNetwork(), bus.getId(), load.getId());
        return scope != null ? scope.areaNumber()
                : bus.getArea() != null ? Math.toIntExact(bus.getArea().getNumber()) : 0;
    }

    private int loadZoneNumber(BaseDStabBus<?, ?> bus, AclfLoad load) {
        PsseLoadScopeMetadata.Scope scope = PsseLoadScopeMetadata.find(
                builder.getBaseDStabNetwork(), bus.getId(), load.getId());
        return scope != null ? scope.zoneNumber()
                : bus.getZone() != null ? Math.toIntExact(bus.getZone().getNumber()) : 0;
    }

    private boolean procTiocr1(PsseDyrRecord record) {
        var f=record.fields();var network=builder.getBaseDStabNetwork();
        int from=record.busNumber(),to=Integer.parseInt(f.get(2)),slot=Integer.parseInt(f.get(4));
        int mode=Integer.parseInt(f.get(5)),loadBus=Integer.parseInt(f.get(6));
        if(mode<0||mode>1||slot<1||slot>2)return false;
        AclfBranch monitored=relayBranch(network,from,to,f.get(3));
        if(monitored==null)return false;
        BaseDStabBus<?,?> host=network.getDStabBus(BUS_ID_PREFIX+(loadBus==0?from:loadBus));
        if(host==null)return false;
        String loadId=loadBus==0?null:f.get(7);
        if(loadBus!=0&&host.getContributeLoad(loadId)==null)return false;
        AclfBranch[] transfers=new AclfBranch[3];
        for(int i=0;i<3;i++) {
            int b=Integer.parseInt(f.get(8+3*i));
            if(b==0)continue;
            transfers[i]=relayBranch(network,b,Integer.parseInt(f.get(9+3*i)),f.get(10+3*i));
            if(transfers[i]==null)return false;
        }
        double[] constants=new double[14];
        for(int i=0;i<14;i++)constants[i]=Double.parseDouble(f.get(17+i));
        com.interpss.dstab.relay.model.Tiocr1RelayModel.forExactLoad(monitored,
                monitored.getFromBusId().equals(BUS_ID_PREFIX+from),slot,mode==1,host,loadId,
                transfers,new com.interpss.dstab.relay.model.Tiocr1Data(constants));
        return true;
    }

    private boolean procLds3bl(String busId, String loadId, PsseDyrRecord record) {
        BaseDStabBus<?, ?> loadBus = builder.getBaseDStabNetwork().getDStabBus(busId);
        int transferBusNumber = record.intParameter(0);
        BaseDStabBus<?, ?> transferBus = transferBusNumber == 0 ? null
                : builder.getBaseDStabNetwork().getDStabBus(BUS_ID_PREFIX + Math.abs(transferBusNumber));
        if (transferBusNumber != 0 && transferBus == null) return false;
        double transferTime = record.doubleParameter(23);
        if (transferTime < 0.0) return false;
        var data = new StagedLoadSheddingRelayData(loadSheddingStages(record, 3),
                record.intParameter(2) == 1);
        if(skipInactiveLoadRelay(loadBus,loadId,record))return true;
        new Lds3blRelayModel(loadBus, loadId, data, transferBus,
                record.parameter(1), transferTime);
        return true;
    }

    private boolean procLvs3bl(String busId, String loadId, PsseDyrRecord record) {
        BaseDStabNetwork<?, ?> network = builder.getBaseDStabNetwork();
        BaseDStabBus<?, ?> loadBus = network.getDStabBus(busId);
        AclfBranch first = relayBranch(network, record.intParameter(0),
                record.intParameter(1), record.parameter(2));
        AclfBranch second = relayBranch(network, record.intParameter(3),
                record.intParameter(4), record.parameter(5));
        if ((record.intParameter(0) != 0 || record.intParameter(1) != 0) && first == null) return false;
        if ((record.intParameter(3) != 0 || record.intParameter(4) != 0) && second == null) return false;
        double firstTime = record.doubleParameter(27);
        double secondTime = record.doubleParameter(28);
        if (firstTime < 0.0 || secondTime < 0.0) return false;
        var data = new StagedLoadSheddingRelayData(loadSheddingStages(record, 7),
                record.intParameter(6) == 1);
        if(skipInactiveLoadRelay(loadBus,loadId,record))return true;
        new Lvs3blRelayModel(loadBus, loadId, data, first, firstTime, second, secondTime);
        return true;
    }

    private List<LoadSheddingStage> loadSheddingStages(PsseDyrRecord record, int offset) {
        List<LoadSheddingStage> stages = new ArrayList<>(5);
        for (int stage = 0; stage < 5; stage++) {
            int base = offset + 4 * stage;
            stages.add(new LoadSheddingStage(record.doubleParameter(base),
                    record.doubleParameter(base + 1), record.doubleParameter(base + 2),
                    record.doubleParameter(base + 3)));
        }
        return stages;
    }

    private AclfBranch relayBranch(BaseDStabNetwork<?, ?> network, int from, int to, String id) {
        if (from == 0 && to == 0) return null;
        String fromId = BUS_ID_PREFIX + Math.abs(from);
        String toId = BUS_ID_PREFIX + Math.abs(to);
        AclfBranch branch = (AclfBranch) network.getBranch(fromId, toId, id.trim());
        return branch != null ? branch : (AclfBranch) network.getBranch(toId, fromId, id.trim());
    }

    @SuppressWarnings("unchecked")
    private boolean procGeneratorTripRelay(String type, PsseDyrRecord record) {
        BaseDStabNetwork<?, ?> network = builder.getBaseDStabNetwork();
        String monitoredBusId = BUS_ID_PREFIX + Math.abs(Integer.parseInt(record.deviceId()));
        String targetBusId = BUS_ID_PREFIX + Math.abs(record.intParameter(0));
        BaseDStabBus<?, ?> monitoredBus = network.getDStabBus(monitoredBusId);
        BaseDStabBus<?, ?> targetBus = network.getDStabBus(targetBusId);
        if (monitoredBus == null || targetBus == null) return false;
        DStabGen targetGenerator = (DStabGen) targetBus.getContributeGen(record.parameter(1).trim());
        if (targetGenerator == null) return false;
        GeneratorTripRelayData data = new GeneratorTripRelayData(
                record.doubleParameter(2), record.doubleParameter(3),
                record.doubleParameter(4), record.doubleParameter(5));
        if (type.equals("FRQTPAT")) {
            new FrqtpatRelayModel(record.busNumber(), monitoredBus, targetBus, targetGenerator, data);
        } else {
            new VtgtpatRelayModel(record.busNumber(), monitoredBus, targetBus, targetGenerator, data);
        }
        return true;
    }

    // ==================== Utility Methods ====================

    private boolean procSvsmo3t2(PsseDyrRecord record) {
        if (!record.hasNamedTarget() || record.parameterCount() != 64) return false;
        var mss = new ArrayList<com.interpss.dstab.svc.Svsmo3t2Data.MssDevice>();
        for (int i = 0; i < 8; i++) mss.add(new com.interpss.dstab.svc.Svsmo3t2Data.MssDevice(
                record.intParameter(4 + 2 * i), record.parameter(5 + 2 * i)));
        double[] c = new double[44];
        for (int i = 0; i < c.length; i++) c[i] = record.doubleParameter(20 + i);
        var data = new com.interpss.dstab.svc.Svsmo3t2Data(record.intParameter(0),
                record.intParameter(1), record.intParameter(2), record.intParameter(3), mss,
                c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7], c[8], c[9], c[10],
                c[11], c[12], c[13], c[14], c[15], c[16], c[17], c[18], c[19], c[20],
                c[21], c[22], c[23], c[24], c[25], c[26], c[27], c[28], c[29], c[30],
                c[31], c[32], c[33], c[34], c[35], c[36], c[37], c[38], c[39], c[40],
                c[41], c[42], c[43]);
        return builder.addSvsmo3t2(record.deviceId(), data) != null;
    }

    private GeneratorKey targetGeneratorKey(PsseDyrRecord record) {
        var descriptor = DynamicModelCatalog.find(record.canonicalModelName());
        if (descriptor.isPresent()
                && descriptor.get().category()
                        == org.interpss.fadapter.psse.dyr.DynamicModelCategory.GENERATOR_PROTECTION
                && hasExpectedParameterCount(record)) {
            return new GeneratorKey(BUS_ID_PREFIX + Math.abs(record.intParameter(0)),
                    record.parameter(1).trim());
        }
        return new GeneratorKey(BUS_ID_PREFIX + record.busNumber(), record.deviceId());
    }

    @SuppressWarnings("unchecked")
    private double[] getGenRating(String busId, String genId) {
        BaseDStabNetwork<?, ?> net = builder.getBaseDStabNetwork();
        var bus = net.getDStabBus(busId);
        if (bus != null) {
            DStabGen gen = (DStabGen) bus.getContributeGen(genId);
            if (gen != null) {
                double mbase = gen.getMvaBase();
                double ratedKv = bus.getBaseVoltage() / 1000.0;
                return new double[]{ mbase > 0 ? mbase : net.getBaseKva() / 1000.0, ratedKv };
            }
        }
        return new double[]{ net.getBaseKva() / 1000.0, 1.0 };
    }

    private String trimQuote(String s) {
        if (s == null) return "";
        s = s.trim();
        if (s.startsWith("'") && s.endsWith("'") && s.length() > 2) {
            return s.substring(1, s.length() - 1);
        }
        return s;
    }

    private double getDouble(String[] fields, int idx, double defaultVal) {
        if (idx >= fields.length) return defaultVal;
        try {
            return Double.parseDouble(fields[idx].trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid floating-point DYR field " + (idx + 1)
                    + ": '" + fields[idx] + "'", e);
        }
    }

    /** A selector stored as a real CON may be written 1.0000 or 1E0.
     * ICONs still use getInt; fractional values must never be truncated. */
    private int getIntegralConstant(String[] fields, int idx, int defaultVal) {
        if (idx >= fields.length) return defaultVal;
        try {
            return new java.math.BigDecimal(trimQuote(fields[idx])).intValueExact();
        } catch (NumberFormatException | ArithmeticException e) {
            throw new IllegalArgumentException("DYR constant field " + (idx + 1)
                    + " must be an exact integer-valued real: '" + fields[idx] + "'", e);
        }
    }

    private int getInt(String[] fields, int idx, int defaultVal) {
        if (idx >= fields.length) return defaultVal;
        try {
            return Integer.parseInt(trimQuote(fields[idx]));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid integer DYR field " + (idx + 1)
                    + ": '" + fields[idx] + "'", e);
        }
    }

    private DynamicModelImportStatus rejectedStatus(String type) {
        return DynamicModelCatalog.find(type)
                .filter(model -> model.supportStatus() != DynamicModelSupportStatus.UNSUPPORTED)
                .map(model -> DynamicModelImportStatus.REJECTED)
                .orElse(DynamicModelImportStatus.UNSUPPORTED);
    }

    private final java.util.Set<PsseDyrRecord> inactiveLoadRelays=new java.util.HashSet<>();
    private boolean skipInactiveLoadRelay(BaseDStabBus<?,?> bus,String id,PsseDyrRecord record) {
        var load=bus==null?null:bus.getContributeLoad(id);
        if(load==null || load.isActive())return false;
        // Do this only after validating the relay constants. An inactive host
        // makes this protection inapplicable, but never legitimizes bad data.
        inactiveLoadRelays.add(record);return true;
    }

    private DynamicModelImportStatus attachedStatus(PsseDyrRecord record) {
        if(inactiveLoadRelays.contains(record))return DynamicModelImportStatus.SKIPPED_INACTIVE_TARGET;
        if(shadowedLoadDefaults.contains(record))return DynamicModelImportStatus.SKIPPED_LOAD_PRIORITY;
        // Exact source attachment is separate from the FACTS runtime's remaining qualification.
        if(record.canonicalModelName().equals("SVSMO3T2"))return DynamicModelImportStatus.ATTACHED;

        return DynamicModelCatalog.find(record.canonicalModelName())
                .filter(model -> model.supportStatus() == DynamicModelSupportStatus.LOADABLE)
                .map(model -> DynamicModelImportStatus.ATTACHED)
                .orElse(DynamicModelImportStatus.FALLBACK);
    }

    private final java.util.Set<PsseDyrRecord> shadowedLoadDefaults=new java.util.HashSet<>();
    private final java.util.Map<PsseDyrRecord,String> loadScopeDiagnostics=new java.util.HashMap<>();

    private String attachedMessage(PsseDyrRecord record) {
        if(inactiveLoadRelays.contains(record))return "Validated load protection intentionally skipped: physical load target is out of service";
        if(loadScopeDiagnostics.containsKey(record))return loadScopeDiagnostics.get(record);
        if(record.canonicalModelName().equals("REPCA1")) {
            int ref=record.intParameter(5),frequency=record.intParameter(6);
            return "REPCA1 RefFlag="+ref+": "+(ref==0?"reactive-power":"voltage")
                +" control; FreqFlag="+frequency+(frequency==0?" (inactive frequency limits retained and not evaluated)":"");
        }
        if(record.canonicalModelName().equals("PLNTBU1")) {
            int flag=record.intParameter(12);
            if(flag!=0&&flag!=1)log.warn("PLNTBU1 at {}:{}: Fflag={} selects the inactive active-power path; entered selector and unused parameters retained",
                    record.source(),record.startLine(),flag);
            return "PLNTBU1 Fflag="+flag+": active-power control "+(flag==1?"enabled":"disabled (enabled only for Fflag=1); inactive frequency limits retained and not evaluated");
        }
        if((record.canonicalModelName().equals("REAX3BU1")||record.canonicalModelName().equals("REAX4BU1"))
                && (record.doubleParameter(8)==0||record.doubleParameter(9)==0))
            return "Zero-weight auxiliary axis retains initialized host output; incremental participation compatibility; not native zero-gain trajectory equivalence";
        if(record.canonicalModelName().equals("CDC6T"))return "Exact named 32-constant record; terminal runtime preparation follows solved load flow; trajectory acceptance is scoped separately";
        if(record.canonicalModelName().equals("SVSMO3T2"))return "Exact named FACTS 20-ICON/44-CON record attached; runtime qualification remains partial";
        if(record.canonicalModelName().equals("CSVGN5")||record.canonicalModelName().equals("SVSMO1T2"))return "Exact native reactive-device record and resolved runtime owner";

        if(record.canonicalModelName().equals("REGFMC1U"))return "PSS/E 36.7 exact USRMDL 101 1 3 34 11 27; hybrid GFM/GFL; machine-base RAW ZSOURCE";
        if(record.canonicalModelName().equals("REGFMB1U"))return "PSS/E 36.7 exact USRMDL 101 1 6 25 14 17; machine-base RAW ZSOURCE";
        if (record.canonicalModelName().equals("REGFMA1"))
            return record.parameterCount() == 20
                    ? "PSS/E 36.7 native 2-ICON/18-CON REGFMA1; coupling uses machine-base RAW ZSOURCE"
                    : "Texas2k legacy 19-value REGFMA1; QVflag=0 and compatibility Re=0, Xe=0.15; not native PSS/E 36.7";
        return DynamicModelCatalog.find(record.canonicalModelName())
                .map(model -> model.supportStatus() == DynamicModelSupportStatus.PARTIAL
                        ? "compatibility implementation is partial and is not accepted by strict import"
                        : "cataloged implementation is not accepted by strict import")
                .orElse("uncataloged compatibility implementation is not accepted by strict import");
    }

    private String rejectionMessage(String type, PsseDyrRecord record) {
        if (type.equals("PSS1A")) {
            return "PSS1A is a separate typed model, not a native DYR model name. "
                    + "The approved-list native mapping is IEEEST, whose field order and width differ. "
                    + "Do not rename this record; use native IEEEST data or the explicit addPss1a builder API";
        }
        if (type.equals("PSSSB")) {
            return "PSSSB is a PowerWorld/PSLF typed model, not a native DYR model name. "
                    + "The approved-list native mapping is PSS2A, whose field order and width differ. "
                    + "Do not rename this record; use native PSS2A data or the explicit addPsssb builder API";
        }
        if (type.equals("REGFMA1") && !hasExpectedParameterCount(record)
                && regfma1RecordFormat != Regfma1RecordFormat.AUTO_COMPATIBLE)
            return "REGFMA1 expected "
                    + (regfma1RecordFormat == Regfma1RecordFormat.NATIVE_PSSE_36_7 ? 20 : 19)
                    + " parameters for " + regfma1RecordFormat + " but found " + record.parameterCount();
        if (type.equals("EXDC2A")) {
            return "EXDC2A is a PSLF/PowerWorld model name, not native PSS/E DYR; "
                    + "the WECC row maps to EXDC2, whose Switch parameter is not Tf2. "
                    + "Use native EXDC2 data or the explicit EXDC2A builder API";
        }
        return DynamicModelCatalog.find(type)
                .map(model -> !hasExpectedParameterCount(record)
                        ? "expected " + model.recordSchema().expectedCountsDescription()
                                + " parameters but found "
                                + record.parameterCount()
                        : model.supportStatus() == DynamicModelSupportStatus.LOADABLE
                                ? "model could not be attached to its target device"
                                : "model support status is " + model.supportStatus())
                .orElse("dynamic model is not implemented by the direct parser");
    }
}
