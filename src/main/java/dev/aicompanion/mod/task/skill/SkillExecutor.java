package dev.aicompanion.mod.task.skill;

import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class SkillExecutor {
    public static final long DEFAULT_TIMEOUT_MS = 30000L;
    public static final int MAX_LOG_ENTRIES = 200;
    private static final int MAX_RECURSION_DEPTH = 12;

    public record SkillExecutionLog(
        String skillName,
        boolean success,
        long durationMs,
        String output,
        String error,
        long timestamp,
        Map<String, Object> stateChanges
    ) {
    }

    private final Map<String, AtomicBoolean> runningAbortSignals = new ConcurrentHashMap<>();
    private final Map<String, CompletableFuture<SkillExecutionResult>> runningExecutions = new ConcurrentHashMap<>();
    private final List<SkillExecutionLog> executionLogs = new ArrayList<>();
    private SkillRegistry registry;
    private SkillComposer composer;

    public SkillExecutor() {
    }

    public SkillExecutor(SkillRegistry registry, SkillComposer composer) {
        this.registry = registry;
        this.composer = composer;
    }

    public void attach(SkillRegistry registry, SkillComposer composer) {
        this.registry = registry;
        this.composer = composer;
    }

    public SkillExecutionResult execute(SkillRecord skill, Map<String, Object> context) {
        long startedAt = System.nanoTime();
        if (skill == null) {
            return SkillExecutionResult.failure("skill.execute:missing_skill", 0L, Map.of());
        }
        Map<String, Object> runtimeContext = new LinkedHashMap<>(context == null ? Map.of() : context);
        AtomicBoolean abortSignal = this.runningAbortSignals.computeIfAbsent(skill.name(), ignored -> new AtomicBoolean(false));
        abortSignal.set(false);
        Map<String, Object> beforeState = snapshotState(runtimeContext);
        try {
            SkillExecutionResult preconditions = checkPreconditions(skill, runtimeContext);
            if (!preconditions.success()) {
                logExecution(skill, preconditions);
                return preconditions;
            }
            SkillExecutionResult raw = isCompositeSkill(skill.code())
                ? executeComposite(skill, runtimeContext, abortSignal)
                : executeInstructions(skill, runtimeContext, abortSignal);
            SkillExecutionResult checked = raw.success() ? checkPostconditions(skill, raw) : raw;
            SkillExecutionResult finalized = enrichResult(checked, beforeState, snapshotState(runtimeContext), elapsedMillis(startedAt));
            logExecution(skill, finalized);
            return finalized;
        } catch (RuntimeException exception) {
            SkillExecutionResult failure = SkillExecutionResult.failure(exception, elapsedMillis(startedAt));
            logExecution(skill, failure);
            return failure;
        } finally {
            this.runningAbortSignals.remove(skill.name());
            this.runningExecutions.remove(skill.name());
        }
    }

    public SkillExecutionResult executeWithTimeout(SkillRecord skill, long timeoutMs) {
        return executeWithTimeout(skill, Map.of(), timeoutMs);
    }

    public SkillExecutionResult executeWithTimeout(SkillRecord skill, Map<String, Object> context, long timeoutMs) {
        long safeTimeout = timeoutMs <= 0L ? DEFAULT_TIMEOUT_MS : timeoutMs;
        CompletableFuture<SkillExecutionResult> future = executeAsync(skill, context);
        this.runningExecutions.put(skill == null ? "" : skill.name(), future);
        try {
            return future.get(safeTimeout, TimeUnit.MILLISECONDS);
        } catch (TimeoutException exception) {
            abort(skill == null ? "" : skill.name());
            return SkillExecutionResult.failure("skill.execute:timeout", safeTimeout, Map.of("timeout_ms", safeTimeout));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return SkillExecutionResult.failure(exception, 0L);
        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause() == null ? exception : exception.getCause();
            return SkillExecutionResult.failure(cause, 0L);
        }
    }

    public CompletableFuture<SkillExecutionResult> executeAsync(SkillRecord skill, Map<String, Object> context) {
        CompletableFuture<SkillExecutionResult> future = CompletableFuture.supplyAsync(() -> execute(skill, context));
        if (skill != null) {
            this.runningExecutions.put(skill.name(), future);
        }
        return future;
    }

    public Map<String, Object> buildContext(CompanionEntity companion) {
        Map<String, Object> context = new LinkedHashMap<>();
        if (companion == null) {
            return context;
        }
        context.put("companion", companion);
        context.put("world", companion.getWorld());
        context.put("position", companion.getBlockPos().toImmutable());
        context.put("inventory_summary", companion.getInventoryController().summary());
        context.put("inventory_items", companion.getInventoryController().snapshotStoredItemCounts());
        context.put("health", companion.getHealth());
        context.put("food_level", companion.getFoodLevel());
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        context.put("nearby_entities", snapshot == null ? List.of() : snapshot.nearbyEntities());
        context.put("nearby_blocks", snapshot == null ? List.of() : snapshot.nearbyInteractableBlocks());
        context.put("weather", snapshot == null ? "clear" : snapshot.weather());
        context.put("is_night", snapshot != null && snapshot.isNight());
        context.put("owner_visible", snapshot != null && snapshot.ownerVisible());
        if (companion.getWorld() != null) {
            Box searchBox = companion.getBoundingBox().expand(12.0D);
            List<String> worldEntities = companion.getWorld().getOtherEntities(
                companion,
                searchBox,
                entity -> entity != null && entity.isAlive() && companion.canSee(entity)
            ).stream().map(this::entityId).distinct().toList();
            context.put("visible_entities", worldEntities);
            long hostileCount = companion.getWorld().getOtherEntities(
                companion,
                searchBox,
                entity -> entity instanceof HostileEntity && entity.isAlive() && companion.canSee(entity)
            ).size();
            context.put("visible_hostiles", hostileCount);
        }
        return context;
    }

    public SkillExecutionResult checkPreconditions(SkillRecord skill, Map<String, Object> context) {
        if (skill == null) {
            return SkillExecutionResult.failure("skill.precondition:missing_skill", 0L, Map.of());
        }
        Map<String, String> arguments = stringArguments(context.get("arguments"));
        try {
            skill.validateParameters(arguments);
        } catch (RuntimeException exception) {
            return SkillExecutionResult.failure(exception, 0L);
        }
        if (this.registry != null && !this.registry.dependenciesSatisfied(skill)) {
            return SkillExecutionResult.failure(
                "skill.precondition:missing_dependency",
                0L,
                Map.of("dependencies", this.registry.missingDependencies(skill))
            );
        }
        for (String line : instructionLines(skill.code())) {
            if (line.startsWith("require:item=")) {
                ParsedRequirement requirement = parseRequirement(line.substring("require:item=".length()));
                if (!hasInventoryItem(context, requirement.target(), requirement.amount())) {
                    return SkillExecutionResult.failure("skill.precondition:missing_item", 0L, Map.of("item", requirement.target()));
                }
            } else if (line.startsWith("require:entity=")) {
                ParsedRequirement requirement = parseRequirement(line.substring("require:entity=".length()));
                if (countMatches(listContext(context, "visible_entities", "nearby_entities"), requirement.target()) < requirement.amount()) {
                    return SkillExecutionResult.failure("skill.precondition:missing_entity", 0L, Map.of("entity", requirement.target()));
                }
            } else if (line.startsWith("require:block=")) {
                ParsedRequirement requirement = parseRequirement(line.substring("require:block=".length()));
                if (countMatches(listContext(context, "nearby_blocks"), requirement.target()) < requirement.amount()) {
                    return SkillExecutionResult.failure("skill.precondition:missing_block", 0L, Map.of("block", requirement.target()));
                }
            } else if (line.startsWith("require:distance<=")) {
                double limit = parseDouble(line.substring("require:distance<=".length()), Double.MAX_VALUE);
                BlockPos target = blockPos(context.get("target_position"));
                BlockPos current = blockPos(context.get("position"));
                if (target != null && current != null && current.getSquaredDistance(target) > limit * limit) {
                    return SkillExecutionResult.failure("skill.precondition:distance", 0L, Map.of("limit", limit));
                }
            }
        }
        return SkillExecutionResult.success("skill.precondition:ok", 0L, Map.of());
    }

    public SkillExecutionResult checkPostconditions(SkillRecord skill, SkillExecutionResult result) {
        if (skill == null || result == null || !result.success()) {
            return result;
        }
        Map<String, Object> state = new LinkedHashMap<>(result.stateChanges());
        for (String line : instructionLines(skill.code())) {
            if (line.startsWith("expect:item=")) {
                ParsedRequirement requirement = parseRequirement(line.substring("expect:item=".length()));
                Map<String, Integer> afterInventory = castInventory(state.get("after_inventory_items"));
                int count = afterInventory.entrySet().stream()
                    .filter(entry -> matches(entry.getKey(), requirement.target()))
                    .mapToInt(Map.Entry::getValue)
                    .sum();
                if (count < requirement.amount()) {
                    return SkillExecutionResult.failure("skill.postcondition:item", result.durationMs(), state);
                }
            } else if (line.startsWith("expect:move>=")) {
                double distance = parseDouble(line.substring("expect:move>=".length()), 0.0D);
                BlockPos before = blockPos(state.get("before_position"));
                BlockPos after = blockPos(state.get("after_position"));
                if (before != null && after != null && before.getSquaredDistance(after) < distance * distance) {
                    return SkillExecutionResult.failure("skill.postcondition:move", result.durationMs(), state);
                }
            }
        }
        return result;
    }

    public void logExecution(SkillRecord skill, SkillExecutionResult result) {
        if (skill == null || result == null) {
            return;
        }
        this.executionLogs.add(new SkillExecutionLog(
            skill.name(),
            result.success(),
            result.durationMs(),
            result.output(),
            result.error(),
            System.currentTimeMillis(),
            result.stateChanges()
        ));
        while (this.executionLogs.size() > MAX_LOG_ENTRIES) {
            this.executionLogs.remove(0);
        }
    }

    public boolean abort(String skillName) {
        if (skillName == null || skillName.isBlank()) {
            return false;
        }
        AtomicBoolean abortSignal = this.runningAbortSignals.get(skillName);
        if (abortSignal != null) {
            abortSignal.set(true);
        }
        CompletableFuture<SkillExecutionResult> future = this.runningExecutions.get(skillName);
        if (future != null) {
            future.cancel(true);
        }
        return abortSignal != null || future != null;
    }

    public List<SkillExecutionLog> executionLogs() {
        return List.copyOf(this.executionLogs);
    }

    private SkillExecutionResult executeInstructions(SkillRecord skill, Map<String, Object> context, AtomicBoolean abortSignal) {
        long startedAt = System.nanoTime();
        Map<String, Object> mutableContext = new LinkedHashMap<>(context);
        String output = "skill.execute:ok";
        for (String line : instructionLines(skill.code())) {
            if (abortSignal.get()) {
                return SkillExecutionResult.failure("skill.execute:aborted", elapsedMillis(startedAt), Map.of("aborted", true));
            }
            if (line.startsWith("status:")) {
                output = line.substring("status:".length()).trim();
            } else if (line.startsWith("return:")) {
                output = line.substring("return:".length()).trim();
                break;
            } else if (line.startsWith("set:")) {
                writeAssignment(mutableContext, line.substring("set:".length()));
            } else if (line.startsWith("increment:")) {
                incrementAssignment(mutableContext, line.substring("increment:".length()));
            } else if (line.startsWith("call:")) {
                SkillExecutionResult nested = executeChildSkill(line.substring("call:".length()).trim(), mutableContext, abortSignal);
                if (!nested.success()) {
                    return nested;
                }
                mutableContext.put("last_child_output", nested.output());
            }
        }
        return SkillExecutionResult.success(output, elapsedMillis(startedAt), mutableContext);
    }

    private SkillExecutionResult executeComposite(SkillRecord skill, Map<String, Object> context, AtomicBoolean abortSignal) {
        if (this.composer == null) {
            return SkillExecutionResult.failure("skill.compose:missing_composer", 0L, Map.of());
        }
        SkillComposer.CompositeSkill composite = this.composer.deserialize(skill.code());
        return switch (composite.type()) {
            case SEQUENTIAL -> executeSequential(composite, context, abortSignal);
            case CONDITIONAL -> executeConditional(composite, context, abortSignal);
            case LOOP -> executeLoop(composite, context, abortSignal);
            case PARALLEL -> executeParallel(composite, context, abortSignal);
            case PIPELINE -> executePipeline(composite, context, abortSignal);
            case FALLBACK -> executeFallback(composite, context, abortSignal);
        };
    }

    private SkillExecutionResult executeSequential(SkillComposer.CompositeSkill composite, Map<String, Object> context, AtomicBoolean abortSignal) {
        Map<String, Object> state = new LinkedHashMap<>(context);
        String output = "skill.compose:sequential";
        for (String step : composite.steps()) {
            if (abortSignal.get()) {
                return SkillExecutionResult.failure("skill.execute:aborted", 0L, state);
            }
            SkillExecutionResult nested = executeChildSkill(step, state, abortSignal);
            if (!nested.success()) {
                return nested;
            }
            output = nested.output();
            state.put("pipeline_output", nested.output());
            state.put("last_step", step);
        }
        return SkillExecutionResult.success(output, 0L, state);
    }

    private SkillExecutionResult executeConditional(SkillComposer.CompositeSkill composite, Map<String, Object> context, AtomicBoolean abortSignal) {
        SkillExecutionResult condition = executeChildSkill(composite.conditionSkill(), context, abortSignal);
        if (!condition.success()) {
            return executeChildSkill(composite.elseSkill(), context, abortSignal);
        }
        return executeChildSkill(composite.thenSkill(), context, abortSignal);
    }

    private SkillExecutionResult executeLoop(SkillComposer.CompositeSkill composite, Map<String, Object> context, AtomicBoolean abortSignal) {
        Map<String, Object> state = new LinkedHashMap<>(context);
        SkillExecutionResult lastResult = SkillExecutionResult.success("skill.compose:loop:start", 0L, state);
        for (int index = 0; index < composite.maxIterations(); index++) {
            if (abortSignal.get()) {
                return SkillExecutionResult.failure("skill.execute:aborted", 0L, state);
            }
            lastResult = executeChildSkill(composite.bodySkill(), state, abortSignal);
            if (!lastResult.success()) {
                return lastResult;
            }
            SkillExecutionResult condition = executeChildSkill(composite.conditionSkill(), state, abortSignal);
            if (condition.success()) {
                return condition;
            }
        }
        return lastResult;
    }

    private SkillExecutionResult executeParallel(SkillComposer.CompositeSkill composite, Map<String, Object> context, AtomicBoolean abortSignal) {
        List<CompletableFuture<SkillExecutionResult>> futures = composite.steps().stream()
            .map(step -> CompletableFuture.supplyAsync(() -> executeChildSkill(step, context, abortSignal)))
            .toList();
        List<String> outputs = new ArrayList<>();
        Map<String, Object> merged = new LinkedHashMap<>(context);
        for (CompletableFuture<SkillExecutionResult> future : futures) {
            try {
                SkillExecutionResult nested = future.get(DEFAULT_TIMEOUT_MS, TimeUnit.MILLISECONDS);
                if (!nested.success()) {
                    return nested;
                }
                outputs.add(nested.output());
                merged.putAll(nested.stateChanges());
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return SkillExecutionResult.failure(exception, 0L);
            } catch (ExecutionException | TimeoutException exception) {
                return SkillExecutionResult.failure(exception, 0L);
            }
        }
        return SkillExecutionResult.success(String.join("|", outputs), 0L, merged);
    }

    private SkillExecutionResult executePipeline(SkillComposer.CompositeSkill composite, Map<String, Object> context, AtomicBoolean abortSignal) {
        Map<String, Object> state = new LinkedHashMap<>(context);
        String output = "skill.compose:pipeline";
        for (String step : composite.steps()) {
            SkillExecutionResult nested = executeChildSkill(step, state, abortSignal);
            if (!nested.success()) {
                return nested;
            }
            output = nested.output();
            state.put("pipeline_output", nested.output());
            state.putAll(nested.stateChanges());
        }
        return SkillExecutionResult.success(output, 0L, state);
    }

    private SkillExecutionResult executeFallback(SkillComposer.CompositeSkill composite, Map<String, Object> context, AtomicBoolean abortSignal) {
        String primary = composite.steps().isEmpty() ? "" : composite.steps().get(0);
        SkillExecutionResult primaryResult = executeChildSkill(primary, context, abortSignal);
        if (primaryResult.success()) {
            return primaryResult;
        }
        return executeChildSkill(composite.fallbackSkill(), context, abortSignal);
    }

    private SkillExecutionResult executeChildSkill(String skillName, Map<String, Object> context, AtomicBoolean abortSignal) {
        if (skillName == null || skillName.isBlank() || this.registry == null) {
            return SkillExecutionResult.failure("skill.execute:missing_child", 0L, Map.of("skill", skillName));
        }
        if (abortSignal.get()) {
            return SkillExecutionResult.failure("skill.execute:aborted", 0L, Map.of("skill", skillName));
        }
        int depth = integerContext(context.get("skill_depth"));
        if (depth >= MAX_RECURSION_DEPTH) {
            return SkillExecutionResult.failure("skill.execute:depth_limit", 0L, Map.of("depth", depth));
        }
        SkillRecord child = this.registry.get(skillName);
        if (child == null) {
            return SkillExecutionResult.failure("skill.execute:unknown_child", 0L, Map.of("skill", skillName));
        }
        Map<String, Object> childContext = new LinkedHashMap<>(context);
        childContext.put("skill_depth", depth + 1);
        return execute(child, childContext);
    }

    private static List<String> instructionLines(String code) {
        return code == null ? List.of() : code.lines()
            .map(String::trim)
            .filter(line -> !line.isBlank() && !line.startsWith("#"))
            .toList();
    }

    private static boolean isCompositeSkill(String code) {
        return instructionLines(code).stream().anyMatch(line -> line.startsWith("compose:type="));
    }

    private SkillExecutionResult enrichResult(SkillExecutionResult result, Map<String, Object> beforeState, Map<String, Object> afterState, long durationMs) {
        Map<String, Object> merged = new LinkedHashMap<>(result.stateChanges());
        merged.put("before_position", beforeState.get("position"));
        merged.put("after_position", afterState.get("position"));
        merged.put("before_inventory_items", beforeState.get("inventory_items"));
        merged.put("after_inventory_items", afterState.get("inventory_items"));
        return result.success()
            ? SkillExecutionResult.success(result.output(), durationMs, merged)
            : SkillExecutionResult.failure(result.error(), durationMs, merged);
    }

    private static Map<String, Object> snapshotState(Map<String, Object> context) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("position", context.get("position"));
        snapshot.put("inventory_items", context.get("inventory_items"));
        return snapshot;
    }

    private static Map<String, String> stringArguments(Object raw) {
        if (!(raw instanceof Map<?, ?> rawMap)) {
            return Map.of();
        }
        LinkedHashMap<String, String> arguments = new LinkedHashMap<>();
        rawMap.forEach((key, value) -> {
            if (key != null && value != null) {
                arguments.put(String.valueOf(key), String.valueOf(value));
            }
        });
        return arguments;
    }

    private static Map<String, Integer> castInventory(Object raw) {
        if (!(raw instanceof Map<?, ?> rawMap)) {
            return Map.of();
        }
        LinkedHashMap<String, Integer> inventory = new LinkedHashMap<>();
        rawMap.forEach((key, value) -> {
            if (key == null || value == null) {
                return;
            }
            try {
                inventory.put(String.valueOf(key), Integer.parseInt(String.valueOf(value)));
            } catch (RuntimeException exception) {
                inventory.put(String.valueOf(key), 0);
            }
        });
        return inventory;
    }

    private static boolean hasInventoryItem(Map<String, Object> context, String itemId, int amount) {
        Map<String, Integer> inventory = castInventory(context.get("inventory_items"));
        int count = inventory.entrySet().stream()
            .filter(entry -> matches(entry.getKey(), itemId))
            .mapToInt(Map.Entry::getValue)
            .sum();
        return count >= amount;
    }

    private static List<String> listContext(Map<String, Object> context, String... keys) {
        for (String key : keys) {
            Object raw = context.get(key);
            if (raw instanceof List<?> rawList) {
                return rawList.stream().map(String::valueOf).toList();
            }
        }
        return List.of();
    }

    private static int countMatches(List<String> values, String target) {
        return (int) values.stream().filter(value -> matches(value, target)).count();
    }

    private static boolean matches(String value, String target) {
        String normalizedValue = value == null ? "" : value.toLowerCase(Locale.ROOT);
        String normalizedTarget = target == null ? "" : target.toLowerCase(Locale.ROOT);
        return !normalizedTarget.isBlank() && normalizedValue.contains(normalizedTarget);
    }

    private static ParsedRequirement parseRequirement(String raw) {
        String[] parts = raw.trim().split(":");
        String target = parts.length == 0 ? "" : parts[0].trim().toLowerCase(Locale.ROOT);
        int amount = 1;
        if (parts.length > 1) {
            try {
                amount = Math.max(1, Integer.parseInt(parts[1].trim()));
            } catch (RuntimeException exception) {
                amount = 1;
            }
        }
        return new ParsedRequirement(target, amount);
    }

    private static void writeAssignment(Map<String, Object> context, String assignment) {
        int delimiter = assignment.indexOf('=');
        if (delimiter <= 0) {
            return;
        }
        String key = assignment.substring(0, delimiter).trim();
        String value = assignment.substring(delimiter + 1).trim();
        context.put(key, coerceValue(value));
    }

    private static void incrementAssignment(Map<String, Object> context, String assignment) {
        int delimiter = assignment.indexOf('=');
        if (delimiter <= 0) {
            return;
        }
        String key = assignment.substring(0, delimiter).trim();
        double increment = parseDouble(assignment.substring(delimiter + 1).trim(), 0.0D);
        double base = context.containsKey(key) ? parseDouble(String.valueOf(context.get(key)), 0.0D) : 0.0D;
        context.put(key, base + increment);
    }

    private static Object coerceValue(String value) {
        if ("true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value)) {
            return Boolean.parseBoolean(value);
        }
        try {
            if (value.contains(".")) {
                return Double.parseDouble(value);
            }
            return Integer.parseInt(value);
        } catch (RuntimeException exception) {
            return value;
        }
    }

    private static double parseDouble(String raw, double fallback) {
        try {
            return Double.parseDouble(raw);
        } catch (RuntimeException exception) {
            return fallback;
        }
    }

    private static int integerContext(Object value) {
        if (value == null) {
            return 0;
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (RuntimeException exception) {
            return 0;
        }
    }

    private static long elapsedMillis(long startedAt) {
        return Math.max(0L, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt));
    }

    private static BlockPos blockPos(Object raw) {
        if (raw instanceof BlockPos pos) {
            return pos.toImmutable();
        }
        return null;
    }

    private String entityId(Entity entity) {
        return entity.getType().getRegistryEntry().getKey().map(key -> key.getValue().getPath()).orElse("unknown");
    }

    private record ParsedRequirement(String target, int amount) {}
}
