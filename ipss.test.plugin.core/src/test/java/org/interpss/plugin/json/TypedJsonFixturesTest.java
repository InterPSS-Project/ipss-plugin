package org.interpss.plugin.json;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.interpss.plugin.aclf.config.AclfRunConfigRec;
import org.interpss.plugin.contingency.util.BranchRatingFileUtil;
import org.interpss.plugin.contingency.util.ContingencyFileUtil;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonParser;

class TypedJsonFixturesTest {
    static Stream<Path> fixtures() throws Exception {
        List<Path> files = new ArrayList<>();
        for (String directory : List.of(
                "../ipss.plugin.core/testData/powerworld/texas7k",
                "../ipss.plugin.core/testData/psse/v33",
                "../ipss.plugin.core/testData/psse/v36",
                "../ipss.sample/testData/psse/openEI",
                "../ipss.sample/testData/psse/texas2k",
                "../ipss.plugin.py/config",
                "testData/psse/contingency/branch-ratings",
                "testData/psse/v33",
                "testData/psse/v36/Texas2k")) {
            try (var paths = Files.list(Path.of(directory))) {
                files.addAll(paths.filter(Files::isRegularFile).filter(path -> type(path) != null).toList());
            }
        }
        assertEquals(18, files.size(), "All migrated fixture copies must remain covered");
        return files.stream().sorted();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fixtures")
    void fixtureHeadersMatchTypedFilenamesAndExistingReadersAcceptTheirPayloads(Path file) throws Exception {
        var type = type(file);
        var root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        assertEquals(type.format(), root.get("format").getAsString());
        type.validateMetadata(root);
        switch (type) {
            case CONTINGENCY -> assertFalse(ContingencyFileUtil.importContingenciesFromJson(file.toFile()).isEmpty());
            case MONITOR -> assertFalse(ContingencyFileUtil.importMonitoredBranchRecordsFromJson(file.toFile()).isEmpty());
            case RATING -> assertFalse(BranchRatingFileUtil.importBranchRatings(file, true).isEmpty());
            case ACLF -> assertEquals(AclfRunConfigRec.CURRENT_SCHEMA_VERSION,
                    AclfRunConfigRec.fromJson(root.toString()).schemaVersion);
        }
    }

    private static StudyJsonFileType type(Path path) {
        return Arrays.stream(StudyJsonFileType.values())
                .filter(type -> path.getFileName().toString().endsWith(type.suffix())).findFirst().orElse(null);
    }
}
