package dev.aicompanion.mod.dialogue.codegen;

import dev.aicompanion.mod.config.CompanionConfig;
import dev.aicompanion.mod.dialogue.DialogueIntent;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.dialogue.skill.CompositeSkill;
import dev.aicompanion.mod.dialogue.skill.Skill;
import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import dev.aicompanion.mod.dialogue.skill.SkillContext;
import dev.aicompanion.mod.dialogue.skill.SkillLibrary;
import dev.aicompanion.mod.dialogue.skill.SkillResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public final class CodeGenerator {
    public static final String CODE_GEN_MODEL = "gpt-4o-mini";
    public static final int MAX_FIX_ATTEMPTS = 2;
    public static final int CODE_CACHE_SIZE = 100;
    public static final int DAILY_BUDGET_CENTS = 50;
    public static final double SKILL_MATCH_THRESHOLD = 0.8D;
    public static final double MIN_QUALITY_SCORE = 0.6D;
    public static final int MAX_HISTORY = 100;
    public static final int MAX_STEPS = 5;
    public static final int SAFE_MODE_RANGE = 32;
    public static final int SAFE_MODE_GRADUATIONS = 3;
    public static final int MAX_LOG_ENTRIES = 200;

    private final CodeValidator validator = new CodeValidator();
    private final CodeExecutor executor = new CodeExecutor();
    private final Map<String, CacheEntry> cache = new LinkedHashMap<>();
    private final Deque<CodeHistoryEntry> history = new ArrayDeque<>();
    private final Map<String, Integer> safeModeSuccesses = new LinkedHashMap<>();
    private final Map<String, CompletableFuture<GeneratedExecution>> runningExecutions = new LinkedHashMap<>();
    private int dailyCostCents;
    private String lastStatus = "dialogue:codegen:idle";
    private String lastTask = "none";

    public GeneratedCode generateCode(String situation, String objective) {
        String normalizedTask = normalizeTask(situation, objective);
        this.lastTask = normalizedTask;
        if (!isEnabled()) {
            this.lastStatus = "dialogue:codegen:disabled";
            return invalidCode();
        }
        CacheEntry cached = this.cache.get(normalizedTask);
        if (cached != null) {
            this.lastStatus = "dialogue:codegen:cache_hit:" + sanitize(normalizedTask);
            return cached.generatedCode();
        }
        String source = templateForSituation(situation, objective);
        GeneratedCode generatedCode = new GeneratedCode(source, "execute", inferRequiredItems(source), inferRequiredTools(source), false);
        CodeValidator.ValidationResult validation = this.validator.validate(generatedCode);
        double quality = qualityScore(generatedCode);
        int attempts = 0;
        GeneratedCode candidate = new GeneratedCode(generatedCode.sourceCode(), generatedCode.methodName(), generatedCode.requiredItems(), generatedCode.requiredTools(), validation.valid());
        while ((!validation.valid() || quality < MIN_QUALITY_SCORE) && attempts < MAX_FIX_ATTEMPTS) {
            candidate = repairGeneratedCode(candidate, validation.summary(), situation, objective);
            validation = this.validator.validate(candidate);
            quality = qualityScore(candidate);
            attempts++;
        }
        rememberCache(normalizedTask, candidate);
        rememberHistory(new CodeHistoryEntry(normalizedTask, candidate.validated(), quality, attempts, "generate"));
        this.dailyCostCents = Math.min(DAILY_BUDGET_CENTS, this.dailyCostCents + estimateCostCents(candidate.sourceCode()));
        this.lastStatus = candidate.validated()
            ? "dialogue:codegen:generated:" + sanitize(normalizedTask)
            : "dialogue:codegen:invalid:" + sanitize(normalizedTask);
        return candidate;
    }

    public Optional<SkillResult> triggerForIntent(CompanionEntity companion, SkillLibrary skillLibrary, DialogueIntent intent, String message) {
        if (companion == null || skillLibrary == null || intent == null || !shouldGenerate(intent, message)) {
            return Optional.empty();
        }
        String task = normalizeTask(intent.intentFamily().orElse("dialogue"), intent.subaction().orElse("general"));
        List<Skill> matches = skillLibrary.searchSimilar(task, SKILL_MATCH_THRESHOLD);
        if (!matches.isEmpty()) {
            SkillResult result = skillLibrary.executeSkill(matches.get(0).getName(), companion, buildContext(companion, intent, message));
            this.lastStatus = "dialogue:codegen:skill_match:" + sanitize(matches.get(0).getName());
            return Optional.of(result);
        }
        GeneratedCode generatedCode = generateCode(message, task);
        if (!generatedCode.validated()) {
            return Optional.empty();
        }
        DynamicSkill dynamicSkill = toDynamicSkill(task, generatedCode, skillLibrary);
        skillLibrary.registerSkill(dynamicSkill);
        String executionId = companion.getUuidAsString() + ":" + System.nanoTime();
        CompletableFuture<SkillResult> future = this.executor.executeAsync(generatedCode, companion, skillLibrary, buildContext(companion, intent, message));
        this.runningExecutions.put(executionId, future.thenApply(result -> new GeneratedExecution(dynamicSkill, result)));
        trimExecutions();
        companion.getBehaviorSettings().setLastDialogueReply(ResponseTemplateLoader.get("instant_ack", "dialogue:codegen:queued"));
        this.lastStatus = "dialogue:codegen:queued:" + sanitize(task);
        return Optional.empty();
    }

    public void tick(CompanionEntity companion, SkillLibrary skillLibrary) {
        if (companion == null || skillLibrary == null || this.runningExecutions.isEmpty()) {
            return;
        }
        java.util.Iterator<Map.Entry<String, CompletableFuture<GeneratedExecution>>> iterator = this.runningExecutions.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, CompletableFuture<GeneratedExecution>> entry = iterator.next();
            CompletableFuture<GeneratedExecution> future = entry.getValue();
            if (!future.isDone()) {
                continue;
            }
            GeneratedExecution execution;
            try {
                execution = future.join();
            } catch (RuntimeException exception) {
                this.lastStatus = "dialogue:codegen:execution_exception";
                iterator.remove();
                continue;
            }
            iterator.remove();
            if (execution == null) {
                continue;
            }
            if (execution.result().success()) {
                incrementSafeMode(execution.skill().getName());
            }
            rememberHistory(new CodeHistoryEntry(execution.skill().getName(), execution.result().success(), execution.result().success() ? 1.0D : 0.0D, 0, "execute"));
            companion.getBehaviorSettings().setLastWorkCycleSummary(execution.result().statusCode());
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                execution.result().statusCode(),
                execution.result().success() ? 2 : 4,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
        }
    }

    public Map<String, String> statusSnapshot() {
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("dialogue_codegen_status", this.lastStatus);
        snapshot.put("dialogue_codegen_cache", String.valueOf(this.cache.size()));
        snapshot.put("dialogue_codegen_last_task", sanitize(this.lastTask));
        snapshot.put("dialogue_codegen_budget", String.valueOf(this.dailyCostCents));
        return snapshot;
    }

    public List<String> recentContextCodes(int limit) {
        int max = Math.max(1, limit);
        List<String> codes = new ArrayList<>();
        codes.add(this.lastStatus);
        codes.add("dialogue:codegen:cache=" + this.cache.size());
        codes.add("dialogue:codegen:budget=" + this.dailyCostCents);
        this.history.stream().limit(max).forEach(entry ->
            codes.add("dialogue:codegen:recent=" + sanitize(entry.task()) + ":" + (entry.success() ? "success" : "fail"))
        );
        return codes.stream().distinct().limit(max + 3L).toList();
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putString("LastStatus", this.lastStatus);
        nbt.putString("LastTask", this.lastTask);
        nbt.putInt("DailyCostCents", this.dailyCostCents);
        NbtList cacheList = new NbtList();
        this.cache.values().forEach(entry -> {
            NbtCompound record = new NbtCompound();
            record.putString("Key", entry.key());
            record.putString("SourceCode", entry.generatedCode().sourceCode());
            record.putString("MethodName", entry.generatedCode().methodName());
            record.putBoolean("Validated", entry.generatedCode().validated());
            cacheList.add(record);
        });
        nbt.put("Cache", cacheList);
        NbtList historyList = new NbtList();
        this.history.forEach(entry -> {
            NbtCompound record = new NbtCompound();
            record.putString("Task", entry.task());
            record.putBoolean("Success", entry.success());
            record.putDouble("Quality", entry.quality());
            record.putInt("Attempts", entry.attempts());
            record.putString("Stage", entry.stage());
            historyList.add(record);
        });
        nbt.put("History", historyList);
    }

    public void readNbt(NbtCompound nbt) {
        this.cache.clear();
        this.history.clear();
        this.safeModeSuccesses.clear();
        if (nbt == null) {
            this.lastStatus = "dialogue:codegen:idle";
            this.lastTask = "none";
            this.dailyCostCents = 0;
            return;
        }
        this.lastStatus = nbt.getString("LastStatus");
        this.lastTask = nbt.getString("LastTask");
        this.dailyCostCents = nbt.getInt("DailyCostCents");
        if (nbt.contains("Cache", NbtElement.LIST_TYPE)) {
            NbtList cacheList = nbt.getList("Cache", NbtElement.COMPOUND_TYPE);
            for (int index = 0; index < cacheList.size(); index++) {
                NbtCompound record = cacheList.getCompound(index);
                GeneratedCode generatedCode = new GeneratedCode(record.getString("SourceCode"), record.getString("MethodName"), List.of(), List.of(), record.getBoolean("Validated"));
                this.cache.put(record.getString("Key"), new CacheEntry(record.getString("Key"), generatedCode));
            }
        }
        if (nbt.contains("History", NbtElement.LIST_TYPE)) {
            NbtList historyList = nbt.getList("History", NbtElement.COMPOUND_TYPE);
            for (int index = 0; index < historyList.size(); index++) {
                NbtCompound record = historyList.getCompound(index);
                this.history.addLast(new CodeHistoryEntry(
                    record.getString("Task"),
                    record.getBoolean("Success"),
                    record.getDouble("Quality"),
                    record.getInt("Attempts"),
                    record.getString("Stage")
                ));
            }
        }
    }

    private boolean isEnabled() {
        return CompanionConfig.get().isDynamicCodeGenerationEnabled() && this.dailyCostCents < DAILY_BUDGET_CENTS;
    }

    private boolean shouldGenerate(DialogueIntent intent, String message) {
        if (!isEnabled()) {
            return false;
        }
        if (intent.unsupportedReason().isPresent() || intent.clarificationRequired() || intent.confidence() < 0.55D) {
            return true;
        }
        String normalized = message == null ? "" : message.trim().toLowerCase(Locale.ROOT);
        return normalized.length() > 24 && intent.generatedReply().isEmpty();
    }

    private DynamicSkill toDynamicSkill(String task, GeneratedCode generatedCode, SkillLibrary skillLibrary) {
        String normalizedTask = sanitize(task);
        return new DynamicSkill(
            "dynamic_" + normalizedTask,
            "dynamic_" + normalizedTask,
            inferCategory(task),
            1,
            generatedCode.sourceCode(),
            this.executor,
            skillLibrary
        );
    }

    private static SkillContext buildContext(CompanionEntity companion, DialogueIntent intent, String message) {
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("message", message == null ? "" : message);
        parameters.put("intent_family", intent.intentFamily().orElse("general"));
        parameters.put("subaction", intent.subaction().orElse("general"));
        parameters.put("confidence", intent.confidence());
        return new SkillContext(
            companion,
            companion == null ? null : companion.getOwnerPlayer(),
            companion == null ? null : companion.getTarget(),
            companion == null ? null : companion.getBlockPos(),
            List.of(),
            parameters,
            companion == null || companion.getWorld() == null ? 0L : companion.getWorld().getTime()
        );
    }

    private GeneratedCode repairGeneratedCode(GeneratedCode generatedCode, String error, String situation, String objective) {
        String repaired = templateForSituation(error + ":" + situation, objective);
        CodeValidator.ValidationResult validation = this.validator.validate(new GeneratedCode(repaired, "execute", inferRequiredItems(repaired), inferRequiredTools(repaired), false));
        return new GeneratedCode(repaired, "execute", inferRequiredItems(repaired), inferRequiredTools(repaired), validation.valid());
    }

    private String templateForSituation(String situation, String objective) {
        String normalizedSituation = sanitize(situation);
        String normalizedObjective = sanitize(objective);
        String skill = normalizedSituation.contains("combat") || normalizedObjective.contains("combat")
            ? "combat_support"
            : normalizedSituation.contains("danger") || normalizedObjective.contains("warning")
                ? "danger_warning"
                : "status_report";
        return String.join(
            "\n",
            "public SkillResult execute(SkillContext context) {",
            "    status(\"dialogue:codegen:stage=" + normalizedObjective + "\");",
            "    setOutput(\"objective\", \"" + normalizedObjective + "\");",
            "    setOutput(\"situation\", \"" + normalizedSituation + "\");",
            "    callSkill(\"" + skill + "\");",
            "    return SkillResult.success(\"dialogue:codegen:success:" + normalizedObjective + "\");",
            "}"
        );
    }

    private static List<String> inferRequiredItems(String source) {
        List<String> required = new ArrayList<>();
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("requireItem\\(\"([^\"]+)\"").matcher(source == null ? "" : source);
        while (matcher.find()) {
            required.add(matcher.group(1));
        }
        return List.copyOf(required);
    }

    private static List<String> inferRequiredTools(String source) {
        List<String> required = new ArrayList<>();
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("callSkill\\(\"([^\"]+)\"").matcher(source == null ? "" : source);
        while (matcher.find()) {
            required.add(matcher.group(1));
        }
        return List.copyOf(required);
    }

    private double qualityScore(GeneratedCode generatedCode) {
        if (generatedCode == null || generatedCode.sourceCode().isBlank()) {
            return 0.0D;
        }
        int lines = generatedCode.sourceCode().split("\\R").length;
        double lineScore = Math.min(1.0D, lines / 8.0D);
        double structureScore = generatedCode.sourceCode().contains("callSkill(") ? 0.3D : 0.1D;
        double validationScore = generatedCode.validated() ? 0.3D : 0.0D;
        return Math.min(1.0D, lineScore * 0.4D + structureScore + validationScore);
    }

    private void rememberCache(String key, GeneratedCode generatedCode) {
        this.cache.put(key, new CacheEntry(key, generatedCode));
        while (this.cache.size() > CODE_CACHE_SIZE) {
            String oldest = this.cache.keySet().iterator().next();
            this.cache.remove(oldest);
        }
    }

    private void rememberHistory(CodeHistoryEntry entry) {
        this.history.addFirst(entry);
        while (this.history.size() > MAX_HISTORY) {
            this.history.removeLast();
        }
    }

    private void trimExecutions() {
        while (this.runningExecutions.size() > 16) {
            String oldest = this.runningExecutions.keySet().iterator().next();
            this.runningExecutions.remove(oldest);
        }
    }

    private void incrementSafeMode(String skillName) {
        this.safeModeSuccesses.merge(skillName, 1, Integer::sum);
        int successes = this.safeModeSuccesses.getOrDefault(skillName, 0);
        if (successes >= SAFE_MODE_GRADUATIONS) {
            this.lastStatus = "dialogue:codegen:safe_mode_graduated:" + sanitize(skillName);
        }
    }

    private static int estimateCostCents(String source) {
        int length = source == null ? 0 : source.length();
        return Math.max(1, Math.min(5, length / 120));
    }

    private static GeneratedCode invalidCode() {
        return new GeneratedCode("", "execute", List.of(), List.of(), false);
    }

    private static SkillCategory inferCategory(String task) {
        String normalized = task == null ? "" : task.toLowerCase(Locale.ROOT);
        if (normalized.contains("combat") || normalized.contains("attack") || normalized.contains("danger")) {
            return SkillCategory.COMBAT;
        }
        if (normalized.contains("chat") || normalized.contains("dialogue") || normalized.contains("talk")) {
            return SkillCategory.DIALOGUE;
        }
        return SkillCategory.UTILITY;
    }

    private static String normalizeTask(String situation, String objective) {
        String left = situation == null ? "" : situation.trim();
        String right = objective == null ? "" : objective.trim();
        String combined = (left + ":" + right).toLowerCase(Locale.ROOT);
        return combined.isBlank() ? "general" : combined;
    }

    private static String sanitize(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9:_-]+", "_");
    }

    private record CacheEntry(String key, GeneratedCode generatedCode) {
    }

    private record CodeHistoryEntry(String task, boolean success, double quality, int attempts, String stage) {
    }

    private record GeneratedExecution(DynamicSkill skill, SkillResult result) {
    }
}
