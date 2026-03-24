package dev.aicompanion.mod.memory.tagging;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class MemoryTagger {
    public static final Set<String> STANDARD_TAGS = Set.of("combat", "build", "gather", "explore", "danger", "social");

    private MemoryTagger() {
    }

    public static List<String> inferTags(MemoryEvent event) {
        if (event == null) {
            return List.of();
        }
        String summary = event.summary() == null ? "" : event.summary().toLowerCase(Locale.ROOT);
        Set<String> tags = new LinkedHashSet<>();
        if (event.type() == MemoryEventType.HAZARD || summary.contains("hazard") || summary.contains("danger")) {
            tags.add("danger");
        }
        if (summary.contains("gather") || summary.contains("pickup") || summary.contains("harvest")) {
            tags.add("gather");
        }
        if (summary.contains("build") || summary.contains("structure") || summary.contains("shelter")) {
            tags.add("build");
        }
        if (summary.contains("combat") || summary.contains("hostile") || summary.contains("attack")) {
            tags.add("combat");
        }
        if (summary.contains("explore") || summary.contains("scout")) {
            tags.add("explore");
        }
        if (summary.contains("player") || summary.contains("owner") || summary.contains("relationship")) {
            tags.add("social");
        }
        return tags.stream().filter(STANDARD_TAGS::contains).toList();
    }
}
