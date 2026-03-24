package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.combat.skill.CombatComboSkill;
import dev.aicompanion.mod.combat.skill.CombatSkillSelector;
import dev.aicompanion.mod.combat.skill.CreeperCombatSkill;
import dev.aicompanion.mod.combat.skill.DefensiveRetreatSkill;
import dev.aicompanion.mod.combat.skill.EnderDragonBossSkill;
import dev.aicompanion.mod.combat.skill.EndermanCombatSkill;
import dev.aicompanion.mod.combat.skill.GroupCombatSkill;
import dev.aicompanion.mod.combat.skill.NightSurvivalSkill;
import dev.aicompanion.mod.combat.skill.SkeletonCombatSkill;
import dev.aicompanion.mod.combat.skill.SpiderCombatSkill;
import dev.aicompanion.mod.combat.skill.WardenBossSkill;
import dev.aicompanion.mod.combat.skill.WitherBossSkill;
import dev.aicompanion.mod.combat.skill.ZombieCombatSkill;
import dev.aicompanion.mod.dialogue.codegen.DynamicSkill;
import dev.aicompanion.mod.entity.CompanionEntity;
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
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;

public final class SkillLibrary {
    public static final int MAX_SKILLS = 500;
    public static final long SKILL_TIMEOUT_TICKS = 6000L;
    public static final int TOP_K_RESULTS = 5;
    public static final double LOW_SUCCESS_THRESHOLD = 0.3D;
    public static final long DEFAULT_COOLDOWN_TICKS = 200L;
    private static final Pattern TOKEN_SPLIT = Pattern.compile("[^a-z0-9_]+");
    private static final SkillLibrary INSTANCE = new SkillLibrary();

    private final Map<String, Skill> skillMap = new LinkedHashMap<>();
    private final Map<SkillCategory, List<String>> categoryIndex = new EnumMap<>(SkillCategory.class);
    private final Map<String, SkillStats> stats = new LinkedHashMap<>();
    private final Deque<SkillExecutionRecord> recentExecutions = new ArrayDeque<>();
    private final Map<String, Long> cooldowns = new LinkedHashMap<>();
    private final SkillVersionManager versionManager = new SkillVersionManager();
    private final SkillSerializer serializer = new SkillSerializer();
    private final SkillEmbedding embedding = new SkillEmbedding();
    private final DialogueSkillRegistry dialogueSkillRegistry = new DialogueSkillRegistry();
    private final CombatSkillSelector combatSkillSelector = new CombatSkillSelector();
    private boolean defaultsRegistered;
    private String lastRegisteredSkill = "";
    private String lastExecutedSkill = "";
    private CompanionEntity boundCompanion;

    public SkillLibrary() {
        for (SkillCategory category : SkillCategory.values()) {
            this.categoryIndex.put(category, new ArrayList<>());
        }
    }

    public static SkillLibrary getInstance() {
        return INSTANCE;
    }

    public void initialize(CompanionEntity companion) {
        this.boundCompanion = companion;
        if (!this.defaultsRegistered) {
            registerDefaultCombatSkills();
            this.dialogueSkillRegistry.registerDefaultDialogueSkills(this);
            registerRuntimeSupportSkills();
            this.defaultsRegistered = true;
        }
        if (companion != null && companion.getBehaviorSettings() != null) {
            companion.getBehaviorSettings().setLastDialogueContextSummary("skill_library:init:count=" + this.skillMap.size());
        }
    }

    public boolean registerSkill(Skill skill) {
        if (skill == null || skill.getName().isBlank()) {
            return false;
        }
        if (this.skillMap.size() >= MAX_SKILLS && !this.skillMap.containsKey(skill.getName())) {
            return false;
        }
        Skill existing = this.skillMap.get(skill.getName());
        if (existing != null && existing.getVersion() > skill.getVersion()) {
            return false;
        }
        this.skillMap.put(skill.getName(), skill);
        for (List<String> names : this.categoryIndex.values()) {
            names.remove(skill.getName());
        }
        this.categoryIndex.computeIfAbsent(skill.getCategory(), key -> new ArrayList<>()).add(skill.getName());
        this.stats.computeIfAbsent(skill.getName(), key -> new SkillStats());
        this.versionManager.record(skill);
        this.lastRegisteredSkill = skill.getName();
        return true;
    }

    public boolean updateSkill(Skill skill) {
        if (skill == null || skill.getName().isBlank()) {
            return false;
        }
        Skill existing = this.skillMap.get(skill.getName());
        if (existing != null) {
            this.versionManager.record(existing);
        }
        this.stats.remove(skill.getName());
        this.cooldowns.remove(skill.getName());
        return registerSkill(skill);
    }

    public boolean removeSkill(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        Skill removed = this.skillMap.remove(name);
        if (removed == null) {
            return false;
        }
        for (List<String> names : this.categoryIndex.values()) {
            names.remove(name);
        }
        this.cooldowns.remove(name);
        this.lastRegisteredSkill = "removed:" + name;
        return true;
    }

    public java.util.Optional<Skill> getSkill(String name) {
        return java.util.Optional.ofNullable(this.skillMap.get(name));
    }

    public SkillResult executeSkill(String name, CompanionEntity companion, SkillContext context) {
        Skill skill = this.skillMap.get(name);
        if (skill == null) {
            return SkillResult.failure("skill:missing", 0L, "missing_skill", Map.of("skill", name == null ? "" : name));
        }
        SkillContext effectiveContext = context == null ? SkillContext.empty(companion) : context;
        if (!skill.supports(companion, effectiveContext)) {
            return SkillResult.failure("skill:unsupported", 0L, "unsupported_context", Map.of("skill", skill.getName()));
        }
        long currentTick = effectiveContext.tick();
        if (isOnCooldown(skill.getName(), currentTick)) {
            return SkillResult.failure("skill:cooldown", 0L, "on_cooldown", Map.of("skill", skill.getName()));
        }
        long startedAt = System.currentTimeMillis();
        SkillResult raw = skill.execute(companion, effectiveContext);
        long elapsed = System.currentTimeMillis() - startedAt;
        SkillResult result = new SkillResult(
            raw.success(),
            raw.statusCode(),
            Math.max(elapsed, raw.executionTimeMs()),
            raw.output(),
            raw.failureReason()
        );
        this.stats.computeIfAbsent(skill.getName(), key -> new SkillStats()).record(result);
        rememberExecution(skill.getName(), result, summarizeContext(effectiveContext));
        this.lastExecutedSkill = skill.getName();
        setCooldown(skill, currentTick);
        return result;
    }

    public SkillResult executeSkill(String name, SkillContext context) {
        return executeSkill(name, this.boundCompanion, context == null ? SkillContext.empty(this.boundCompanion) : context);
    }

    public List<Skill> searchSkillsByCategory(SkillCategory category) {
        return this.categoryIndex.getOrDefault(category, List.of()).stream()
            .map(this.skillMap::get)
            .filter(Objects::nonNull)
            .sorted(Comparator.comparingDouble(this::successRate).reversed())
            .toList();
    }

    public List<Skill> searchByEmbedding(String query) {
        String safeQuery = query == null ? "" : query.trim();
        if (safeQuery.isBlank()) {
            return List.of();
        }
        Skill exact = this.skillMap.get(safeQuery);
        if (exact != null) {
            List<Skill> results = new ArrayList<>();
            results.add(exact);
            results.addAll(this.skillMap.values().stream()
                .filter(skill -> !skill.getName().equals(exact.getName()))
                .sorted(Comparator.comparingDouble((Skill skill) -> embeddingSimilarity(skill, safeQuery)).reversed())
                .limit(Math.max(0, TOP_K_RESULTS - 1))
                .toList());
            return results;
        }
        return this.skillMap.values().stream()
            .sorted(Comparator.comparingDouble((Skill skill) -> embeddingSimilarity(skill, safeQuery)).reversed())
            .limit(TOP_K_RESULTS)
            .toList();
    }

    public List<Skill> searchSimilar(String query, double threshold) {
        return searchByEmbedding(query).stream()
            .filter(skill -> embeddingSimilarity(skill, query) >= threshold)
            .toList();
    }

    public Skill findAlternativeSkill(SkillCategory category, String excludedSkillName) {
        return searchSkillsByCategory(category).stream()
            .filter(skill -> excludedSkillName == null || !excludedSkillName.equals(skill.getName()))
            .findFirst()
            .orElse(null);
    }

    public Skill recommendSkill(String situation) {
        String normalized = situation == null ? "" : situation.toLowerCase(Locale.ROOT);
        if (normalized.contains("combat")) {
            return searchSkillsByCategory(SkillCategory.COMBAT).stream()
                .filter(skill -> !isLowSuccess(skill.getName()))
                .findFirst()
                .orElse(findAlternativeSkill(SkillCategory.COMBAT, null));
        }
        if (normalized.contains("danger")) {
            Skill danger = this.skillMap.get("danger_warning_dialogue");
            if (danger != null) {
                return danger;
            }
        }
        if (normalized.contains("discover")) {
            Skill discovery = this.skillMap.get("discovery_dialogue");
            if (discovery != null) {
                return discovery;
            }
        }
        return searchByEmbedding(normalized).stream().findFirst().orElse(null);
    }

    public List<Skill> recommendSkills(String situation) {
        Skill recommended = recommendSkill(situation);
        if (recommended == null) {
            return searchByEmbedding(situation);
        }
        List<Skill> skills = new ArrayList<>();
        skills.add(recommended);
        searchByEmbedding(situation).stream()
            .filter(skill -> !skill.getName().equals(recommended.getName()))
            .limit(3)
            .forEach(skills::add);
        return skills;
    }

    public Skill recommendForObjective(String objectiveName) {
        return objectiveName == null || objectiveName.isBlank() ? null : this.skillMap.get(objectiveName);
    }

    public void recordVerification(SkillResult result, dev.aicompanion.mod.dialogue.verify.VerificationResult verification) {
        if (result == null || verification == null) {
            return;
        }
        String skillName = String.valueOf(result.output().getOrDefault("skill", this.lastExecutedSkill));
        if (skillName == null || skillName.isBlank()) {
            return;
        }
        this.stats.computeIfAbsent(skillName, ignored -> new SkillStats()).record(
            verification.passed()
                ? SkillResult.success("skill:verification:pass", 0L, Map.of("skill", skillName))
                : SkillResult.failure("skill:verification:fail", 0L, verification.analysis(), Map.of("skill", skillName))
        );
    }

    public Skill selectCombatSkill(CompanionEntity companion, SkillContext context) {
        if (context == null || !(context.targetEntity() instanceof HostileEntity hostile)) {
            return searchSkillsByCategory(SkillCategory.COMBAT).stream().findFirst().orElse(null);
        }
        return this.combatSkillSelector.selectFor(this, hostile);
    }

    public void decayDialogueSkills() {
        for (Skill skill : searchSkillsByCategory(SkillCategory.DIALOGUE)) {
            SkillStats skillStats = this.stats.get(skill.getName());
            if (skillStats != null && skillStats.successRate() < LOW_SUCCESS_THRESHOLD && skillStats.failureRuns() > skillStats.successRuns()) {
                this.cooldowns.put(skill.getName(), Math.max(this.cooldowns.getOrDefault(skill.getName(), 0L), DEFAULT_COOLDOWN_TICKS));
            }
        }
    }

    public double successRate(Skill skill) {
        if (skill == null) {
            return 0.0D;
        }
        return this.stats.getOrDefault(skill.getName(), new SkillStats()).successRate();
    }

    public double getSuccessRate(String skillName) {
        if (skillName == null || skillName.isBlank()) {
            return 0.0D;
        }
        return this.stats.getOrDefault(skillName, new SkillStats()).successRate();
    }

    public boolean isLowSuccess(String skillName) {
        return getSuccessRate(skillName) < LOW_SUCCESS_THRESHOLD;
    }

    public Map<String, SkillStats> statsSnapshot() {
        return Map.copyOf(this.stats);
    }

    public Map<String, String> contextSnapshot() {
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("dialogue_skill_count", String.valueOf(this.skillMap.size()));
        snapshot.put("dialogue_skill_last_register", this.lastRegisteredSkill.isBlank() ? "none" : sanitize(this.lastRegisteredSkill));
        snapshot.put("dialogue_skill_last_execute", this.lastExecutedSkill.isBlank() ? "none" : sanitize(this.lastExecutedSkill));
        snapshot.put("dialogue_skill_top", this.skillMap.values().stream()
            .sorted(Comparator.comparingDouble(this::successRate).reversed())
            .map(Skill::getName)
            .findFirst()
            .map(SkillLibrary::sanitize)
            .orElse("none"));
        snapshot.put("dialogue_skill_recent", this.recentExecutions.stream().findFirst().map(record -> sanitize(record.skillName())).orElse("none"));
        return snapshot;
    }

    public List<String> recentContextCodes(int limit) {
        int max = Math.max(1, limit);
        List<String> codes = new ArrayList<>();
        codes.add("dialogue:skill:count=" + this.skillMap.size());
        if (!this.lastRegisteredSkill.isBlank()) {
            codes.add("dialogue:skill:registered=" + sanitize(this.lastRegisteredSkill));
        }
        if (!this.lastExecutedSkill.isBlank()) {
            codes.add("dialogue:skill:last=" + sanitize(this.lastExecutedSkill));
        }
        this.recentExecutions.stream()
            .limit(max)
            .forEach(record -> codes.add("dialogue:skill:recent=" + sanitize(record.skillName()) + ":" + (record.success() ? "success" : "fail")));
        return codes.stream().distinct().limit(max + 3L).toList();
    }

    public boolean isOnCooldown(String skillName, long currentTick) {
        if (skillName == null || skillName.isBlank()) {
            return false;
        }
        return currentTick < this.cooldowns.getOrDefault(skillName, Long.MIN_VALUE);
    }

    public void saveToNbt(NbtCompound target) {
        if (target != null) {
            NbtCompound serialized = writeNbt();
            for (String key : serialized.getKeys()) {
                target.put(key, serialized.get(key).copy());
            }
        }
    }

    public void loadFromNbt(NbtCompound source) {
        readNbt(source);
    }

    public NbtCompound writeNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtList skills = new NbtList();
        for (Skill skill : this.skillMap.values()) {
            if (skill instanceof DynamicSkill dynamicSkill) {
                skills.add(dynamicSkill.writeNbt());
            } else {
                skills.add(this.serializer.serialize(skill, this.stats.get(skill.getName())));
            }
        }
        nbt.put("Skills", skills);
        NbtList executions = new NbtList();
        for (SkillExecutionRecord record : this.recentExecutions) {
            NbtCompound entry = new NbtCompound();
            entry.putString("Name", record.skillName());
            entry.putLong("Timestamp", record.timestamp());
            entry.putBoolean("Success", record.success());
            entry.putLong("ExecutionTimeMs", record.executionTimeMs());
            entry.putString("ContextSummary", record.contextSummary());
            executions.add(entry);
        }
        nbt.put("Executions", executions);
        nbt.putString("LastRegisteredSkill", this.lastRegisteredSkill);
        nbt.putString("LastExecutedSkill", this.lastExecutedSkill);
        NbtCompound statsNbt = new NbtCompound();
        this.stats.forEach((name, stat) -> {
            NbtCompound entry = new NbtCompound();
            entry.putInt("TotalRuns", stat.totalRuns());
            entry.putInt("SuccessRuns", stat.successRuns());
            entry.putInt("FailureRuns", stat.failureRuns());
            entry.putInt("SuccessStreak", stat.successStreak());
            entry.putInt("FailureStreak", stat.failureStreak());
            entry.putLong("AverageExecutionTimeMs", stat.averageExecutionTimeMs());
            entry.putLong("LastExecuted", stat.lastExecuted());
            statsNbt.put(name, entry);
        });
        nbt.put("Stats", statsNbt);
        NbtCompound cooldownNbt = new NbtCompound();
        this.cooldowns.forEach(cooldownNbt::putLong);
        nbt.put("Cooldowns", cooldownNbt);
        return nbt;
    }

    public void readNbt(NbtCompound nbt) {
        this.skillMap.clear();
        this.stats.clear();
        this.cooldowns.clear();
        for (SkillCategory category : SkillCategory.values()) {
            this.categoryIndex.get(category).clear();
        }
        this.recentExecutions.clear();
        this.lastRegisteredSkill = nbt == null ? "" : nbt.getString("LastRegisteredSkill");
        this.lastExecutedSkill = nbt == null ? "" : nbt.getString("LastExecutedSkill");
        if (nbt == null) {
            return;
        }
        if (nbt.contains("Skills", NbtElement.LIST_TYPE)) {
            NbtList skills = nbt.getList("Skills", NbtElement.COMPOUND_TYPE);
            for (int index = 0; index < skills.size(); index++) {
                NbtCompound entry = skills.getCompound(index);
                Skill skill = entry.contains("SourceCode")
                    ? DynamicSkill.fromNbt(entry, new dev.aicompanion.mod.dialogue.codegen.CodeExecutor(), this)
                    : this.serializer.deserialize(entry);
                if (skill != null) {
                    registerSkill(skill);
                }
            }
        }
        if (nbt.contains("Executions", NbtElement.LIST_TYPE)) {
            NbtList executions = nbt.getList("Executions", NbtElement.COMPOUND_TYPE);
            for (int index = 0; index < executions.size(); index++) {
                NbtCompound entry = executions.getCompound(index);
                this.recentExecutions.addLast(new SkillExecutionRecord(
                    entry.getString("Name"),
                    entry.getLong("Timestamp"),
                    entry.getBoolean("Success"),
                    entry.getLong("ExecutionTimeMs"),
                    entry.getString("ContextSummary")
                ));
            }
        }
        if (nbt.contains("Stats", NbtElement.COMPOUND_TYPE)) {
            NbtCompound statsNbt = nbt.getCompound("Stats");
            for (String key : statsNbt.getKeys()) {
                NbtCompound entry = statsNbt.getCompound(key);
                SkillStats restored = new SkillStats();
                restoreStats(restored, entry);
                this.stats.put(key, restored);
            }
        }
        if (nbt.contains("Cooldowns", NbtElement.COMPOUND_TYPE)) {
            NbtCompound cooldownNbt = nbt.getCompound("Cooldowns");
            for (String key : cooldownNbt.getKeys()) {
                this.cooldowns.put(key, cooldownNbt.getLong(key));
            }
        }
    }

    public String integratePipeline(CompanionEntity companion, String content, String skillName, String topic, String statusCode, Map<String, Object> context) {
        if (skillName == null || skillName.isBlank()) {
            return statusCode + ":rejected:empty_name";
        }
        java.util.Optional<Skill> existing = getSkill(skillName);
        if (existing.isPresent()) {
            return statusCode + ":reused:" + skillName;
        }
        DynamicSkill dynamicSkill = new DynamicSkill(
            skillName, topic == null ? "" : topic, SkillCategory.UTILITY, 1,
            content == null ? "" : content,
            new dev.aicompanion.mod.dialogue.codegen.CodeExecutor(), this
        );
        boolean registered = registerSkill(dynamicSkill);
        return registered ? statusCode + ":promoted:" + skillName : statusCode + ":rejected:" + skillName;
    }

    public void registerDefaultCombatSkills() {
        registerSkill(new CreeperCombatSkill());
        registerSkill(new SkeletonCombatSkill());
        registerSkill(new ZombieCombatSkill());
        registerSkill(new SpiderCombatSkill());
        registerSkill(new EndermanCombatSkill());
        registerSkill(new WitherBossSkill());
        registerSkill(new EnderDragonBossSkill());
        registerSkill(new WardenBossSkill());
        registerSkill(new CombatComboSkill());
        registerSkill(new DefensiveRetreatSkill());
        registerSkill(new GroupCombatSkill());
        registerSkill(new NightSurvivalSkill());
    }

    private void setCooldown(Skill skill, long currentTick) {
        if (skill == null) {
            return;
        }
        long cooldown = skill.cooldownTicks() > 0L ? skill.cooldownTicks() : DEFAULT_COOLDOWN_TICKS;
        this.cooldowns.put(skill.getName(), Math.max(currentTick, 0L) + cooldown);
    }

    private static void restoreStats(SkillStats restored, NbtCompound entry) {
        int total = entry.getInt("TotalRuns");
        long average = entry.getLong("AverageExecutionTimeMs");
        restored.restore(
            total,
            entry.getInt("SuccessRuns"),
            entry.getInt("FailureRuns"),
            entry.getInt("SuccessStreak"),
            entry.getInt("FailureStreak"),
            average * Math.max(1, total),
            entry.getLong("LastExecuted")
        );
    }

    private void rememberExecution(String skillName, SkillResult result, String contextSummary) {
        this.recentExecutions.addFirst(new SkillExecutionRecord(
            skillName,
            System.currentTimeMillis(),
            result.success(),
            result.executionTimeMs(),
            contextSummary
        ));
        while (this.recentExecutions.size() > SkillExecutionRecord.MAX_RECORDS) {
            this.recentExecutions.removeLast();
        }
    }

    private static String summarizeContext(SkillContext context) {
        if (context == null) {
            return "";
        }
        Set<String> parts = new LinkedHashSet<>();
        if (context.targetEntity() != null) {
            parts.add("target=" + sanitize(context.targetEntity().getType().toString()));
        }
        if (context.targetPos() != null) {
            parts.add("pos=" + context.targetPos().getX() + "," + context.targetPos().getY() + "," + context.targetPos().getZ());
        }
        if (!context.requiredItems().isEmpty()) {
            parts.add("items=" + context.requiredItems().stream().map(SkillLibrary::sanitize).collect(Collectors.joining(",")));
        }
        return String.join("|", parts);
    }

    private double embeddingSimilarity(Skill skill, String query) {
        double[] left = this.embedding.embed(query);
        double[] right = this.embedding.embed(skill.getName() + " " + skill.getDescription() + " " + skill.getCategory().code());
        return this.embedding.cosineSimilarity(left, right);
    }

    private static double similarity(Skill skill, String query) {
        Set<String> queryTokens = tokenize(query);
        Set<String> skillTokens = tokenize(skill.getName() + " " + skill.getDescription() + " " + skill.getCategory().code());
        if (queryTokens.isEmpty() || skillTokens.isEmpty()) {
            return 0.0D;
        }
        long intersection = queryTokens.stream().filter(skillTokens::contains).count();
        return intersection / Math.sqrt((double) queryTokens.size() * (double) skillTokens.size());
    }

    private static Set<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return Set.of();
        }
        return TOKEN_SPLIT.splitAsStream(text.toLowerCase(Locale.ROOT))
            .filter(token -> !token.isBlank())
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static String sanitize(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9:_-]+", "_");
    }

    private void registerRuntimeSupportSkills() {
        registerSkill(new AbstractSkill("combat_support", "combat_support", SkillCategory.COMBAT, 1) {
            @Override
            protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
                long startedAt = startedAt();
                companion.getBehaviorSettings().setLastWorkCycleSummary("combat:assist:engage");
                return success("dialogue:skill:combat_support:success", startedAt, mapOutput("skill", getName(), "mode", "combat_support"));
            }
        });
        registerSkill(new AbstractSkill("danger_warning", "danger_warning", SkillCategory.DIALOGUE, 1) {
            @Override
            protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
                long startedAt = startedAt();
                emitDialogue(companion, "danger_warning", "dialogue:danger:warning");
                return success("dialogue:skill:danger_warning:success", startedAt, mapOutput("skill", getName(), "mode", "danger_warning"));
            }
        });
        registerSkill(new AbstractSkill("status_report", "status_report", SkillCategory.DIALOGUE, 1) {
            @Override
            protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
                long startedAt = startedAt();
                emitDialogue(companion, "status_report", "dialogue:status:report");
                return success("dialogue:skill:status_report:success", startedAt, mapOutput("skill", getName(), "mode", "status_report"));
            }
        });
    }
}
