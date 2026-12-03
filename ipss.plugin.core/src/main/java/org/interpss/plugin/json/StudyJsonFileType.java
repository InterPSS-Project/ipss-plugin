package org.interpss.plugin.json;

import java.io.IOException;
import java.math.BigDecimal;

import com.google.gson.JsonObject;

/** Optional file identity for JSON study inputs; legacy payloads remain supported. */
public enum StudyJsonFileType {
    CONTINGENCY("contingency"), MONITOR("monitor"), RATING("rating"), ACLF("aclf");

    public static final int SCHEMA_VERSION = 1;
    private final String type;

    StudyJsonFileType(String type) { this.type = type; }

    public String format() { return "ipss." + type; }
    public String suffix() { return "." + type + ".json"; }

    public JsonObject withMetadata(JsonObject payload) {
        JsonObject root = new JsonObject();
        root.addProperty("format", format());
        root.addProperty("schemaVersion", SCHEMA_VERSION);
        payload.entrySet().forEach(entry -> root.add(entry.getKey(), entry.getValue()));
        return root;
    }

    public void validateMetadata(JsonObject root) throws IOException {
        if (!root.has("format")) return;
        var format = root.get("format");
        if (!format.isJsonPrimitive() || !format.getAsJsonPrimitive().isString()
                || !format().equals(format.getAsString())) {
            throw new IOException("Expected JSON format '" + format() + "'.");
        }
        var version = root.get("schemaVersion");
        try {
            if (version != null && version.isJsonPrimitive() && version.getAsJsonPrimitive().isNumber()
                    && version.getAsBigDecimal().compareTo(BigDecimal.valueOf(SCHEMA_VERSION)) == 0) return;
        } catch (NumberFormatException ignored) {
            // Report malformed and unsupported versions consistently.
        }
        throw new IOException("Unsupported schemaVersion for '" + format() + "'; expected " + SCHEMA_VERSION + ".");
    }
}
