package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.skill.SkillExecutionResult;
import dev.aicompanion.mod.task.skill.SkillLibrary;
import dev.aicompanion.mod.task.skill.SkillRecord;
import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class GatherSkillSetSupport {
    public void registerAll(SkillLibrary library, List<SkillRecord> skills) {
        if (library == null || skills == null || skills.isEmpty()) {
            return;
        }
        for (SkillRecord skill : skills) {
            if (skill != null && !library.registry().contains(skill.name())) {
                library.store(skill);
            }
        }
    }

    public SkillRecord skill(
        String name,
        String description,
        SkillRegistry.SkillCategory category,
        Set<String> tags,
        List<String> dependencies,
        String... lines
    ) {
        long now = System.currentTimeMillis();
        return new SkillRecord(
            normalize(name),
            normalize(description),
            dsl(lines),
            Map.of(),
            0.5D,
            1,
            now,
            now,
            category,
            normalizeTags(tags),
            normalizeDependencies(dependencies)
        );
    }

    public void applyStateChanges(CompanionEntity companion, SkillExecutionResult result) {
        if (companion == null || result == null || result.stateChanges().isEmpty()) {
            return;
        }
        CompanionBehaviorSettings settings = companion.getBehaviorSettings();
        Map<String, Object> changes = result.stateChanges();
        applyDirective(settings, stringValue(changes.get("directive")));
        applyRequestedWork(settings, "requested_farming_action", "requested_farming_target", stringValue(changes.get("requested_farming_action")), stringValue(changes.get("requested_farming_target")));
        applyRequestedWork(settings, "requested_animal_action", "requested_animal_target", stringValue(changes.get("requested_animal_action")), stringValue(changes.get("requested_animal_target")));
        applyRequestedWork(settings, "requested_trade_action", "requested_trade_target", stringValue(changes.get("requested_trade_action")), stringValue(changes.get("requested_trade_target")));
        applyRequestedWork(settings, "requested_utility_action", "requested_utility_target", stringValue(changes.get("requested_utility_action")), stringValue(changes.get("requested_utility_target")));
        if (changes.containsKey("requested_farming_replant")) {
            settings.setRequestedFarmingReplant(Boolean.parseBoolean(stringValue(changes.get("requested_farming_replant"))));
        }
        String summary = firstNonBlank(stringValue(changes.get("status")), result.output(), result.error());
        if (!summary.isBlank()) {
            settings.setLastWorkCycleSummary(summary);
        }
    }

    public String skillQuery(String domain, String target, String workflow) {
        String safeDomain = normalize(domain);
        String safeTarget = normalize(target);
        String safeWorkflow = normalize(workflow);
        StringBuilder builder = new StringBuilder();
        if (!safeDomain.isBlank()) {
            builder.append(safeDomain);
        }
        if (!safeTarget.isBlank()) {
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(safeTarget);
        }
        if (!safeWorkflow.isBlank()) {
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(safeWorkflow);
        }
        return builder.toString().trim();
    }

    public List<String> parseCsv(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        List<String> parts = new ArrayList<>();
        for (String token : csv.split(",")) {
            String normalized = normalize(token);
            if (!normalized.isBlank()) {
                parts.add(normalized);
            }
        }
        return List.copyOf(parts);
    }

    public String dsl(String... lines) {
        List<String> filtered = new ArrayList<>();
        if (lines != null) {
            for (String line : lines) {
                String normalized = line == null ? "" : line.trim();
                if (!normalized.isBlank()) {
                    filtered.add(normalized);
                }
            }
        }
        if (filtered.stream().noneMatch(line -> line.startsWith("return:"))) {
            filtered.add("return:skill.execute:gather:done");
        }
        return String.join("\n", filtered);
    }

    private void applyDirective(CompanionBehaviorSettings settings, String directiveName) {
        if (settings == null || directiveName.isBlank()) {
            return;
        }
        for (CompanionDirective directive : CompanionDirective.values()) {
            if (directive.name().equalsIgnoreCase(directiveName)) {
                settings.setCurrentDirective(directive);
                return;
            }
        }
    }

    private void applyRequestedWork(
        CompanionBehaviorSettings settings,
        String actionKey,
        String targetKey,
        String action,
        String target
    ) {
        if (settings == null) {
            return;
        }
        String safeAction = normalize(action);
        String safeTarget = normalize(target);
        if (actionKey.contains("farming")) {
            if (!safeAction.isBlank()) {
                settings.setRequestedFarmingAction(safeAction);
            }
            if (!safeTarget.isBlank()) {
                settings.setRequestedFarmingTarget(safeTarget);
            }
            return;
        }
        if (actionKey.contains("animal")) {
            if (!safeAction.isBlank()) {
                settings.setRequestedAnimalAction(safeAction);
            }
            if (!safeTarget.isBlank()) {
                settings.setRequestedAnimalTarget(safeTarget);
            }
            return;
        }
        if (actionKey.contains("trade")) {
            if (!safeAction.isBlank()) {
                settings.setRequestedTradeAction(safeAction);
            }
            if (!safeTarget.isBlank()) {
                settings.setRequestedTradeTarget(safeTarget);
            }
            return;
        }
        if (!safeAction.isBlank()) {
            settings.setRequestedUtilityAction(safeAction);
        }
        if (!safeTarget.isBlank()) {
            settings.setRequestedUtilityTarget(safeTarget);
        }
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static Set<String> normalizeTags(Set<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return Set.of();
        }
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        for (String tag : tags) {
            String safe = normalize(tag);
            if (!safe.isBlank()) {
                normalized.add(safe);
            }
        }
        return Set.copyOf(normalized);
    }

    private static List<String> normalizeDependencies(List<String> dependencies) {
        if (dependencies == null || dependencies.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        for (String dependency : dependencies) {
            String safe = normalize(dependency);
            if (!safe.isBlank()) {
                normalized.add(safe);
            }
        }
        return List.copyOf(normalized);
    }

    private static String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }
}
