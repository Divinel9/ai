package dev.aicompanion.mod.memory;

import java.util.Locale;

public final class MemoryTypeClassifier {
    public enum MemoryCategory {
        EPISODIC,
        SEMANTIC
    }

    public static final String EPISODIC_TYPES = "COMBAT,DISCOVERY";
    public static final String SEMANTIC_TYPES = "LOCATION,RECIPE";
    public static final float SEMANTIC_STRENGTH_PER_REPEAT = 0.1F;

    public MemoryCategory classify(MemoryEvent event) {
        if (event == null) {
            return MemoryCategory.EPISODIC;
        }
        String summary = event.summary() == null ? "" : event.summary().toLowerCase(Locale.ROOT);
        if (event.type() == MemoryEventType.POINT_OF_INTEREST
            || summary.contains("recipe")
            || summary.contains("location")
            || summary.contains("poi")
            || summary.contains("predict")
            || summary.contains("trend")) {
            return MemoryCategory.SEMANTIC;
        }
        return switch (event.type()) {
            case HAZARD, COMBAT, ACTION_OUTCOME -> MemoryCategory.EPISODIC;
            default -> summary.contains("discovered") || summary.contains("milestone")
                ? MemoryCategory.EPISODIC
                : MemoryCategory.SEMANTIC;
        };
    }

    public float strengthenSemantic(MemoryEvent event, int repeatCount) {
        if (event == null || classify(event) != MemoryCategory.SEMANTIC) {
            return 0.0F;
        }
        return Math.max(0.0F, repeatCount) * SEMANTIC_STRENGTH_PER_REPEAT;
    }
}
