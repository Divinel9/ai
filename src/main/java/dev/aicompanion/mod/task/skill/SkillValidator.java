package dev.aicompanion.mod.task.skill;

import dev.aicompanion.mod.dialogue.RegistryLexicon;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class SkillValidator {
    public static final int MAX_COORDINATE_DISTANCE = 1000;
    public static final int MAX_CODE_LINES = 200;
    public static final int MAX_CODE_CHARS = 10000;
    private static final Set<String> ALLOWED_PREFIXES = Set.of(
        "status:", "return:", "set:", "increment:", "require:", "expect:", "call:", "compose:", "step:",
        "condition:", "then:", "else:", "body:", "fallback:", "param:", "max_iter:", "name:"
    );
    private static final List<String> FORBIDDEN_APIS = List.of(
        "System.exit", "Runtime.getRuntime", "ProcessBuilder", ".exec(", "Class.forName", "getDeclaredMethod", "setAccessible"
    );
    private static final Pattern ITEM_PATTERN = Pattern.compile("(?:item|require:item|expect:item)=([a-z0-9_]+(?::[a-z][a-z0-9_]*)?)");
    private static final Pattern RECIPE_PATTERN = Pattern.compile("(?:recipe|craft)=([a-z0-9_]+(?::[a-z][a-z0-9_]*)?)");
    private static final Pattern BLOCK_PATTERN = Pattern.compile("(?:block|require:block)=([a-z0-9_]+(?::[a-z][a-z0-9_]*)?)");
    private static final Pattern ENTITY_PATTERN = Pattern.compile("(?:entity|require:entity)=([a-z0-9_]+(?::[a-z][a-z0-9_]*)?)");
    private static final Pattern AT_COUNT_PATTERN = Pattern.compile("@\\d+$");
    private static final Pattern COORD_PATTERN = Pattern.compile("(?:coord|pos)=(-?\\d+),(-?\\d+),(-?\\d+)");

    public record ValidationResult(boolean valid, List<String> errors, List<String> warnings) {}

    public List<String> validateItemReferences(String code) {
        return validateIdentifiers(code, ITEM_PATTERN, this::isKnownItem, "skill.validate:item");
    }

    public List<String> validateRecipeReferences(String code) {
        return validateIdentifiers(code, RECIPE_PATTERN, this::isKnownRecipe, "skill.validate:recipe");
    }

    public List<String> validateApiCalls(String code) {
        List<String> errors = new ArrayList<>();
        if (code == null || code.isBlank()) {
            return errors;
        }
        for (String forbidden : FORBIDDEN_APIS) {
            if (code.contains(forbidden)) {
                errors.add("skill.validate:api_forbidden:" + forbidden);
            }
        }
        for (String line : code.lines().map(String::trim).filter(line -> !line.isBlank() && !line.startsWith("#")).toList()) {
            boolean allowed = ALLOWED_PREFIXES.stream().anyMatch(line::startsWith);
            if (!allowed && line.contains(":")) {
                errors.add("skill.validate:api_unknown:" + line);
            }
        }
        return errors;
    }

    public List<String> detectInfiniteLoop(String code) {
        if (code == null || code.isBlank()) {
            return List.of();
        }
        String normalized = code.replace(" ", "");
        if ((normalized.contains("while(true)") || normalized.contains("for(;;)"))
            && !normalized.contains("break;")
            && !normalized.contains("return")) {
            return List.of("skill.validate:infinite_loop");
        }
        return List.of();
    }

    public List<String> validateBlockReferences(String code) {
        return validateIdentifiers(code, BLOCK_PATTERN, this::isKnownBlock, "skill.validate:block");
    }

    public List<String> validateEntityReferences(String code) {
        return validateIdentifiers(code, ENTITY_PATTERN, this::isKnownEntity, "skill.validate:entity");
    }

    public List<String> validateCoordinateRanges(String code) {
        if (code == null || code.isBlank()) {
            return List.of();
        }
        List<String> issues = new ArrayList<>();
        Matcher matcher = COORD_PATTERN.matcher(code);
        while (matcher.find()) {
            int x = parseInt(matcher.group(1));
            int y = parseInt(matcher.group(2));
            int z = parseInt(matcher.group(3));
            if (y < -64 || y > 320) {
                issues.add("skill.validate:coordinate_y");
            }
            if (Math.abs(x) > MAX_COORDINATE_DISTANCE || Math.abs(z) > MAX_COORDINATE_DISTANCE) {
                issues.add("skill.validate:coordinate_distance");
            }
        }
        return List.copyOf(new LinkedHashSet<>(issues));
    }

    public ValidationResult validate(String code) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        ValidationResult sizeResult = validateCodeSize(code);
        errors.addAll(sizeResult.errors());
        warnings.addAll(sizeResult.warnings());
        errors.addAll(validateItemReferences(code));
        errors.addAll(validateRecipeReferences(code));
        errors.addAll(validateApiCalls(code));
        errors.addAll(detectInfiniteLoop(code));
        errors.addAll(validateBlockReferences(code));
        errors.addAll(validateEntityReferences(code));
        warnings.addAll(validateCoordinateRanges(code));
        return new ValidationResult(errors.isEmpty(), List.copyOf(new LinkedHashSet<>(errors)), List.copyOf(new LinkedHashSet<>(warnings)));
    }

    public ValidationResult validateCodeSize(String code) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        String safeCode = code == null ? "" : code;
        if (safeCode.length() > MAX_CODE_CHARS) {
            errors.add("skill.validate:code_chars");
        }
        long lineCount = safeCode.lines().count();
        if (lineCount > MAX_CODE_LINES) {
            errors.add("skill.validate:code_lines");
        }
        long complexity = safeCode.lines().filter(line -> line.contains("call:") || line.contains("compose:") || line.contains("require:")).count();
        if (complexity > 64L) {
            warnings.add("skill.validate:code_complexity");
        }
        return new ValidationResult(errors.isEmpty(), List.copyOf(errors), List.copyOf(warnings));
    }

    private List<String> validateIdentifiers(String code, Pattern pattern, java.util.function.Predicate<String> validator, String prefix) {
        if (code == null || code.isBlank()) {
            return List.of();
        }
        List<String> issues = new ArrayList<>();
        Matcher matcher = pattern.matcher(code);
        while (matcher.find()) {
            String identifier = matcher.group(1);
            if (!validator.test(identifier)) {
                issues.add(prefix + ":" + identifier);
            }
        }
        return List.copyOf(new LinkedHashSet<>(issues));
    }

    private boolean isKnownItem(String itemId) {
        return checkRegistry(itemId, RegistryLexicon.resolveItem(itemId), Registries.ITEM);
    }

    private boolean isKnownRecipe(String recipeId) {
        return checkRegistry(recipeId, RegistryLexicon.resolveItem(recipeId), Registries.ITEM);
    }

    private boolean isKnownBlock(String blockId) {
        return checkRegistry(blockId, RegistryLexicon.resolveBlock(blockId), Registries.BLOCK);
    }

    private boolean isKnownEntity(String entityId) {
        return checkRegistry(entityId, RegistryLexicon.resolveEntity(entityId), Registries.ENTITY_TYPE);
    }

    private static boolean checkRegistry(String raw, String resolved, Registry<?> registry) {
        if (registry.size() <= 1) {
            Identifier id = identifier(normalizeId(raw, null));
            return id != null;
        }
        Identifier resolvedId = identifier(normalizeId(raw, resolved));
        if (resolvedId != null && registry.containsId(resolvedId)) {
            return true;
        }
        Identifier rawId = identifier(normalizeId(raw, null));
        return rawId != null && registry.containsId(rawId);
    }

    private static String normalizeId(String raw, String resolved) {
        String preferred = resolved == null || resolved.isBlank() ? raw : resolved;
        String normalized = preferred == null ? "" : preferred.trim().toLowerCase(Locale.ROOT);
        if (!normalized.contains(":")) {
            normalized = "minecraft:" + normalized;
        }
        return normalized;
    }

    private static Identifier identifier(String value) {
        return value == null || value.isBlank() ? null : Identifier.tryParse(value);
    }

    private static int parseInt(String raw) {
        try {
            return Integer.parseInt(raw);
        } catch (RuntimeException exception) {
            return 0;
        }
    }
}
