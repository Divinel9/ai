package dev.aicompanion.mod.task.skill;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public final class SkillLibrary {
    public static final double MIN_SIMILARITY_THRESHOLD = 0.6D;

    private final SkillRegistry registry = new SkillRegistry();
    private final SkillEmbedding embedding = new TfIdfSkillEmbedding();
    private final SkillComposer composer = new SkillComposer(this.registry);
    private final SkillExecutor executor = new SkillExecutor(this.registry, this.composer);
    private final SkillVersionManager versionManager = new SkillVersionManager(this.registry);
    private final SkillValidator validator = new SkillValidator();
    private final SkillNbtSerializer serializer = new SkillNbtSerializer();
    private String lastQuery = "";
    private String lastExecutedSkill = "";

    public SkillRegistry registry() {
        return this.registry;
    }

    public SkillComposer composer() {
        return this.composer;
    }

    public SkillExecutor executor() {
        return this.executor;
    }

    public SkillVersionManager versionManager() {
        return this.versionManager;
    }

    public SkillValidator validator() {
        return this.validator;
    }

    public boolean store(SkillRecord skill) {
        if (skill == null) {
            return false;
        }
        SkillValidator.ValidationResult validation = this.validator.validate(skill.code());
        if (!validation.valid()) {
            return false;
        }
        return this.registry.register(skill);
    }

    public SkillRecord retrieve(String name) {
        return this.registry.get(name);
    }

    public SkillExecutionResult execute(String name, Map<String, Object> context) {
        SkillRecord skill = retrieve(name);
        if (skill == null) {
            return SkillExecutionResult.failure("skill.library:missing", 0L, Map.of("skill", name));
        }
        SkillRecord used = skill.withUsed();
        this.registry.register(used);
        this.lastExecutedSkill = used.name();
        SkillExecutionResult result = this.executor.execute(used, mergeArguments(used, context));
        this.registry.register(used.withUpdatedSuccessRate(result.success()));
        return result;
    }

    public List<TfIdfSkillEmbedding.SimilarSkill> search(String query, int topK) {
        this.lastQuery = query == null ? "" : query.trim();
        if (this.embedding instanceof TfIdfSkillEmbedding tfIdfSkillEmbedding) {
            return tfIdfSkillEmbedding.findSimilar(query, this.registry.allSkills(), topK);
        }
        return List.of();
    }

    public SkillExecutionResult execute(SkillRecord skill, Map<String, Object> context) {
        if (skill == null) {
            return SkillExecutionResult.failure("skill.library:missing", 0L, Map.of());
        }
        if (!this.registry.contains(skill.name())) {
            store(skill);
        }
        return execute(skill.name(), context);
    }

    public SkillExecutionResult findAndExecute(String query, Map<String, Object> context) {
        List<TfIdfSkillEmbedding.SimilarSkill> matches = search(query, 5);
        if (matches.isEmpty()) {
            return null;
        }
        TfIdfSkillEmbedding.SimilarSkill best = matches.get(0);
        if (best.similarity() < MIN_SIMILARITY_THRESHOLD) {
            return null;
        }
        Map<String, Object> mergedContext = new LinkedHashMap<>(context == null ? Map.of() : context);
        mergedContext.put("arguments", inferArguments(best.skill(), query));
        return execute(best.skill().name(), mergedContext);
    }

    public NbtCompound writeNbt() {
        return this.serializer.serializeRegistry(this.registry);
    }

    public void readNbt(NbtCompound nbt) {
        SkillRegistry restored = this.serializer.deserializeRegistry(nbt);
        this.registry.replaceRegistry(restored.snapshot());
        restored.versionHistorySnapshot().forEach(this.registry::replaceHistory);
    }

    public Map<String, String> statusSnapshot() {
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("learning_skill_count", String.valueOf(this.registry.size()));
        snapshot.put("learning_skill_top", this.registry.getTopSkills(1).stream().map(SkillRecord::name).findFirst().orElse("none"));
        snapshot.put("learning_skill_recent", this.registry.getRecentlyUsed(1).stream().map(SkillRecord::name).findFirst().orElse("none"));
        snapshot.put("learning_skill_query", this.lastQuery.isBlank() ? "none" : this.lastQuery.toLowerCase(Locale.ROOT));
        snapshot.put("learning_skill_last_execute", this.lastExecutedSkill.isBlank() ? "none" : this.lastExecutedSkill);
        snapshot.put("learning_skill_duplicates", String.valueOf(this.registry.findDuplicates().size()));
        return snapshot;
    }

    private static Map<String, Object> mergeArguments(SkillRecord skill, Map<String, Object> context) {
        Map<String, Object> merged = new LinkedHashMap<>(context == null ? Map.of() : context);
        merged.putIfAbsent("arguments", inferArguments(skill, String.valueOf(merged.getOrDefault("query", ""))));
        return merged;
    }

    private static Map<String, String> inferArguments(SkillRecord skill, String query) {
        if (skill == null || skill.parameters().isEmpty()) {
            return Map.of();
        }
        LinkedHashMap<String, String> arguments = new LinkedHashMap<>();
        String safeQuery = query == null ? "" : query.trim();
        for (String token : safeQuery.split("\\s+")) {
            int delimiter = token.indexOf('=');
            if (delimiter > 0) {
                arguments.put(token.substring(0, delimiter).trim(), token.substring(delimiter + 1).trim());
            }
        }
        if (arguments.isEmpty() && skill.parameters().size() == 1 && !safeQuery.isBlank()) {
            arguments.put(skill.parameters().keySet().iterator().next(), safeQuery);
        }
        return arguments;
    }
}
