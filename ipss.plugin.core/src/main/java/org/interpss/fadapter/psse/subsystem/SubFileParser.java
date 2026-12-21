package org.interpss.fadapter.psse.subsystem;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Parser for PSS/E Subsystem Definition (.sub) files.
 *
 * Supported constructs:
 *   SYSTEM / SUBSYSTEM 'label'
 *   JOIN ['label'] ... END
 *   AREA n / AREAS n m  (ranges expanded into individual area numbers)
 *   ZONE n / ZONES n m
 *   OWNER n / OWNERS n m
 *   BUS n  / BUSES n m
 *   KV r   / KVRANGE r1 r2
 *   SKIP BUS n
 *   END  (ends JOIN or SYSTEM block)
 *
 * Comments begin with '/' and are ignored.
 */
public class SubFileParser {

    public SubsystemContainer parse(Path filePath) throws IOException {
        return parse(filePath, false);
    }

    public SubsystemContainer parse(Path filePath, boolean strict) throws IOException {
        List<Subsystem> subsystems = new ArrayList<>();

        Subsystem currentSub  = null;
        JoinGroup currentJoin = null;
        boolean inJoin        = false;
        boolean inSubsystem   = false;

        try (BufferedReader reader = new BufferedReader(new FileReader(filePath.toFile()))) {
            int lineNumber = 0;
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                // Strip inline comments (anything after '/')
                int commentIdx = line.indexOf('/');
                if (commentIdx >= 0) line = line.substring(0, commentIdx);
                line = line.trim();
                if (line.isEmpty()) continue;

                String[] tokens = line.split("\\s+");
                String keyword  = tokens[0].toUpperCase();

                // ---- SYSTEM / SUBSYSTEM opener ----
                if (keyword.equals("SYSTEM") || keyword.equals("SUBSYSTEM")) {
                    var label = extractLabel(line);
                    if (strict && (inSubsystem || label == null || label.isBlank()
                            || subsystems.stream().anyMatch(sub -> label.equals(sub.getLabel())))) {
                        throw new IllegalArgumentException("Invalid subsystem at SUB line " + lineNumber);
                    }
                    currentSub  = new Subsystem(label, keyword);
                    inSubsystem = true;
                    inJoin      = false;
                    continue;
                }

                // ---- END : closes JOIN or SUBSYSTEM ----
                if (keyword.equals("END")) {
                    if (inJoin) {
                        currentSub.addJoinGroup(currentJoin);
                        currentJoin = null;
                        inJoin      = false;
                    } else if (inSubsystem) {
                        subsystems.add(currentSub);
                        currentSub  = null;
                        inSubsystem = false;
                    }
                    continue;
                }

                // ---- JOIN opener ----
                if (keyword.equals("JOIN")) {
                    if (strict && (inJoin || !inSubsystem)) {
                        throw new IllegalArgumentException("Unexpected JOIN at SUB line " + lineNumber);
                    }
                    String joinLabel = tokens.length > 1
                            ? extractLabel(line.substring("JOIN".length()).trim()) : null;
                    currentJoin = new JoinGroup(joinLabel);
                    inJoin      = true;
                    continue;
                }

                // ---- SKIP BUS n ----
                if (keyword.equals("SKIP") && tokens.length >= 3
                        && tokens[1].equalsIgnoreCase("BUS")) {
                    if (strict && (currentSub == null || tokens.length != 3)) {
                        throw new IllegalArgumentException("Invalid SKIP at SUB line " + lineNumber);
                    }
                    if (currentSub != null)
                        currentSub.addSkipBus(Integer.parseInt(tokens[2]));
                    continue;
                }

                // ---- Selection criteria ----
                SelectionGroup target = null;
                if (inJoin && currentJoin != null)          target = currentJoin.getSelection();
                else if (inSubsystem && currentSub != null) target = currentSub.getDirectSelection();

                if (strict) {
                    int fields = switch (keyword) {
                        case "AREA", "ZONE", "OWNER", "BUS", "KV" -> 2;
                        case "AREAS", "ZONES", "OWNERS", "BUSES", "KVRANGE" -> 3;
                        default -> -1;
                    };
                    if (target == null || fields != tokens.length) {
                        throw new IllegalArgumentException("Invalid selection at SUB line " + lineNumber);
                    }
                }
                if (target != null) applyKeyword(keyword, tokens, target, strict);
            }
        }
        if (strict && inSubsystem) throw new IllegalArgumentException("Missing END in " + filePath);
        return new SubsystemContainer(filePath.toAbsolutePath().toString(), subsystems);
    }

    private void applyKeyword(String kw, String[] tokens, SelectionGroup g, boolean strict) {
        try {
            switch (kw) {
                case "AREA"    -> g.addArea(parseInt(tokens, 1));
                case "AREAS"   -> g.addAreaRange(parseInt(tokens, 1), parseInt(tokens, 2));
                case "ZONE"    -> g.addZone(parseInt(tokens, 1));
                case "ZONES"   -> g.addZoneRange(parseInt(tokens, 1), parseInt(tokens, 2));
                case "OWNER"   -> g.addOwner(parseInt(tokens, 1));
                case "OWNERS"  -> g.addOwnerRange(parseInt(tokens, 1), parseInt(tokens, 2));
                case "BUS"     -> g.addBus(parseInt(tokens, 1));
                case "BUSES"   -> g.addBusRange(parseInt(tokens, 1), parseInt(tokens, 2));
                case "KV"      -> g.addKv(parseDouble(tokens, 1));
                case "KVRANGE" -> g.setKvRange(parseDouble(tokens, 1), parseDouble(tokens, 2));
                default        -> { /* ignore unknown keywords */ }
            }
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException ex) {
            if (strict) throw new IllegalArgumentException("Invalid SUB " + kw + " value", ex);
        }
    }

    /**
     * Extracts the quoted or unquoted label after the leading keyword.
     *   SYSTEM 'SWPA'   -> "SWPA"
     *   JOIN 'GROUP 1'  -> "GROUP 1"
     */
    private String extractLabel(String line) {
        String[] parts = line.split("\\s+", 2);
        String labelPart = parts.length == 2 ? parts[1].trim() : "";
        if (labelPart.startsWith("'") || labelPart.startsWith("\"")) {
            int end = labelPart.lastIndexOf(labelPart.charAt(0));
            return end > 0 ? labelPart.substring(1, end) : labelPart.substring(1);
        }
        return labelPart.isEmpty() ? null : labelPart;
    }

    private int    parseInt(String[] t, int i)    { return Integer.parseInt(t[i]); }
    private double parseDouble(String[] t, int i) { return Double.parseDouble(t[i]); }
}
