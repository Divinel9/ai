package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;

public final class CombatDialogue {
    static final String STATUS_COMBAT_DIALOGUE_PREFIX = "dialogue:combat:";
    private static final double LOW_HEALTH_THRESHOLD = 0.3D;

    public String getCombatLine(CombatPhase phase, int seed) {
        CombatPhase resolved = phase == null ? CombatPhase.START : phase;
        return STATUS_COMBAT_DIALOGUE_PREFIX + resolved.name().toLowerCase() + ":v" + (Math.floorMod(seed, 3) + 1);
    }

    public String getCombatLine(CombatPhase phase, String enemyType, double healthRatio) {
        CombatPhase resolved = healthRatio <= LOW_HEALTH_THRESHOLD && phase != CombatPhase.END ? CombatPhase.MID : (phase == null ? CombatPhase.START : phase);
        String normalizedEnemy = enemyType == null || enemyType.isBlank() ? "hostile" : enemyType;
        return STATUS_COMBAT_DIALOGUE_PREFIX + resolved.name().toLowerCase() + ":" + normalizedEnemy;
    }

    public String getCombatDialogue(String combatEvent, EmotionState emotion, SocialStyle style) {
        String normalized = combatEvent == null ? "start" : combatEvent.trim().toLowerCase();
        CombatPhase phase = normalized.contains("end") || normalized.contains("victory")
            ? CombatPhase.END
            : normalized.contains("mid") || normalized.contains("retreat") ? CombatPhase.MID : CombatPhase.START;
        String base = getCombatLine(phase, normalized.hashCode());
        String styled = ResponseTemplateLoader.getWithStyle("combat_dialogue." + normalized, base, style == null ? SocialStyle.ADAPTIVE : style);
        return ResponseTemplateLoader.getWithEmotion("combat_dialogue." + normalized, styled, emotion);
    }

    public String getBossFightDialogue(String bossType, EmotionState emotion) {
        String normalizedBoss = bossType == null || bossType.isBlank() ? "boss" : bossType.trim().toLowerCase();
        String fallback = STATUS_COMBAT_DIALOGUE_PREFIX + "boss:" + normalizedBoss;
        return ResponseTemplateLoader.getWithEmotion("combat_dialogue.boss." + normalizedBoss, fallback, emotion);
    }

    public enum CombatPhase {
        START,
        MID,
        END
    }
}
