package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.personality.SocialStyle;

public final class ExplorationCommentary {
    private final SituationalDialogue situationalDialogue = new SituationalDialogue();

    public ExplorationLine comment(
        String biomeKey,
        boolean structureFound,
        boolean dangerNearby,
        int distanceFromBase,
        SocialStyle style
    ) {
        SituationalDialogue.ExploreEvent event = structureFound
            ? SituationalDialogue.ExploreEvent.STRUCTURE_FOUND
            : distanceFromBase > 600
                ? SituationalDialogue.ExploreEvent.SUGGEST_HOME
                : SituationalDialogue.ExploreEvent.NEW_BIOME;
        String message = this.situationalDialogue.getExplorationDialogue(event, biomeKey == null ? 0 : biomeKey.hashCode());
        String focus = structureFound ? "structure" : biomeKey == null || biomeKey.isBlank() ? "path" : biomeKey;
        return new ExplorationLine(applyStyle(message, dangerNearby, style), focus, dangerNearby);
    }

    private String applyStyle(String message, boolean dangerNearby, SocialStyle style) {
        String suffix = dangerNearby ? "|risk=high" : "|risk=low";
        return switch (style == null ? SocialStyle.ADAPTIVE : style) {
            case PLAYFUL -> message + suffix + "|tone=light";
            case FAITHFUL -> message + suffix + "|tone=steady";
            case QUIET -> message + suffix + "|tone=brief";
            case FREEBIRD -> message + suffix + "|tone=wild";
            case ADAPTIVE -> message + suffix + "|tone=adaptive";
        };
    }

    public record ExplorationLine(String message, String focus, boolean caution) {
    }
}
