package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.entity.CompanionEntity;

public final class DialogueSkillSelector {
    public Skill select(CompanionEntity companion, String situation) {
        SkillLibrary library = companion != null && companion.getCompanionBrain() != null
            ? companion.getCompanionBrain().getDialogueSkillLibrary()
            : SkillLibrary.getInstance();
        String normalized = situation == null ? "" : situation.toLowerCase(java.util.Locale.ROOT);
        if (normalized.contains("danger") || normalized.contains("combat")) {
            return library.getSkill("danger_warning_dialogue").orElse(null);
        }
        if (normalized.contains("discover")) {
            return library.getSkill("discovery_dialogue").orElse(null);
        }
        if (normalized.contains("memory")) {
            return library.getSkill("memory_reference_dialogue").orElse(null);
        }
        EmotionState emotion = companion == null ? EmotionState.CALM : companion.getEmotionController().getCurrent();
        SocialStyle style = companion == null || companion.getBehaviorSettings() == null ? SocialStyle.ADAPTIVE : companion.getBehaviorSettings().getSocialStyle();
        if (emotion == EmotionState.SAD || emotion == EmotionState.AFRAID) {
            return library.getSkill("comfort_dialogue").orElse(null);
        }
        if (style.canMischief()) {
            return library.getSkill("humor_dialogue").orElse(null);
        }
        return library.getSkill("greeting_dialogue").orElse(null);
    }
}
