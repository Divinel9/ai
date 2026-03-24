package dev.aicompanion.mod.dialogue;

import java.util.List;
import java.util.Locale;

public final class TargetReferenceParser {
    static final List<String> TARGET_NEAR_MARKERS = RegistryLexicon.getTargetNearMarkers();
    static final double TARGET_RESOLVE_RADIUS = 16.0D;
    private static final List<String> TARGET_DEICTIC_ENTITY_MARKERS = List.of("저 몹", "그 몹", "이 몹", "저 적", "그 적", "이 적");
    private static final List<String> TARGET_DEICTIC_BLOCK_MARKERS = List.of("이 블록", "저 블록", "그 블록", "이거", "저거", "그거");

    public TargetReference parseTarget(String input) {
        String normalized = normalize(input);
        if (RegistryLexicon.matchesTargetAll(normalized)) {
            return new TargetReference("all", true, false);
        }
        if (RegistryLexicon.matchesTargetSelf(normalized)) {
            return new TargetReference("player", false, true);
        }
        if (TARGET_NEAR_MARKERS.stream().anyMatch(normalized::contains)) {
            return new TargetReference("nearest_enemy", false, false);
        }
        if (TARGET_DEICTIC_ENTITY_MARKERS.stream().anyMatch(normalized::contains)) {
            return new TargetReference("deictic_entity", false, false);
        }
        if (TARGET_DEICTIC_BLOCK_MARKERS.stream().anyMatch(normalized::contains)) {
            return new TargetReference("deictic_block", false, false);
        }
        if (RegistryLexicon.matchesTargetDeictic(normalized)) {
            return new TargetReference(normalized, false, false);
        }
        return new TargetReference("", false, false);
    }

    public record TargetReference(String value, boolean multiTarget, boolean selfTarget) {
    }

    public String resolveTargetFromSight(String reference, List<String> visibleEntities, List<String> nearbyBlocks) {
        String normalized = normalize(reference);
        if (RegistryLexicon.matchesTargetZombie(normalized)) {
            return visibleEntities == null
                ? "zombie"
                : visibleEntities.stream()
                    .filter(entity -> entity.toLowerCase(Locale.ROOT).contains("zombie") || RegistryLexicon.matchesTargetZombie(entity))
                    .findFirst()
                    .orElse("zombie");
        }
        if (TARGET_DEICTIC_ENTITY_MARKERS.stream().anyMatch(normalized::contains) && visibleEntities != null && !visibleEntities.isEmpty()) {
            return visibleEntities.getFirst();
        }
        if (RegistryLexicon.matchesTargetBlock(normalized)) {
            return nearbyBlocks == null || nearbyBlocks.isEmpty() ? "block" : nearbyBlocks.get(0);
        }
        if (TARGET_DEICTIC_BLOCK_MARKERS.stream().anyMatch(normalized::contains) && nearbyBlocks != null && !nearbyBlocks.isEmpty()) {
            return nearbyBlocks.getFirst();
        }
        if (RegistryLexicon.matchesTargetProximal(normalized) && nearbyBlocks != null && !nearbyBlocks.isEmpty()) {
            return nearbyBlocks.get(0);
        }
        if (visibleEntities != null && !visibleEntities.isEmpty()) {
            return visibleEntities.get(0);
        }
        if (nearbyBlocks != null && !nearbyBlocks.isEmpty()) {
            return nearbyBlocks.get(0);
        }
        return "";
    }

    private static String normalize(String input) {
        return input == null ? "" : input.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
