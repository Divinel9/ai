package dev.aicompanion.mod.task.skill;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public record SkillRecord(
    String name,
    String description,
    String code,
    Map<String, String> parameters,
    double successRate,
    int version,
    long createdAt,
    long lastUsedAt,
    SkillRegistry.SkillCategory category,
    Set<String> tags,
    List<String> dependencies
) {
    public static final double SUCCESS_RATE_ALPHA = 0.3D;

    public SkillRecord(String name, String description, String code, Map<String, String> parameters, double successRate, int version, long createdAt, long lastUsedAt) {
        this(name, description, code, parameters, successRate, version, createdAt, lastUsedAt, SkillRegistry.SkillCategory.UTILITY, Set.of(), List.of());
    }

    public SkillRecord {
        name = sanitize(name);
        description = sanitize(description);
        code = code == null ? "" : code.trim();
        parameters = sanitizeParameters(parameters);
        successRate = clamp(successRate);
        version = Math.max(1, version);
        createdAt = Math.max(0L, createdAt);
        lastUsedAt = Math.max(0L, lastUsedAt);
        category = category == null ? SkillRegistry.SkillCategory.UTILITY : category;
        tags = sanitizeTags(tags);
        dependencies = sanitizeDependencies(dependencies, name);
    }

    public SkillRecord withUpdatedSuccessRate(boolean succeeded) {
        double sample = succeeded ? 1.0D : 0.0D;
        double baseline = this.successRate <= 0.0D && this.version <= 1 ? 0.5D : this.successRate;
        double updated = baseline * (1.0D - SUCCESS_RATE_ALPHA) + sample * SUCCESS_RATE_ALPHA;
        return new SkillRecord(
            this.name,
            this.description,
            this.code,
            this.parameters,
            updated,
            this.version,
            this.createdAt,
            this.lastUsedAt,
            this.category,
            this.tags,
            this.dependencies
        );
    }

    public SkillRecord withNewVersion(String updatedCode) {
        long now = System.currentTimeMillis();
        return new SkillRecord(
            this.name,
            this.description,
            updatedCode,
            this.parameters,
            this.successRate,
            this.version + 1,
            now,
            this.lastUsedAt,
            this.category,
            this.tags,
            this.dependencies
        );
    }

    public SkillRecord withUsed() {
        long now = System.currentTimeMillis();
        return new SkillRecord(
            this.name,
            this.description,
            this.code,
            this.parameters,
            this.successRate,
            this.version,
            this.createdAt,
            now,
            this.category,
            this.tags,
            this.dependencies
        );
    }

    public SkillRecord withCategory(SkillRegistry.SkillCategory updatedCategory) {
        return new SkillRecord(
            this.name,
            this.description,
            this.code,
            this.parameters,
            this.successRate,
            this.version,
            this.createdAt,
            this.lastUsedAt,
            updatedCategory,
            this.tags,
            this.dependencies
        );
    }

    public SkillRecord withTags(Set<String> updatedTags) {
        return new SkillRecord(
            this.name,
            this.description,
            this.code,
            this.parameters,
            this.successRate,
            this.version,
            this.createdAt,
            this.lastUsedAt,
            this.category,
            updatedTags,
            this.dependencies
        );
    }

    public SkillRecord withDependencies(List<String> updatedDependencies) {
        return new SkillRecord(
            this.name,
            this.description,
            this.code,
            this.parameters,
            this.successRate,
            this.version,
            this.createdAt,
            this.lastUsedAt,
            this.category,
            this.tags,
            updatedDependencies
        );
    }

    public void validateParameters(Map<String, String> args) {
        Map<String, String> safeArgs = args == null ? Map.of() : args;
        for (Map.Entry<String, String> entry : this.parameters.entrySet()) {
            ParameterSpec spec = ParameterSpec.parse(entry.getValue());
            String key = entry.getKey();
            String raw = safeArgs.get(key);
            if ((raw == null || raw.isBlank()) && spec.required()) {
                throw new MissingParameterException(this.name, key);
            }
            if (raw == null || raw.isBlank()) {
                continue;
            }
            spec.validate(key, raw);
        }
    }

    private static Map<String, String> sanitizeParameters(Map<String, String> parameters) {
        if (parameters == null || parameters.isEmpty()) {
            return Map.of();
        }
        LinkedHashMap<String, String> sanitized = new LinkedHashMap<>();
        parameters.forEach((key, value) -> {
            String safeKey = sanitize(key);
            if (safeKey.isBlank()) {
                return;
            }
            sanitized.put(safeKey, value == null || value.isBlank() ? "string:optional" : value.trim().toLowerCase(Locale.ROOT));
        });
        return Map.copyOf(sanitized);
    }

    private static Set<String> sanitizeTags(Set<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return Set.of();
        }
        LinkedHashSet<String> sanitized = new LinkedHashSet<>();
        for (String tag : tags) {
            String safe = sanitize(tag);
            if (!safe.isBlank()) {
                sanitized.add(safe.toLowerCase(Locale.ROOT));
            }
        }
        return Set.copyOf(sanitized);
    }

    private static List<String> sanitizeDependencies(List<String> dependencies, String selfName) {
        if (dependencies == null || dependencies.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> sanitized = new LinkedHashSet<>();
        for (String dependency : dependencies) {
            String safe = sanitize(dependency);
            if (!safe.isBlank() && !safe.equals(selfName)) {
                sanitized.add(safe);
            }
        }
        return List.copyOf(sanitized);
    }

    private static String sanitize(String value) {
        return value == null ? "" : value.trim();
    }

    private static double clamp(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    public static final class MissingParameterException extends RuntimeException {
        public MissingParameterException(String skillName, String parameterName) {
            super("skill.missing_parameter:skill=" + sanitize(skillName) + ":parameter=" + sanitize(parameterName));
        }
    }

    private record ParameterSpec(String type, boolean required) {
        private static ParameterSpec parse(String raw) {
            if (raw == null || raw.isBlank()) {
                return new ParameterSpec("string", false);
            }
            String[] parts = raw.toLowerCase(Locale.ROOT).split(":");
            String parsedType = parts.length == 0 || parts[0].isBlank() ? "string" : parts[0];
            boolean parsedRequired = false;
            for (int index = 1; index < parts.length; index++) {
                if ("required".equals(parts[index])) {
                    parsedRequired = true;
                }
            }
            return new ParameterSpec(parsedType, parsedRequired);
        }

        private void validate(String key, String raw) {
            try {
                switch (this.type) {
                    case "int" -> Integer.parseInt(raw);
                    case "double" -> Double.parseDouble(raw);
                    case "long" -> Long.parseLong(raw);
                    default -> {
                    }
                }
            } catch (RuntimeException exception) {
                throw new IllegalArgumentException("skill.parameter_type_mismatch:key=" + sanitize(key) + ":type=" + this.type);
            }
        }
    }
}
