package dev.aicompanion.mod.dialogue.codegen;

import dev.aicompanion.mod.dialogue.skill.SkillContext;
import dev.aicompanion.mod.dialogue.skill.SkillLibrary;
import dev.aicompanion.mod.dialogue.skill.SkillResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CodeExecutor {
    private static final Pattern STATUS_PATTERN = Pattern.compile("status\\(\"([^\"]+)\"\\)");
    private static final Pattern REQUIRE_ITEM_PATTERN = Pattern.compile("requireItem\\(\"([^\"]+)\",\\s*(\\d+)\\)");
    private static final Pattern REQUIRE_ENTITY_PATTERN = Pattern.compile("requireVisibleEntity\\(\"([^\"]+)\",\\s*(\\d+)\\)");
    private static final Pattern SET_OUTPUT_PATTERN = Pattern.compile("setOutput\\(\"([^\"]+)\",\\s*\"([^\"]+)\"\\)");
    private static final Pattern CALL_SKILL_PATTERN = Pattern.compile("callSkill\\(\"([^\"]+)\"\\)");
    private static final Pattern RETURN_SUCCESS_PATTERN = Pattern.compile("return\\s+SkillResult\\.success\\(\"([^\"]+)\"\\)");
    private static final Pattern RETURN_FAILURE_PATTERN = Pattern.compile("return\\s+SkillResult\\.failure\\(\"([^\"]+)\"\\)");

    private final CodeValidator validator = new CodeValidator();
    private final Deque<CompletedExecution> completedExecutions = new ArrayDeque<>();

    public CompletableFuture<SkillResult> executeAsync(GeneratedCode generatedCode, CompanionEntity companion, SkillLibrary library, SkillContext context) {
        return CompletableFuture.supplyAsync(() -> execute(generatedCode, companion, library, context))
            .whenComplete((result, throwable) -> {
                SkillResult safeResult = throwable == null
                    ? result
                    : SkillResult.failure("codegen:execute:exception", 0L, summarizeException(throwable), Map.of());
                synchronized (this.completedExecutions) {
                    this.completedExecutions.addFirst(new CompletedExecution(companion == null ? UUID.randomUUID().toString() : companion.getUuidAsString(), safeResult));
                    while (this.completedExecutions.size() > 64) {
                        this.completedExecutions.removeLast();
                    }
                }
            });
    }

    public SkillResult execute(GeneratedCode generatedCode, CompanionEntity companion, SkillLibrary library, SkillContext context) {
        long startedAt = System.currentTimeMillis();
        CodeValidator.ValidationResult validation = this.validator.validate(generatedCode);
        if (!validation.valid()) {
            return SkillResult.failure("codegen:execute:invalid", 0L, validation.summary(), Map.of("problems", validation.problems()));
        }
        String[] lines = generatedCode.sourceCode().split("\\R");
        LinkedHashMap<String, Object> output = new LinkedHashMap<>();
        String lastStatus = "codegen:execute:start";
        try {
            for (String rawLine : lines) {
                String line = rawLine == null ? "" : rawLine.trim();
                if (line.isBlank()) {
                    continue;
                }
                Matcher status = STATUS_PATTERN.matcher(line);
                if (status.find()) {
                    lastStatus = status.group(1);
                    if (companion != null) {
                        companion.getBehaviorSettings().setLastWorkCycleSummary(lastStatus);
                    }
                    continue;
                }
                Matcher requireItem = REQUIRE_ITEM_PATTERN.matcher(line);
                if (requireItem.find()) {
                    String itemId = requireItem.group(1);
                    int count = Integer.parseInt(requireItem.group(2));
                    int owned = companion == null || companion.getInventoryController() == null
                        ? 0
                        : companion.getInventoryController().snapshotStoredItemCounts().getOrDefault(itemId, 0);
                    if (owned < count) {
                        return SkillResult.failure("codegen:execute:missing_item", System.currentTimeMillis() - startedAt, "missing_item:" + itemId, Map.of("item", itemId, "needed", count, "owned", owned));
                    }
                    continue;
                }
                Matcher requireEntity = REQUIRE_ENTITY_PATTERN.matcher(line);
                if (requireEntity.find()) {
                    String entityId = requireEntity.group(1);
                    int count = Integer.parseInt(requireEntity.group(2));
                    int visible = countVisibleEntities(companion, entityId);
                    if (visible < count) {
                        return SkillResult.failure("codegen:execute:missing_entity", System.currentTimeMillis() - startedAt, "missing_entity:" + entityId, Map.of("entity", entityId, "needed", count, "visible", visible));
                    }
                    continue;
                }
                Matcher setOutput = SET_OUTPUT_PATTERN.matcher(line);
                if (setOutput.find()) {
                    output.put(setOutput.group(1), setOutput.group(2));
                    continue;
                }
                Matcher callSkill = CALL_SKILL_PATTERN.matcher(line);
                if (callSkill.find()) {
                    String skillName = callSkill.group(1);
                    SkillResult nested = library == null
                        ? SkillResult.failure("codegen:execute:no_library", 0L, "missing_library", Map.of())
                        : library.executeSkill(skillName, companion, context);
                    if (!nested.success()) {
                        return SkillResult.failure("codegen:execute:nested_fail", System.currentTimeMillis() - startedAt, nested.failureReason(), Map.of("skill", skillName, "status", nested.statusCode()));
                    }
                    output.put("called_skill", skillName);
                    lastStatus = nested.statusCode();
                    continue;
                }
                Matcher success = RETURN_SUCCESS_PATTERN.matcher(line);
                if (success.find()) {
                    return SkillResult.success(success.group(1), System.currentTimeMillis() - startedAt, output);
                }
                Matcher failure = RETURN_FAILURE_PATTERN.matcher(line);
                if (failure.find()) {
                    return SkillResult.failure(failure.group(1), System.currentTimeMillis() - startedAt, failure.group(1), output);
                }
            }
        } catch (RuntimeException exception) {
            return SkillResult.failure("codegen:execute:exception", System.currentTimeMillis() - startedAt, summarizeException(exception), Map.of("status", lastStatus));
        }
        return SkillResult.success(lastStatus, System.currentTimeMillis() - startedAt, output);
    }

    public Map<String, SkillResult> pollCompleted(String companionId) {
        Map<String, SkillResult> polled = new LinkedHashMap<>();
        synchronized (this.completedExecutions) {
            java.util.Iterator<CompletedExecution> iterator = this.completedExecutions.iterator();
            while (iterator.hasNext()) {
                CompletedExecution execution = iterator.next();
                if (companionId == null || companionId.equals(execution.companionId())) {
                    polled.put("execution_" + polled.size(), execution.result());
                    iterator.remove();
                }
            }
        }
        return polled;
    }

    private static int countVisibleEntities(CompanionEntity companion, String entityId) {
        if (companion == null || companion.getPerceptionSnapshot() == null || entityId == null || entityId.isBlank()) {
            return 0;
        }
        String normalized = entityId.toLowerCase(java.util.Locale.ROOT);
        int count = 0;
        for (String seen : companion.getPerceptionSnapshot().nearbyEntities()) {
            if (seen != null && seen.toLowerCase(java.util.Locale.ROOT).contains(normalized)) {
                count++;
            }
        }
        return count;
    }

    private static String summarizeException(Throwable throwable) {
        String message = throwable == null ? "unknown" : throwable.getMessage();
        return message == null || message.isBlank() ? "exception" : message;
    }

    private record CompletedExecution(String companionId, SkillResult result) {
    }
}
