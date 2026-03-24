package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.personality.SocialStyle;

public final class BuildingFeedback {
    private final SituationalDialogue situationalDialogue = new SituationalDialogue();

    public FeedbackLine evaluate(
        String buildType,
        int progressPercent,
        boolean missingMaterials,
        boolean structurallySound,
        SocialStyle style
    ) {
        SituationalDialogue.BuildingEvent event = progressPercent >= 100
            ? SituationalDialogue.BuildingEvent.COMPLETE
            : missingMaterials
                ? SituationalDialogue.BuildingEvent.MATERIAL_NEEDED
                : progressPercent <= 10 ? SituationalDialogue.BuildingEvent.START : SituationalDialogue.BuildingEvent.PROGRESS;
        String message = this.situationalDialogue.getBuildingDialogue(event, buildType == null ? 0 : buildType.hashCode());
        String status = structurallySound ? "stable" : "adjust";
        return new FeedbackLine(applyStyle(message, style), status, missingMaterials);
    }

    private String applyStyle(String message, SocialStyle style) {
        return switch (style == null ? SocialStyle.ADAPTIVE : style) {
            case PLAYFUL -> message + "|mood=bright";
            case FAITHFUL -> message + "|mood=plain";
            case QUIET -> message + "|mood=brief";
            case FREEBIRD -> message + "|mood=bold";
            case ADAPTIVE -> message + "|mood=adaptive";
        };
    }

    public record FeedbackLine(String message, String status, boolean missingMaterials) {
    }
}
