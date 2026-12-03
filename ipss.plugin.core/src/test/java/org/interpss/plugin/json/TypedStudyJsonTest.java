package org.interpss.plugin.json;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.interpss.plugin.aclf.config.AclfRunConfigRec;
import org.interpss.plugin.contingency.definition.BranchContingencyRecord;
import org.interpss.plugin.contingency.util.BranchRatingFileUtil;
import org.interpss.plugin.contingency.util.ContingencyDefinitionAdapter;
import org.interpss.plugin.contingency.util.ContingencyFileUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.interpss.monitor.definition.MonitoredBranchRecord;

class TypedStudyJsonTest {
    @TempDir Path directory;

    @Test
    void flatAndGroupedContingencyExportsDeclareTypeAndRoundTrip() throws Exception {
        var records = List.of(new BranchContingencyRecord("outage", "BRANCH", "OPEN", "Bus1", "Bus2", "1"));
        Path flat = directory.resolve("flat.contingency.json");
        Path grouped = directory.resolve("grouped.contingency.json");
        ContingencyFileUtil.exportContingenciesToJson(flat.toFile(), records);
        ContingencyFileUtil.exportContingencyDefinitionsToJson(grouped.toFile(),
                ContingencyDefinitionAdapter.fromBranchRecords(records));
        for (Path file : List.of(flat, grouped)) {
            assertHeader(file, StudyJsonFileType.CONTINGENCY);
            var imported = ContingencyFileUtil.importContingenciesFromJson(file.toFile());
            assertEquals(1, imported.size());
            assertEquals("Bus1", imported.get(0).fromBus);
            assertEquals(1, ContingencyFileUtil.importContingencyDefinitionsFromJson(file.toFile()).size());
        }
    }

    @Test
    void branchAndInterfaceMonitorExportsDeclareTypeAndRoundTrip() throws Exception {
        Path branches = directory.resolve("branches.monitor.json");
        ContingencyFileUtil.exportMonitoredBranchRecordsToJson(branches.toFile(),
                List.of(new MonitoredBranchRecord("Bus1", "Bus2", "1")));
        assertHeader(branches, StudyJsonFileType.MONITOR);
        assertEquals(1, ContingencyFileUtil.importMonitoredBranchRecordsFromJson(branches.toFile()).size());
        assertNotNull(ContingencyFileUtil.importDclfMonitoringConfigFromJson(branches.toFile()));
        Path interfaces = directory.resolve("interfaces.monitor.json");
        ContingencyFileUtil.exportMonitoredInterfaceRecordsToJson(interfaces.toFile(), List.of());
        assertHeader(interfaces, StudyJsonFileType.MONITOR);
        assertTrue(ContingencyFileUtil.importMonitoredInterfaceRecordsFromJson(interfaces.toFile()).isEmpty());
    }

    @Test
    void savedAclfConfigHasIdentityWithoutTreatingItAsASolverSetting() throws Exception {
        var config = new AclfRunConfigRec();
        config.maxIterations = 123;
        Path file = directory.resolve("peak.aclf.json");
        config.saveAclfRunConfig(file.toString());
        assertHeader(file, StudyJsonFileType.ACLF);
        assertEquals(123, AclfRunConfigRec.loadAclfRunConfig(file.toString()).maxIterations);
        assertFalse(AclfRunConfigRec.fromJson(Files.readString(file)).explicitlyConfigures("format"));
        assertEquals(123, AclfRunConfigRec.overlayJson(new AclfRunConfigRec(), Files.readString(file)).maxIterations);
    }

    @Test
    void readersAcceptLegacyPayloadsAndRejectDeclaredWrongTypesAndVersions() throws Exception {
        Path file = directory.resolve("renamed.json");
        for (var type : StudyJsonFileType.values()) {
            JsonObject legacy = emptyPayload();
            Files.writeString(file, legacy.toString());
            read(type, file);
            JsonObject typed = type.withMetadata(legacy);
            Files.writeString(file, typed.toString());
            read(type, file);
            Class<? extends Exception> errorType = type == StudyJsonFileType.ACLF
                    ? IllegalArgumentException.class : IOException.class;
            typed.addProperty("format", "ipss.wrong-type");
            Files.writeString(file, typed.toString());
            assertTrue(assertThrows(errorType, () -> read(type, file)).getMessage().contains("Expected JSON format"));
            typed.addProperty("format", type.format());
            for (String version : List.of("2", "1.5", "null", "\"1\"", "true", "{}", "[]")) {
                typed.add("schemaVersion", JsonParser.parseString(version));
                Files.writeString(file, typed.toString());
                assertTrue(assertThrows(errorType, () -> read(type, file)).getMessage().contains("schemaVersion"));
            }
            typed.remove("schemaVersion");
            Files.writeString(file, typed.toString());
            assertTrue(assertThrows(errorType, () -> read(type, file)).getMessage().contains("schemaVersion"));
        }
    }

    @Test
    void typedRatingMapsIgnoreHeaderFieldsAndKeepRatings() throws Exception {
        Path file = directory.resolve("lines.rating.json");
        JsonObject ratings = new JsonObject();
        ratings.addProperty("Bus1->Bus2(1)", 125.5);
        Files.writeString(file, StudyJsonFileType.RATING.withMetadata(ratings).toString());
        assertEquals(java.util.Map.of("Bus1->Bus2(1)", 125.5), BranchRatingFileUtil.importBranchRatings(file));
    }

    private static JsonObject emptyPayload() {
        JsonObject root = new JsonObject();
        for (String key : List.of("contingencies", "monitored_branches", "monitored_interfaces", "branch_ratings")) {
            root.add(key, new JsonArray());
        }
        JsonObject rating = new JsonObject();
        rating.addProperty("branch_id", "Bus1->Bus2(1)");
        rating.addProperty("rating_mva", 125.5);
        root.getAsJsonArray("branch_ratings").add(rating);
        return root;
    }

    private static void read(StudyJsonFileType type, Path file) throws Exception {
        switch (type) {
            case CONTINGENCY -> ContingencyFileUtil.importContingenciesFromJson(file.toFile());
            case MONITOR -> ContingencyFileUtil.importMonitoredBranchRecordsFromJson(file.toFile());
            case RATING -> BranchRatingFileUtil.importBranchRatings(file);
            case ACLF -> AclfRunConfigRec.fromJson(Files.readString(file));
        }
    }

    private static void assertHeader(Path file, StudyJsonFileType type) throws Exception {
        JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        assertEquals(type.format(), root.get("format").getAsString());
        assertEquals(StudyJsonFileType.SCHEMA_VERSION, root.get("schemaVersion").getAsInt());
    }
}
