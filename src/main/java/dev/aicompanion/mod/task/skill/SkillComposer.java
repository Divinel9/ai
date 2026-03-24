package dev.aicompanion.mod.task.skill;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

public final class SkillComposer {
    public static final int DEFAULT_MAX_ITERATIONS = 50;

    public enum CompositionType {
        SEQUENTIAL,
        CONDITIONAL,
        LOOP,
        PARALLEL,
        PIPELINE,
        FALLBACK
    }

    public record CompositeSkill(
        String name,
        CompositionType type,
        List<String> steps,
        Map<String, String> sharedParams,
        String conditionSkill,
        String thenSkill,
        String elseSkill,
        String bodySkill,
        int maxIterations,
        String fallbackSkill
    ) {
        public CompositeSkill {
            name = name == null ? "" : name.trim();
            type = type == null ? CompositionType.SEQUENTIAL : type;
            steps = steps == null ? List.of() : List.copyOf(steps.stream().filter(step -> step != null && !step.isBlank()).map(String::trim).toList());
            sharedParams = sharedParams == null ? Map.of() : Map.copyOf(new LinkedHashMap<>(sharedParams));
            conditionSkill = conditionSkill == null ? "" : conditionSkill.trim();
            thenSkill = thenSkill == null ? "" : thenSkill.trim();
            elseSkill = elseSkill == null ? "" : elseSkill.trim();
            bodySkill = bodySkill == null ? "" : bodySkill.trim();
            maxIterations = Math.max(1, maxIterations);
            fallbackSkill = fallbackSkill == null ? "" : fallbackSkill.trim();
        }
    }

    private final SkillRegistry registry;

    public SkillComposer(SkillRegistry registry) {
        this.registry = registry;
    }

    public CompositeSkill composeSequential(String name, List<String> skillNames) {
        return new CompositeSkill(name, CompositionType.SEQUENTIAL, skillNames, Map.of(), "", "", "", "", DEFAULT_MAX_ITERATIONS, "");
    }

    public CompositeSkill composeConditional(String name, String conditionSkill, String thenSkill, String elseSkill) {
        return new CompositeSkill(name, CompositionType.CONDITIONAL, List.of(), Map.of(), conditionSkill, thenSkill, elseSkill, "", DEFAULT_MAX_ITERATIONS, "");
    }

    public CompositeSkill composeLoop(String name, String bodySkill, String conditionSkill, int maxIter) {
        return new CompositeSkill(name, CompositionType.LOOP, List.of(), Map.of(), conditionSkill, "", "", bodySkill, maxIter <= 0 ? DEFAULT_MAX_ITERATIONS : maxIter, "");
    }

    public CompositeSkill composeParallel(String name, List<String> skillNames) {
        return new CompositeSkill(name, CompositionType.PARALLEL, skillNames, Map.of(), "", "", "", "", DEFAULT_MAX_ITERATIONS, "");
    }

    public CompositeSkill composePipeline(String name, List<String> skillNames) {
        return new CompositeSkill(name, CompositionType.PIPELINE, skillNames, Map.of(), "", "", "", "", DEFAULT_MAX_ITERATIONS, "");
    }

    public CompositeSkill composeWithFallback(String name, String primarySkill, String fallbackSkill) {
        return new CompositeSkill(name, CompositionType.FALLBACK, List.of(primarySkill), Map.of(), "", "", "", "", DEFAULT_MAX_ITERATIONS, fallbackSkill);
    }

    public SkillRecord toSkillRecord(CompositeSkill composite) {
        String code = serialize(composite);
        return new SkillRecord(
            composite.name(),
            "skill.compose:" + composite.type().name().toLowerCase(java.util.Locale.ROOT),
            code,
            composite.sharedParams(),
            0.5D,
            1,
            System.currentTimeMillis(),
            0L,
            SkillRegistry.SkillCategory.UTILITY,
            java.util.Set.of("composite"),
            composite.steps()
        );
    }

    public String serialize(CompositeSkill composite) {
        StringJoiner joiner = new StringJoiner("\n");
        joiner.add("compose:type=" + composite.type().name().toLowerCase(java.util.Locale.ROOT));
        for (String step : composite.steps()) {
            joiner.add("step:" + step);
        }
        composite.sharedParams().forEach((key, value) -> joiner.add("param:" + key + "=" + value));
        if (!composite.conditionSkill().isBlank()) {
            joiner.add("condition:" + composite.conditionSkill());
        }
        if (!composite.thenSkill().isBlank()) {
            joiner.add("then:" + composite.thenSkill());
        }
        if (!composite.elseSkill().isBlank()) {
            joiner.add("else:" + composite.elseSkill());
        }
        if (!composite.bodySkill().isBlank()) {
            joiner.add("body:" + composite.bodySkill());
        }
        joiner.add("max_iter:" + composite.maxIterations());
        if (!composite.fallbackSkill().isBlank()) {
            joiner.add("fallback:" + composite.fallbackSkill());
        }
        return joiner.toString();
    }

    public CompositeSkill deserialize(String code) {
        List<String> lines = code == null ? List.of() : code.lines().map(String::trim).filter(line -> !line.isBlank()).toList();
        CompositionType type = CompositionType.SEQUENTIAL;
        java.util.ArrayList<String> steps = new java.util.ArrayList<>();
        java.util.LinkedHashMap<String, String> sharedParams = new java.util.LinkedHashMap<>();
        String conditionSkill = "";
        String thenSkill = "";
        String elseSkill = "";
        String bodySkill = "";
        String fallbackSkill = "";
        int maxIterations = DEFAULT_MAX_ITERATIONS;
        String name = "";
        for (String line : lines) {
            if (line.startsWith("compose:type=")) {
                type = parseType(line.substring("compose:type=".length()));
            } else if (line.startsWith("step:")) {
                steps.add(line.substring("step:".length()).trim());
            } else if (line.startsWith("param:")) {
                int delimiter = line.indexOf('=');
                if (delimiter > 0) {
                    sharedParams.put(line.substring("param:".length(), delimiter).trim(), line.substring(delimiter + 1).trim());
                }
            } else if (line.startsWith("condition:")) {
                conditionSkill = line.substring("condition:".length()).trim();
            } else if (line.startsWith("then:")) {
                thenSkill = line.substring("then:".length()).trim();
            } else if (line.startsWith("else:")) {
                elseSkill = line.substring("else:".length()).trim();
            } else if (line.startsWith("body:")) {
                bodySkill = line.substring("body:".length()).trim();
            } else if (line.startsWith("fallback:")) {
                fallbackSkill = line.substring("fallback:".length()).trim();
            } else if (line.startsWith("max_iter:")) {
                try {
                    maxIterations = Integer.parseInt(line.substring("max_iter:".length()).trim());
                } catch (RuntimeException exception) {
                    maxIterations = DEFAULT_MAX_ITERATIONS;
                }
            } else if (line.startsWith("name:")) {
                name = line.substring("name:".length()).trim();
            }
        }
        return new CompositeSkill(name, type, steps, sharedParams, conditionSkill, thenSkill, elseSkill, bodySkill, maxIterations, fallbackSkill);
    }

    public boolean canCompose(List<String> skillNames) {
        if (skillNames == null || skillNames.isEmpty()) {
            return false;
        }
        return skillNames.stream().allMatch(this.registry::contains);
    }

    private static CompositionType parseType(String value) {
        try {
            return CompositionType.valueOf(value.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (RuntimeException exception) {
            return CompositionType.SEQUENTIAL;
        }
    }
}
