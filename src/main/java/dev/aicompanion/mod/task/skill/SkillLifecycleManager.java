package dev.aicompanion.mod.task.skill;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.codegen.CodeGenerationEngine;
import dev.aicompanion.mod.task.codegen.GeneratedCode;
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
import net.minecraft.nbt.NbtCompound;

public final class SkillLifecycleManager {
    public static final long DECAY_INTERVAL_TICKS = 120000L;
    public static final double DECAY_RATE = 0.05D;
    public static final double AUTO_IMPROVE_THRESHOLD = 0.3D;
    public static final double RETIRE_SUCCESS_THRESHOLD = 0.1D;
    public static final int RETIRE_UNUSED_DAYS = 30;
    public static final long LIFECYCLE_TICK_INTERVAL = 6000L;
    private static final int MAX_RETIRED = 128;
    private static final long MILLIS_PER_TICK = 50L;
    private static final long MILLIS_PER_DAY = 86400000L;

    public record SkillStats(
        int totalSkills,
        Map<SkillRegistry.SkillCategory, Integer> categoryDistribution,
        double averageSuccessRate,
        List<String> topUsedSkills,
        List<String> recentSkills,
        int retiredSkillCount
    ) {
        public SkillStats {
            totalSkills = Math.max(0, totalSkills);
            categoryDistribution = categoryDistribution == null ? Map.of() : Map.copyOf(new LinkedHashMap<>(categoryDistribution));
            averageSuccessRate = Math.max(0.0D, averageSuccessRate);
            topUsedSkills = topUsedSkills == null ? List.of() : List.copyOf(topUsedSkills);
            recentSkills = recentSkills == null ? List.of() : List.copyOf(recentSkills);
            retiredSkillCount = Math.max(0, retiredSkillCount);
        }
    }

    private final SkillLifecycleNbtSerializer serializer = new SkillLifecycleNbtSerializer();
    private final Map<String, Integer> usageCount = new LinkedHashMap<>();
    private final Map<String, SkillRecord> retiredSkills = new LinkedHashMap<>();
    private final Deque<String> processedExecutions = new ArrayDeque<>();
    private long lastTick = Long.MIN_VALUE;
    private String lastStatus = "skill.lifecycle:idle";

    public void applyDecay(SkillLibrary library) {
        if (library == null) {
            return;
        }
        long now = System.currentTimeMillis();
        long decayWindowMs = DECAY_INTERVAL_TICKS * MILLIS_PER_TICK;
        for (SkillRecord skill : library.registry().allSkills()) {
            if (now - skill.lastUsedAt() < decayWindowMs) {
                continue;
            }
            double decayed = Math.max(0.0D, skill.successRate() - DECAY_RATE);
            if (Double.compare(decayed, skill.successRate()) == 0) {
                continue;
            }
            SkillRecord updated = new SkillRecord(
                skill.name(),
                skill.description(),
                skill.code(),
                skill.parameters(),
                decayed,
                skill.version(),
                skill.createdAt(),
                skill.lastUsedAt(),
                skill.category(),
                skill.tags(),
                skill.dependencies()
            );
            library.registry().register(updated);
        }
        this.lastStatus = "skill.lifecycle:decayed";
    }

    public void autoImprove(SkillLibrary library, CodeGenerationEngine codeGenerationEngine, CompanionEntity companion) {
        if (library == null || codeGenerationEngine == null) {
            return;
        }
        for (SkillRecord skill : library.registry().allSkills()) {
            if (skill.successRate() >= AUTO_IMPROVE_THRESHOLD || this.retiredSkills.containsKey(skill.name())) {
                continue;
            }
            Map<String, Object> context = new LinkedHashMap<>();
            context.put("skill_library", library);
            context.put("existing_skill", skill.name());
            context.put("existing_code", skill.code());
            context.put("skill_category", skill.category().name().toLowerCase(Locale.ROOT));
            context.put("usage_count", this.usageCount.getOrDefault(skill.name(), 0));
            if (companion != null) {
                context.putAll(codeGenerationEngine.collectContext(companion));
            }
            GeneratedCode generated = codeGenerationEngine.generate("improve " + skill.description(), context);
            if (!generated.validated()) {
                this.lastStatus = "skill.lifecycle:auto_improve_failed:" + skill.name();
                continue;
            }
            SkillRecord improved = new SkillRecord(
                skill.name(),
                skill.description(),
                generated.code(),
                skill.parameters(),
                Math.max(skill.successRate(), 0.45D),
                skill.version() + 1,
                System.currentTimeMillis(),
                skill.lastUsedAt(),
                skill.category(),
                skill.tags(),
                skill.dependencies()
            );
            library.registry().replaceHistory(skill.name(), appendHistory(library.registry().history(skill.name()), skill));
            library.registry().register(improved);
            this.lastStatus = "skill.lifecycle:auto_improved:" + skill.name();
        }
    }

    public SkillRecord retireSkill(String name, SkillLibrary library) {
        if (name == null || name.isBlank() || library == null) {
            return null;
        }
        SkillRecord retired = library.registry().remove(name);
        if (retired == null) {
            return null;
        }
        this.retiredSkills.put(retired.name(), retired);
        while (this.retiredSkills.size() > MAX_RETIRED) {
            String first = this.retiredSkills.keySet().iterator().next();
            this.retiredSkills.remove(first);
        }
        this.lastStatus = "skill.lifecycle:retired:" + retired.name();
        return retired;
    }

    public SkillStats collectStats(SkillLibrary library) {
        if (library == null) {
            return new SkillStats(0, Map.of(), 0.0D, List.of(), List.of(), this.retiredSkills.size());
        }
        Map<SkillRegistry.SkillCategory, Integer> categories = new EnumMap<>(SkillRegistry.SkillCategory.class);
        for (SkillRegistry.SkillCategory category : SkillRegistry.SkillCategory.values()) {
            categories.put(category, 0);
        }
        List<SkillRecord> skills = library.registry().allSkills();
        double totalSuccess = 0.0D;
        for (SkillRecord skill : skills) {
            categories.merge(skill.category(), 1, Integer::sum);
            totalSuccess += skill.successRate();
        }
        double averageSuccess = skills.isEmpty() ? 0.0D : totalSuccess / skills.size();
        List<String> topUsed = getUsageRanking().stream().limit(5).map(Map.Entry::getKey).toList();
        List<String> recent = skills.stream()
            .sorted(Comparator.comparingLong(SkillRecord::createdAt).reversed())
            .limit(5)
            .map(SkillRecord::name)
            .toList();
        return new SkillStats(skills.size(), categories, averageSuccess, topUsed, recent, this.retiredSkills.size());
    }

    public void enforceSizeLimit(SkillLibrary library) {
        if (library == null) {
            return;
        }
        SkillRegistry registry = library.registry();
        while (registry.size() > SkillRegistry.MAX_SKILLS) {
            SkillRecord candidate = registry.allSkills().stream()
                .min(Comparator.comparingDouble(this::libraryScore))
                .orElse(null);
            if (candidate == null) {
                break;
            }
            retireSkill(candidate.name(), library);
        }
    }

    public void recordUsage(String skillName, SkillLibrary library) {
        if (skillName == null || skillName.isBlank()) {
            return;
        }
        this.usageCount.merge(skillName, 1, Integer::sum);
        if (library == null) {
            return;
        }
        SkillRecord skill = library.retrieve(skillName);
        if (skill == null) {
            return;
        }
        double recovered = Math.min(1.0D, skill.successRate() + DECAY_RATE);
        SkillRecord refreshed = new SkillRecord(
            skill.name(),
            skill.description(),
            skill.code(),
            skill.parameters(),
            recovered,
            skill.version(),
            skill.createdAt(),
            System.currentTimeMillis(),
            skill.category(),
            skill.tags(),
            skill.dependencies()
        );
        library.registry().register(refreshed);
    }

    public List<Map.Entry<String, Integer>> getUsageRanking() {
        return this.usageCount.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
            .toList();
    }

    public String generateHealthReport(SkillLibrary library) {
        SkillStats stats = collectStats(library);
        int needsImprove = library == null ? 0 : (int) library.registry().allSkills().stream().filter(skill -> skill.successRate() < AUTO_IMPROVE_THRESHOLD).count();
        int retireCandidates = library == null ? 0 : (int) library.registry().allSkills().stream().filter(this::isRetireCandidate).count();
        int active = getUsageRanking().stream().limit(5).toList().size();
        return "skill.lifecycle:health:skills="
            + stats.totalSkills()
            + ":improve=" + needsImprove
            + ":retire=" + retireCandidates
            + ":active=" + active;
    }

    public Map<String, Integer> usageCount() {
        return Map.copyOf(this.usageCount);
    }

    public Map<String, SkillRecord> retiredSkills() {
        return Map.copyOf(this.retiredSkills);
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public Map<String, String> statusSnapshot() {
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("learning_lifecycle_status", this.lastStatus);
        snapshot.put("learning_lifecycle_retired", String.valueOf(this.retiredSkills.size()));
        snapshot.put("learning_lifecycle_usage_top", getUsageRanking().stream().findFirst().map(Map.Entry::getKey).orElse("none"));
        snapshot.put("learning_lifecycle_health", generateHealthReport(null));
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
        Map<String, Integer> usageCount,
        Map<String, SkillRecord> retiredSkills,
        String lastStatus
    ) {
        this.usageCount.clear();
        if (usageCount != null) {
            this.usageCount.putAll(usageCount);
        }
        this.retiredSkills.clear();
        if (retiredSkills != null) {
            this.retiredSkills.putAll(retiredSkills);
        }
        this.lastStatus = lastStatus == null || lastStatus.isBlank() ? "skill.lifecycle:idle" : lastStatus;
    }

    public void tick(CompanionEntity companion, SkillLibrary library, CodeGenerationEngine codeGenerationEngine) {
        if (companion == null || companion.getWorld() == null || library == null) {
            return;
        }
        for (SkillExecutor.SkillExecutionLog log : library.executor().executionLogs()) {
            String fingerprint = log.skillName() + ":" + log.timestamp() + ":" + log.durationMs();
            if (this.processedExecutions.contains(fingerprint)) {
                continue;
            }
            this.processedExecutions.addLast(fingerprint);
            while (this.processedExecutions.size() > 256) {
                this.processedExecutions.removeFirst();
            }
            recordUsage(log.skillName(), library);
        }
        long gameTime = companion.getWorld().getTime();
        if (this.lastTick != Long.MIN_VALUE && gameTime - this.lastTick < LIFECYCLE_TICK_INTERVAL) {
            return;
        }
        this.lastTick = gameTime;
        applyDecay(library);
        autoImprove(library, codeGenerationEngine, companion);
        List<String> retirementTargets = library.registry().allSkills().stream()
            .filter(this::isRetireCandidate)
            .map(SkillRecord::name)
            .toList();
        for (String name : retirementTargets) {
            retireSkill(name, library);
        }
        enforceSizeLimit(library);
        this.lastStatus = generateHealthReport(library);
    }

    private double libraryScore(SkillRecord skill) {
        if (skill == null) {
            return 0.0D;
        }
        double usage = Math.min(1.0D, this.usageCount.getOrDefault(skill.name(), 0) / 20.0D);
        long ageMs = Math.max(0L, System.currentTimeMillis() - skill.createdAt());
        double recency = Math.max(0.0D, 1.0D - (ageMs / (double) (RETIRE_UNUSED_DAYS * MILLIS_PER_DAY)));
        return (skill.successRate() * 0.4D) + (usage * 0.3D) + (recency * 0.3D);
    }

    private boolean isRetireCandidate(SkillRecord skill) {
        if (skill == null) {
            return false;
        }
        long unusedMs = Math.max(0L, System.currentTimeMillis() - skill.lastUsedAt());
        return skill.successRate() < RETIRE_SUCCESS_THRESHOLD && unusedMs >= RETIRE_UNUSED_DAYS * MILLIS_PER_DAY;
    }

    private List<SkillRecord> appendHistory(List<SkillRecord> history, SkillRecord current) {
        LinkedHashSet<SkillRecord> updated = new LinkedHashSet<>(history == null ? List.of() : history);
        if (current != null) {
            updated.add(current);
        }
        return List.copyOf(updated);
    }
}
