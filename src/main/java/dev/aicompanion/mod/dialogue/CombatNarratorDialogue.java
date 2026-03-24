package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;

public final class CombatNarratorDialogue {
    private final CombatDialogue combatDialogue = new CombatDialogue();

    public NarrationLine narrate(
        String enemyType,
        CombatDialogue.CombatPhase phase,
        double healthRatio,
        boolean allyAdvantage,
        SocialStyle style
    ) {
        CombatDialogue.CombatPhase resolvedPhase = phase == null ? CombatDialogue.CombatPhase.START : phase;
        String base = isBoss(enemyType)
            ? this.combatDialogue.getBossFightDialogue(enemyType, allyAdvantage ? EmotionState.EXCITED : EmotionState.ALERT)
            : this.combatDialogue.getCombatDialogue(resolvedPhase.name(), EmotionState.ALERT, style);
        int urgency = healthRatio < 0.35D ? 5 : allyAdvantage ? 2 : 4;
        String focus = healthRatio < 0.35D ? "finish" : allyAdvantage ? "pressure" : "stabilize";
        return new NarrationLine(base + "|focus=" + focus, urgency, focus);
    }

    private boolean isBoss(String enemyType) {
        if (enemyType == null) {
            return false;
        }
        String normalized = enemyType.trim().toLowerCase();
        return normalized.contains("dragon") || normalized.contains("wither") || normalized.contains("warden");
    }

    public record NarrationLine(String message, int urgency, String focus) {
    }
}
