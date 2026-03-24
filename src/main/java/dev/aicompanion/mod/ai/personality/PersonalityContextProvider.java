package dev.aicompanion.mod.ai.personality;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.AgentContextBuilder;
import dev.aicompanion.mod.dialogue.PlayerStyleMirror;
import java.util.LinkedHashMap;
import java.util.Map;

public final class PersonalityContextProvider {
    static final String KEY_PERSONALITY = "personality_type";
    static final String KEY_PERSONALITY_TENDENCIES = "personality_tendencies";
    private static final String KEY_PERSONALITY_STYLE = "personality_dialogue_style";
    private static final String KEY_PERSONALITY_STATUS = "personality_status";
    private static final String KEY_PERSONALITY_RISK = "personality_risk_threshold";
    private static final String KEY_PERSONALITY_COMBAT_STYLE = "personality_combat_style";
    private static final String KEY_PERSONALITY_COMBAT_BIAS = "personality_combat_bias_summary";
    private static final String KEY_PERSONALITY_RISK_STATUS = "personality_risk_status";

    public Map<String, String> buildContext(PersonalityData data) {
        PersonalityType type = data == null ? PersonalityType.BRAVE : data.type();
        PersonalityRelationshipModifier relationshipModifier = new PersonalityRelationshipModifier();
        PersonalityCombatBias combatBias = new PersonalityCombatBias();
        PersonalityDialogueStyle dialogueStyle = new PersonalityDialogueStyle();
        PersonalityRiskThreshold riskThreshold = new PersonalityRiskThreshold();
        LinkedHashMap<String, String> context = new LinkedHashMap<>();
        context.put(KEY_PERSONALITY, type.name().toLowerCase());
        context.put("personality_trust_modifier", Double.toString(relationshipModifier.getTrustModifier(type)));
        context.put("personality_combat_bias", Double.toString(combatBias.getCombatBias(type).attackWeight()));
        context.put(
            KEY_PERSONALITY_STYLE,
            dialogueStyle.getCompositeStyle(type, dev.aicompanion.mod.ai.emotion.EmotionState.CALM, SocialStyle.ADAPTIVE)
                + "|" + dialogueStyle.getDialogueStyle(type)
        );
        context.put(KEY_PERSONALITY_STATUS, new PersonalityStatusEmitter().emitTraitStatus(type));
        context.put(KEY_PERSONALITY_RISK, Double.toString(riskThreshold.getDangerThreshold(type)));
        context.put(KEY_PERSONALITY_COMBAT_STYLE, combatBias.getCombatStyle(type));
        context.put(KEY_PERSONALITY_COMBAT_BIAS, combatBias.describe(type));
        context.put(KEY_PERSONALITY_RISK_STATUS, riskThreshold.describeRisk(type));
        context.put(KEY_PERSONALITY_TENDENCIES, buildTendencySummary(type, combatBias, relationshipModifier));
        return Map.copyOf(context);
    }

    public String toContextString(PersonalityData data) {
        PersonalityType type = data == null ? PersonalityType.BRAVE : data.type();
        PersonalityDialogueStyle dialogueStyle = new PersonalityDialogueStyle();
        return "personality:" + type.name().toLowerCase()
            + "|trust_mod:" + new PersonalityRelationshipModifier().getTrustModifier(type)
            + "|combat:" + dialogueStyle.getDialogueStyle(type).replace("dialogue:style=", "")
            + "|composite:" + dialogueStyle.getCompositeStyle(type, dev.aicompanion.mod.ai.emotion.EmotionState.CALM, SocialStyle.ADAPTIVE).replace("personality:composite:", "")
            + "|status:" + new PersonalityStatusEmitter().emitTraitStatus(type).replace("personality:trait=", "");
    }

    public AgentContextBuilder addToContext(AgentContextBuilder builder) {
        return addToContext(builder, null);
    }

    public AgentContextBuilder addToContext(AgentContextBuilder builder, PersonalityData data) {
        AgentContextBuilder resolvedBuilder = builder == null ? AgentContextBuilder.context() : builder;
        Map<String, String> context = buildContext(data);
        JsonObject tendencies = new JsonObject();
        tendencies.addProperty("summary", context.get(KEY_PERSONALITY_TENDENCIES));
        tendencies.addProperty("combat_style", context.get(KEY_PERSONALITY_COMBAT_STYLE));
        tendencies.addProperty("combat_bias", context.get(KEY_PERSONALITY_COMBAT_BIAS));
        tendencies.addProperty("risk_status", context.get(KEY_PERSONALITY_RISK_STATUS));
        return resolvedBuilder
            .withStringField(KEY_PERSONALITY, context.get(KEY_PERSONALITY))
            .withStringField(KEY_PERSONALITY_STYLE, context.get(KEY_PERSONALITY_STYLE))
            .withStringField(KEY_PERSONALITY_STATUS, context.get(KEY_PERSONALITY_STATUS))
            .withStringField(KEY_PERSONALITY_RISK, context.get(KEY_PERSONALITY_RISK))
            .withObjectField(KEY_PERSONALITY_TENDENCIES, tendencies);
    }

    public String getSocialStyleContext(SocialStyle style) {
        SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
        return switch (resolved) {
            case PLAYFUL -> "social_style=playful|tone=light|humor=high|mischief=enabled";
            case FAITHFUL -> "social_style=faithful|tone=steady|reporting=high|mischief=off";
            case QUIET -> "social_style=quiet|tone=brief|reporting=low|silence=long";
            case FREEBIRD -> "social_style=freebird|tone=independent|banter=medium|humor=medium";
            case ADAPTIVE -> "social_style=adaptive|tone=mirrored|player_alignment=dynamic";
        };
    }

    public String getAdaptiveContext(PlayerStyleMirror mirror) {
        if (mirror == null) {
            return "adaptive_style=faithful_default";
        }
        return "adaptive_style=" + mirror.adaptedStyle().name().toLowerCase()
            + "|behavior=" + mirror.getDebugInfo();
    }

    private String buildTendencySummary(
        PersonalityType type,
        PersonalityCombatBias combatBias,
        PersonalityRelationshipModifier relationshipModifier
    ) {
        PersonalityCombatBias.CombatBias bias = combatBias.getCombatBias(type);
        return type.name().toLowerCase()
            + "=1.0"
            + "|attack=" + bias.attackWeight()
            + "|defense=" + bias.defenseWeight()
            + "|retreat=" + bias.retreatThreshold()
            + "|trust=" + relationshipModifier.getTrustModifier(type);
    }
}
