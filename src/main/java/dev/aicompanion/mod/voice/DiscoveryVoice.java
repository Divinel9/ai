package dev.aicompanion.mod.voice;

import java.util.Set;

public final class DiscoveryVoice {
    static final Set<String> NOTABLE_DISCOVERIES = Set.of("diamond_ore", "ancient_debris", "spawner", "village", "stronghold");

    public String onDiscovery(String discoveryType, String target) {
        String type = discoveryType == null || discoveryType.isBlank() ? "unknown" : discoveryType;
        String safeTarget = target == null || target.isBlank() ? "unknown" : target;
        return "voice:discovery:" + type + "=" + safeTarget;
    }

    public boolean isNotable(String target) {
        return target != null && NOTABLE_DISCOVERIES.contains(target);
    }

    public String classifyDiscovery(String target) {
        return isNotable(target) ? "voice:discovery:notable" : "voice:discovery:normal";
    }
}
