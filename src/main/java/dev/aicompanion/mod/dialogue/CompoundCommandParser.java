package dev.aicompanion.mod.dialogue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CompoundCommandParser {
    static final List<String> COMPOUND_DELIMITERS = List.of("하고", "그리고", "이랑");
    static final List<String> SEQUENTIAL_MARKERS = List.of("하고 나서", "한 다음", "끝나면");
    static final List<String> PARALLEL_MARKERS = List.of("하면서", "동시에");
    static final List<String> REPLACEMENT_MARKERS = List.of("말고 그냥", "대신", "말고");
    private static final List<String> REPLACEMENT_FILLERS = List.of("그냥", "대신", "이거", "저거", "그거");

    private CompoundCommandParser() {
    }

    public static List<String> parseCompound(String input) {
        return splitSequential(input, COMPOUND_DELIMITERS);
    }

    public static List<String> parseSequential(String input) {
        return splitSequential(input, SEQUENTIAL_MARKERS);
    }

    public static List<String> parseParallel(String input) {
        return splitSequential(input, PARALLEL_MARKERS);
    }

    public static ReplacementCommand parseReplacement(String input) {
        String normalized = input == null ? "" : input.trim().replaceAll("\\s+", " ");
        for (String marker : REPLACEMENT_MARKERS) {
            int index = normalized.indexOf(marker);
            if (index > 0) {
                String before = normalized.substring(0, index).trim();
                String after = normalizeReplacementTarget(normalized.substring(index + marker.length()).trim());
                if (!before.isBlank() && !after.isBlank() && looksLikeReplacementTarget(after)) {
                    return new ReplacementCommand(before, after);
                }
            }
        }
        return new ReplacementCommand(normalized, "");
    }

    private static String normalizeReplacementTarget(String target) {
        String normalized = target == null ? "" : target.trim();
        for (String filler : REPLACEMENT_FILLERS) {
            if (normalized.startsWith(filler + " ")) {
                normalized = normalized.substring(filler.length()).trim();
            }
        }
        return normalized;
    }

    private static boolean looksLikeReplacementTarget(String target) {
        if (target == null || target.isBlank()) {
            return false;
        }
        if (containsResolvableTarget(target)) {
            return true;
        }
        int firstSpace = target.indexOf(' ');
        if (firstSpace > 0) {
            return containsResolvableTarget(target.substring(0, firstSpace).trim());
        }
        return false;
    }

    private static boolean containsResolvableTarget(String text) {
        return !RegistryLexicon.resolveEntity(text).isBlank()
            || !RegistryLexicon.resolveBlock(text).isBlank()
            || !RegistryLexicon.resolveItem(text).isBlank()
            || !RegistryLexicon.resolveInteractable(text).isBlank()
            || "이거".equals(text)
            || "저거".equals(text)
            || "그거".equals(text);
    }

    public static List<String> splitSequential(String text, List<String> conjunctions) {
        String normalized = text == null ? "" : text.trim();
        if (normalized.isBlank() || conjunctions == null || conjunctions.isEmpty()) {
            return normalized.isBlank() ? List.of() : List.of(normalized);
        }
        String working = normalized;
        for (String conjunction : conjunctions) {
            if (conjunction == null || conjunction.isBlank()) {
                continue;
            }
            working = working.replace(conjunction, "|||");
        }
        String[] segments = working.split("\\|\\|\\|");
        List<String> result = new ArrayList<>();
        for (String segment : segments) {
            String cleaned = cleanupSegment(segment);
            if (!cleaned.isBlank()) {
                result.add(cleaned);
            }
        }
        return result.isEmpty() ? List.of(normalized) : List.copyOf(result);
    }

    public static List<DialogueIntent> parseSequence(String text, KoreanIntentHeuristics heuristics) {
        if (heuristics == null) {
            return List.of();
        }
        List<String> segments = splitSequential(text, RegistryLexicon.getSequenceConjunctions());
        List<DialogueIntent> intents = new ArrayList<>();
        for (int i = 0; i < segments.size(); i++) {
            String segment = restoreImperativeEnding(segments.get(i), i < segments.size() - 1);
            heuristics.infer(segment, segment).ifPresent(intents::add);
        }
        return List.copyOf(intents);
    }

    private static String cleanupSegment(String segment) {
        String cleaned = segment == null ? "" : segment.trim();
        String lowered = cleaned.toLowerCase(Locale.ROOT);
        if (lowered.startsWith("그리고 ")) {
            cleaned = cleaned.substring("그리고 ".length()).trim();
        }
        return cleaned;
    }

    private static String restoreImperativeEnding(String segment, boolean intermediateStep) {
        String cleaned = cleanupSegment(segment);
        if (!intermediateStep || cleaned.isBlank()) {
            return cleaned;
        }
        if (cleaned.endsWith("해줘") || cleaned.endsWith("줘") || cleaned.endsWith("해")) {
            return cleaned;
        }
        if (cleaned.endsWith("베") || cleaned.endsWith("캐") || cleaned.endsWith("깨") || cleaned.endsWith("파")) {
            return cleaned + "줘";
        }
        if (cleaned.endsWith("막아") || cleaned.endsWith("지켜")) {
            return cleaned + "줘";
        }
        return cleaned + " 해줘";
    }

    public record ReplacementCommand(String cancelTarget, String replacementTarget) {
    }
}
