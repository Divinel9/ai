package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.dialogue.skill.DialogueSkillSelector;
import dev.aicompanion.mod.dialogue.skill.SkillChallengeGenerator;
import dev.aicompanion.mod.dialogue.skill.SkillComboSystem;
import dev.aicompanion.mod.dialogue.skill.SkillDecayPreventer;
import dev.aicompanion.mod.dialogue.skill.SkillSpecialization;
import dev.aicompanion.mod.dialogue.skill.SkillSynergyCalculator;
import dev.aicompanion.mod.dialogue.skill.SkillTreeRenderer;
import dev.aicompanion.mod.dialogue.skill.SkillUnlockNotifier;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.util.SubsystemInvocationSupport;
import java.util.List;
import dev.aicompanion.mod.AiCompanionMod;

public final class DialogueSubsystemIntegrator {
    private final AchievementCongratulator achievementCongratulator = new AchievementCongratulator();
    private final AdviceGenerator adviceGenerator = new AdviceGenerator();
    private final AmbiguityResolver ambiguityResolver = new AmbiguityResolver();
    private final BiomeCommentary biomeCommentary = new BiomeCommentary();
    private final BuildingAdviceGenerator buildingAdviceGenerator = new BuildingAdviceGenerator();
    private final BuildingCommentary buildingCommentary = new BuildingCommentary();
    private final BuildingFeedback buildingFeedback = new BuildingFeedback();
    private final CelebrationDialogue celebrationDialogue = new CelebrationDialogue();
    private final CombatAdviceGenerator combatAdviceGenerator = new CombatAdviceGenerator();
    private final CombatNarratorDialogue combatNarratorDialogue = new CombatNarratorDialogue();
    private final CompanionOpinionSystem companionOpinionSystem = new CompanionOpinionSystem();
    private final ContextualResponseBuilder contextualResponseBuilder = new ContextualResponseBuilder();
    private final ConversationFlowController conversationFlowController = new ConversationFlowController();
    private final CraftingCommentary craftingCommentary = new CraftingCommentary();
    private final DangerZoneCommentary dangerZoneCommentary = new DangerZoneCommentary();
    private final DeathComfortDialogue deathComfortDialogue = new DeathComfortDialogue();
    private final DeathReactionDialogue deathReactionDialogue = new DeathReactionDialogue();
    private final DebateSimulator debateSimulator = new DebateSimulator();
    private final DialogueDebugLogger dialogueDebugLogger = new DialogueDebugLogger();
    private final DialogueMemoryReference dialogueMemoryReference = new DialogueMemoryReference();
    private final DialoguePaceController dialoguePaceController = new DialoguePaceController();
    private final DialoguePersonalityFilter dialoguePersonalityFilter = new DialoguePersonalityFilter();
    private final DialogueSentimentTracker dialogueSentimentTracker = new DialogueSentimentTracker();
    private final DialogueVarietyManager dialogueVarietyManager = new DialogueVarietyManager();
    private final EmergencyDialogue emergencyDialogue = new EmergencyDialogue();
    private final EmotionAwareResponder emotionAwareResponder = new EmotionAwareResponder();
    private final EmotionExpressiveDialogue emotionExpressiveDialogue = new EmotionExpressiveDialogue();
    private final EmotionToneApplier emotionToneApplier = new EmotionToneApplier();
    private final EnchantmentAdviceGenerator enchantmentAdviceGenerator = new EnchantmentAdviceGenerator();
    private final EquipmentAdviceGenerator equipmentAdviceGenerator = new EquipmentAdviceGenerator();
    private final EveningWindDownDialogue eveningWindDownDialogue = new EveningWindDownDialogue();
    private final ExplorationCommentaryV2 explorationCommentaryV2 = new ExplorationCommentaryV2();
    private final FarmingAdviceGenerator farmingAdviceGenerator = new FarmingAdviceGenerator();
    private final FarmingStatusReport farmingStatusReport = new FarmingStatusReport();
    private final FishingCommentary fishingCommentary = new FishingCommentary();
    private final HungerCommentary hungerCommentary = new HungerCommentary();
    private final InjuryCommentary injuryCommentary = new InjuryCommentary();
    private final JokeGenerator jokeGenerator = new JokeGenerator();
    private final LevelUpCommentary levelUpCommentary = new LevelUpCommentary();
    private final LongJourneyCommentary longJourneyCommentary = new LongJourneyCommentary();
    private final LoreKnowledgeBase loreKnowledgeBase = new LoreKnowledgeBase();
    private final MiningCommentary miningCommentary = new MiningCommentary();
    private final MoodBasedResponse moodBasedResponse = new MoodBasedResponse();
    private final MorningRoutineDialogue morningRoutineDialogue = new MorningRoutineDialogue();
    private final MountainCommentary mountainCommentary = new MountainCommentary();
    private final MultilingualSupport multilingualSupport = new MultilingualSupport();
    private final NavigationAdviceGenerator navigationAdviceGenerator = new NavigationAdviceGenerator();
    private final NetherTipGenerator netherTipGenerator = new NetherTipGenerator();
    private final NightTimeDialogue nightTimeDialogue = new NightTimeDialogue();
    private final NicknameEvolution nicknameEvolution = new NicknameEvolution();
    private final OceanCommentary oceanCommentary = new OceanCommentary();
    private final PhilosophicalMusing philosophicalMusing = new PhilosophicalMusing();
    private final PlayerFeedbackProcessor playerFeedbackProcessor = new PlayerFeedbackProcessor();
    private final PlayerMoodDetector playerMoodDetector = new PlayerMoodDetector();
    private final PotionAdviceGenerator potionAdviceGenerator = new PotionAdviceGenerator();
    private final PunGenerator punGenerator = new PunGenerator();
    private final RandomThoughtGenerator randomThoughtGenerator = new RandomThoughtGenerator();
    private final RareFindCommentary rareFindCommentary = new RareFindCommentary();
    private final RecipeHintGenerator recipeHintGenerator = new RecipeHintGenerator();
    private final RedstoneExplanation redstoneExplanation = new RedstoneExplanation();
    private final RelationshipAwareResponder relationshipAwareResponder = new RelationshipAwareResponder();
    private final RumorGenerator rumorGenerator = new RumorGenerator();
    private final SeasonalDialogue seasonalDialogue = new SeasonalDialogue();
    private final SecretRevealSystem secretRevealSystem = new SecretRevealSystem();
    private final SituationAwareResponder situationAwareResponder = new SituationAwareResponder();
    private final SituationalGreeting situationalGreeting = new SituationalGreeting();
    private final SmallTalkGenerator smallTalkGenerator = new SmallTalkGenerator();
    private final StoryTellerEngine storyTellerEngine = new StoryTellerEngine();
    private final SurvivalTipGenerator survivalTipGenerator = new SurvivalTipGenerator();
    private final TeachingFeedback teachingFeedback = new TeachingFeedback();
    private final TradingCommentary tradingCommentary = new TradingCommentary();
    private final UndergroundCommentary undergroundCommentary = new UndergroundCommentary();
    private final VillagerInteractionDialogue villagerInteractionDialogue = new VillagerInteractionDialogue();
    private final VillagerTipGenerator villagerTipGenerator = new VillagerTipGenerator();
    private final WeatherCommentary weatherCommentary = new WeatherCommentary();
    private final WeatherDialogueReactor weatherDialogueReactor = new WeatherDialogueReactor();
    private final ForestCommentary forestCommentary = new ForestCommentary();
    private final EndTipGenerator endTipGenerator = new EndTipGenerator();
    private final HomeComingCommentary homeComingCommentary = new HomeComingCommentary();
    private final AnimalCareAdvice animalCareAdvice = new AnimalCareAdvice();
    private final SkillChallengeGenerator skillChallengeGenerator = new SkillChallengeGenerator();
    private final SkillComboSystem skillComboSystem = new SkillComboSystem();
    private final SkillDecayPreventer skillDecayPreventer = new SkillDecayPreventer();
    private final SkillSpecialization skillSpecialization = new SkillSpecialization();
    private final SkillSynergyCalculator skillSynergyCalculator = new SkillSynergyCalculator();
    private final SkillTreeRenderer skillTreeRenderer = new SkillTreeRenderer();
    private final SkillUnlockNotifier skillUnlockNotifier = new SkillUnlockNotifier();
    private final DialogueSkillSelector dialogueSkillSelector = new DialogueSkillSelector();
    private final List<Object> messageSubsystems = List.of(
        this.achievementCongratulator,
        this.adviceGenerator,
        this.ambiguityResolver,
        this.biomeCommentary,
        this.buildingAdviceGenerator,
        this.buildingCommentary,
        this.buildingFeedback,
        this.celebrationDialogue,
        this.combatAdviceGenerator,
        this.combatNarratorDialogue,
        this.companionOpinionSystem,
        this.contextualResponseBuilder,
        this.conversationFlowController,
        this.craftingCommentary,
        this.dangerZoneCommentary,
        this.deathComfortDialogue,
        this.deathReactionDialogue,
        this.debateSimulator,
        this.dialogueDebugLogger,
        this.dialogueMemoryReference,
        this.dialoguePaceController,
        this.dialoguePersonalityFilter,
        this.dialogueSentimentTracker,
        this.dialogueVarietyManager,
        this.emergencyDialogue,
        this.emotionAwareResponder,
        this.emotionExpressiveDialogue,
        this.emotionToneApplier,
        this.enchantmentAdviceGenerator,
        this.equipmentAdviceGenerator,
        this.eveningWindDownDialogue,
        this.explorationCommentaryV2,
        this.farmingAdviceGenerator,
        this.farmingStatusReport,
        this.fishingCommentary,
        this.hungerCommentary,
        this.injuryCommentary,
        this.jokeGenerator,
        this.levelUpCommentary,
        this.longJourneyCommentary,
        this.loreKnowledgeBase,
        this.miningCommentary,
        this.moodBasedResponse,
        this.morningRoutineDialogue,
        this.mountainCommentary,
        this.multilingualSupport,
        this.navigationAdviceGenerator,
        this.netherTipGenerator,
        this.nightTimeDialogue,
        this.nicknameEvolution,
        this.oceanCommentary,
        this.philosophicalMusing,
        this.playerFeedbackProcessor,
        this.playerMoodDetector,
        this.potionAdviceGenerator,
        this.punGenerator,
        this.randomThoughtGenerator,
        this.rareFindCommentary,
        this.recipeHintGenerator,
        this.redstoneExplanation,
        this.relationshipAwareResponder,
        this.rumorGenerator,
        this.seasonalDialogue,
        this.secretRevealSystem,
        this.situationAwareResponder,
        this.situationalGreeting,
        this.smallTalkGenerator,
        this.storyTellerEngine,
        this.survivalTipGenerator,
        this.teachingFeedback,
        this.tradingCommentary,
        this.undergroundCommentary,
        this.villagerInteractionDialogue,
        this.villagerTipGenerator,
        this.weatherCommentary,
        this.weatherDialogueReactor,
        this.forestCommentary,
        this.endTipGenerator,
        this.homeComingCommentary,
        this.animalCareAdvice,
        this.skillChallengeGenerator,
        this.skillComboSystem,
        this.skillDecayPreventer,
        this.skillSpecialization,
        this.skillSynergyCalculator,
        this.skillTreeRenderer,
        this.skillUnlockNotifier,
        this.dialogueSkillSelector
    );

    public String processMessage(CompanionEntity companion, String message) {
        if (companion == null) {
            return "";
        }
        long gameTick = companion.getWorld() == null ? 0L : companion.getWorld().getTime();
        for (Object subsystem : this.messageSubsystems) {
            try {
                SubsystemInvocationSupport.invokeMessage(subsystem, companion, message, gameTick);
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[DialogueSubsystemIntegrator] Swallowed exception", ignored);
            }
        }
        return message == null ? "" : message;
    }

    public void tick(CompanionEntity companion, long gameTick) {
        if (companion == null || gameTick % 20L != 0L) {
            return;
        }
        int phase = (int) Math.floorMod(gameTick / 20L, 20L);
        for (int index = phase; index < this.messageSubsystems.size(); index += 20) {
            try {
                SubsystemInvocationSupport.invokeTick(this.messageSubsystems.get(index), companion, gameTick);
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[DialogueSubsystemIntegrator] Swallowed exception", ignored);
            }
        }
    }
}
