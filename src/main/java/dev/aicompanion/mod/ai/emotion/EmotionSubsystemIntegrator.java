package dev.aicompanion.mod.ai.emotion;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.util.SubsystemInvocationSupport;
import java.util.List;
import dev.aicompanion.mod.AiCompanionMod;

public final class EmotionSubsystemIntegrator {
    private final EmotionAnticipation emotionAnticipation = new EmotionAnticipation();
    private final EmotionAwe emotionAwe = new EmotionAwe();
    private final EmotionBlendController emotionBlendController = new EmotionBlendController();
    private final EmotionCompassion emotionCompassion = new EmotionCompassion();
    private final EmotionContentment emotionContentment = new EmotionContentment();
    private final EmotionDecayManager emotionDecayManager = new EmotionDecayManager();
    private final EmotionDetermination emotionDetermination = new EmotionDetermination();
    private final EmotionDisgust emotionDisgust = new EmotionDisgust();
    private final EmotionDreamSystem emotionDreamSystem = new EmotionDreamSystem();
    private final EmotionFacialExpression emotionFacialExpression = new EmotionFacialExpression();
    private final EmotionFrustration emotionFrustration = new EmotionFrustration();
    private final EmotionGestureController emotionGestureController = new EmotionGestureController();
    private final EmotionGratitude emotionGratitude = new EmotionGratitude();
    private final EmotionIdleAnimation emotionIdleAnimation = new EmotionIdleAnimation();
    private final EmotionInfluenceMap emotionInfluenceMap = new EmotionInfluenceMap();
    private final EmotionJealousy emotionJealousy = new EmotionJealousy();
    private final EmotionLoneliness emotionLoneliness = new EmotionLoneliness();
    private final EmotionMemoryLink emotionMemoryLink = new EmotionMemoryLink();
    private final EmotionNostalgia emotionNostalgia = new EmotionNostalgia();
    private final EmotionParticleSpawner emotionParticleSpawner = new EmotionParticleSpawner();
    private final EmotionPride emotionPride = new EmotionPride();
    private final EmotionRelief emotionRelief = new EmotionRelief();
    private final EmotionSocialInfluence emotionSocialInfluence = new EmotionSocialInfluence();
    private final EmotionSoundPlayer emotionSoundPlayer = new EmotionSoundPlayer();
    private final EmotionSurprise emotionSurprise = new EmotionSurprise();
    private final EmotionTransitionRule emotionTransitionRule = new EmotionTransitionRule();
    private final EmotionTriggerHistory emotionTriggerHistory = new EmotionTriggerHistory();
    private final EmotionConflictResolver emotionConflictResolver = new EmotionConflictResolver();
    private final TaskCompleteTrigger taskCompleteTrigger = new TaskCompleteTrigger();
    private final List<Object> subsystems = List.of(
        this.emotionAnticipation,
        this.emotionAwe,
        this.emotionBlendController,
        this.emotionCompassion,
        this.emotionContentment,
        this.emotionDecayManager,
        this.emotionDetermination,
        this.emotionDisgust,
        this.emotionDreamSystem,
        this.emotionFacialExpression,
        this.emotionFrustration,
        this.emotionGestureController,
        this.emotionGratitude,
        this.emotionIdleAnimation,
        this.emotionInfluenceMap,
        this.emotionJealousy,
        this.emotionLoneliness,
        this.emotionMemoryLink,
        this.emotionNostalgia,
        this.emotionParticleSpawner,
        this.emotionPride,
        this.emotionRelief,
        this.emotionSocialInfluence,
        this.emotionSoundPlayer,
        this.emotionSurprise,
        this.emotionTransitionRule,
        this.emotionTriggerHistory,
        this.emotionConflictResolver,
        this.taskCompleteTrigger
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
                AiCompanionMod.LOGGER.debug("[EmotionSubsystemIntegrator] Swallowed exception", ignored);
            }
        }
    }
}
