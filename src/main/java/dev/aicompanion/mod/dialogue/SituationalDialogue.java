package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;

public final class SituationalDialogue {
    static final String STATUS_NIGHT_PREFIX = "dialogue:night:";
    static final String STATUS_WEATHER_PREFIX = "dialogue:weather:";
    static final String STATUS_COMBAT_SIT_PREFIX = "dialogue:combat:";
    static final String STATUS_MINING_PREFIX = "dialogue:mining:";
    static final String STATUS_BUILD_PREFIX = "dialogue:build:";
    static final String STATUS_EXPLORE_PREFIX = "dialogue:explore:";

    public String getNightDialogue(int seed) {
        return STATUS_NIGHT_PREFIX + switch (Math.floorMod(seed, 6)) {
            case 0 -> "alert";
            case 1 -> "monologue";
            case 2 -> "suggest_return";
            case 3 -> "torch_check";
            case 4 -> "safety_check";
            default -> "stars";
        };
    }

    public String getWeatherDialogue(String weather, int seed) {
        String resolved = weather == null ? "clear" : weather;
        return STATUS_WEATHER_PREFIX + resolved + ":v" + (Math.floorMod(seed, 3) + 1);
    }

    public String getCombatSituationalLine(CombatSituation sit, int seed) {
        return STATUS_COMBAT_SIT_PREFIX + (sit == null ? CombatSituation.HEALTH_WARNING : sit).code() + ":v" + (Math.floorMod(seed, 3) + 1);
    }

    public String getMiningDialogue(MiningEvent event, int seed) {
        return STATUS_MINING_PREFIX + (event == null ? MiningEvent.PROGRESS : event).code() + ":v" + (Math.floorMod(seed, 3) + 1);
    }

    public String getBuildingDialogue(BuildingEvent event, int seed) {
        return STATUS_BUILD_PREFIX + (event == null ? BuildingEvent.PROGRESS : event).code() + ":v" + (Math.floorMod(seed, 3) + 1);
    }

    public String getExplorationDialogue(ExploreEvent event, int seed) {
        return STATUS_EXPLORE_PREFIX + (event == null ? ExploreEvent.NEW_BIOME : event).code() + ":v" + (Math.floorMod(seed, 3) + 1);
    }

    public String getSituationalDialogue(String situation, EmotionState emotion, SocialStyle style, int trust) {
        String normalized = situation == null ? "" : situation.trim().toLowerCase();
        String base = normalized.contains("weather")
            ? getWeatherDialogue(normalized, trust)
            : normalized.contains("combat")
                ? getCombatSituationalLine(CombatSituation.OUTNUMBERED, trust)
                : normalized.contains("mine")
                    ? getMiningDialogue(MiningEvent.PROGRESS, trust)
                    : normalized.contains("build")
                        ? getBuildingDialogue(BuildingEvent.PROGRESS, trust)
                        : getExplorationDialogue(ExploreEvent.NEW_BIOME, trust);
        String styled = ResponseTemplateLoader.getWithStyle("situational." + normalized, base, style == null ? SocialStyle.ADAPTIVE : style);
        return ResponseTemplateLoader.getWithEmotion("situational." + normalized, styled, emotion);
    }

    public enum CombatSituation {
        HEALTH_WARNING("health_warning"),
        KILL_CONFIRM("kill_confirm"),
        OUTNUMBERED("outnumbered"),
        PROLONGED("prolonged");
        private final String code;
        CombatSituation(String code) { this.code = code; }
        public String code() { return this.code; }
    }

    public enum MiningEvent {
        ORE_FOUND("ore_found"),
        PROGRESS("progress"),
        LAVA_WARNING("lava_warning"),
        INVENTORY_FULL("inventory_full");
        private final String code;
        MiningEvent(String code) { this.code = code; }
        public String code() { return this.code; }
    }

    public enum BuildingEvent {
        START("start"),
        PROGRESS("progress"),
        MATERIAL_NEEDED("material_needed"),
        COMPLETE("complete");
        private final String code;
        BuildingEvent(String code) { this.code = code; }
        public String code() { return this.code; }
    }

    public enum ExploreEvent {
        NEW_BIOME("new_biome"),
        STRUCTURE_FOUND("structure_found"),
        LOST("lost"),
        SUGGEST_HOME("suggest_home");
        private final String code;
        ExploreEvent(String code) { this.code = code; }
        public String code() { return this.code; }
    }
}
