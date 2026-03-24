package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.observation.scanner.StructureClassifier;
import java.util.List;
import java.util.Locale;

public record StructureDetectionReport(
    String structureType,
    int markerCount,
    int confidence,
    String landmarkBlock
) {
    public StructureDetectionReport {
        structureType = normalizeToken(structureType);
        markerCount = Math.max(0, markerCount);
        confidence = Math.max(0, Math.min(100, confidence));
        landmarkBlock = normalizeToken(landmarkBlock);
    }

    public static StructureDetectionReport analyze(List<String> blockIds) {
        StructureClassifier classifier = new StructureClassifier();
        List<String> normalized = blockIds == null ? List.of() : blockIds.stream().map(StructureDetectionReport::normalizeToken).toList();
        StructureClassifier.StructureType type = classifier.classify(normalized);
        int markers = 0;
        String landmark = "none";
        for (String blockId : normalized) {
            if (isMarker(blockId)) {
                markers++;
                if ("none".equals(landmark)) {
                    landmark = blockId;
                }
            }
        }
        int confidence = Math.min(100, markers * 15 + (type == StructureClassifier.StructureType.UNKNOWN ? 0 : 35));
        return new StructureDetectionReport(type.name().toLowerCase(Locale.ROOT), markers, confidence, landmark);
    }

    public String summary() {
        return "type=" + this.structureType
            + ",confidence=" + this.confidence
            + ",marker=" + this.landmarkBlock;
    }

    public String statusCode() {
        return "observation:structure_detection:type=" + this.structureType
            + ":markers=" + this.markerCount
            + ":confidence=" + this.confidence
            + ":landmark=" + this.landmarkBlock;
    }

    private static boolean isMarker(String blockId) {
        return blockId.contains("chest")
            || blockId.contains("spawner")
            || blockId.contains("bell")
            || blockId.contains("bookshelf")
            || blockId.contains("end_portal_frame")
            || blockId.contains("rail")
            || blockId.contains("mossy")
            || blockId.contains("farmland")
            || blockId.contains("sandstone");
    }

    private static String normalizeToken(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.contains(":")) {
            normalized = normalized.substring(normalized.indexOf(':') + 1);
        }
        return normalized.replace(' ', '_');
    }
}
