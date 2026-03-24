package dev.aicompanion.mod.ai.personality;

public final class PersonalityStatusEmitter {
    static final String STATUS_CURIOUS_QUESTION = "personality:curious:question";
    private static final String STATUS_SUMMARY_PREFIX = "personality:summary:type=";
    private static final String STATUS_TRAIT_PREFIX = "personality:trait=";
    private static final String STATUS_INFLUENCE_PREFIX = ":influence=";
    private static final String STATUS_SITUATION_PREFIX = "personality:situation:";
    private static final String DEFAULT_BEHAVIOR = "idle";

    public String emit(PersonalityType type, String currentBehavior) {
        PersonalityType resolvedType = resolve(type);
        return emitTraitStatus(resolvedType) + STATUS_INFLUENCE_PREFIX + sanitizeBehavior(currentBehavior);
    }

    public String emitSummary(PersonalityType type) {
        PersonalityType resolvedType = resolve(type);
        PersonalityRelationshipModifier relationshipModifier = new PersonalityRelationshipModifier();
        PersonalityCombatBias combatBias = new PersonalityCombatBias();
        PersonalityRiskThreshold riskThreshold = new PersonalityRiskThreshold();
        PersonalityDialogueStyle dialogueStyle = new PersonalityDialogueStyle();
        return STATUS_SUMMARY_PREFIX + resolvedType.name().toLowerCase()
            + ":trust_mod=" + relationshipModifier.getTrustModifier(resolvedType)
            + ":combat_style=" + combatBias.getCombatStyle(resolvedType)
            + ":risk=" + riskThreshold.getDangerThreshold(resolvedType)
            + ":dialogue=" + dialogueStyle.getDialogueStyle(resolvedType).replace("dialogue:style=", "");
    }

    public String emitCuriousQuestion() {
        return STATUS_CURIOUS_QUESTION;
    }

    public String emitTraitStatus(PersonalityType type) {
        PersonalityType resolvedType = resolve(type);
        return STATUS_TRAIT_PREFIX + resolvedType.name().toLowerCase();
    }

    public String emitSituation(PersonalityType type, String situation) {
        PersonalityType resolvedType = resolve(type);
        String normalizedSituation = sanitizeBehavior(situation);
        return STATUS_SITUATION_PREFIX + resolvedType.name().toLowerCase() + ":" + normalizedSituation;
    }

    private PersonalityType resolve(PersonalityType type) {
        return type == null ? PersonalityType.BRAVE : type;
    }

    private String sanitizeBehavior(String currentBehavior) {
        if (currentBehavior == null || currentBehavior.isBlank()) {
            return DEFAULT_BEHAVIOR;
        }
        return currentBehavior.trim().toLowerCase().replace(' ', '_');
    }
}
