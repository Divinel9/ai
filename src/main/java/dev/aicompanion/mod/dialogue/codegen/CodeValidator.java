package dev.aicompanion.mod.dialogue.codegen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public final class CodeValidator {
    public static final int MAX_LOOP_ITERATIONS = 1000;
    public static final long EXECUTION_TIMEOUT_MS = 5000L;
    private static final Set<String> FORBIDDEN_APIS = Set.of(
        "system.exit",
        "runtime.exec",
        "java.io.",
        "java.nio.",
        "java.net.",
        "socket",
        "class.forname",
        "getdeclared",
        "reflect"
    );
    private static final Pattern METHOD_PATTERN = Pattern.compile("SkillResult\\s+([a-zA-Z0-9_]+)\\s*\\(\\s*SkillContext\\s+[a-zA-Z0-9_]+\\s*\\)");
    private static final Pattern QUOTED_RESOURCE_PATTERN = Pattern.compile("\"([a-z0-9_:-]+)\"");

    public ValidationResult validate(GeneratedCode generatedCode) {
        if (generatedCode == null || generatedCode.sourceCode().isBlank()) {
            return new ValidationResult(false, List.of("codegen:validation:empty"), "empty");
        }
        String source = generatedCode.sourceCode();
        List<String> problems = new ArrayList<>();
        if (!METHOD_PATTERN.matcher(source).find()) {
            problems.add("codegen:validation:method_signature");
        }
        String normalized = source.toLowerCase(Locale.ROOT);
        FORBIDDEN_APIS.stream().filter(normalized::contains).forEach(api -> problems.add("codegen:validation:forbidden_api=" + sanitize(api)));
        if (normalized.contains("while(true)") || normalized.contains("for(;;)")) {
            problems.add("codegen:validation:infinite_loop");
        }
        validateReferencedResources(source, problems);
        return new ValidationResult(problems.isEmpty(), List.copyOf(problems), problems.isEmpty() ? "ok" : problems.get(0));
    }

    private void validateReferencedResources(String source, List<String> problems) {
        Matcher matcher = QUOTED_RESOURCE_PATTERN.matcher(source == null ? "" : source);
        while (matcher.find()) {
            String token = matcher.group(1);
            if (!token.contains(":")) {
                continue;
            }
            long colonCount = token.chars().filter(ch -> ch == ':').count();
            if (colonCount != 1) {
                continue;
            }
            Identifier identifier = Identifier.tryParse(token);
            if (identifier == null) {
                problems.add("codegen:validation:invalid_id=" + sanitize(token));
                continue;
            }
            boolean registryPopulated = Registries.ITEM.size() > 1 || Registries.BLOCK.size() > 1 || Registries.ENTITY_TYPE.size() > 1;
            if (!registryPopulated) {
                continue;
            }
            boolean exists = Registries.ITEM.containsId(identifier) || Registries.BLOCK.containsId(identifier) || Registries.ENTITY_TYPE.containsId(identifier);
            if (!exists) {
                problems.add("codegen:validation:missing_id=" + sanitize(token));
            }
        }
    }

    private static String sanitize(String value) {
        return value == null ? "unknown" : value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9:_-]+", "_");
    }

    public record ValidationResult(boolean valid, List<String> problems, String summary) {
        public ValidationResult {
            problems = problems == null ? List.of() : List.copyOf(problems);
            summary = summary == null ? "" : summary;
        }
    }
}
