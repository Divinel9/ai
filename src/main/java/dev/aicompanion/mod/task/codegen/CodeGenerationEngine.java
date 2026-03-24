package dev.aicompanion.mod.task.codegen;

import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.dialogue.RegistryLexicon;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.skill.SkillExecutionResult;
import dev.aicompanion.mod.task.skill.SkillExecutor;
import dev.aicompanion.mod.task.skill.SkillLibrary;
import dev.aicompanion.mod.task.skill.SkillRecord;
import dev.aicompanion.mod.task.skill.SkillRegistry;
import dev.aicompanion.mod.task.skill.SkillValidator;
import dev.aicompanion.mod.task.verification.SelfVerificationEngine;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.biome.Biome;

public final class CodeGenerationEngine {
    public static final int MAX_REFERENCE_SKILLS = 3;
    public static final String CODE_GEN_MODEL = "gpt-4o-mini";
    public static final double CODE_GEN_TEMPERATURE = 0.2D;
    public static final long SANDBOX_TIMEOUT_MS = 30000L;
    public static final int SANDBOX_MEMORY_MB = 64;
    public static final int MAX_CODE_GEN_RETRIES = 3;
    public static final int CACHE_MAX_SIZE = 100;
    public static final long CACHE_TTL_MS = 3600000L;
    public static final double HOURLY_COST_LIMIT = 0.50D;
    public static final double DAILY_COST_LIMIT = 5.00D;
    public static final double MIN_QUALITY_SCORE = 0.5D;
    public static final int MAX_GEN_LOGS = 100;
    public static final long TICK_INTERVAL = 20L;
    private static final Pattern CODE_BLOCK_PATTERN = Pattern.compile("```(?:java)?\\s*(.*?)```", Pattern.DOTALL);
    private static final Set<String> EXTRA_FORBIDDEN = Set.of("system.exit", "runtime.exec", "java.io.", "java.nio.", "socket", "httpclient");

    public record CachedCode(String code, long createdAt) {
    }

    public record CodeGenerationLog(
        String taskDescription,
        String prompt,
        String resultCode,
        double cost,
        boolean success,
        long tick
    ) {
    }

    public record CostTracker(double hourlyCost, double dailyCost, long hourlyWindowStartedAt, long dailyWindowStartedAt) {
        public CostTracker {
            hourlyCost = Math.max(0.0D, hourlyCost);
            dailyCost = Math.max(0.0D, dailyCost);
            hourlyWindowStartedAt = Math.max(0L, hourlyWindowStartedAt);
            dailyWindowStartedAt = Math.max(0L, dailyWindowStartedAt);
        }

        public CostTracker recordCost(double cost, long now) {
            long safeNow = Math.max(0L, now);
            double nextHourly = this.hourlyCost;
            double nextDaily = this.dailyCost;
            long nextHourlyStart = this.hourlyWindowStartedAt <= 0L ? safeNow : this.hourlyWindowStartedAt;
            long nextDailyStart = this.dailyWindowStartedAt <= 0L ? safeNow : this.dailyWindowStartedAt;
            if (safeNow - nextHourlyStart >= 3600000L) {
                nextHourly = 0.0D;
                nextHourlyStart = safeNow;
            }
            if (safeNow - nextDailyStart >= 86400000L) {
                nextDaily = 0.0D;
                nextDailyStart = safeNow;
            }
            return new CostTracker(nextHourly + cost, nextDaily + cost, nextHourlyStart, nextDailyStart);
        }

        public boolean exceedsLimit() {
            return this.hourlyCost > HOURLY_COST_LIMIT || this.dailyCost > DAILY_COST_LIMIT;
        }
    }

    private record GenerationRequest(String taskDescription, Map<String, Object> context) {
    }

    private final SkillValidator validator = new SkillValidator();
    private final CodeGenNbtSerializer serializer = new CodeGenNbtSerializer();
    private final Map<String, CachedCode> codeCache = new LinkedHashMap<>();
    private final Map<String, String> codeTemplates = new LinkedHashMap<>();
    private final Map<String, CompletableFuture<GeneratedCode>> runningRequests = new ConcurrentHashMap<>();
    private final Deque<GenerationRequest> requestQueue = new ArrayDeque<>();
    private final List<CodeGenerationLog> logs = new ArrayList<>();
    private CostTracker costTracker = new CostTracker(0.0D, 0.0D, 0L, 0L);
    private SkillLibrary skillLibrary;
    private CompanionEntity companion;
    private long lastTick = Long.MIN_VALUE;
    private String lastStatus = "codegen:idle";
    private String lastTaskDescription = "";

    public CodeGenerationEngine() {
        this.codeTemplates.put("mining", getMiningTemplate());
        this.codeTemplates.put("building", getBuildingTemplate());
        this.codeTemplates.put("combat", getCombatTemplate());
        this.codeTemplates.put("crafting", getCraftingTemplate());
        this.codeTemplates.put("default", defaultTemplate("task"));
    }

    public void attach(CompanionEntity companion, SkillLibrary skillLibrary) {
        this.companion = companion;
        this.skillLibrary = skillLibrary;
    }

    public SkillLibrary skillLibrary() {
        return this.skillLibrary;
    }

    public GeneratedCode generate(String taskDescription, Map<String, Object> context) {
        Map<String, Object> safeContext = new LinkedHashMap<>(context == null ? Map.of() : context);
        String normalizedTask = normalizeTask(taskDescription);
        this.lastTaskDescription = normalizedTask;
        if (normalizedTask.isBlank()) {
            this.lastStatus = "codegen:invalid_task";
            return new GeneratedCode("", "", CODE_GEN_MODEL, 0, 0.0D, System.currentTimeMillis(), false);
        }
        CachedCode cached = lookupCache(normalizedTask);
        if (cached != null) {
            this.lastStatus = "codegen:cache_hit:" + normalizedTask;
            return new GeneratedCode(cached.code(), normalizedTask, "cache", 0, 0.0D, cached.createdAt(), true);
        }
        String prompt = enrichPromptWithRegistry(buildCodeGenPrompt(normalizedTask, safeContext));
        String llmResponse = callLlm(prompt);
        String extracted = extractCodeBlock(llmResponse);
        String optimized = optimizeCode(extracted.isBlank() ? templateForTask(normalizedTask) : extracted);
        String documented = generateDocs(optimized);
        SkillValidator.ValidationResult validation = validateGenerated(documented);
        double quality = scoreCodeQuality(documented);
        String finalized = documented;
        boolean validated = validation.valid();
        if (!validated || quality < MIN_QUALITY_SCORE) {
            finalized = generateDocs(optimizeCode(templateForTask(normalizedTask)));
            validation = validateGenerated(finalized);
            quality = scoreCodeQuality(finalized);
            validated = validation.valid();
        }
        int tokensUsed = estimateTokens(prompt) + estimateTokens(llmResponse);
        double cost = estimateCost(tokensUsed);
        this.costTracker = this.costTracker.recordCost(cost, System.currentTimeMillis());
        GeneratedCode generated = new GeneratedCode(finalized, normalizedTask, CODE_GEN_MODEL, tokensUsed, cost, System.currentTimeMillis(), validated);
        cache(normalizedTask, finalized);
        appendLog(new CodeGenerationLog(normalizedTask, prompt, validated ? "codegen:generated" : "codegen:invalid", cost, validated, currentTick()));
        this.lastStatus = validated
            ? "codegen:generated:" + normalizedTask
            : "codegen:validation_fail:" + normalizedTask;
        return generated;
    }

    public String buildCodeGenPrompt(String task, Map<String, Object> context) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("system:generate_safe_skill_dsl\n");
        prompt.append("constraints:no_file_io,no_network,no_process,no_system_exit\n");
        prompt.append("model=").append(CODE_GEN_MODEL).append(":temperature=").append(CODE_GEN_TEMPERATURE).append('\n');
        prompt.append("api:\n").append(generateApiDocs()).append('\n');
        prompt.append("context:\n");
        Map<String, Object> safeContext = context == null ? Map.of() : context;
        safeContext.forEach((key, value) -> prompt.append(key).append('=').append(sanitize(String.valueOf(value))).append('\n'));
        String references = includeRelevantSkills(task, resolveLibrary(safeContext));
        if (!references.isBlank()) {
            prompt.append("references:\n").append(references).append('\n');
        }
        prompt.append("template:\n").append(templateForTask(task)).append('\n');
        prompt.append("task=").append(sanitize(task)).append('\n');
        prompt.append("response_format=single_java_code_block");
        return prompt.toString();
    }

    public String generateApiDocs() {
        return String.join(
            "\n",
            "status:<code> - set human readable progress code",
            "return:<code> - stop execution with final code",
            "set:key=value - write context value",
            "increment:key=value - increment numeric context value",
            "require:item=<id>@<count> - fail if inventory missing",
            "require:block=<id>@<count> - fail if nearby blocks missing",
            "require:entity=<id>@<count> - fail if visible entities missing",
            "require:distance<=<n> - constrain target distance",
            "expect:item=<id>@<count> - verify inventory result",
            "expect:move>=<n> - verify motion result",
            "call:<skill_name> - invoke existing skill",
            "compose:type=<mode> - compose existing skills"
        );
    }

    public Map<String, Object> collectContext(CompanionEntity companion) {
        Map<String, Object> context = new LinkedHashMap<>();
        if (companion == null || companion.getWorld() == null) {
            return context;
        }
        context.put("companion_pos", companion.getBlockPos().getX() + "," + companion.getBlockPos().getY() + "," + companion.getBlockPos().getZ());
        context.put("inventory", companion.getInventoryController().snapshotStoredItemCounts());
        context.put("health", companion.getHealth());
        context.put("food", companion.getFoodLevel());
        context.put("time", companion.getWorld().getTime());
        context.put("raining", companion.getWorld().isRaining());
        RegistryEntry<Biome> biome = companion.getWorld().getBiome(companion.getBlockPos());
        String biomeKey = biome.getKey().map(RegistryKey::getValue).map(identifier -> identifier.getPath()).orElse("plains");
        context.put("biome", biomeKey);
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        if (snapshot != null) {
            context.put("nearby_entities", snapshot.nearbyEntities());
            context.put("nearby_blocks", snapshot.nearbyInteractableBlocks());
            context.put("visible_hostiles", snapshot.nearbyHostileCount());
            context.put("weather", snapshot.weather());
            context.put("owner_visible", snapshot.ownerVisible());
        }
        if (this.skillLibrary != null) {
            context.put("skill_library", this.skillLibrary);
        }
        return context;
    }

    public String includeRelevantSkills(String task, SkillLibrary library) {
        SkillLibrary safeLibrary = library == null ? this.skillLibrary : library;
        if (safeLibrary == null || task == null || task.isBlank()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        safeLibrary.search(task, MAX_REFERENCE_SKILLS).stream()
            .limit(MAX_REFERENCE_SKILLS)
            .forEach(match -> builder.append(match.skill().name())
                .append(':')
                .append(match.skill().description())
                .append('\n')
                .append(trimCode(match.skill().code()))
                .append('\n'));
        return builder.toString().trim();
    }

    public String callLlm(String prompt) {
        if (this.costTracker.exceedsLimit()) {
            this.lastStatus = "codegen:cost_limited";
            return "```java\n" + templateForTask(this.lastTaskDescription) + "\n```";
        }
        String generated = templateForTask(this.lastTaskDescription);
        return "```java\n" + generated + "\n```";
    }

    public String extractCodeBlock(String llmResponse) {
        if (llmResponse == null || llmResponse.isBlank()) {
            return "";
        }
        Matcher matcher = CODE_BLOCK_PATTERN.matcher(llmResponse);
        String longest = "";
        while (matcher.find()) {
            String candidate = matcher.group(1).trim();
            if (candidate.length() > longest.length()) {
                longest = candidate;
            }
        }
        return longest;
    }

    public SkillValidator.ValidationResult validateGenerated(String code) {
        SkillValidator.ValidationResult validation = this.validator.validate(code);
        List<String> errors = new ArrayList<>(validation.errors());
        String normalized = normalize(code);
        for (String forbidden : EXTRA_FORBIDDEN) {
            if (normalized.contains(forbidden)) {
                errors.add("codegen:forbidden:" + forbidden);
            }
        }
        return new SkillValidator.ValidationResult(errors.isEmpty(), List.copyOf(new LinkedHashSet<>(errors)), validation.warnings());
    }

    public SkillExecutionResult executeSandboxed(String code, Map<String, Object> context) {
        SkillValidator.ValidationResult validation = validateGenerated(code);
        if (!validation.valid()) {
            return SkillExecutionResult.failure("codegen:sandbox:invalid", 0L, Map.of("errors", validation.errors()));
        }
        Map<String, Object> safeContext = new LinkedHashMap<>(context == null ? Map.of() : context);
        SkillLibrary library = resolveLibrary(safeContext);
        if (library == null) {
            library = new SkillLibrary();
        }
        SkillRegistry registry = library.registry();
        SkillExecutor executor = new SkillExecutor(registry, library.composer());
        SkillRecord temporary = new SkillRecord(
            "generated_" + sanitizeName(this.lastTaskDescription),
            this.lastTaskDescription,
            code,
            Map.of(),
            0.5D,
            1,
            System.currentTimeMillis(),
            System.currentTimeMillis(),
            inferCategory(this.lastTaskDescription),
            inferTags(this.lastTaskDescription),
            List.of()
        );
        return executor.executeWithTimeout(temporary, safeContext, SANDBOX_TIMEOUT_MS);
    }

    public SkillRecord saveAsSkill(String taskDescription, String code, SkillExecutionResult result) {
        SkillLibrary library = this.skillLibrary;
        if (library == null || code == null || code.isBlank()) {
            return null;
        }
        long now = System.currentTimeMillis();
        SkillRecord skill = new SkillRecord(
            "skill_" + sanitizeName(taskDescription),
            sanitize(taskDescription),
            code,
            Map.of(),
            result != null && result.success() ? 0.7D : 0.4D,
            1,
            now,
            now,
            inferCategory(taskDescription),
            inferTags(taskDescription),
            List.of()
        );
        library.store(skill);
        this.lastStatus = "codegen:skill_saved:" + skill.name();
        return library.retrieve(skill.name());
    }

    public String fixCode(String originalCode, SkillExecutionResult failResult, SelfVerificationEngine.EnvironmentFeedback feedback) {
        String prompt = buildFixPrompt(originalCode, failResult == null ? "" : failResult.error(), feedback);
        String fallback = templateForTask(this.lastTaskDescription);
        List<String> lines = new ArrayList<>((originalCode == null ? fallback : originalCode).lines().map(String::trim).filter(line -> !line.isBlank()).toList());
        if (normalize(prompt).contains("missing_item")) {
            prependIfMissing(lines, "require:item=stone_pickaxe");
        } else if (normalize(prompt).contains("timeout")) {
            dedupeCalls(lines);
        } else if (normalize(prompt).contains("distance") || normalize(prompt).contains("path")) {
            prependIfMissing(lines, "expect:move>=4");
        } else if (normalize(prompt).contains("inventory")) {
            prependIfMissing(lines, "require:item=torch");
        }
        appendIfMissing(lines, "return:skill.execute:fixed");
        return optimizeCode(String.join("\n", lines));
    }

    public String buildFixPrompt(String code, String error, SelfVerificationEngine.EnvironmentFeedback feedback) {
        SelfVerificationEngine.SnapshotDiff diff = feedback == null ? SelfVerificationEngine.SnapshotDiff.empty() : feedback.snapshotDiff();
        return "fix:code="
            + sanitize(code)
            + ";error=" + sanitize(error)
            + ";inventory_delta=" + diff.inventoryDelta().size()
            + ";distance=" + (int) Math.round(diff.distanceMoved())
            + ";blocks=" + diff.addedBlocks().size();
    }

    public GeneratedCode generateWithRetry(String task, Map<String, Object> context) {
        Map<String, Object> safeContext = new LinkedHashMap<>(context == null ? Map.of() : context);
        String currentCode = "";
        GeneratedCode latest = null;
        SkillExecutionResult lastResult = null;
        for (int attempt = 1; attempt <= MAX_CODE_GEN_RETRIES; attempt++) {
            latest = attempt == 1
                ? generate(task, safeContext)
                : new GeneratedCode(currentCode, task, CODE_GEN_MODEL, 0, 0.0D, System.currentTimeMillis(), validateGenerated(currentCode).valid());
            currentCode = optimizeCode(latest.code());
            SkillValidator.ValidationResult validation = validateGenerated(currentCode);
            if (!validation.valid()) {
                currentCode = fixCode(currentCode, SkillExecutionResult.failure("codegen:validation", 0L, Map.of("errors", validation.errors())), SelfVerificationEngine.EnvironmentFeedback.empty());
                continue;
            }
            lastResult = executeSandboxed(currentCode, safeContext);
            if (lastResult.success() && scoreCodeQuality(currentCode) >= MIN_QUALITY_SCORE) {
                saveAsSkill(task, currentCode, lastResult);
                this.lastStatus = "codegen:success:" + normalizeTask(task);
                return new GeneratedCode(currentCode, task, CODE_GEN_MODEL, latest.tokensUsed(), latest.cost(), latest.generatedAt(), true);
            }
            currentCode = fixCode(currentCode, lastResult, SelfVerificationEngine.EnvironmentFeedback.empty());
        }
        this.lastStatus = "codegen:retry_exhausted:" + normalizeTask(task);
        return latest == null ? new GeneratedCode("", task, CODE_GEN_MODEL, 0, 0.0D, System.currentTimeMillis(), false)
            : new GeneratedCode(currentCode, task, CODE_GEN_MODEL, latest.tokensUsed(), latest.cost(), latest.generatedAt(), false);
    }

    public CompletableFuture<GeneratedCode> generateAsync(String task, Map<String, Object> context) {
        CompletableFuture<GeneratedCode> future = CompletableFuture.supplyAsync(() -> generateWithRetry(task, context));
        this.runningRequests.put(normalizeTask(task), future);
        return future;
    }

    public void requestGeneration(String taskDescription, Map<String, Object> context) {
        this.requestQueue.addLast(new GenerationRequest(taskDescription, new LinkedHashMap<>(context == null ? Map.of() : context)));
    }

    public double scoreCodeQuality(String code) {
        if (code == null || code.isBlank()) {
            return 0.0D;
        }
        List<String> lines = code.lines().map(String::trim).filter(line -> !line.isBlank() && !line.startsWith("#")).toList();
        double score = 0.2D;
        if (lines.stream().anyMatch(line -> line.startsWith("status:"))) {
            score += 0.15D;
        }
        if (lines.stream().anyMatch(line -> line.startsWith("return:"))) {
            score += 0.2D;
        }
        if (lines.stream().anyMatch(line -> line.startsWith("require:"))) {
            score += 0.15D;
        }
        if (lines.stream().anyMatch(line -> line.startsWith("expect:"))) {
            score += 0.15D;
        }
        if (lines.stream().anyMatch(line -> line.startsWith("call:") || line.startsWith("set:") || line.startsWith("increment:"))) {
            score += 0.15D;
        }
        if (lines.size() <= 12) {
            score += 0.1D;
        }
        if (validateGenerated(code).valid()) {
            score += 0.1D;
        }
        return Math.min(1.0D, score);
    }

    public String optimizeCode(String code) {
        if (code == null || code.isBlank()) {
            return "";
        }
        List<String> optimized = new ArrayList<>();
        Set<String> seenNonIdempotent = new LinkedHashSet<>();
        for (String rawLine : code.lines().toList()) {
            String line = rawLine.trim();
            if (line.isBlank()) {
                continue;
            }
            if ((line.startsWith("status:") || line.startsWith("return:")) && !seenNonIdempotent.add(line)) {
                continue;
            }
            optimized.add(line);
        }
        return String.join("\n", optimized);
    }

    public String generateDocs(String code) {
        if (code == null || code.isBlank()) {
            return "";
        }
        return "# generated_skill\n# task=" + sanitize(this.lastTaskDescription) + "\n" + code.trim();
    }

    public String enrichPromptWithRegistry(String prompt) {
        StringBuilder builder = new StringBuilder(prompt == null ? "" : prompt);
        String resolvedItem = RegistryLexicon.resolveItem(this.lastTaskDescription);
        String resolvedBlock = RegistryLexicon.resolveBlock(this.lastTaskDescription);
        String resolvedEntity = RegistryLexicon.resolveEntity(this.lastTaskDescription);
        if (resolvedItem != null && !resolvedItem.isBlank()) {
            builder.append("\nregistry:item=").append(resolvedItem);
        }
        if (resolvedBlock != null && !resolvedBlock.isBlank()) {
            builder.append("\nregistry:block=").append(resolvedBlock);
        }
        if (resolvedEntity != null && !resolvedEntity.isBlank()) {
            builder.append("\nregistry:entity=").append(resolvedEntity);
        }
        return builder.toString();
    }

    public String getMiningTemplate() {
        return String.join(
            "\n",
            "status:skill.execute:mining:start",
            "require:item=stone_pickaxe",
            "set:target=ore",
            "increment:progress=1",
            "return:skill.execute:mining:done"
        );
    }

    public String getBuildingTemplate() {
        return String.join(
            "\n",
            "status:skill.execute:building:start",
            "require:block=oak_planks",
            "set:target=structure",
            "increment:progress=1",
            "return:skill.execute:building:done"
        );
    }

    public String getCombatTemplate() {
        return String.join(
            "\n",
            "status:skill.execute:combat:start",
            "require:entity=zombie",
            "set:mode=combat",
            "increment:pressure=1",
            "return:skill.execute:combat:done"
        );
    }

    public String getCraftingTemplate() {
        return String.join(
            "\n",
            "status:skill.execute:crafting:start",
            "require:item=oak_log",
            "set:mode=crafting",
            "increment:crafted=1",
            "return:skill.execute:crafting:done"
        );
    }

    public List<CodeGenerationLog> logs() {
        return List.copyOf(this.logs);
    }

    public Map<String, CachedCode> cacheSnapshot() {
        return Map.copyOf(this.codeCache);
    }

    public CostTracker costTracker() {
        return this.costTracker;
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public Map<String, String> statusSnapshot() {
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("learning_codegen_status", this.lastStatus);
        snapshot.put("learning_codegen_cache", String.valueOf(this.codeCache.size()));
        snapshot.put("learning_codegen_logs", String.valueOf(this.logs.size()));
        snapshot.put("learning_codegen_hourly_cost", String.valueOf((int) Math.round(this.costTracker.hourlyCost() * 100.0D)));
        snapshot.put("learning_codegen_last_task", this.lastTaskDescription.isBlank() ? "none" : this.lastTaskDescription);
        return snapshot;
    }

    public void writeNbt(net.minecraft.nbt.NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        net.minecraft.nbt.NbtCompound serialized = this.serializer.serialize(this);
        for (String key : serialized.getKeys()) {
            nbt.put(key, Objects.requireNonNull(serialized.get(key)).copy());
        }
    }

    public void readNbt(net.minecraft.nbt.NbtCompound nbt) {
        this.serializer.deserialize(nbt, this);
    }

    public void restoreState(
        Map<String, CachedCode> cache,
        List<CodeGenerationLog> logs,
        CostTracker costTracker,
        String lastStatus
    ) {
        this.codeCache.clear();
        if (cache != null) {
            this.codeCache.putAll(cache);
        }
        this.logs.clear();
        if (logs != null) {
            this.logs.addAll(logs);
        }
        this.costTracker = costTracker == null ? new CostTracker(0.0D, 0.0D, 0L, 0L) : costTracker;
        this.lastStatus = lastStatus == null ? "codegen:idle" : lastStatus;
    }

    public void tick() {
        if (this.companion == null || this.companion.getWorld() == null) {
            return;
        }
        long gameTime = this.companion.getWorld().getTime();
        if (this.lastTick != Long.MIN_VALUE && gameTime - this.lastTick < TICK_INTERVAL) {
            return;
        }
        this.lastTick = gameTime;
        if (!this.requestQueue.isEmpty()) {
            GenerationRequest request = this.requestQueue.peekFirst();
            String key = normalizeTask(request.taskDescription());
            if (!this.runningRequests.containsKey(key)) {
                this.runningRequests.put(key, generateAsync(request.taskDescription(), request.context()));
            }
        }
        List<String> completed = new ArrayList<>();
        for (Map.Entry<String, CompletableFuture<GeneratedCode>> entry : this.runningRequests.entrySet()) {
            if (!entry.getValue().isDone()) {
                continue;
            }
            try {
                GeneratedCode generated = entry.getValue().join();
                if (generated.validated()) {
                    Map<String, Object> context = collectContext(this.companion);
                    SkillExecutionResult result = executeSandboxed(generated.code(), context);
                    if (result.success()) {
                        saveAsSkill(generated.taskDescription(), generated.code(), result);
                    } else {
                        this.lastStatus = "codegen:sandbox_fail:" + generated.taskDescription();
                    }
                }
            } catch (RuntimeException exception) {
                this.lastStatus = "codegen:async_fail:" + sanitize(exception.getClass().getSimpleName());
            }
            completed.add(entry.getKey());
            if (!this.requestQueue.isEmpty() && normalizeTask(this.requestQueue.peekFirst().taskDescription()).equals(entry.getKey())) {
                this.requestQueue.removeFirst();
            }
        }
        completed.forEach(this.runningRequests::remove);
        evictExpiredCache();
    }

    private SkillLibrary resolveLibrary(Map<String, Object> context) {
        if (context != null && context.get("skill_library") instanceof SkillLibrary library) {
            return library;
        }
        return this.skillLibrary;
    }

    private CachedCode lookupCache(String task) {
        CachedCode cached = this.codeCache.get(task);
        if (cached == null) {
            return null;
        }
        if (System.currentTimeMillis() - cached.createdAt() > CACHE_TTL_MS) {
            this.codeCache.remove(task);
            return null;
        }
        return cached;
    }

    private void cache(String task, String code) {
        this.codeCache.put(task, new CachedCode(code, System.currentTimeMillis()));
        while (this.codeCache.size() > CACHE_MAX_SIZE) {
            String oldest = this.codeCache.entrySet().stream()
                .min(Comparator.comparingLong(entry -> entry.getValue().createdAt()))
                .map(Map.Entry::getKey)
                .orElse(null);
            if (oldest == null) {
                break;
            }
            this.codeCache.remove(oldest);
        }
    }

    private void appendLog(CodeGenerationLog log) {
        this.logs.add(log);
        while (this.logs.size() > MAX_GEN_LOGS) {
            this.logs.remove(0);
        }
    }

    private void evictExpiredCache() {
        long now = System.currentTimeMillis();
        this.codeCache.entrySet().removeIf(entry -> now - entry.getValue().createdAt() > CACHE_TTL_MS);
    }

    private String templateForTask(String taskDescription) {
        String normalized = normalize(taskDescription);
        if (normalized.contains("mine") || normalized.contains("ore") || normalized.contains("dig")) {
            return this.codeTemplates.get("mining");
        }
        if (normalized.contains("build") || normalized.contains("house") || normalized.contains("place")) {
            return this.codeTemplates.get("building");
        }
        if (normalized.contains("fight") || normalized.contains("combat") || normalized.contains("attack")) {
            return this.codeTemplates.get("combat");
        }
        if (normalized.contains("craft") || normalized.contains("smelt") || normalized.contains("recipe")) {
            return this.codeTemplates.get("crafting");
        }
        return defaultTemplate(taskDescription);
    }

    private String defaultTemplate(String taskDescription) {
        return String.join(
            "\n",
            "status:skill.execute:start",
            "set:task=" + sanitize(taskDescription),
            "return:skill.execute:done"
        );
    }

    private SkillRegistry.SkillCategory inferCategory(String taskDescription) {
        String normalized = normalize(taskDescription);
        if (normalized.contains("mine") || normalized.contains("ore") || normalized.contains("dig")) {
            return SkillRegistry.SkillCategory.MINING;
        }
        if (normalized.contains("build") || normalized.contains("house") || normalized.contains("place")) {
            return SkillRegistry.SkillCategory.BUILDING;
        }
        if (normalized.contains("fight") || normalized.contains("combat") || normalized.contains("attack")) {
            return SkillRegistry.SkillCategory.COMBAT;
        }
        if (normalized.contains("craft") || normalized.contains("smelt")) {
            return SkillRegistry.SkillCategory.CRAFTING;
        }
        if (normalized.contains("farm") || normalized.contains("harvest")) {
            return SkillRegistry.SkillCategory.FARMING;
        }
        if (normalized.contains("trade")) {
            return SkillRegistry.SkillCategory.TRADING;
        }
        if (normalized.contains("move") || normalized.contains("travel") || normalized.contains("explore")) {
            return SkillRegistry.SkillCategory.MOVEMENT;
        }
        return SkillRegistry.SkillCategory.UTILITY;
    }

    private Set<String> inferTags(String taskDescription) {
        LinkedHashSet<String> tags = new LinkedHashSet<>();
        String normalized = normalize(taskDescription);
        if (normalized.isBlank()) {
            return Set.of("generated");
        }
        tags.add("generated");
        for (String token : normalized.split("[^a-z0-9_]+")) {
            if (!token.isBlank() && token.length() > 2) {
                tags.add(token);
            }
        }
        return Set.copyOf(tags);
    }

    private static void prependIfMissing(List<String> lines, String line) {
        if (lines.stream().noneMatch(line::equals)) {
            lines.add(0, line);
        }
    }

    private static void appendIfMissing(List<String> lines, String line) {
        if (lines.stream().noneMatch(line::equals)) {
            lines.add(line);
        }
    }

    private static void dedupeCalls(List<String> lines) {
        Set<String> seen = new LinkedHashSet<>();
        lines.removeIf(line -> line.startsWith("call:") && !seen.add(line));
    }

    private static String trimCode(String code) {
        if (code == null) {
            return "";
        }
        List<String> lines = code.lines().map(String::trim).filter(line -> !line.isBlank()).limit(6).toList();
        return String.join("\n", lines);
    }

    private static int estimateTokens(String text) {
        String safe = text == null ? "" : text;
        return Math.max(1, safe.length() / 4);
    }

    private static double estimateCost(int tokens) {
        return tokens * 0.0000005D;
    }

    private long currentTick() {
        return this.companion == null || this.companion.getWorld() == null ? 0L : this.companion.getWorld().getTime();
    }

    private static String normalizeTask(String value) {
        return sanitize(value).toLowerCase(Locale.ROOT);
    }

    private static String sanitizeName(String value) {
        String sanitized = normalizeTask(value).replaceAll("[^a-z0-9_]+", "_");
        return sanitized.isBlank() ? "generated" : sanitized;
    }

    private static String sanitize(String value) {
        return value == null ? "" : value.trim().replace('\n', ' ').replace('\r', ' ');
    }

    private static String normalize(String value) {
        return sanitize(value).toLowerCase(Locale.ROOT);
    }
}
