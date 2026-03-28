package dev.aicompanion.mod.ai.personality;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.util.SubsystemInvocationSupport;
import java.util.List;
import dev.aicompanion.mod.AiCompanionMod;

public final class PersonalitySubsystemIntegrator {
    private final PersonalityBiomePreference personalityBiomePreference = new PersonalityBiomePreference();
    private final PersonalityCommunicationStyle personalityCommunicationStyle = new PersonalityCommunicationStyle();
    private final PersonalityCompatibility personalityCompatibility = new PersonalityCompatibility();
    private final PersonalityDecisionWeight personalityDecisionWeight = new PersonalityDecisionWeight();
    private final PersonalityDialogueFilter personalityDialogueFilter = new PersonalityDialogueFilter();
    private final PersonalityEvolution personalityEvolution = new PersonalityEvolution();
    private final PersonalityFoodPreference personalityFoodPreference = new PersonalityFoodPreference();
    private final PersonalityGrowthTracker personalityGrowthTracker = new PersonalityGrowthTracker();
    private final PersonalityHumorStyle personalityHumorStyle = new PersonalityHumorStyle();
    private final PersonalityLearningSpeed personalityLearningSpeed = new PersonalityLearningSpeed();
    private final PersonalityMoodCycle personalityMoodCycle = new PersonalityMoodCycle();
    private final PersonalitySleepPattern personalitySleepPattern = new PersonalitySleepPattern();
    private final PersonalityStressResponse personalityStressResponse = new PersonalityStressResponse();
    private final PersonalityTraitScorer personalityTraitScorer = new PersonalityTraitScorer();
    private final PersonalityWorkEthic personalityWorkEthic = new PersonalityWorkEthic();
    private final List<Object> subsystems = List.of(
        this.personalityBiomePreference,
        this.personalityCommunicationStyle,
        this.personalityCompatibility,
        this.personalityDecisionWeight,
        this.personalityDialogueFilter,
        this.personalityEvolution,
        this.personalityFoodPreference,
        this.personalityGrowthTracker,
        this.personalityHumorStyle,
        this.personalityLearningSpeed,
        this.personalityMoodCycle,
        this.personalitySleepPattern,
        this.personalityStressResponse,
        this.personalityTraitScorer,
        this.personalityWorkEthic
    );

    public void tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        long gameTick = companion.getWorld().getTime();
        int phase = (int) Math.floorMod(gameTick, 10L);
        for (int index = phase; index < this.subsystems.size(); index += 10) {
            try {
                SubsystemInvocationSupport.invokeTick(this.subsystems.get(index), companion, gameTick);
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[PersonalitySubsystemIntegrator] Swallowed exception", ignored);
            }
        }
    }
}
