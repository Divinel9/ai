package dev.aicompanion.mod.relationship;

import dev.aicompanion.mod.ai.CompanionHobbySystem;
import dev.aicompanion.mod.ai.LoyaltyDemonstration;
import dev.aicompanion.mod.ai.SurpriseGiftController;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.observation.report.RelationshipProgressReport;
import dev.aicompanion.mod.util.SubsystemInvocationSupport;
import java.util.List;

public final class RelationshipSubsystemIntegrator {
    private final CompanionDiary companionDiary = new CompanionDiary();
    private final CompanionHobbySystem companionHobbySystem = new CompanionHobbySystem();
    private final CompanionMoodBoard companionMoodBoard = new CompanionMoodBoard();
    private final EmotionalSupportSystem emotionalSupportSystem = new EmotionalSupportSystem();
    private final GiftSystem giftSystem = new GiftSystem();
    private final LoyaltyDemonstration loyaltyDemonstration = new LoyaltyDemonstration();
    private final MilestoneTracker milestoneTracker = new MilestoneTracker();
    private final PlayfulInteraction playfulInteraction = new PlayfulInteraction();
    private final PreferenceTracker preferenceTracker = new PreferenceTracker();
    private final RelationshipAnniversaryTracker relationshipAnniversaryTracker = new RelationshipAnniversaryTracker();
    private final RelationshipConversationLog relationshipConversationLog = new RelationshipConversationLog();
    private final RelationshipDecayPreventer relationshipDecayPreventer = new RelationshipDecayPreventer();
    private final RelationshipDialogueAdapter relationshipDialogueAdapter = new RelationshipDialogueAdapter();
    private final RelationshipGiftHistory relationshipGiftHistory = new RelationshipGiftHistory();
    private final RelationshipInsideJoke relationshipInsideJoke = new RelationshipInsideJoke();
    private final RelationshipMemoryBook relationshipMemoryBook = new RelationshipMemoryBook();
    private final RelationshipMoodSync relationshipMoodSync = new RelationshipMoodSync();
    private final RelationshipNicknameEvolution relationshipNicknameEvolution = new RelationshipNicknameEvolution();
    private final RelationshipProgressReport relationshipProgressReport = new RelationshipProgressReport();
    private final RelationshipProtectiveInstinct relationshipProtectiveInstinct = new RelationshipProtectiveInstinct();
    private final RelationshipQuestSystem relationshipQuestSystem = new RelationshipQuestSystem();
    private final RelationshipReunionJoy relationshipReunionJoy = new RelationshipReunionJoy();
    private final RelationshipSecretKeeper relationshipSecretKeeper = new RelationshipSecretKeeper();
    private final RelationshipSeparationAnxiety relationshipSeparationAnxiety = new RelationshipSeparationAnxiety();
    private final RevengeSystem revengeSystem = new RevengeSystem();
    private final SharedAdventureJournal sharedAdventureJournal = new SharedAdventureJournal();
    private final SocialBondLevel socialBondLevel = new SocialBondLevel();
    private final SurpriseGiftController surpriseGiftController = new SurpriseGiftController();
    private final TrustBuildingEvent trustBuildingEvent = new TrustBuildingEvent();
    private final TrustBreakingEvent trustBreakingEvent = new TrustBreakingEvent();
    private final TrustEventTracker trustEventTracker = new TrustEventTracker();
    private final LoyaltyRewardSystem loyaltyRewardSystem = new LoyaltyRewardSystem();
    private final List<Object> subsystems = List.of(
        this.companionDiary,
        this.companionHobbySystem,
        this.companionMoodBoard,
        this.emotionalSupportSystem,
        this.giftSystem,
        this.loyaltyDemonstration,
        this.milestoneTracker,
        this.playfulInteraction,
        this.preferenceTracker,
        this.relationshipAnniversaryTracker,
        this.relationshipConversationLog,
        this.relationshipDecayPreventer,
        this.relationshipDialogueAdapter,
        this.relationshipGiftHistory,
        this.relationshipInsideJoke,
        this.relationshipMemoryBook,
        this.relationshipMoodSync,
        this.relationshipNicknameEvolution,
        this.relationshipProgressReport,
        this.relationshipProtectiveInstinct,
        this.relationshipQuestSystem,
        this.relationshipReunionJoy,
        this.relationshipSecretKeeper,
        this.relationshipSeparationAnxiety,
        this.revengeSystem,
        this.sharedAdventureJournal,
        this.socialBondLevel,
        this.surpriseGiftController,
        this.trustBuildingEvent,
        this.trustBreakingEvent,
        this.trustEventTracker,
        this.loyaltyRewardSystem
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
            } catch (Exception ex) {
                AiCompanionMod.LOGGER.debug("RelationshipSubsystem tick failed for {}: {}", this.subsystems.get(index).getClass().getSimpleName(), ex.getMessage(), ex);
            }
        }
    }
}
