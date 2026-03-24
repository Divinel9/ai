package dev.aicompanion.mod.observation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public record EntityClassificationReport(
    int totalEntities,
    Map<String, Integer> categoryCounts,
    Map<String, Integer> entityCounts,
    String dominantCategory,
    String dominantEntity
) {
    public EntityClassificationReport {
        totalEntities = Math.max(0, totalEntities);
        categoryCounts = categoryCounts == null ? Map.of() : Map.copyOf(categoryCounts);
        entityCounts = entityCounts == null ? Map.of() : Map.copyOf(entityCounts);
        dominantCategory = normalizeToken(dominantCategory);
        dominantEntity = normalizeToken(dominantEntity);
    }

    public static EntityClassificationReport analyze(List<String> entityIds) {
        Map<String, Integer> byCategory = new LinkedHashMap<>();
        Map<String, Integer> byEntity = new LinkedHashMap<>();
        int total = 0;
        if (entityIds != null) {
            for (String entityId : entityIds) {
                String normalized = normalizeEntityId(entityId);
                if (normalized.isBlank()) {
                    continue;
                }
                total++;
                byEntity.merge(normalized, 1, Integer::sum);
                byCategory.merge(ObservationReportHandler.categorizeEntityType(normalized), 1, Integer::sum);
            }
        }
        return new EntityClassificationReport(
            total,
            byCategory,
            byEntity,
            dominantKey(byCategory),
            dominantKey(byEntity)
        );
    }

    public int categoryCount(String category) {
        return this.categoryCounts.getOrDefault(normalizeToken(category), 0);
    }

    public String summary() {
        return "total=" + this.totalEntities
            + ",dominant_group=" + this.dominantCategory
            + ",dominant_entity=" + this.dominantEntity
            + ",hostile=" + categoryCount("hostile")
            + ",passive=" + categoryCount("passive")
            + ",neutral=" + categoryCount("neutral")
            + ",boss=" + categoryCount("boss");
    }

    public String statusCode() {
        return "observation:entity_classification:total=" + this.totalEntities
            + ":hostile=" + categoryCount("hostile")
            + ":passive=" + categoryCount("passive")
            + ":neutral=" + categoryCount("neutral")
            + ":boss=" + categoryCount("boss")
            + ":tameable=" + categoryCount("tameable")
            + ":dominant_category=" + this.dominantCategory
            + ":dominant_entity=" + this.dominantEntity;
    }

    private static String dominantKey(Map<String, Integer> counts) {
        return counts.entrySet().stream()
            .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey)
            .orElse("none");
    }

    private static String normalizeEntityId(String entityId) {
        if (entityId == null || entityId.isBlank()) {
            return "";
        }
        String normalized = entityId.trim().toLowerCase(Locale.ROOT);
        if (normalized.startsWith("entity.minecraft.")) {
            normalized = normalized.substring("entity.minecraft.".length());
        }
        if (normalized.contains(":")) {
            normalized = normalized.substring(normalized.indexOf(':') + 1);
        }
        return normalizeToken(normalized);
    }

    private static String normalizeToken(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        return value.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
    }
}
