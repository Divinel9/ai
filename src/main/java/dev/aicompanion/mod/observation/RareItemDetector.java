package dev.aicompanion.mod.observation;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class RareItemDetector {
    private static final Set<String> RARE_KEYWORDS = Set.of(
        "diamond", "netherite", "emerald", "enchanted", "totem", "elytra",
        "music_disc", "beacon", "nether_star", "dragon_egg", "trident",
        "golden_apple", "enchanted_golden_apple", "heart_of_the_sea",
        "shulker_box", "conduit", "wither_skeleton_skull"
    );
    private final Set<String> detectedItems = new LinkedHashSet<>();

    public String observe(List<String> nearbyItemIds) {
        try {
            List<String> newFinds = new ArrayList<>();
            if (nearbyItemIds != null) {
                for (String itemId : nearbyItemIds) {
                    String normalized = normalizeId(itemId);
                    if (isRare(normalized) && this.detectedItems.add(normalized)) {
                        newFinds.add(normalized);
                    }
                }
            }
            if (!newFinds.isEmpty()) {
                return statusCode("found", newFinds.get(0));
            }
            return statusCode("scanning", "none");
        } catch (Exception e) {
            return statusCode("error", "none");
        }
    }

    public boolean isRare(String normalizedId) {
        if (normalizedId == null || normalizedId.isBlank()) {
            return false;
        }
        for (String keyword : RARE_KEYWORDS) {
            if (normalizedId.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    public int getDetectedCount() {
        return this.detectedItems.size();
    }

    public Set<String> getDetectedItems() {
        return Set.copyOf(this.detectedItems);
    }

    private String normalizeId(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String lower = value.trim().toLowerCase(java.util.Locale.ROOT);
        if (lower.contains(":")) {
            lower = lower.substring(lower.indexOf(':') + 1);
        }
        return lower;
    }

    public String statusCode(String state, String item) {
        return "observation:rare_item:state=" + state
            + ":item=" + item
            + ":total_found=" + this.detectedItems.size();
    }
}
