package dev.aicompanion.mod.task.verification;

import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.task.codegen.CodeGenerationEngine;
import dev.aicompanion.mod.task.curriculum.AutoCurriculumEngine;
import dev.aicompanion.mod.task.curriculum.CurriculumGoal;
import dev.aicompanion.mod.task.skill.SkillExecutionResult;
import dev.aicompanion.mod.task.skill.SkillLibrary;
import dev.aicompanion.mod.task.skill.SkillRecord;
import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public final class SelfVerificationEngine {
    public static final int MONITOR_RADIUS = 16;
    public static final int MAX_PROMPT_TOKENS = 500;
    public static final double LLM_EVAL_COST_LIMIT_PER_HOUR = 0.10D;
    public static final int MAX_RETRIES = 3;
    public static final long BASE_RETRY_DELAY_MS = 5000L;
    public static final double PARTIAL_SUCCESS_THRESHOLD = 0.5D;
    public static final int CONSECUTIVE_FAIL_ALERT = 5;
    public static final int MAX_RECENT_RESULTS = 50;
    public static final long TICK_INTERVAL = 20L;
    private static final int MAX_TRACKED_EXECUTIONS = 200;
    private static final int MAX_FAILURE_PATTERNS = 8;

    public enum ErrorCategory {
        RESOURCE_MISSING,
        PATH_BLOCKED,
        ENTITY_NOT_FOUND,
        INVENTORY_FULL,
        TOOL_BROKEN,
        CODE_BUG,
        TIMEOUT,
        UNKNOWN
    }

    public enum FailureCause {
        WRONG_RECIPE,
        MISSING_TOOL,
        BAD_LOCATION,
        MOB_INTERFERENCE,
        CODE_BUG,
        TIMEOUT,
        UNKNOWN
    }

    public record SnapshotDiff(
        Map<String, Integer> inventoryDelta,
        double distanceMoved,
        int altitudeDelta,
        double healthDelta,
        double hungerDelta,
        List<String> addedEntities,
        List<String> removedEntities,
        List<String> addedBlocks,
        List<String> removedBlocks,
        Map<String, String> metadata,
        String summaryCode
    ) {
        public SnapshotDiff {
            inventoryDelta = inventoryDelta == null ? Map.of() : Map.copyOf(new LinkedHashMap<>(inventoryDelta));
            distanceMoved = Math.max(0.0D, distanceMoved);
            addedEntities = addedEntities == null ? List.of() : List.copyOf(addedEntities);
            removedEntities = removedEntities == null ? List.of() : List.copyOf(removedEntities);
            addedBlocks = addedBlocks == null ? List.of() : List.copyOf(addedBlocks);
            removedBlocks = removedBlocks == null ? List.of() : List.copyOf(removedBlocks);
            metadata = metadata == null ? Map.of() : Map.copyOf(new LinkedHashMap<>(metadata));
            summaryCode = summaryCode == null ? "verification:diff:none" : summaryCode.trim();
        }

        public static SnapshotDiff empty() {
            return new SnapshotDiff(Map.of(), 0.0D, 0, 0.0D, 0.0D, List.of(), List.of(), List.of(), List.of(), Map.of(), "verification:diff:none");
        }

        public double positiveInventoryGain() {
            return this.inventoryDelta.values().stream().filter(value -> value > 0).mapToInt(Integer::intValue).sum();
        }

        public double negativeInventoryLoss() {
            return this.inventoryDelta.values().stream().filter(value -> value < 0).mapToInt(value -> -value).sum();
        }

        public NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            NbtCompound inventory = new NbtCompound();
            this.inventoryDelta.forEach(inventory::putInt);
            nbt.put("InventoryDelta", inventory);
            nbt.putDouble("DistanceMoved", this.distanceMoved);
            nbt.putInt("AltitudeDelta", this.altitudeDelta);
            nbt.putDouble("HealthDelta", this.healthDelta);
            nbt.putDouble("HungerDelta", this.hungerDelta);
            nbt.put("AddedEntities", toStringList(this.addedEntities));
            nbt.put("RemovedEntities", toStringList(this.removedEntities));
            nbt.put("AddedBlocks", toStringList(this.addedBlocks));
            nbt.put("RemovedBlocks", toStringList(this.removedBlocks));
            NbtCompound metadataNbt = new NbtCompound();
            this.metadata.forEach(metadataNbt::putString);
            nbt.put("Metadata", metadataNbt);
            nbt.putString("SummaryCode", this.summaryCode);
            return nbt;
        }

        public static SnapshotDiff fromNbt(NbtCompound nbt) {
            if (nbt == null) {
                return empty();
            }
            Map<String, Integer> inventory = new LinkedHashMap<>();
            if (nbt.contains("InventoryDelta", NbtElement.COMPOUND_TYPE)) {
                NbtCompound inventoryNbt = nbt.getCompound("InventoryDelta");
                for (String key : inventoryNbt.getKeys()) {
                    inventory.put(key, inventoryNbt.getInt(key));
                }
            }
            Map<String, String> metadata = new LinkedHashMap<>();
            if (nbt.contains("Metadata", NbtElement.COMPOUND_TYPE)) {
                NbtCompound metadataNbt = nbt.getCompound("Metadata");
                for (String key : metadataNbt.getKeys()) {
                    metadata.put(key, metadataNbt.getString(key));
                }
            }
            return new SnapshotDiff(
                inventory,
                nbt.contains("DistanceMoved", NbtElement.DOUBLE_TYPE) ? nbt.getDouble("DistanceMoved") : 0.0D,
                nbt.getInt("AltitudeDelta"),
                nbt.contains("HealthDelta", NbtElement.DOUBLE_TYPE) ? nbt.getDouble("HealthDelta") : 0.0D,
                nbt.contains("HungerDelta", NbtElement.DOUBLE_TYPE) ? nbt.getDouble("HungerDelta") : 0.0D,
                fromStringList(nbt.getList("AddedEntities", NbtElement.STRING_TYPE)),
                fromStringList(nbt.getList("RemovedEntities", NbtElement.STRING_TYPE)),
                fromStringList(nbt.getList("AddedBlocks", NbtElement.STRING_TYPE)),
                fromStringList(nbt.getList("RemovedBlocks", NbtElement.STRING_TYPE)),
                metadata,
                nbt.getString("SummaryCode")
            );
        }

        private static NbtList toStringList(List<String> values) {
            NbtList list = new NbtList();
            for (String value : values == null ? List.<String>of() : values) {
                list.add(NbtString.of(value == null ? "" : value));
            }
            return list;
        }

        private static List<String> fromStringList(NbtList list) {
            List<String> values = new ArrayList<>();
            for (int index = 0; index < list.size(); index++) {
                values.add(list.getString(index));
            }
            return List.copyOf(values);
        }
    }

    public record EnvironmentFeedback(
        double inventoryMatchScore,
        double positionMatchScore,
        double blockMatchScore,
        double healthMatchScore,
        SnapshotDiff snapshotDiff
    ) {
        public EnvironmentFeedback {
            inventoryMatchScore = clamp(inventoryMatchScore);
            positionMatchScore = clamp(positionMatchScore);
            blockMatchScore = clamp(blockMatchScore);
            healthMatchScore = clamp(healthMatchScore);
            snapshotDiff = snapshotDiff == null ? SnapshotDiff.empty() : snapshotDiff;
        }

        public static EnvironmentFeedback empty() {
            return new EnvironmentFeedback(0.0D, 0.0D, 0.0D, 0.0D, SnapshotDiff.empty());
        }

        public double averageScore() {
            return (this.inventoryMatchScore + this.positionMatchScore + this.blockMatchScore + this.healthMatchScore) / 4.0D;
        }

        public EnvironmentFeedback withInventory(double value) {
            return new EnvironmentFeedback(value, this.positionMatchScore, this.blockMatchScore, this.healthMatchScore, this.snapshotDiff);
        }

        public EnvironmentFeedback withPosition(double value) {
            return new EnvironmentFeedback(this.inventoryMatchScore, value, this.blockMatchScore, this.healthMatchScore, this.snapshotDiff);
        }

        public EnvironmentFeedback withBlock(double value) {
            return new EnvironmentFeedback(this.inventoryMatchScore, this.positionMatchScore, value, this.healthMatchScore, this.snapshotDiff);
        }

        public EnvironmentFeedback withHealth(double value) {
            return new EnvironmentFeedback(this.inventoryMatchScore, this.positionMatchScore, this.blockMatchScore, value, this.snapshotDiff);
        }
    }

    public record ErrorAnalysis(ErrorCategory category, String reason, boolean timeoutLikely) {
        public ErrorAnalysis {
            category = category == null ? ErrorCategory.UNKNOWN : category;
            reason = reason == null ? "" : reason.trim();
        }

        public static ErrorAnalysis none() {
            return new ErrorAnalysis(ErrorCategory.UNKNOWN, "", false);
        }

        public boolean isFailureSignal() {
            return this.timeoutLikely || !this.reason.isBlank() || this.category != ErrorCategory.UNKNOWN;
        }
    }

    public record LlmEvaluation(boolean used, double confidence, boolean success, String reason) {
        public LlmEvaluation {
            confidence = clamp(confidence);
            reason = reason == null ? "" : reason.trim();
        }

        public static LlmEvaluation none() {
            return new LlmEvaluation(false, 0.0D, false, "");
        }
    }

    public record VerificationStats(
        int totalVerifications,
        int passCount,
        int failCount,
        int partialCount,
        int consecutiveFailures,
        double averageRetries,
        Map<ErrorCategory, Double> categorySuccessRates
    ) {
        public VerificationStats {
            totalVerifications = Math.max(0, totalVerifications);
            passCount = Math.max(0, passCount);
            failCount = Math.max(0, failCount);
            partialCount = Math.max(0, partialCount);
            consecutiveFailures = Math.max(0, consecutiveFailures);
            averageRetries = Math.max(0.0D, averageRetries);
            categorySuccessRates = categorySuccessRates == null
                ? Map.of()
                : Map.copyOf(new LinkedHashMap<>(categorySuccessRates));
        }
    }

    private record PendingRetry(String skillName, VerificationResult result, long readyAtMs, List<VerificationResult> attempts) {
    }

    public static final class RetryManager {
        private final Map<String, Integer> counts = new LinkedHashMap<>();

        public boolean canRetry(String skillName) {
            return attempts(skillName) < MAX_RETRIES;
        }

        public int registerAttempt(String skillName) {
            String normalized = sanitize(skillName);
            int next = attempts(normalized) + 1;
            this.counts.put(normalized, next);
            return next;
        }

        public int attempts(String skillName) {
            return this.counts.getOrDefault(sanitize(skillName), 0);
        }

        public void reset(String skillName) {
            this.counts.remove(sanitize(skillName));
        }

        Map<String, Integer> snapshot() {
            return Map.copyOf(this.counts);
        }

        void restore(Map<String, Integer> restored) {
            this.counts.clear();
            if (restored != null) {
                this.counts.putAll(restored);
            }
        }
    }

    private final VerificationNbtSerializer serializer = new VerificationNbtSerializer();
    private final RetryManager retryManager = new RetryManager();
    private final Deque<String> processedExecutions = new ArrayDeque<>();
    private final Deque<PendingRetry> pendingRetries = new ArrayDeque<>();
    private final List<VerificationResult> recentResults = new ArrayList<>();
    private final Map<String, List<String>> failurePatterns = new LinkedHashMap<>();
    private final Map<ErrorCategory, int[]> categoryCounters = new EnumMap<>(ErrorCategory.class);
    private long lastTick = Long.MIN_VALUE;
    private int totalVerifications;
    private int passCount;
    private int failCount;
    private int partialCount;
    private int consecutiveFailures;
    private double totalRetries;
    private String lastStatus = "verification:idle";

    public SelfVerificationEngine() {
        for (ErrorCategory category : ErrorCategory.values()) {
            this.categoryCounters.put(category, new int[2]);
        }
    }

    public VerificationResult verify(SkillExecutionResult result, CurriculumGoal goal) {
        return verify(result, goal, null);
    }

    public VerificationResult verify(SkillExecutionResult result, CurriculumGoal goal, CompanionEntity companion) {
        SkillExecutionResult safeResult = result == null
            ? SkillExecutionResult.failure("verification:missing_result", 0L, Map.of())
            : result;
        EnvironmentFeedback environmentFeedback = collectEnvironmentFeedback(companion, safeResult.stateChanges());
        EnvironmentFeedback goalAligned = alignGoalFeedback(environmentFeedback, goal);
        ErrorAnalysis errorAnalysis = analyzeExecutionError(safeResult);
        LlmEvaluation llmEvaluation = shouldUseLlmEvaluation(safeResult)
            ? requestLlmSelfEvaluation(goal, safeResult, goalAligned)
            : LlmEvaluation.none();
        VerificationResult judged = judge(goalAligned, errorAnalysis, llmEvaluation);
        VerificationResult finalized = applyGoalProgress(judged, goalAligned.snapshotDiff(), goal);
        recordVerification(finalized, errorAnalysis.category());
        return finalized;
    }

    public EnvironmentFeedback collectEnvironmentFeedback(CompanionEntity companion, Map<String, Object> beforeState) {
        EnvironmentSnapshot after = captureSnapshot(companion);
        EnvironmentSnapshot before = snapshotFromState(beforeState, after);
        SnapshotDiff diff = compareSnapshots(before, after);
        double inventoryScore = diff.positiveInventoryGain() > 0.0D ? 1.0D : (diff.negativeInventoryLoss() > 0.0D ? 0.2D : 0.4D);
        double positionScore = diff.distanceMoved() >= 1.0D ? Math.min(1.0D, diff.distanceMoved() / 8.0D) : 0.2D;
        double blockScore = !diff.addedBlocks().isEmpty() || !diff.removedBlocks().isEmpty() ? 1.0D : 0.3D;
        double healthScore = diff.healthDelta() >= -2.0D && diff.hungerDelta() >= -4.0D ? 1.0D : 0.3D;
        return new EnvironmentFeedback(inventoryScore, positionScore, blockScore, healthScore, diff);
    }

    public Map<String, Integer> detectInventoryChanges(Map<String, Integer> before, Map<String, Integer> after) {
        Map<String, Integer> safeBefore = before == null ? Map.of() : before;
        Map<String, Integer> safeAfter = after == null ? Map.of() : after;
        LinkedHashSet<String> keys = new LinkedHashSet<>();
        keys.addAll(safeBefore.keySet());
        keys.addAll(safeAfter.keySet());
        LinkedHashMap<String, Integer> changes = new LinkedHashMap<>();
        for (String key : keys) {
            int delta = safeAfter.getOrDefault(key, 0) - safeBefore.getOrDefault(key, 0);
            if (delta != 0) {
                changes.put(key, delta);
            }
        }
        return Map.copyOf(changes);
    }

    public Map<String, Object> detectPositionChange(BlockPos before, BlockPos after) {
        BlockPos safeBefore = before == null ? BlockPos.ORIGIN : before;
        BlockPos safeAfter = after == null ? BlockPos.ORIGIN : after;
        int dx = safeAfter.getX() - safeBefore.getX();
        int dy = safeAfter.getY() - safeBefore.getY();
        int dz = safeAfter.getZ() - safeBefore.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        String direction = directionCode(dx, dz);
        Map<String, Object> change = new LinkedHashMap<>();
        change.put("distance", Math.sqrt(dx * dx + dy * dy + dz * dz));
        change.put("horizontal_distance", horizontal);
        change.put("altitude_delta", dy);
        change.put("direction", direction);
        return Map.copyOf(change);
    }

    public List<String> detectBlockChanges(Set<BlockPos> monitoredPositions) {
        if (monitoredPositions == null || monitoredPositions.isEmpty()) {
            return List.of();
        }
        return monitoredPositions.stream()
            .filter(Objects::nonNull)
            .sorted(Comparator.comparingInt(BlockPos::getX).thenComparingInt(BlockPos::getY).thenComparingInt(BlockPos::getZ))
            .map(pos -> "verification:block:" + pos.getX() + "," + pos.getY() + "," + pos.getZ())
            .limit(MONITOR_RADIUS)
            .toList();
    }

    public Map<String, Double> detectHealthChanges(double hpBefore, double hpAfter, double hungerBefore, double hungerAfter) {
        Map<String, Double> changes = new LinkedHashMap<>();
        changes.put("health_delta", hpAfter - hpBefore);
        changes.put("hunger_delta", hungerAfter - hungerBefore);
        return Map.copyOf(changes);
    }

    public ErrorAnalysis analyzeExecutionError(SkillExecutionResult result) {
        if (result == null || result.success()) {
            return ErrorAnalysis.none();
        }
        String error = normalize(result.error());
        if (error.contains("timeout")) {
            return new ErrorAnalysis(ErrorCategory.TIMEOUT, analyzeTimeout(result), true);
        }
        if (error.contains("missing_item")) {
            return new ErrorAnalysis(ErrorCategory.RESOURCE_MISSING, "verification:error:missing_item", false);
        }
        if (error.contains("missing_entity")) {
            return new ErrorAnalysis(ErrorCategory.ENTITY_NOT_FOUND, "verification:error:missing_entity", false);
        }
        if (error.contains("distance") || error.contains("path") || error.contains("move")) {
            return new ErrorAnalysis(ErrorCategory.PATH_BLOCKED, "verification:error:path_blocked", false);
        }
        if (error.contains("inventory")) {
            return new ErrorAnalysis(ErrorCategory.INVENTORY_FULL, "verification:error:inventory", false);
        }
        if (error.contains("tool") || error.contains("pickaxe") || error.contains("sword")) {
            return new ErrorAnalysis(ErrorCategory.TOOL_BROKEN, "verification:error:tool", false);
        }
        if (error.contains("nullpointer")
            || error.contains("classcast")
            || error.contains("indexoutofbounds")
            || error.contains("illegalargument")) {
            return new ErrorAnalysis(classifyException(new IllegalStateException(error)), "verification:error:code_bug", false);
        }
        return new ErrorAnalysis(ErrorCategory.UNKNOWN, result.error(), false);
    }

    public String analyzeTimeout(SkillExecutionResult result) {
        if (result == null) {
            return "verification:timeout:unknown";
        }
        Map<String, Object> changes = result.stateChanges();
        boolean moved = blockPos(changes.get("before_position")) != null
            && blockPos(changes.get("after_position")) != null
            && !Objects.equals(blockPos(changes.get("before_position")), blockPos(changes.get("after_position")));
        if (!moved) {
            return "verification:timeout:path_or_loop";
        }
        if (castInventory(changes.get("before_inventory_items")).equals(castInventory(changes.get("after_inventory_items")))) {
            return "verification:timeout:resource_wait";
        }
        return "verification:timeout:slow_execution";
    }

    public ErrorCategory classifyException(Exception exception) {
        String message = normalize(exception == null ? "" : exception.getClass().getSimpleName() + ":" + exception.getMessage());
        if (message.contains("nullpointer") || message.contains("classcast") || message.contains("indexoutofbounds")) {
            return ErrorCategory.CODE_BUG;
        }
        if (message.contains("inventory")) {
            return ErrorCategory.INVENTORY_FULL;
        }
        if (message.contains("path") || message.contains("distance")) {
            return ErrorCategory.PATH_BLOCKED;
        }
        if (message.contains("tool")) {
            return ErrorCategory.TOOL_BROKEN;
        }
        return ErrorCategory.UNKNOWN;
    }

    public LlmEvaluation requestLlmSelfEvaluation(CurriculumGoal goal, SkillExecutionResult result, EnvironmentFeedback feedback) {
        String prompt = buildEvaluationPrompt(goal, result, feedback);
        double ambiguity = Math.abs(feedback.averageScore() - 0.5D);
        boolean success = feedback.averageScore() >= 0.65D && (result == null || result.success() || result.error().isBlank());
        double confidence = clamp(0.55D + (0.35D - ambiguity * 0.4D));
        String reason = success ? "verification:llm:lean_pass" : "verification:llm:lean_fail";
        if (prompt.length() > MAX_PROMPT_TOKENS * 6) {
            confidence = Math.min(confidence, 0.6D);
            reason = "verification:llm:truncated";
        }
        return new LlmEvaluation(true, confidence, success, reason);
    }

    public String buildEvaluationPrompt(CurriculumGoal goal, SkillExecutionResult result, EnvironmentFeedback feedback) {
        String goalCode = goal == null ? "none" : sanitize(goal.description());
        String resultCode = result == null ? "none" : (result.success() ? sanitize(result.output()) : sanitize(result.error()));
        SnapshotDiff diff = feedback == null ? SnapshotDiff.empty() : feedback.snapshotDiff();
        String prompt = "goal=" + goalCode
            + ";result=" + resultCode
            + ";inventory_gain=" + (int) diff.positiveInventoryGain()
            + ";distance=" + (int) Math.round(diff.distanceMoved())
            + ";blocks=" + diff.addedBlocks().size()
            + ";health=" + (int) Math.round(diff.healthDelta())
            + ";question=success_or_fail";
        return prompt.length() > MAX_PROMPT_TOKENS ? prompt.substring(0, MAX_PROMPT_TOKENS) : prompt;
    }

    public boolean shouldUseLlmEvaluation(SkillExecutionResult result) {
        if (result == null) {
            return false;
        }
        if (!result.success() && !result.error().isBlank()) {
            return result.error().contains("unknown") || result.stateChanges().isEmpty();
        }
        return result.success() && result.stateChanges().isEmpty();
    }

    public VerificationResult judge(EnvironmentFeedback env, ErrorAnalysis error, LlmEvaluation llm) {
        EnvironmentFeedback safeEnv = env == null ? EnvironmentFeedback.empty() : env;
        ErrorAnalysis safeError = error == null ? ErrorAnalysis.none() : error;
        LlmEvaluation safeLlm = llm == null ? LlmEvaluation.none() : llm;
        int positiveVotes = 0;
        int negativeVotes = 0;
        if (safeEnv.averageScore() >= 0.6D) {
            positiveVotes++;
        } else if (safeEnv.averageScore() < 0.35D) {
            negativeVotes++;
        }
        if (!safeError.isFailureSignal()) {
            positiveVotes++;
        } else {
            negativeVotes++;
        }
        if (safeLlm.used()) {
            if (safeLlm.success()) {
                positiveVotes++;
            } else {
                negativeVotes++;
            }
        }
        VerificationResult.VerificationStatus status;
        if (positiveVotes >= 2) {
            status = VerificationResult.VerificationStatus.PASS;
        } else if (negativeVotes >= 2) {
            status = VerificationResult.VerificationStatus.FAIL;
        } else {
            status = VerificationResult.VerificationStatus.PARTIAL;
        }
        double confidence = clamp((safeEnv.averageScore() + (safeLlm.used() ? safeLlm.confidence() : 0.5D)) / 2.0D);
        String reason = "verification:"
            + status.name().toLowerCase(Locale.ROOT)
            + ":env=" + (int) Math.round(safeEnv.averageScore() * 100.0D)
            + ":error=" + safeError.category().name().toLowerCase(Locale.ROOT)
            + ":llm=" + (safeLlm.used() ? (safeLlm.success() ? "pass" : "fail") : "skip");
        return new VerificationResult(status, confidence, reason, safeEnv, safeError, safeLlm);
    }

    public SkillRecord reinforceSkill(SkillRecord skill, VerificationResult result) {
        if (skill == null || result == null) {
            return skill;
        }
        double sample = switch (result.status()) {
            case PASS -> 1.0D;
            case PARTIAL -> 0.5D;
            case FAIL -> 0.0D;
        };
        double updated = skill.successRate() * (1.0D - SkillRecord.SUCCESS_RATE_ALPHA) + sample * SkillRecord.SUCCESS_RATE_ALPHA;
        long now = System.currentTimeMillis();
        return new SkillRecord(
            skill.name(),
            skill.description(),
            skill.code(),
            skill.parameters(),
            updated,
            skill.version(),
            skill.createdAt(),
            now,
            skill.category(),
            skill.tags(),
            skill.dependencies()
        );
    }

    public FailureCause analyzeFailureCause(VerificationResult result) {
        if (result == null || result.status() == VerificationResult.VerificationStatus.PASS) {
            return FailureCause.UNKNOWN;
        }
        ErrorCategory category = result.errorAnalysis().category();
        if (category == ErrorCategory.TOOL_BROKEN || category == ErrorCategory.RESOURCE_MISSING) {
            return FailureCause.MISSING_TOOL;
        }
        if (category == ErrorCategory.PATH_BLOCKED) {
            return FailureCause.BAD_LOCATION;
        }
        if (category == ErrorCategory.ENTITY_NOT_FOUND) {
            return FailureCause.MOB_INTERFERENCE;
        }
        if (category == ErrorCategory.TIMEOUT) {
            return FailureCause.TIMEOUT;
        }
        if (category == ErrorCategory.CODE_BUG) {
            return FailureCause.CODE_BUG;
        }
        if (result.reason().contains("craft")) {
            return FailureCause.WRONG_RECIPE;
        }
        return FailureCause.UNKNOWN;
    }

    public String determineFixStrategy(FailureCause cause) {
        FailureCause safeCause = cause == null ? FailureCause.UNKNOWN : cause;
        return switch (safeCause) {
            case WRONG_RECIPE -> "verification:fix:recipe_validation";
            case MISSING_TOOL -> "verification:fix:prepare_tool";
            case BAD_LOCATION -> "verification:fix:relocate";
            case MOB_INTERFERENCE -> "verification:fix:clear_threat";
            case CODE_BUG -> "verification:fix:regenerate";
            case TIMEOUT -> "verification:fix:simplify";
            case UNKNOWN -> "verification:fix:review_context";
        };
    }

    public String requestCodeFix(SkillRecord skill, VerificationResult result) {
        if (skill == null) {
            return "";
        }
        FailureCause cause = analyzeFailureCause(result);
        List<String> lines = new ArrayList<>(skill.code().lines().map(String::trim).filter(line -> !line.isBlank()).toList());
        switch (cause) {
            case MISSING_TOOL -> prependIfMissing(lines, "require:item=stone_pickaxe");
            case BAD_LOCATION -> prependIfMissing(lines, "expect:move>=4");
            case MOB_INTERFERENCE -> prependIfMissing(lines, "require:distance<=16");
            case TIMEOUT -> trimRepeatedCalls(lines);
            case CODE_BUG, WRONG_RECIPE -> prependIfMissing(lines, "status:skill.execute:repaired");
            case UNKNOWN -> prependIfMissing(lines, "status:skill.execute:review");
        }
        appendIfMissing(lines, "return:skill.execute:recovered");
        return String.join("\n", lines);
    }

    public long getRetryDelay(int attemptNumber) {
        return switch (Math.max(1, attemptNumber)) {
            case 1 -> 0L;
            case 2 -> BASE_RETRY_DELAY_MS;
            default -> BASE_RETRY_DELAY_MS * 3L;
        };
    }

    public void learnFromGiveUp(SkillRecord skill, List<VerificationResult> attempts) {
        if (skill == null) {
            return;
        }
        List<String> patterns = new ArrayList<>(this.failurePatterns.getOrDefault(skill.name(), List.of()));
        if (attempts != null) {
            for (VerificationResult attempt : attempts) {
                if (attempt != null) {
                    patterns.add(sanitize(attempt.reason()));
                }
            }
        }
        while (patterns.size() > MAX_FAILURE_PATTERNS) {
            patterns.remove(0);
        }
        this.failurePatterns.put(skill.name(), List.copyOf(patterns));
    }

    public void saveToMemory(MemorySystem memory, String skillName, VerificationResult result, long gameTime, BlockPos position) {
        if (memory == null || result == null) {
            return;
        }
        String summary = "verification:"
            + sanitize(skillName)
            + ":status=" + result.status().name().toLowerCase(Locale.ROOT)
            + ":reason=" + sanitize(result.reason())
            + ":confidence=" + (int) Math.round(result.confidence() * 100.0D);
        memory.record(
            result.status() == VerificationResult.VerificationStatus.FAIL ? MemoryEventType.EVALUATION : MemoryEventType.REFLECTION,
            summary,
            result.status() == VerificationResult.VerificationStatus.FAIL ? 3 : 2,
            Math.max(0L, gameTime),
            position
        );
    }

    public List<String> queryPastVerifications(MemorySystem memory, String skillName) {
        if (memory == null) {
            return List.of();
        }
        String normalized = sanitize(skillName);
        return memory.findRecentEvents(MemoryEventType.EVALUATION, 20).stream()
            .map(MemoryEvent::summary)
            .filter(summary -> normalize(summary).contains("verification:" + normalize(normalized)))
            .toList();
    }

    public EnvironmentSnapshot captureSnapshot(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return new EnvironmentSnapshot(BlockPos.ORIGIN, Map.of(), 0.0D, 0.0D, 0L, false, List.of(), List.of());
        }
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        return new EnvironmentSnapshot(
            companion.getBlockPos(),
            companion.getInventoryController().snapshotStoredItemCounts(),
            companion.getHealth(),
            companion.getFoodLevel(),
            companion.getWorld().getTime(),
            companion.getWorld().isRaining(),
            snapshot == null ? List.of() : snapshot.nearbyEntities(),
            snapshot == null ? List.of() : snapshot.nearbyInteractableBlocks()
        );
    }

    public SnapshotDiff compareSnapshots(EnvironmentSnapshot before, EnvironmentSnapshot after) {
        EnvironmentSnapshot safeBefore = before == null ? new EnvironmentSnapshot(BlockPos.ORIGIN, Map.of(), 0.0D, 0.0D, 0L, false, List.of(), List.of()) : before;
        EnvironmentSnapshot safeAfter = after == null ? safeBefore : after;
        Map<String, Integer> inventoryDelta = detectInventoryChanges(safeBefore.inventory(), safeAfter.inventory());
        double distanceMoved = safeBefore.position().getSquaredDistance(safeAfter.position()) <= 0.0D
            ? 0.0D
            : Math.sqrt(safeBefore.position().getSquaredDistance(safeAfter.position()));
        List<String> addedEntities = diffStrings(safeBefore.nearbyEntities(), safeAfter.nearbyEntities());
        List<String> removedEntities = diffStrings(safeAfter.nearbyEntities(), safeBefore.nearbyEntities());
        List<String> addedBlocks = diffStrings(safeBefore.nearbyBlocks(), safeAfter.nearbyBlocks());
        List<String> removedBlocks = diffStrings(safeAfter.nearbyBlocks(), safeBefore.nearbyBlocks());
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("raining_before", String.valueOf(safeBefore.isRaining()));
        metadata.put("raining_after", String.valueOf(safeAfter.isRaining()));
        metadata.put("time_delta", String.valueOf(Math.max(0L, safeAfter.gameTime() - safeBefore.gameTime())));
        String summary = "verification:diff:inventory=" + inventoryDelta.size()
            + ":move=" + (int) Math.round(distanceMoved)
            + ":blocks=" + (addedBlocks.size() + removedBlocks.size());
        return new SnapshotDiff(
            inventoryDelta,
            distanceMoved,
            safeAfter.position().getY() - safeBefore.position().getY(),
            safeAfter.health() - safeBefore.health(),
            safeAfter.hunger() - safeBefore.hunger(),
            addedEntities,
            removedEntities,
            addedBlocks,
            removedBlocks,
            metadata,
            summary
        );
    }

    public List<String> defineSuccessCriteria(CurriculumGoal goal) {
        if (goal == null) {
            return List.of("verification:criteria:none");
        }
        return switch (goal.category()) {
            case MINING -> List.of("inventory_gain", "resource_target");
            case BUILDING -> List.of("block_change", "structure_progress");
            case COMBAT -> List.of("threat_reduction", "health_budget");
            case MOVEMENT -> List.of("position_change", "route_progress");
            case CRAFTING -> List.of("inventory_gain", "material_consumed");
            default -> List.of("progress_signal");
        };
    }

    public double verifyMiningResult(SnapshotDiff diff, CurriculumGoal goal) {
        SnapshotDiff safeDiff = diff == null ? SnapshotDiff.empty() : diff;
        double gainScore = Math.min(1.0D, safeDiff.positiveInventoryGain() / Math.max(1.0D, goal == null ? 1.0D : goal.difficulty()));
        double moveScore = Math.min(1.0D, safeDiff.distanceMoved() / 6.0D);
        return clamp((gainScore * 0.7D) + (moveScore * 0.3D));
    }

    public double verifyBuildingResult(SnapshotDiff diff, CurriculumGoal goal) {
        SnapshotDiff safeDiff = diff == null ? SnapshotDiff.empty() : diff;
        double blockScore = Math.min(1.0D, safeDiff.addedBlocks().size() / Math.max(1.0D, goal == null ? 1.0D : goal.difficulty()));
        double stability = safeDiff.healthDelta() >= -2.0D ? 1.0D : 0.4D;
        return clamp((blockScore * 0.8D) + (stability * 0.2D));
    }

    public double verifyCombatResult(SnapshotDiff diff, CurriculumGoal goal) {
        SnapshotDiff safeDiff = diff == null ? SnapshotDiff.empty() : diff;
        double threatReduction = !safeDiff.removedEntities().isEmpty() ? 1.0D : (safeDiff.positiveInventoryGain() > 0.0D ? 0.6D : 0.0D);
        double healthBudget = safeDiff.healthDelta() >= -6.0D ? 1.0D : 0.2D;
        return clamp((threatReduction * 0.6D) + (healthBudget * 0.4D));
    }

    public double verifyMovementResult(SnapshotDiff diff, CurriculumGoal goal) {
        SnapshotDiff safeDiff = diff == null ? SnapshotDiff.empty() : diff;
        double distanceScore = Math.min(1.0D, safeDiff.distanceMoved() / Math.max(3.0D, goal == null ? 6.0D : goal.difficulty() * 2.0D));
        double healthBudget = safeDiff.healthDelta() >= -2.0D ? 1.0D : 0.5D;
        return clamp((distanceScore * 0.8D) + (healthBudget * 0.2D));
    }

    public double verifyCraftingResult(SnapshotDiff diff, CurriculumGoal goal) {
        SnapshotDiff safeDiff = diff == null ? SnapshotDiff.empty() : diff;
        boolean consumedMaterials = safeDiff.negativeInventoryLoss() > 0.0D;
        boolean producedOutput = safeDiff.positiveInventoryGain() > 0.0D;
        return producedOutput ? (consumedMaterials ? 1.0D : 0.7D) : 0.0D;
    }

    public double evaluatePartialSuccess(SnapshotDiff diff, CurriculumGoal goal) {
        if (goal == null) {
            return clamp(diff == null ? 0.0D : diff.positiveInventoryGain() / 4.0D);
        }
        return switch (goal.category()) {
            case MINING -> verifyMiningResult(diff, goal);
            case BUILDING -> verifyBuildingResult(diff, goal);
            case COMBAT -> verifyCombatResult(diff, goal);
            case MOVEMENT -> verifyMovementResult(diff, goal);
            case CRAFTING -> verifyCraftingResult(diff, goal);
            default -> clamp((diff == null ? 0.0D : diff.distanceMoved() / 8.0D));
        };
    }

    public List<String> detectSideEffects(SnapshotDiff diff) {
        SnapshotDiff safeDiff = diff == null ? SnapshotDiff.empty() : diff;
        List<String> effects = new ArrayList<>();
        if (safeDiff.healthDelta() < -8.0D) {
            effects.add("verification:side_effect:health_loss");
        }
        if (safeDiff.negativeInventoryLoss() > safeDiff.positiveInventoryGain() + 4.0D) {
            effects.add("verification:side_effect:inventory_loss");
        }
        if (safeDiff.removedBlocks().size() > safeDiff.addedBlocks().size() + 4) {
            effects.add("verification:side_effect:block_loss");
        }
        if (!safeDiff.addedEntities().isEmpty() && safeDiff.addedEntities().stream().anyMatch(entity -> entity.contains("hostile"))) {
            effects.add("verification:side_effect:threat_triggered");
        }
        return List.copyOf(effects);
    }

    public VerificationStats stats() {
        return new VerificationStats(
            this.totalVerifications,
            this.passCount,
            this.failCount,
            this.partialCount,
            this.consecutiveFailures,
            this.totalVerifications == 0 ? 0.0D : this.totalRetries / this.totalVerifications,
            categorySuccessRates()
        );
    }

    public List<VerificationResult> recentResults() {
        return List.copyOf(this.recentResults);
    }

    public Map<String, Integer> retryCounts() {
        return this.retryManager.snapshot();
    }

    public Map<String, List<String>> failurePatterns() {
        return Map.copyOf(this.failurePatterns);
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public Map<String, String> statusSnapshot() {
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("learning_verification_status", this.lastStatus);
        snapshot.put("learning_verification_recent", this.recentResults.isEmpty() ? "none" : this.recentResults.get(this.recentResults.size() - 1).reason());
        snapshot.put("learning_verification_failures", String.valueOf(this.failCount));
        snapshot.put("learning_verification_pass_rate", this.totalVerifications == 0 ? "0" : String.valueOf((int) Math.round((this.passCount * 100.0D) / this.totalVerifications)));
        snapshot.put("learning_verification_retrying", String.valueOf(this.pendingRetries.size()));
        return snapshot;
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtCompound serialized = this.serializer.serialize(this);
        for (String key : serialized.getKeys()) {
            nbt.put(key, Objects.requireNonNull(serialized.get(key)).copy());
        }
    }

    public void readNbt(NbtCompound nbt) {
        this.serializer.deserialize(nbt, this);
    }

    public void restoreState(
        VerificationStats stats,
        List<VerificationResult> recentResults,
        Map<String, Integer> retryCounts,
        Map<String, List<String>> failurePatterns
    ) {
        VerificationStats safeStats = stats == null ? new VerificationStats(0, 0, 0, 0, 0, 0.0D, Map.of()) : stats;
        this.totalVerifications = safeStats.totalVerifications();
        this.passCount = safeStats.passCount();
        this.failCount = safeStats.failCount();
        this.partialCount = safeStats.partialCount();
        this.consecutiveFailures = safeStats.consecutiveFailures();
        this.totalRetries = safeStats.averageRetries() * Math.max(0, this.totalVerifications);
        this.recentResults.clear();
        if (recentResults != null) {
            this.recentResults.addAll(recentResults);
        }
        this.retryManager.restore(retryCounts);
        this.failurePatterns.clear();
        if (failurePatterns != null) {
            this.failurePatterns.putAll(failurePatterns);
        }
        this.categoryCounters.clear();
        for (ErrorCategory category : ErrorCategory.values()) {
            double rate = safeStats.categorySuccessRates().getOrDefault(category, 0.0D);
            int attempts = safeStats.totalVerifications() == 0 ? 0 : 1;
            int successes = rate >= 0.5D ? attempts : 0;
            this.categoryCounters.put(category, new int[]{attempts, successes});
        }
    }

    public void checkConsecutiveFailures(AutoCurriculumEngine curriculum) {
        if (this.consecutiveFailures < CONSECUTIVE_FAIL_ALERT || curriculum == null) {
            return;
        }
        curriculum.requestDifficultyDown("verification:consecutive_failure");
        this.lastStatus = "verification:alert:consecutive_failure";
    }

    public void feedbackToCurriculum(VerificationResult result, AutoCurriculumEngine curriculum) {
        if (result == null || curriculum == null) {
            return;
        }
        CurriculumGoal goal = curriculum.currentGoal();
        if (goal == null) {
            return;
        }
        if (result.status() == VerificationResult.VerificationStatus.PASS) {
            curriculum.recordCompletion(goal, true, 0L);
            curriculum.selectNextGoal();
        } else if (result.status() == VerificationResult.VerificationStatus.PARTIAL) {
            curriculum.recordCompletion(goal.withStatus(CurriculumGoal.GoalStatus.SKIPPED), false, 0L);
            curriculum.requestDifficultyDown("verification:partial");
        } else {
            curriculum.recordCompletion(goal, false, 0L);
            curriculum.requestDifficultyDown("verification:fail");
        }
    }

    public void tick(
        CompanionEntity companion,
        SkillLibrary skillLibrary,
        AutoCurriculumEngine curriculum,
        CodeGenerationEngine codeGenerationEngine
    ) {
        if (companion == null || companion.getWorld() == null || skillLibrary == null) {
            return;
        }
        long gameTime = companion.getWorld().getTime();
        if (this.lastTick != Long.MIN_VALUE && gameTime - this.lastTick < TICK_INTERVAL) {
            return;
        }
        this.lastTick = gameTime;
        processPendingRetries(companion, skillLibrary, curriculum, codeGenerationEngine);
        for (dev.aicompanion.mod.task.skill.SkillExecutor.SkillExecutionLog log : skillLibrary.executor().executionLogs()) {
            String fingerprint = executionFingerprint(log);
            if (this.processedExecutions.contains(fingerprint)) {
                continue;
            }
            markProcessed(fingerprint);
            SkillRecord skill = skillLibrary.retrieve(log.skillName());
            if (skill == null) {
                continue;
            }
            SkillExecutionResult result = new SkillExecutionResult(log.success(), log.output(), log.error(), log.durationMs(), log.stateChanges());
            VerificationResult verification = verify(result, curriculum == null ? null : curriculum.currentGoal(), companion);
            SkillRecord reinforced = reinforceSkill(skill, verification);
            skillLibrary.registry().register(reinforced);
            saveToMemory(companion.getMemorySystem(), skill.name(), verification, gameTime, companion.getBlockPos());
            feedbackToCurriculum(verification, curriculum);
            if (verification.status() == VerificationResult.VerificationStatus.FAIL && this.retryManager.canRetry(skill.name())) {
                scheduleRetry(skill, verification, codeGenerationEngine);
            } else if (verification.status() == VerificationResult.VerificationStatus.FAIL) {
                learnFromGiveUp(skill, List.of(verification));
            } else {
                this.retryManager.reset(skill.name());
            }
        }
        checkConsecutiveFailures(curriculum);
    }

    public static Map<ErrorCategory, Double> deserializeCategoryRates(NbtCompound nbt) {
        Map<ErrorCategory, Double> rates = new EnumMap<>(ErrorCategory.class);
        if (nbt == null) {
            return rates;
        }
        for (String key : nbt.getKeys()) {
            try {
                rates.put(ErrorCategory.valueOf(key), nbt.getDouble(key));
            } catch (RuntimeException ignored) {
                // Ignore unknown categories from older saves.
            }
        }
        return rates;
    }

    private void processPendingRetries(
        CompanionEntity companion,
        SkillLibrary skillLibrary,
        AutoCurriculumEngine curriculum,
        CodeGenerationEngine codeGenerationEngine
    ) {
        long now = System.currentTimeMillis();
        while (!this.pendingRetries.isEmpty() && this.pendingRetries.peekFirst().readyAtMs() <= now) {
            PendingRetry pending = this.pendingRetries.removeFirst();
            SkillRecord current = skillLibrary.retrieve(pending.skillName());
            if (current == null) {
                continue;
            }
            String fixedCode = codeGenerationEngine != null
                ? codeGenerationEngine.fixCode(current.code(), SkillExecutionResult.failure(pending.result().reason(), 0L, Map.of()), pending.result().envFeedback())
                : requestCodeFix(current, pending.result());
            skillLibrary.versionManager().update(current.name(), fixedCode);
            Map<String, Object> executionContext = codeGenerationEngine == null
                ? skillLibrary.executor().buildContext(companion)
                : codeGenerationEngine.collectContext(companion);
            SkillExecutionResult retried = skillLibrary.execute(current.name(), executionContext);
            VerificationResult verification = verify(retried, curriculum == null ? null : curriculum.currentGoal(), companion);
            SkillRecord refreshed = skillLibrary.retrieve(current.name());
            if (refreshed != null) {
                skillLibrary.registry().register(reinforceSkill(refreshed, verification));
            }
            saveToMemory(companion.getMemorySystem(), current.name(), verification, companion.getWorld().getTime(), companion.getBlockPos());
            feedbackToCurriculum(verification, curriculum);
            if (verification.status() == VerificationResult.VerificationStatus.FAIL && this.retryManager.canRetry(current.name())) {
                List<VerificationResult> attempts = new ArrayList<>(pending.attempts());
                attempts.add(verification);
                scheduleRetry(current, verification, codeGenerationEngine, attempts);
            } else if (verification.status() == VerificationResult.VerificationStatus.FAIL) {
                List<VerificationResult> attempts = new ArrayList<>(pending.attempts());
                attempts.add(verification);
                learnFromGiveUp(current, attempts);
            } else {
                this.retryManager.reset(current.name());
            }
        }
    }

    private void scheduleRetry(SkillRecord skill, VerificationResult verification, CodeGenerationEngine codeGenerationEngine) {
        scheduleRetry(skill, verification, codeGenerationEngine, List.of(verification));
    }

    private void scheduleRetry(
        SkillRecord skill,
        VerificationResult verification,
        CodeGenerationEngine codeGenerationEngine,
        List<VerificationResult> attempts
    ) {
        if (skill == null || verification == null) {
            return;
        }
        int attemptNumber = this.retryManager.registerAttempt(skill.name());
        this.totalRetries += 1.0D;
        long readyAt = System.currentTimeMillis() + getRetryDelay(attemptNumber);
        this.pendingRetries.addLast(new PendingRetry(skill.name(), verification, readyAt, List.copyOf(attempts)));
        this.lastStatus = "verification:retry:scheduled:skill=" + skill.name() + ":attempt=" + attemptNumber;
        if (codeGenerationEngine != null && analyzeFailureCause(verification) == FailureCause.CODE_BUG) {
            codeGenerationEngine.requestGeneration("repair " + skill.name(), Map.of("failed_skill", skill.name(), "skill_library", codeGenerationEngine.skillLibrary()));
        }
    }

    private void recordVerification(VerificationResult result, ErrorCategory category) {
        this.totalVerifications++;
        if (result.status() == VerificationResult.VerificationStatus.PASS) {
            this.passCount++;
            this.consecutiveFailures = 0;
        } else if (result.status() == VerificationResult.VerificationStatus.FAIL) {
            this.failCount++;
            this.consecutiveFailures++;
        } else {
            this.partialCount++;
            this.consecutiveFailures = 0;
        }
        int[] counts = this.categoryCounters.computeIfAbsent(category == null ? ErrorCategory.UNKNOWN : category, ignored -> new int[2]);
        counts[0]++;
        if (result.status() == VerificationResult.VerificationStatus.PASS) {
            counts[1]++;
        } else if (result.status() == VerificationResult.VerificationStatus.PARTIAL) {
            counts[1] += 0;
        }
        this.recentResults.add(result);
        while (this.recentResults.size() > MAX_RECENT_RESULTS) {
            this.recentResults.remove(0);
        }
        this.lastStatus = result.reason();
    }

    private VerificationResult applyGoalProgress(VerificationResult judged, SnapshotDiff diff, CurriculumGoal goal) {
        if (judged == null) {
            return new VerificationResult(VerificationResult.VerificationStatus.FAIL, 0.0D, "verification:missing", EnvironmentFeedback.empty(), ErrorAnalysis.none(), LlmEvaluation.none());
        }
        if (goal == null) {
            return judged;
        }
        double progress = evaluatePartialSuccess(diff, goal);
        List<String> sideEffects = detectSideEffects(diff);
        if (judged.status() == VerificationResult.VerificationStatus.FAIL && progress >= PARTIAL_SUCCESS_THRESHOLD) {
            return new VerificationResult(
                VerificationResult.VerificationStatus.PARTIAL,
                Math.max(judged.confidence(), progress),
                judged.reason() + ":progress=" + (int) Math.round(progress * 100.0D),
                judged.envFeedback(),
                judged.errorAnalysis(),
                judged.llmEval()
            );
        }
        if (!sideEffects.isEmpty() && judged.status() == VerificationResult.VerificationStatus.PASS) {
            return new VerificationResult(
                VerificationResult.VerificationStatus.PARTIAL,
                judged.confidence() * 0.8D,
                judged.reason() + ":side_effect=" + sideEffects.get(0),
                judged.envFeedback(),
                judged.errorAnalysis(),
                judged.llmEval()
            );
        }
        return judged;
    }

    private EnvironmentFeedback alignGoalFeedback(EnvironmentFeedback feedback, CurriculumGoal goal) {
        if (feedback == null || goal == null) {
            return feedback == null ? EnvironmentFeedback.empty() : feedback;
        }
        SnapshotDiff diff = feedback.snapshotDiff();
        return switch (goal.category()) {
            case MINING -> feedback.withInventory(Math.max(feedback.inventoryMatchScore(), verifyMiningResult(diff, goal)));
            case BUILDING -> feedback.withBlock(Math.max(feedback.blockMatchScore(), verifyBuildingResult(diff, goal)));
            case COMBAT -> feedback.withHealth(Math.max(feedback.healthMatchScore(), verifyCombatResult(diff, goal)));
            case MOVEMENT -> feedback.withPosition(Math.max(feedback.positionMatchScore(), verifyMovementResult(diff, goal)));
            case CRAFTING -> feedback.withInventory(Math.max(feedback.inventoryMatchScore(), verifyCraftingResult(diff, goal)));
            default -> feedback;
        };
    }

    private EnvironmentSnapshot snapshotFromState(Map<String, Object> beforeState, EnvironmentSnapshot fallback) {
        Map<String, Object> safeState = beforeState == null ? Map.of() : beforeState;
        EnvironmentSnapshot safeFallback = fallback == null
            ? new EnvironmentSnapshot(BlockPos.ORIGIN, Map.of(), 0.0D, 0.0D, 0L, false, List.of(), List.of())
            : fallback;
        BlockPos position = firstBlockPos(safeState.get("before_position"), safeState.get("position"), safeFallback.position());
        Map<String, Integer> inventory = firstInventory(safeState.get("before_inventory_items"), safeState.get("inventory_items"), safeFallback.inventory());
        double health = safeState.containsKey("before_health") ? parseDouble(safeState.get("before_health"), safeFallback.health()) : safeFallback.health();
        double hunger = safeState.containsKey("before_hunger") ? parseDouble(safeState.get("before_hunger"), safeFallback.hunger()) : safeFallback.hunger();
        List<String> entities = firstStringList(safeState.get("nearby_entities"), safeFallback.nearbyEntities());
        List<String> blocks = firstStringList(safeState.get("nearby_blocks"), safeFallback.nearbyBlocks());
        return new EnvironmentSnapshot(position, inventory, health, hunger, safeFallback.gameTime(), safeFallback.isRaining(), entities, blocks);
    }

    private Map<ErrorCategory, Double> categorySuccessRates() {
        Map<ErrorCategory, Double> rates = new EnumMap<>(ErrorCategory.class);
        for (Map.Entry<ErrorCategory, int[]> entry : this.categoryCounters.entrySet()) {
            int attempts = entry.getValue()[0];
            int successes = entry.getValue()[1];
            rates.put(entry.getKey(), attempts <= 0 ? 0.0D : successes / (double) attempts);
        }
        return rates;
    }

    private void markProcessed(String fingerprint) {
        this.processedExecutions.addLast(fingerprint);
        while (this.processedExecutions.size() > MAX_TRACKED_EXECUTIONS) {
            this.processedExecutions.removeFirst();
        }
    }

    private static String executionFingerprint(dev.aicompanion.mod.task.skill.SkillExecutor.SkillExecutionLog log) {
        return sanitize(log.skillName()) + ":" + log.timestamp() + ":" + sanitize(log.error()) + ":" + sanitize(log.output());
    }

    private static List<String> diffStrings(List<String> before, List<String> after) {
        List<String> safeBefore = before == null ? List.of() : before;
        List<String> safeAfter = after == null ? List.of() : after;
        LinkedHashMap<String, Integer> counts = new LinkedHashMap<>();
        for (String entry : safeBefore) {
            counts.merge(normalize(entry), 1, Integer::sum);
        }
        List<String> added = new ArrayList<>();
        for (String entry : safeAfter) {
            String normalized = normalize(entry);
            int remaining = counts.getOrDefault(normalized, 0);
            if (remaining > 0) {
                counts.put(normalized, remaining - 1);
            } else if (!normalized.isBlank()) {
                added.add(normalized);
            }
        }
        return List.copyOf(added);
    }

    private static String directionCode(int dx, int dz) {
        if (Math.abs(dx) <= Math.abs(dz)) {
            return dz < 0 ? "north" : dz > 0 ? "south" : "center";
        }
        return dx < 0 ? "west" : "east";
    }

    private static void prependIfMissing(List<String> lines, String line) {
        if (lines.stream().noneMatch(existing -> existing.equals(line))) {
            lines.add(0, line);
        }
    }

    private static void appendIfMissing(List<String> lines, String line) {
        if (lines.stream().noneMatch(existing -> existing.equals(line))) {
            lines.add(line);
        }
    }

    private static void trimRepeatedCalls(List<String> lines) {
        Set<String> seenCalls = new LinkedHashSet<>();
        lines.removeIf(line -> line.startsWith("call:") && !seenCalls.add(line));
    }

    private static BlockPos firstBlockPos(Object primary, Object fallback, BlockPos defaultValue) {
        BlockPos resolved = blockPos(primary);
        if (resolved != null) {
            return resolved;
        }
        resolved = blockPos(fallback);
        return resolved == null ? defaultValue : resolved;
    }

    private static Map<String, Integer> firstInventory(Object primary, Object fallback, Map<String, Integer> defaultValue) {
        Map<String, Integer> resolved = castInventory(primary);
        if (!resolved.isEmpty()) {
            return resolved;
        }
        resolved = castInventory(fallback);
        return resolved.isEmpty() ? defaultValue : resolved;
    }

    private static List<String> firstStringList(Object raw, List<String> defaultValue) {
        if (raw instanceof List<?> list) {
            return list.stream().filter(Objects::nonNull).map(String::valueOf).toList();
        }
        return defaultValue == null ? List.of() : defaultValue;
    }

    private static Map<String, Integer> castInventory(Object raw) {
        if (!(raw instanceof Map<?, ?> map)) {
            return Map.of();
        }
        LinkedHashMap<String, Integer> inventory = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) {
                continue;
            }
            inventory.put(String.valueOf(entry.getKey()), parseInt(entry.getValue(), 0));
        }
        return Map.copyOf(inventory);
    }

    private static BlockPos blockPos(Object raw) {
        if (raw instanceof BlockPos pos) {
            return pos.toImmutable();
        }
        if (raw instanceof String text) {
            String[] tokens = text.split(",");
            if (tokens.length == 3) {
                return new BlockPos(parseInt(tokens[0], 0), parseInt(tokens[1], 0), parseInt(tokens[2], 0));
            }
        }
        return null;
    }

    private static int parseInt(Object raw, int fallback) {
        try {
            return Integer.parseInt(String.valueOf(raw));
        } catch (RuntimeException exception) {
            return fallback;
        }
    }

    private static double parseDouble(Object raw, double fallback) {
        try {
            return Double.parseDouble(String.valueOf(raw));
        } catch (RuntimeException exception) {
            return fallback;
        }
    }

    private static String sanitize(String value) {
        return value == null ? "" : value.trim().replace(' ', '_');
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static double clamp(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }
}
