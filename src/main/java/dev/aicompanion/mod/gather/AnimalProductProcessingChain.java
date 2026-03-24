package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;

final class AnimalProductProcessingChain {
    static final int PROCESSING_STEPS_MAX = 3;

    List<String> planProcessingChain(String rawProduct) {
        return switch (normalize(rawProduct)) {
            case "leather" -> List.of("cure", "cut", "craft_armor");
            case "wool" -> List.of("clean", "dye", "craft_carpet");
            case "milk" -> List.of("bucket", "cook", "store");
            case "honey" -> List.of("bottle", "refine", "store");
            default -> List.of("collect", "sort", "store");
        };
    }

    String emitCode(String rawProduct, List<String> steps) {
        List<String> safeSteps = steps == null || steps.isEmpty() ? List.of("collect") : steps.subList(0, Math.min(PROCESSING_STEPS_MAX, steps.size()));
        return "animal:processing:type=" + normalize(rawProduct)
            + ":steps=" + safeSteps.size()
            + ":final=" + safeSteps.getLast();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "product" : value.toLowerCase(Locale.ROOT);
    }
}
