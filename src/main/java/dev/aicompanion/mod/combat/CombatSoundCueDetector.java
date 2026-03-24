package dev.aicompanion.mod.combat;

import java.util.Locale;

public final class CombatSoundCueDetector {
    public SoundCue detect(String cueText) {
        String normalized = cueText == null ? "" : cueText.toLowerCase(Locale.ROOT);
        if (normalized.contains("ssss")) {
            return new SoundCue("creeper_hiss", 5, "evade");
        }
        if (normalized.contains("roar")) {
            return new SoundCue("heavy_hostile", 4, "brace");
        }
        if (normalized.contains("rattle")) {
            return new SoundCue("skeleton_ready", 3, "shield");
        }
        return new SoundCue("unknown", 1, "scan");
    }

    public record SoundCue(String type, int danger, String response) {
    }
}
