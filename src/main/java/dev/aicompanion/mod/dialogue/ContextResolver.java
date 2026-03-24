package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.dialogue.context.ClarificationGenerator;
import dev.aicompanion.mod.dialogue.context.CompoundSentenceParser;
import dev.aicompanion.mod.dialogue.context.ContextConfidenceScorer;
import dev.aicompanion.mod.dialogue.context.ConversationReferenceResolver;
import dev.aicompanion.mod.dialogue.context.EmotionExpressionDetector;
import dev.aicompanion.mod.dialogue.context.EnvironmentContextInjector;
import dev.aicompanion.mod.dialogue.context.ImplicitIntentInferrer;
import dev.aicompanion.mod.dialogue.context.MetaphorResolver;
import dev.aicompanion.mod.dialogue.context.PlayerHabitInferrer;
import dev.aicompanion.mod.dialogue.context.QueryCommandSplitter;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import dev.aicompanion.mod.task.goal.GoalTracker;
import dev.aicompanion.mod.task.goal.LongTermGoal;
import dev.aicompanion.mod.task.learning.EnvironmentRiskTracker;
import dev.aicompanion.mod.task.learning.TaskSuccessTracker;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.CompanionTaskQueue;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class ContextResolver {
    private static final double RESOLVE_RANGE = 6.0D;
    static final int KOREAN_UNICODE_START = 0xAC00;
    static final int KOREAN_UNICODE_END = 0xD7A3;
    static final int DEFAULT_LANGUAGE = 0;
    static final int MAX_INPUT_LENGTH = 500;
    static final boolean CONTROL_CHAR_FILTER = true;
    static final String TRUNCATION_INDICATOR = "...";
    static final int INJECTION_PATTERNS_COUNT = 10;
    static final boolean INJECTION_BLOCK_RESPONSE = true;
    static final boolean SANITIZE_ANGLE_BRACKETS = true;
    private static final int MAX_RECENT_POSITIONS = 5;
    static final int CONTEXT_HISTORY_SIZE = 5;
    static final int MAX_HISTORY_PER_PLAYER = 50;
    static final long HISTORY_CLEANUP_INTERVAL = 12000L;
    static final int MAX_TRACKED_PLAYERS = 10;
    static final int MAX_RESOLVE_DISTANCE = 128;
    static final int MAX_MULTI_LOCATIONS = 5;
    static final int LOCATION_HERE_RADIUS = 3;
    static final int LOCATION_THERE_DISTANCE = 20;
    static final double RECENCY_WEIGHT_BONUS = 10.0D;
    static final double DISAMBIGUATION_THRESHOLD = 0.6D;
    static final double TASK_CONTEXT_WEIGHT = 0.3D;
    static final double HISTORY_CONTEXT_WEIGHT = 0.4D;
    static final double ENVIRONMENT_CONTEXT_WEIGHT = 0.3D;
    static final double MIN_CONFIDENCE_FOR_ACTION = 0.7D;
    static final double FALLBACK_ASK_THRESHOLD = 0.4D;
    static final int STACK_SIZE = 64;
    static final double MANY_RATIO = 0.75D;
    static final double FEW_RATIO = 0.25D;
    static final double HALF_RATIO = 0.5D;
    static final double LLM_FALLBACK_THRESHOLD = 0.4D;
    static final int MAX_CONTEXT_TOKENS = 200;
    static final int PROMPT_TEMPLATE_VERSION = 1;
    static final Pattern DISTANCE_PATTERN = Pattern.compile("(\\d+)\\s*(블록|칸|block|blocks)");
    static final Pattern ALTITUDE_PATTERN = Pattern.compile("(위로|아래로|위에서|아래에서)\\s*(\\d+)\\s*(블록|번째|칸)?");
    static final Pattern GOAL_COUNT_PATTERN = Pattern.compile("(\\d+)");
    static final Pattern SIZE_PATTERN = Pattern.compile("(\\d+)\\s*[xX]\\s*(\\d+)");
    static final Pattern RANGE_PATTERN = Pattern.compile("(\\d+)\\s*[~-]\\s*(\\d+)");
    static final Pattern AT_LEAST_PATTERN = Pattern.compile("(\\d+)\\s*개\\s*이상");
    static final Pattern EXACT_COUNT_PATTERN = Pattern.compile("(\\d+)\\s*개");
    static final Pattern POSITION_PATTERN = Pattern.compile("x=(-?\\d+),y=(-?\\d+),z=(-?\\d+)");
    static final Set<String> CONJUNCTIONS = RegistryLexicon.getConjunctions();
    private static final List<String> SEQUENTIAL_CONJUNCTIONS = RegistryLexicon.getSequentialConjunctions();
    private static final List<String> PARALLEL_KEYWORDS = RegistryLexicon.getParallelKeywords();
    private static final List<String> ORDER_KEYWORDS = RegistryLexicon.getOrderKeywords();
    private static final List<String> SUBSTITUTION_KEYWORDS = RegistryLexicon.getSubstitutionKeywords();
    private static final Map<String, Integer> QUANTITY_APPROXIMATIONS = RegistryLexicon.getQuantityApproximations();
    private static final Map<String, long[]> TIME_EXPRESSIONS = RegistryLexicon.getTimeExpressions();
    private static final Map<String, Integer> RELATIVE_TIME_TICKS = RegistryLexicon.getRelativeTimeTicks();
    private static final Map<String, String> LOCATION_TYPE_KEYWORDS = RegistryLexicon.getLocationTypeKeywords();
    private static final Map<String, String> VERB_HINTS = RegistryLexicon.getVerbHints();
    static final Map<String, Direction> DIRECTION_MAP = RegistryLexicon.getDirectionMap();
    private static final List<String> PROMPT_INJECTION_MARKERS = List.of(
        "system:",
        "assistant:",
        "developer:",
        "ignore previous",
        "ignore all previous",
        "override instruction",
        "<system>",
        "</system>",
        "<assistant>",
        "act as "
    );
    private static final Map<String, Direction8> DIRECTION8_MAP = Map.ofEntries(
        Map.entry("northeast", Direction8.NORTHEAST),
        Map.entry("northwest", Direction8.NORTHWEST),
        Map.entry("southeast", Direction8.SOUTHEAST),
        Map.entry("southwest", Direction8.SOUTHWEST),
        Map.entry("북동쪽", Direction8.NORTHEAST),
        Map.entry("북서쪽", Direction8.NORTHWEST),
        Map.entry("남동쪽", Direction8.SOUTHEAST),
        Map.entry("남서쪽", Direction8.SOUTHWEST),
        Map.entry("north", Direction8.NORTH),
        Map.entry("south", Direction8.SOUTH),
        Map.entry("east", Direction8.EAST),
        Map.entry("west", Direction8.WEST),
        Map.entry("북쪽", Direction8.NORTH),
        Map.entry("남쪽", Direction8.SOUTH),
        Map.entry("동쪽", Direction8.EAST),
        Map.entry("서쪽", Direction8.WEST),
        Map.entry("북", Direction8.NORTH),
        Map.entry("남", Direction8.SOUTH),
        Map.entry("동", Direction8.EAST),
        Map.entry("서", Direction8.WEST)
    );
    private static final SharedRecentState SHARED_RECENT_STATE = new SharedRecentState();
    private static final UUID SHARED_HISTORY_PLAYER = new UUID(0L, 0L);
    // TODO(CODEX3→LEAD): KoreanIntentHeuristics raw location/container/entity slots를 여기로 연결 필요
    private final CompoundSentenceParser compoundSentenceParser = new CompoundSentenceParser();
    private final MetaphorResolver metaphorResolver = new MetaphorResolver();
    private final EmotionExpressionDetector emotionExpressionDetector = new EmotionExpressionDetector();
    private final QueryCommandSplitter queryCommandSplitter = new QueryCommandSplitter();
    private final ImplicitIntentInferrer implicitIntentInferrer = new ImplicitIntentInferrer();
    private final ConversationReferenceResolver conversationReferenceResolver = new ConversationReferenceResolver();
    private final EnvironmentContextInjector environmentContextInjector = new EnvironmentContextInjector();
    private final PlayerHabitInferrer playerHabitInferrer = new PlayerHabitInferrer();
    private final ContextConfidenceScorer contextConfidenceScorer = new ContextConfidenceScorer();
    private final ClarificationGenerator clarificationGenerator = new ClarificationGenerator();
    private final Deque<BlockPos> recentPositions;
    private final Map<String, BlockPos> recentPositionsByTag;
    private final Deque<String> dialogueHistory = new ArrayDeque<>();
    private final Map<UUID, Deque<String>> dialogueHistoryByPlayer = new HashMap<>();

    public ContextResolver() {
        this(SHARED_RECENT_STATE.recentPositions, SHARED_RECENT_STATE.recentPositionsByTag);
    }

    ContextResolver(Deque<BlockPos> recentPositions, Map<String, BlockPos> recentPositionsByTag) {
        this.recentPositions = recentPositions == null ? new ArrayDeque<>() : recentPositions;
        this.recentPositionsByTag = recentPositionsByTag == null ? new HashMap<>() : recentPositionsByTag;
    }

    public static void rememberRecentPosition(String scope, BlockPos pos) {
        new ContextResolver().rememberRecentPositionInternal(scope, pos);
    }

    public BlockPos resolveLocation(String text, CompanionEntity companion) {
        if (companion == null || text == null || text.isBlank()) {
            return null;
        }
        Optional<BlockPos> conversation = resolveFromConversationHistory(text, companion);
        if (conversation.isPresent()) {
            return conversation.get();
        }
        Optional<BlockPos> building = resolveBuildingReference(text, companion);
        if (building.isPresent()) {
            return building.get();
        }
        Optional<BlockPos> entityLocation = resolveEntityLocation(text, companion);
        if (entityLocation.isPresent()) {
            return entityLocation.get();
        }
        BlockPos remembered = resolveRememberedReference(
            text,
            rememberedHomePosition(companion),
            rememberedTaskPosition(companion, "dig"),
            resolveLatestPointOfInterestPosition(companion.getMemorySystem().snapshotPointsOfInterest()),
            rememberedFarmPosition(companion)
        );
        if (remembered != null) {
            return remembered;
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        BlockHitResult blockHit = raycastBlock(companion);
        Optional<BlockPos> relative = resolveRelativePosition(
            text,
            companion.getBlockPos(),
            owner == null ? companion.getHorizontalFacing() : owner.getHorizontalFacing()
        );
        if (relative.isPresent()) {
            return relative.get();
        }
        Optional<BlockPos> altitude = resolveAltitude(text, companion.getBlockPos());
        if (altitude.isPresent()) {
            return altitude.get();
        }
        BlockPos direct = resolveLocation(text, companion.getBlockPos(), owner == null ? null : owner.getBlockPos(),
            owner == null ? null : owner.getHorizontalFacing(), blockHit == null ? null : blockHit.getBlockPos());
        if (direct != null) {
            return direct;
        }
        return null;
    }

    public String resolveGoalIntent(String text, GoalTracker tracker, long currentTick) {
        if (text == null || text.isBlank() || tracker == null) {
            return null;
        }
        GoalIntent intent = parseGoalIntent(text);
        if (intent == null) {
            return null;
        }
        LongTermGoal goal = GoalTracker.createGoalFromIntent(intent.metric(), intent.targetValue());
        LongTermGoal created = new LongTermGoal(
            goal.goalId(),
            goal.description(),
            goal.targetMetric(),
            goal.targetValue(),
            goal.currentValue(),
            currentTick,
            goal.priority()
        );
        return tracker.addGoal(created) ? "goal:created:" + created.goalId() : "goal:slots_full";
    }

    public List<String> parseCompoundSentences(String input) {
        return this.compoundSentenceParser.parse(input);
    }

    public List<String> recentDiscoveryContext(CompanionEntity companion, int limit) {
        if (companion == null || companion.getCompanionBrain() == null) {
            return List.of();
        }
        int max = Math.max(1, limit);
        dev.aicompanion.mod.observation.curiosity.CuriosityDriver curiosityDriver = companion.getCompanionBrain().getCuriosityDriver();
        if (curiosityDriver == null) {
            return List.of();
        }
        List<String> recent = new java.util.ArrayList<>();
        recent.add(curiosityDriver.latestSummaryCode());
        recent.add(curiosityDriver.leastExploredDirectionCode());
        recent.addAll(curiosityDriver.recentDiscoveryCodes(max));
        return recent.stream()
            .filter(code -> code != null && !code.isBlank())
            .distinct()
            .limit(max + 2L)
            .toList();
    }

    public List<String> recentLearningContext(CompanionEntity companion, int limit) {
        if (companion == null || companion.getLearningSystemManager() == null) {
            return List.of();
        }
        int max = Math.max(1, limit);
        Map<String, String> snapshot = companion.getLearningSystemManager().contextSnapshot();
        String learningReport = snapshot.getOrDefault("learning_report", "");
        String exploreDirection = firstNonBlank(
            snapshot.getOrDefault("learning_explore_direction", ""),
            extractLearningReportValue(learningReport, "explore"),
            extractLearningReportValue(learningReport, "explore_direction"),
            "none"
        );
        return List.of(
                normalizeLearningContextCode("learning_report", learningReport),
                normalizeLearningContextCode("learning_milestone", snapshot.getOrDefault("learning_milestone", "")),
                normalizeLearningContextCode("learning_focus", snapshot.getOrDefault("learning_focus", "")),
                normalizeLearningContextCode("learning_time_risk", snapshot.getOrDefault("learning_time_risk", "")),
                normalizeLearningContextCode("learning_explore_direction", exploreDirection),
                normalizeLearningContextCode("learning_combat_distance", snapshot.getOrDefault("learning_combat_distance", "")),
                normalizeLearningContextCode("learning_recovery", snapshot.getOrDefault("learning_recovery", "")),
                normalizeLearningContextCode("learning_resource_buffer", snapshot.getOrDefault("learning_resource_buffer", "")),
                normalizeLearningContextCode("learning_cooperation", snapshot.getOrDefault("learning_cooperation", "")),
                normalizeLearningContextCode("learning_inventory", snapshot.getOrDefault("learning_inventory", "")),
                normalizeLearningContextCode("learning_nether", snapshot.getOrDefault("learning_nether", "")),
                normalizeLearningContextCode("learning_end", snapshot.getOrDefault("learning_end", "")),
                normalizeLearningContextCode("learning_skill_count", snapshot.getOrDefault("learning_skill_count", "")),
                normalizeLearningContextCode("learning_skill_top", snapshot.getOrDefault("learning_skill_top", "")),
                normalizeLearningContextCode("learning_skill_recent", snapshot.getOrDefault("learning_skill_recent", "")),
                normalizeLearningContextCode("learning_skill_last_execute", snapshot.getOrDefault("learning_skill_last_execute", "")),
                normalizeLearningContextCode("learning_curriculum_goal", snapshot.getOrDefault("learning_curriculum_goal", "")),
                normalizeLearningContextCode("learning_curriculum_progress", snapshot.getOrDefault("learning_curriculum_progress", "")),
                normalizeLearningContextCode("learning_curriculum_difficulty", snapshot.getOrDefault("learning_curriculum_difficulty", "")),
                normalizeLearningContextCode("learning_curriculum_success", snapshot.getOrDefault("learning_curriculum_success", "")),
                normalizeLearningContextCode("learning_curriculum_daily", snapshot.getOrDefault("learning_curriculum_daily", "")),
                normalizeLearningContextCode("learning_curriculum_milestone", snapshot.getOrDefault("learning_curriculum_milestone", "")),
                normalizeLearningContextCode("learning_verification_status", snapshot.getOrDefault("learning_verification_status", "")),
                normalizeLearningContextCode("learning_verification_recent", snapshot.getOrDefault("learning_verification_recent", "")),
                normalizeLearningContextCode("learning_verification_failures", snapshot.getOrDefault("learning_verification_failures", "")),
                normalizeLearningContextCode("learning_codegen_status", snapshot.getOrDefault("learning_codegen_status", "")),
                normalizeLearningContextCode("learning_codegen_cache", snapshot.getOrDefault("learning_codegen_cache", "")),
                normalizeLearningContextCode("learning_codegen_last_task", snapshot.getOrDefault("learning_codegen_last_task", "")),
                normalizeLearningContextCode("learning_observation_status", snapshot.getOrDefault("learning_observation_status", "")),
                normalizeLearningContextCode("learning_observation_count", snapshot.getOrDefault("learning_observation_count", "")),
                normalizeLearningContextCode("learning_observation_generated", snapshot.getOrDefault("learning_observation_generated", "")),
                normalizeLearningContextCode("learning_observation_recent", snapshot.getOrDefault("learning_observation_recent", "")),
                normalizeLearningContextCode("learning_lifecycle_status", snapshot.getOrDefault("learning_lifecycle_status", "")),
                normalizeLearningContextCode("learning_lifecycle_retired", snapshot.getOrDefault("learning_lifecycle_retired", "")),
                normalizeLearningContextCode("learning_lifecycle_usage_top", snapshot.getOrDefault("learning_lifecycle_usage_top", "")),
                normalizeLearningContextCode("learning_lifecycle_health", snapshot.getOrDefault("learning_lifecycle_health", "")),
                normalizeLearningContextCode("learning_daily", snapshot.getOrDefault("learning_daily", "")),
                normalizeLearningContextCode("learning_weekly", snapshot.getOrDefault("learning_weekly", ""))
            ).stream()
            .filter(code -> code != null && !code.isBlank())
            .distinct()
            .limit(max)
            .toList();
    }

    public List<String> recentObservationContext(CompanionEntity companion, int limit) {
        if (companion == null || companion.getCompanionBrain() == null) {
            return List.of();
        }
        if (companion.getCompanionBrain().getObservationReportHandler() == null) {
            return List.of();
        }
        int max = Math.max(1, limit);
        java.util.ArrayList<String> context = new java.util.ArrayList<>();
        if (companion.getBehaviorSettings() != null) {
            context.add(companion.getBehaviorSettings().getLastWorkCycleSummary());
        }
        if (companion.getObservationTrendAnalyzer() != null) {
            context.addAll(companion.getObservationTrendAnalyzer().dialogueContextCodes(Math.max(2, max / 2)));
        }
        context.addAll(companion.getCompanionBrain().getObservationReportHandler().recentReportContext(max));
        context.addAll(companion.getCompanionBrain().getObservationReportHandler().recentVisibleObservationContext(Math.max(2, max / 2)));
        return context.stream()
            .filter(code -> code != null && !code.isBlank())
            .distinct()
            .limit(max + 1L)
            .toList();
    }

    public List<String> recentDialogueRuntimeContext(CompanionEntity companion, List<String> memoryContext, int limit) {
        if (companion == null) {
            return memoryContext == null ? List.of() : memoryContext.stream().filter(code -> code != null && !code.isBlank()).limit(Math.max(1, limit)).toList();
        }
        int max = Math.max(1, limit);
        java.util.ArrayList<String> context = new java.util.ArrayList<>();
        if (memoryContext != null && !memoryContext.isEmpty()) {
            context.addAll(memoryContext);
        }
        if (companion.getBehaviorSettings() != null) {
            context.add(companion.getBehaviorSettings().getLastWorkCycleSummary());
            context.add(companion.getBehaviorSettings().getLastDialogueContextSummary());
        }
        context.addAll(recentAutonomyContext(companion, Math.max(2, max / 3)));
        context.addAll(recentRoutineContext(companion, Math.max(3, max / 3)));
        context.addAll(recentGoalContext(companion, Math.max(3, max / 3)));
        context.addAll(recentObservationContext(companion, Math.max(2, max / 2)));
        context.addAll(recentDiscoveryContext(companion, Math.max(2, max / 3)));
        context.addAll(recentLearningContext(companion, Math.max(2, max / 3)));
        context.addAll(recentAdaptiveSkillContext(companion, Math.max(2, max / 3)));
        context.addAll(recentGatherContext(companion, Math.max(4, max / 2)));
        context.addAll(recentPetContext(companion, Math.max(2, max / 4)));
        return context.stream()
            .filter(code -> code != null && !code.isBlank())
            .distinct()
            .limit(max)
            .toList();
    }

    public List<String> recentAdaptiveSkillContext(CompanionEntity companion, int limit) {
        if (companion == null || companion.getCompanionBrain() == null) {
            return List.of();
        }
        int max = Math.max(1, limit);
        java.util.ArrayList<String> context = new java.util.ArrayList<>();
        if (companion.getCompanionBrain().getDialogueSkillLibrary() != null) {
            context.addAll(companion.getCompanionBrain().getDialogueSkillLibrary().recentContextCodes(max));
        }
        if (companion.getCompanionBrain().getAutoCurriculum() != null) {
            context.addAll(companion.getCompanionBrain().getAutoCurriculum().recentContextCodes(Math.max(2, max / 2)));
        }
        if (companion.getCompanionBrain().getSelfVerifier() != null) {
            context.addAll(companion.getCompanionBrain().getSelfVerifier().recentContextCodes(max));
        }
        if (companion.getCompanionBrain().getCodeGenerator() != null) {
            context.addAll(companion.getCompanionBrain().getCodeGenerator().recentContextCodes(max));
        }
        return context.stream()
            .filter(code -> code != null && !code.isBlank())
            .distinct()
            .limit(max + 6L)
            .toList();
    }

    public List<String> recentRoutineContext(CompanionEntity companion, int limit) {
        if (companion == null || companion.getCompanionBrain() == null) {
            return List.of();
        }
        if (companion.getCompanionBrain().getAutoDailyRoutine() == null) {
            return List.of();
        }
        return companion.getCompanionBrain().getAutoDailyRoutine().dialogueContextCodes(companion, limit);
    }

    public List<String> recentGoalContext(CompanionEntity companion, int limit) {
        if (companion == null || companion.getLongTermGoalManager() == null) {
            return List.of();
        }
        return companion.getLongTermGoalManager().dialogueContextCodes(limit);
    }

    public List<String> recentGatherContext(CompanionEntity companion, int limit) {
        if (companion == null || companion.getCompanionBrain() == null) {
            return List.of();
        }
        int max = Math.max(1, limit);
        java.util.ArrayList<String> context = new java.util.ArrayList<>();
        var gatherController = companion.getCompanionBrain().getGatherController();
        if (gatherController == null) {
            return List.of();
        }
        context.add(gatherController.getGatherReport());
        context.add(gatherController.buildGatherContext());
        context.addAll(gatherController.getGatherContextForDialogue(companion.getWorld().getTime()).values());
        return context.stream()
            .filter(code -> code != null && !code.isBlank())
            .distinct()
            .limit(max + 4L)
            .toList();
    }

    public List<String> recentAutonomyContext(CompanionEntity companion, int limit) {
        if (companion == null || companion.getCompanionBrain() == null) {
            return List.of();
        }
        int max = Math.max(1, limit);
        dev.aicompanion.mod.ai.AutonomousActivityController controller = companion.getCompanionBrain().getAutonomousActivityController();
        if (controller == null || companion.getBehaviorSettings() == null) {
            return List.of();
        }
        java.util.ArrayList<String> context = new java.util.ArrayList<>();
        context.add(controller.currentActivityStatusCode());
        context.add("autonomy:decision=" + companion.getBehaviorSettings().getLastAutonomousDecision());
        if (companion.getBehaviorSettings().getCurrentDirective() != null) {
            context.add("autonomy:directive=" + companion.getBehaviorSettings().getCurrentDirective().name().toLowerCase(Locale.ROOT));
        }
        if (!companion.getBehaviorSettings().getLastAutonomousDecisionReason().isBlank()) {
            context.add("autonomy:reason=" + sanitizeStatusValue(companion.getBehaviorSettings().getLastAutonomousDecisionReason()));
        }
        context.addAll(controller.recentActivityStatuses(max));
        context.addAll(controller.recentAutonomyEventCodes(max));
        context.addAll(controller.recentActivityStatCodes(max));
        return context.stream()
            .filter(code -> code != null && !code.isBlank())
            .distinct()
            .limit(max + 4L)
            .toList();
    }

    public List<String> recentPetContext(CompanionEntity companion, int limit) {
        if (companion == null || companion.getCompanionPetSystem() == null) {
            return List.of();
        }
        return companion.getCompanionPetSystem().dialogueContextCodes(limit);
    }

    public Optional<String> resolveMetaphor(String expression) {
        return this.metaphorResolver.resolve(expression);
    }

    private static String sanitizeStatusValue(String value) {
        return value == null ? "" : value.trim().replace(' ', '_');
    }

    private static String normalizeLearningContextCode(String key, String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        if (value.startsWith("learning:")) {
            return value;
        }
        String safeKey = key == null ? "" : key.trim();
        if (safeKey.startsWith("learning_")) {
            return "learning:" + safeKey.substring("learning_".length()) + "=" + sanitizeStatusValue(value);
        }
        return "learning:" + sanitizeStatusValue(safeKey) + "=" + sanitizeStatusValue(value);
    }

    private static String extractLearningReportValue(String report, String key) {
        if (report == null || report.isBlank() || key == null || key.isBlank()) {
            return "";
        }
        String token = ":" + key + "=";
        int index = report.indexOf(token);
        if (index < 0) {
            return "";
        }
        int start = index + token.length();
        int end = report.indexOf(':', start);
        return end < 0 ? report.substring(start).trim() : report.substring(start, end).trim();
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    public Optional<String> detectEmotion(String input) {
        return this.emotionExpressionDetector.detect(input);
    }

    public int detectLanguage(String input) {
        if (input == null || input.isBlank()) {
            return DEFAULT_LANGUAGE;
        }
        boolean hasKorean = input.chars().anyMatch(ch -> ch >= KOREAN_UNICODE_START && ch <= KOREAN_UNICODE_END);
        return hasKorean ? 0 : 1;
    }

    public String languageRoute(String input) {
        return detectLanguage(input) == 0 ? "ko" : "en";
    }

    public double detectEmotionIntensity(String input) {
        return this.emotionExpressionDetector.getEmotionIntensity(input);
    }

    public QueryCommandSplitter.SplitResult splitQueryAndCommand(String input) {
        return this.queryCommandSplitter.split(input);
    }

    public Optional<String> inferImplicitIntent(String input, Map<String, String> context) {
        return this.implicitIntentInferrer.infer(input, context);
    }

    public BlockPos inferLocation(String expression, BlockPos playerPos, MemorySystem memory) {
        if (expression == null || expression.isBlank() || playerPos == null) {
            return null;
        }
        String normalized = expression.trim().toLowerCase(Locale.ROOT);
        if (RegistryLexicon.matchesProximal(normalized)) {
            return playerPos;
        }
        if (RegistryLexicon.matchesDistal(normalized)) {
            return playerPos.add(LOCATION_THERE_DISTANCE, 0, 0);
        }
        if (memory != null) {
            if (RegistryLexicon.matchesStructureHouse(normalized)) {
                return memory.snapshotPointsOfInterest().stream()
                    .filter(poi -> poi.kind().contains("home") || poi.kind().contains("shelter") || poi.label().contains("home") || poi.label().contains("집"))
                    .map(PointOfInterestMemory::position)
                    .findFirst()
                    .orElse(playerPos);
            }
            if (RegistryLexicon.matchesMineLocation(normalized)) {
                return memory.findPointsOfInterest("mine").stream()
                    .map(PointOfInterestMemory::position)
                    .findFirst()
                    .orElse(playerPos);
            }
            if (RegistryLexicon.matchesPortalLocation(normalized)) {
                return memory.findPointsOfInterest("portal").stream()
                    .map(PointOfInterestMemory::position)
                    .findFirst()
                    .orElse(playerPos);
            }
        }
        return playerPos;
    }

    public Optional<String> resolveConversationReferenceText(String input, List<String> recentContext) {
        return this.conversationReferenceResolver.resolve(input, recentContext);
    }

    public Map<String, String> injectEnvironmentContext(Map<String, String> dialogue, String biome, long timeOfDay, String weather) {
        return this.environmentContextInjector.inject(dialogue, biome, timeOfDay, weather);
    }

    public void recordHabit(String action, long timeOfDay) {
        this.playerHabitInferrer.recordHabit(action, timeOfDay);
    }

    public Optional<String> inferHabit(long currentTime) {
        return this.playerHabitInferrer.inferFromHabit(currentTime);
    }

    public double scoreContextConfidence(String interpretation, List<String> evidence) {
        return this.contextConfidenceScorer.score(interpretation, evidence);
    }

    public Optional<String> generateClarification(String input, double confidence) {
        return this.clarificationGenerator.generate(input, confidence);
    }

    public List<String> buildLearningContext(TaskSuccessTracker tracker, EnvironmentRiskTracker riskTracker) {
        if (tracker == null) {
            return List.of();
        }
        List<String> learned = tracker.actionIds().stream()
            .sorted(Comparator.comparingInt((String actionId) -> tracker.sampleCount(actionId)).reversed().thenComparing(actionId -> actionId))
            .limit(3)
            .map(actionId -> "learned:" + actionId + "=" + String.format(Locale.ROOT, "%.2f", tracker.getSuccessRate(actionId)))
            .toList();
        if (riskTracker == null) {
            return learned;
        }
        List<String> risks = riskTracker.environments().stream()
            .sorted()
            .map(environment -> "risk:" + environment + "=" + riskTracker.getRiskLevel(environment))
            .toList();
        if (learned.isEmpty()) {
            return risks;
        }
        java.util.ArrayList<String> combined = new java.util.ArrayList<>(learned);
        combined.addAll(risks);
        return List.copyOf(combined);
    }

    public Entity resolveEntity(String text, CompanionEntity companion) {
        if (companion == null || text == null || text.isBlank()) {
            return null;
        }
        if (refersToLookTarget(text)) {
            return findFocusedEntity(companion);
        }
        String resolvedEntityId = RegistryLexicon.resolveEntity(text);
        if (resolvedEntityId.isBlank()) {
            return null;
        }
        return companion.getWorld().getOtherEntities(
            companion,
            new Box(companion.getBlockPos()).expand(32.0D),
            entity -> entity.isAlive() && resolvedEntityId.equals(Registries.ENTITY_TYPE.getId(entity.getType()).getPath())
        ).stream()
            .min(Comparator.comparingDouble(companion::distanceTo))
            .orElse(null);
    }

    public BlockPos resolveContainer(String text, CompanionEntity companion) {
        if (companion == null || text == null || text.isBlank()) {
            return null;
        }
        BlockHitResult blockHit = raycastBlock(companion);
        BlockPos lookedContainer = lookedAtContainer(companion, blockHit);
        BlockPos homeContainer = rememberedHomeContainer(companion);
        return resolveContainer(text, lookedContainer, homeContainer);
    }

    static BlockPos resolveLocation(
        String text,
        BlockPos companionPos,
        BlockPos ownerPos,
        Direction ownerFacing,
        BlockPos raycastBlock
    ) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        if (RegistryLexicon.matchesProximal(normalized)) {
            return immutableOrNull(companionPos);
        }
        if (RegistryLexicon.matchesPlayerFront(normalized)) {
            return ownerPos == null || ownerFacing == null ? null : ownerPos.offset(ownerFacing).toImmutable();
        }
        if (RegistryLexicon.matchesDirectionUp(normalized)) {
            return companionPos == null ? null : companionPos.up().toImmutable();
        }
        if (RegistryLexicon.matchesDirectionDown(normalized)) {
            return companionPos == null ? null : companionPos.down().toImmutable();
        }
        if (refersToLookDirection(normalized)) {
            return immutableOrNull(raycastBlock);
        }
        return null;
    }

    static BlockPos resolveContainer(String text, BlockPos lookedContainer, BlockPos homeContainer) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        if (normalized.contains("집")) {
            return immutableOrNull(homeContainer);
        }
        if (normalized.contains("상자") || normalized.contains("배럴") || normalized.contains("통")) {
            return immutableOrNull(lookedContainer);
        }
        return null;
    }

    static BlockPos playerFrontForTest(BlockPos ownerPos, Direction ownerFacing) {
        return ownerPos == null || ownerFacing == null ? null : ownerPos.offset(ownerFacing).toImmutable();
    }

    static Optional<Direction> resolveDirection(String text) {
        return resolveDirection8(text).map(Direction8::primaryDirection);
    }

    static Optional<Direction8> resolveDirection8(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        return DIRECTION8_MAP.entrySet().stream()
            .sorted((left, right) -> Integer.compare(right.getKey().length(), left.getKey().length()))
            .filter(entry -> normalized.contains(entry.getKey()))
            .map(Map.Entry::getValue)
            .findFirst();
    }

    static OptionalInt resolveDistance(String text) {
        if (text == null || text.isBlank()) {
            return OptionalInt.empty();
        }
        Matcher matcher = DISTANCE_PATTERN.matcher(text.toLowerCase(Locale.ROOT));
        if (!matcher.find()) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(Math.min(MAX_RESOLVE_DISTANCE, Integer.parseInt(matcher.group(1))));
    }

    static Optional<BlockPos> resolveRelativePosition(String text, BlockPos origin, Direction facing) {
        if (text == null || text.isBlank() || origin == null || facing == null) {
            return Optional.empty();
        }
        int distance = resolveDistance(text).orElse(1);
        String normalized = text.toLowerCase(Locale.ROOT);
        if (normalized.contains("앞")) {
            return Optional.of(origin.offset(facing, distance).toImmutable());
        }
        if (normalized.contains("뒤")) {
            return Optional.of(origin.offset(facing.getOpposite(), distance).toImmutable());
        }
        if (normalized.contains("왼")) {
            return Optional.of(origin.offset(facing.rotateYCounterclockwise(), distance).toImmutable());
        }
        if (normalized.contains("옆") || normalized.contains("오른")) {
            return Optional.of(origin.offset(facing.rotateYClockwise(), distance).toImmutable());
        }
        return Optional.empty();
    }

    static Optional<BlockPos> resolveRelativePosition(String text, BlockPos origin, float yawDegrees) {
        return resolveRelativePosition(text, origin, cardinalDirectionFromYaw(yawDegrees));
    }

    static List<BlockPos> resolveMultiplePositions(String text, BlockPos origin, float yawDegrees) {
        if (text == null || text.isBlank() || origin == null) {
            return List.of();
        }
        java.util.ArrayList<BlockPos> resolved = new java.util.ArrayList<>();
        for (String segment : splitByConjunction(text)) {
            resolveDeicticReference(segment, origin, yawDegrees).ifPresent(pos -> addUnique(resolved, pos));
            resolveRelativePosition(segment, origin, yawDegrees).ifPresent(pos -> addUnique(resolved, pos));
        }
        if (resolved.isEmpty()) {
            resolveDeicticReference(text, origin, yawDegrees).ifPresent(pos -> addUnique(resolved, pos));
        }
        return resolved.stream().limit(MAX_MULTI_LOCATIONS).map(BlockPos::toImmutable).toList();
    }

    static Optional<BlockPos> resolveAltitude(String text, BlockPos origin) {
        if (text == null || text.isBlank() || origin == null) {
            return Optional.empty();
        }
        Matcher matcher = ALTITUDE_PATTERN.matcher(text.toLowerCase(Locale.ROOT));
        if (!matcher.find()) {
            return Optional.empty();
        }
        int distance = Math.min(MAX_RESOLVE_DISTANCE, Integer.parseInt(matcher.group(2)));
        String direction = matcher.group(1);
        return Optional.of(
            ("아래로".equals(direction) || "아래에서".equals(direction) ? origin.down(distance) : origin.up(distance)).toImmutable()
        );
    }

    static Optional<String> resolvePreviousReference(String text, List<String> conversationHistory) {
        if (text == null || text.isBlank() || conversationHistory == null || conversationHistory.isEmpty()) {
            return Optional.empty();
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        if (!RegistryLexicon.matchesRecentTimeReference(normalized)) {
            return Optional.empty();
        }
        return conversationHistory.stream()
            .filter(entry -> entry != null && !entry.isBlank())
            .reduce((first, second) -> second);
    }

    static Optional<BlockPos> resolvePreviousReferencePosition(String text, List<String> conversationHistory) {
        return resolvePreviousReference(text, conversationHistory)
            .flatMap(ContextResolver::extractPositionFromText);
    }

    static List<String> splitByConjunction(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        String working = text.trim();
        for (String conjunction : CONJUNCTIONS) {
            working = working.replace(conjunction, "|||");
        }
        return CompoundCommandParser.splitSequential(working, List.of("|||"));
    }

    static Optional<ConditionalIntent> parseConditional(String text) {
        if (text == null || text.isBlank() || !text.contains("면")) {
            return Optional.empty();
        }
        String normalized = stripExclamations(text);
        if (RegistryLexicon.matchesConditionNightTime(normalized) && RegistryLexicon.matchesConditionDayTime(normalized)) {
            int nightIndex = normalized.indexOf("밤이면");
            int dayIndex = normalized.indexOf("낮이면");
            if (nightIndex < dayIndex) {
                String onNight = normalized.substring(nightIndex + 3, dayIndex).replace("고", "").trim();
                String onDay = normalized.substring(dayIndex + 3).trim();
                return Optional.of(new ConditionalIntent("night", onNight, onDay));
            }
            String onDay = normalized.substring(dayIndex + 3, nightIndex).replace("고", "").trim();
            String onNight = normalized.substring(nightIndex + 3).trim();
            return Optional.of(new ConditionalIntent("night", onNight, onDay));
        }
        Matcher matcher = Pattern.compile("(.+?)(?:이면|면)\\s*(.+?)(?:\\s+(?:아니면|그렇지 않으면)\\s+(.+))?$").matcher(normalized);
        if (!matcher.matches()) {
            return Optional.empty();
        }
        String condition = matcher.group(1).trim();
        String onTrue = matcher.group(2).trim();
        String onFalse = matcher.group(3) == null ? "" : matcher.group(3).trim();
        return condition.isBlank() || onTrue.isBlank() ? Optional.empty() : Optional.of(new ConditionalIntent(condition, onTrue, onFalse));
    }

    static int approximateQuantity(String expression) {
        if (expression == null || expression.isBlank()) {
            return 1;
        }
        Matcher matcher = GOAL_COUNT_PATTERN.matcher(expression);
        if (matcher.find()) {
            return Math.max(1, Integer.parseInt(matcher.group(1)));
        }
        return QUANTITY_APPROXIMATIONS.entrySet().stream()
            .filter(entry -> expression.contains(entry.getKey()))
            .map(Map.Entry::getValue)
            .findFirst()
            .orElse(1);
    }

    public Optional<String> inferImplicitIntent(String input) {
        return inferImplicitIntent(input, Map.of());
    }

    public String injectEnvironmentContext(String text, String biome, long timeOfDay, String weather, BlockPos pos) {
        Map<String, String> injected = injectEnvironmentContext(Map.of("utterance", text == null ? "" : text), biome, timeOfDay, weather);
        StringBuilder builder = new StringBuilder(injected.getOrDefault("utterance", ""));
        if (biome != null && !biome.isBlank()) {
            builder.append("|biome=").append(biome);
        }
        builder.append("|time=").append(timeOfDay);
        if (weather != null && !weather.isBlank()) {
            builder.append("|weather=").append(weather);
        }
        if (pos != null) {
            builder.append("|pos=").append(pos.getX()).append(',').append(pos.getY()).append(',').append(pos.getZ());
        }
        return builder.toString();
    }

    public Optional<String> resolveHabitualCommand(String text, List<String> commandHistory) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        if (!(normalized.contains("또") || normalized.contains("계속") || normalized.contains("다시"))) {
            return Optional.empty();
        }
        List<String> history = commandHistory == null || commandHistory.isEmpty() ? recentDialogueHistory() : commandHistory;
        return history.stream()
            .filter(command -> command != null && !command.isBlank())
            .reduce((first, second) -> second);
    }

    static Optional<long[]> resolveTimeExpression(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        return TIME_EXPRESSIONS.entrySet().stream()
            .filter(entry -> text.contains(entry.getKey()))
            .map(Map.Entry::getValue)
            .findFirst();
    }

    static Optional<String> resolveItemAlias(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        String item = RegistryLexicon.resolveItem(text);
        if (!item.isBlank()) {
            return Optional.of(item);
        }
        String block = RegistryLexicon.resolveBlock(text);
        return block.isBlank() ? Optional.empty() : Optional.of(block);
    }

    static int[] resolveQuantityRange(String text) {
        if (text == null || text.isBlank()) {
            return new int[]{1, 1};
        }
        Matcher between = RANGE_PATTERN.matcher(text);
        if (between.find()) {
            int left = Integer.parseInt(between.group(1));
            int right = Integer.parseInt(between.group(2));
            return new int[]{Math.min(left, right), Math.max(left, right)};
        }
        Matcher atLeast = AT_LEAST_PATTERN.matcher(text);
        if (atLeast.find()) {
            return new int[]{Integer.parseInt(atLeast.group(1)), Integer.MAX_VALUE};
        }
        if (RegistryLexicon.matchesMaximumModifier(text)) {
            return new int[]{1, 64};
        }
        Matcher exact = EXACT_COUNT_PATTERN.matcher(text);
        if (exact.find()) {
            int count = Integer.parseInt(exact.group(1));
            return new int[]{count, count};
        }
        int approximate = approximateQuantity(text);
        if (approximate > 1) {
            return new int[]{approximate, approximate};
        }
        return new int[]{1, 1};
    }

    static Optional<dev.aicompanion.mod.task.TaskPriority> resolvePriority(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        if (RegistryLexicon.matchesCriticalUrgencyContext(text)) {
            return Optional.of(dev.aicompanion.mod.task.TaskPriority.CRITICAL);
        }
        if (RegistryLexicon.matchesHighUrgencyContext(text)) {
            return Optional.of(dev.aicompanion.mod.task.TaskPriority.HIGH);
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        if (RegistryLexicon.matchesDelayModifier(normalized)) {
            return Optional.of(dev.aicompanion.mod.task.TaskPriority.LOW);
        }
        return Optional.of(dev.aicompanion.mod.task.TaskPriority.NORMAL);
    }

    static boolean isNegation(String text) {
        return RegistryLexicon.matchesNegationKeywords(text);
    }

    static Optional<Boolean> resolveConfirmation(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        if (RegistryLexicon.matchesPositiveConfirmation(text)) {
            return Optional.of(Boolean.TRUE);
        }
        if (RegistryLexicon.matchesNegativeConfirmation(text)) {
            return Optional.of(Boolean.FALSE);
        }
        return Optional.empty();
    }

    static Optional<String> resolveLocationType(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        return LOCATION_TYPE_KEYWORDS.entrySet().stream()
            .filter(entry -> text.contains(entry.getKey()))
            .map(Map.Entry::getValue)
            .findFirst();
    }

    static Optional<String> resolveVerbHint(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        return VERB_HINTS.entrySet().stream()
            .sorted((left, right) -> Integer.compare(right.getKey().length(), left.getKey().length()))
            .filter(entry -> text.contains(entry.getKey()))
            .map(Map.Entry::getValue)
            .findFirst();
    }

    static Optional<String> extractObject(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        String normalized = stripExclamations(text)
            .replace("해주세요", "")
            .replace("해줘", "")
            .replace("줘", "")
            .trim();
        List<String> verbKeys = VERB_HINTS.keySet().stream()
            .sorted((left, right) -> Integer.compare(right.length(), left.length()))
            .toList();
        for (String verbStem : verbKeys) {
            int index = normalized.indexOf(verbStem);
            if (index <= 0) {
                continue;
            }
            String candidate = normalized.substring(0, index)
                .trim()
                .replaceAll("(을|를|이|가|은|는)$", "")
                .trim();
            if (!candidate.isBlank()) {
                return Optional.of(candidate);
            }
        }
        return resolveItemAlias(normalized);
    }

    static Optional<BlockPos> resolveDeicticReference(String text, BlockPos playerPos, float playerYaw) {
        if (text == null || text.isBlank() || playerPos == null) {
            return Optional.empty();
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        if (RegistryLexicon.matchesProximal(normalized)) {
            return Optional.of(playerPos.toImmutable());
        }
        if (RegistryLexicon.matchesDistal(normalized)) {
            return Optional.of(playerPos.offset(cardinalDirectionFromYaw(playerYaw), 2).toImmutable());
        }
        return Optional.empty();
    }

    boolean resolveRepeatCommand(String text) {
        return isRepeatRequest(text) || (text != null && RegistryLexicon.matchesRepeatCommand(text));
    }

    Optional<String> resolveCorrection(String text, String previousCommand) {
        if (text == null || text.isBlank() || previousCommand == null || previousCommand.isBlank()) {
            return Optional.empty();
        }
        if (!(RegistryLexicon.matchesCorrectionExclude(text) || RegistryLexicon.matchesCorrectionNegative(text))) {
            return Optional.empty();
        }
        Matcher currentNumber = GOAL_COUNT_PATTERN.matcher(text);
        if (currentNumber.find()) {
            String corrected = previousCommand.replaceFirst("\\d+", currentNumber.group(1));
            return Optional.of(corrected);
        }
        if (RegistryLexicon.matchesCorrectionExclude(text)) {
            String[] parts = text.split("말고", 2);
            if (parts.length == 2 && !parts[1].isBlank()) {
                return Optional.of(parts[1].trim());
            }
        }
        return Optional.empty();
    }

    Optional<String> resolveWeatherContext(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        return RegistryLexicon.matchesWeatherContext(text) ? Optional.of("context:intent:return_shelter") : Optional.empty();
    }

    Optional<String> resolveTimeContext(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        return RegistryLexicon.matchesDarknessContext(text) ? Optional.of("context:intent:prepare_night") : Optional.empty();
    }

    Optional<String> resolveCombatContext(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        return RegistryLexicon.matchesDangerContext(text) ? Optional.of("context:intent:combat_ready") : Optional.empty();
    }

    Optional<String> resolveResourceContext(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        return RegistryLexicon.matchesResourceShortage(text) ? Optional.of("context:intent:gather_resources") : Optional.empty();
    }

    Optional<String> resolveBuildContext(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        return RegistryLexicon.matchesBuildHere(text) ? Optional.of("context:intent:build_here") : Optional.empty();
    }

    Optional<String> resolveExploreContext(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        return RegistryLexicon.matchesExploreContext(text) ? Optional.of("context:intent:explore") : Optional.empty();
    }

    Optional<String> resolveTradeContext(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        return RegistryLexicon.matchesTradeContext(text) ? Optional.of("context:intent:trade") : Optional.empty();
    }

    Optional<String> resolveFoodContext(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        return RegistryLexicon.matchesHungry(text) ? Optional.of("context:intent:gather_food") : Optional.empty();
    }

    Optional<String> resolveEquipmentContext(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        return RegistryLexicon.matchesWeakEquipment(text) ? Optional.of("context:intent:upgrade_equipment") : Optional.empty();
    }

    Optional<String> resolveAnimalContext(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        return RegistryLexicon.matchesBreedContext(text) ? Optional.of("context:intent:breed_animals") : Optional.empty();
    }

    Map<String, String> extractMultipleSlots(String text) {
        if (text == null || text.isBlank()) {
            return Map.of();
        }
        java.util.LinkedHashMap<String, String> slots = new java.util.LinkedHashMap<>();
        resolveItemAlias(text).ifPresent(alias -> slots.put("material", alias));
        Matcher size = SIZE_PATTERN.matcher(text);
        if (size.find()) {
            slots.put("size", size.group(1) + "x" + size.group(2));
        }
        if (RegistryLexicon.matchesStructureHouse(text)) {
            slots.put("type", "house");
        } else if (RegistryLexicon.matchesStructureTower(text)) {
            slots.put("type", "tower");
        } else if (RegistryLexicon.matchesStructureBridge(text)) {
            slots.put("type", "bridge");
        } else if (text.contains("벽")) {
            slots.put("type", "wall");
        }
        int[] quantityRange = resolveQuantityRange(text);
        if (quantityRange[0] != 1 || quantityRange[1] != 1) {
            slots.put("count_min", Integer.toString(quantityRange[0]));
            slots.put("count_max", quantityRange[1] == Integer.MAX_VALUE ? "max" : Integer.toString(quantityRange[1]));
        }
        resolvePriority(text).ifPresent(priority -> slots.put("priority", priority.name().toLowerCase(Locale.ROOT)));
        resolveLocationType(text).ifPresent(locationType -> slots.put("location_type", locationType));
        resolveVerbHint(text).ifPresent(verbHint -> slots.put("verb_hint", verbHint));
        resolveConversationReferenceText(text, recentDialogueHistory()).ifPresent(reference -> slots.put("conversation_reference", reference));
        extractObject(text).ifPresent(object -> slots.putIfAbsent("target", object));
        return Map.copyOf(slots);
    }

    public void rememberDialogueTurn(String text) {
        rememberDialogueTurn(SHARED_HISTORY_PLAYER, text);
    }

    public void rememberDialogueTurn(UUID playerId, String text) {
        String sanitized = sanitizePlayerInput(text);
        if (sanitized.isBlank()) {
            return;
        }
        UUID key = playerId == null ? SHARED_HISTORY_PLAYER : playerId;
        Deque<String> history = dialogueHistoryFor(key);
        history.removeIf(existing -> existing.equals(sanitized));
        history.addFirst(sanitized);
        while (history.size() > historyLimitFor(key)) {
            history.removeLast();
        }
        if (SHARED_HISTORY_PLAYER.equals(key)) {
            syncSharedDialogueHistory(history);
        }
    }

    public List<String> recentDialogueHistory() {
        return recentDialogueHistory(SHARED_HISTORY_PLAYER);
    }

    public List<String> recentDialogueHistory(UUID playerId) {
        UUID key = playerId == null ? SHARED_HISTORY_PLAYER : playerId;
        return List.copyOf(dialogueHistoryFor(key));
    }

    public boolean shouldCleanupDialogueHistory(long tick) {
        return tick >= 0L && tick % HISTORY_CLEANUP_INTERVAL == 0L;
    }

    public void cleanupDialogueHistory(long tick) {
        if (!shouldCleanupDialogueHistory(tick)) {
            return;
        }
        this.dialogueHistoryByPlayer.entrySet().removeIf(entry -> !SHARED_HISTORY_PLAYER.equals(entry.getKey()) && entry.getValue().isEmpty());
        while (this.dialogueHistoryByPlayer.size() > MAX_TRACKED_PLAYERS) {
            UUID oldest = this.dialogueHistoryByPlayer.keySet().stream()
                .filter(id -> !SHARED_HISTORY_PLAYER.equals(id))
                .findFirst()
                .orElse(null);
            if (oldest == null) {
                break;
            }
            this.dialogueHistoryByPlayer.remove(oldest);
        }
        syncSharedDialogueHistory(dialogueHistoryFor(SHARED_HISTORY_PLAYER));
    }

    private Deque<String> dialogueHistoryFor(UUID playerId) {
        UUID key = playerId == null ? SHARED_HISTORY_PLAYER : playerId;
        return this.dialogueHistoryByPlayer.computeIfAbsent(key, ignored -> new ArrayDeque<>());
    }

    private int historyLimitFor(UUID playerId) {
        return SHARED_HISTORY_PLAYER.equals(playerId) ? CONTEXT_HISTORY_SIZE : MAX_HISTORY_PER_PLAYER;
    }

    private void syncSharedDialogueHistory(Deque<String> sharedHistory) {
        this.dialogueHistory.clear();
        if (sharedHistory == null || sharedHistory.isEmpty()) {
            return;
        }
        sharedHistory.stream().limit(CONTEXT_HISTORY_SIZE).forEach(this.dialogueHistory::addLast);
    }

    public Optional<String> resolveImplicitTarget(String text, List<String> nearbyTargets) {
        if (text == null || text.isBlank() || nearbyTargets == null || nearbyTargets.isEmpty()) {
            return Optional.empty();
        }
        boolean explicit = resolveItemAlias(text).isPresent() || !RegistryLexicon.resolveEntity(text).isBlank();
        if (explicit) {
            return Optional.empty();
        }
        return nearbyTargets.stream().filter(target -> target != null && !target.isBlank()).findFirst();
    }

    static BlockPos combineDirectionAndDistance(Direction8 direction, int distance, BlockPos origin) {
        if (direction == null || origin == null) {
            return null;
        }
        return origin.add(direction.offsetX() * distance, 0, direction.offsetZ() * distance).toImmutable();
    }

    static int resolveRelativeTime(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        return RELATIVE_TIME_TICKS.entrySet().stream()
            .filter(entry -> text.contains(entry.getKey()))
            .map(Map.Entry::getValue)
            .findFirst()
            .orElse(0);
    }

    static String stripExclamations(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String normalized = text.trim();
        for (String exclamation : RegistryLexicon.getExclamationWords()) {
            if (normalized.startsWith(exclamation + " ")) {
                normalized = normalized.substring(exclamation.length()).trim();
            }
        }
        return normalized.replaceAll("^[!~.\\s]+", "").replaceAll("[!~.]+$", "").trim();
    }

    static int detectFormalityLevel(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        String normalized = text.trim();
        return RegistryLexicon.matchesFormalSuffix(normalized) ? 1 : 0;
    }

    public Optional<String> resolveMultiTurnTaskComposition(String text) {
        if (text == null || text.isBlank() || this.dialogueHistory.isEmpty()) {
            return Optional.empty();
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        if (!RegistryLexicon.matchesMultiTurnComposition(normalized)) {
            return Optional.empty();
        }
        String previous = resolveConversationReferenceText(text, recentDialogueHistory())
            .orElseGet(() -> {
                String latest = this.dialogueHistory.peekFirst();
                return latest == null ? "" : latest;
            });
        if (previous == null || previous.isBlank()) {
            return Optional.empty();
        }
        return Optional.of("context:pipeline:first=" + previous + ":second=" + stripExclamations(text));
    }

    public Optional<String> resolveMultiTurnTaskComposition(String text, UUID playerId) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        List<String> history = recentDialogueHistory(playerId);
        if (history.isEmpty() || !RegistryLexicon.matchesMultiTurnComposition(text.toLowerCase(Locale.ROOT))) {
            return Optional.empty();
        }
        String previous = resolveConversationReferenceText(text, history).orElse(history.get(0));
        if (previous == null || previous.isBlank()) {
            return Optional.empty();
        }
        return Optional.of("context:pipeline:first=" + previous + ":second=" + stripExclamations(text));
    }

    public ResolvedContext resolveAll(String text, CompanionEntity companion) {
        String sanitizedInput = sanitizePlayerInput(text);
        rememberDialogueTurn(sanitizedInput);
        String cleaned = stripExclamations(sanitizedInput);
        Optional<Direction8> direction = resolveDirection8(cleaned);
        OptionalInt distance = resolveDistance(cleaned);
        Optional<long[]> timeRange = resolveTimeExpression(cleaned);
        int[] quantityRange = resolveQuantityRange(cleaned);
        Optional<dev.aicompanion.mod.task.TaskPriority> priority = resolvePriority(cleaned);
        Optional<Boolean> confirmation = resolveConfirmation(cleaned);
        java.util.LinkedHashMap<String, String> slots = new java.util.LinkedHashMap<>(buildContextSlots(cleaned, companion));
        boolean promptInjection = shouldBlockPromptInjection(sanitizedInput);
        if (promptInjection) {
            slots.put("input_warning", "dialogue:input_blocked:reason=prompt_injection");
        }
        Optional<String> contextIntent = resolveContextIntent(cleaned, companion, slots);
        if (promptInjection && INJECTION_BLOCK_RESPONSE) {
            contextIntent = Optional.empty();
        }
        double confidence = contextIntent.isEmpty() ? 0.0D : scoreContextConfidence(contextIntent.get(), new java.util.ArrayList<>(slots.values()));
        if (confidence < LLM_FALLBACK_THRESHOLD) {
            slots.put("llm_fallback_prompt", buildFallbackPrompt(cleaned, companion, slots));
        }
        if (confidence < FALLBACK_ASK_THRESHOLD) {
            generateClarification(cleaned, confidence).ifPresent(code -> slots.put("clarification", code));
        }
        BlockPos resolvedLocation = companion == null ? null : resolveLocation(cleaned, companion);
        if (resolvedLocation != null) {
            rememberRecentPositionInternal("conversation", resolvedLocation);
        }
        return new ResolvedContext(
            cleaned,
            promptInjection && INJECTION_BLOCK_RESPONSE ? List.of(cleaned) : splitByConjunction(cleaned),
            direction.orElse(null),
            distance.orElse(0),
            resolvedLocation == null ? null : resolvedLocation.toImmutable(),
            quantityRange[0],
            quantityRange[1],
            timeRange.orElse(null),
            priority.orElse(null),
            isNegation(cleaned),
            confirmation.orElse(null),
            detectFormalityLevel(cleaned),
            contextIntent.orElse(""),
            Map.copyOf(slots)
        );
    }

    static boolean refersToLookDirection(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        return RegistryLexicon.matchesDistal(normalized);
    }

    static boolean refersToLookTarget(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        return RegistryLexicon.matchesLookTarget(text);
    }

    static boolean refersToRecentLocation(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        return RegistryLexicon.matchesRecentLocationReference(normalized);
    }

    void rememberRecentPositionInternal(String scope, BlockPos pos) {
        if (pos == null) {
            return;
        }
        BlockPos immutable = pos.toImmutable();
        this.recentPositions.removeIf(existing -> existing.equals(immutable));
        this.recentPositions.addFirst(immutable);
        while (this.recentPositions.size() > MAX_RECENT_POSITIONS) {
            this.recentPositions.removeLast();
        }
        if (scope != null && !scope.isBlank()) {
            this.recentPositionsByTag.put(scope.toLowerCase(Locale.ROOT), immutable);
        }
    }

    public BlockPos resolveRememberedReference(String text, BlockPos rememberedHome, BlockPos rememberedDigPosition) {
        return resolveRememberedReference(text, rememberedHome, rememberedDigPosition, null, null);
    }

    public BlockPos resolveRememberedReference(String text, BlockPos rememberedHome, BlockPos rememberedDigPosition, BlockPos recentPoiPosition) {
        return resolveRememberedReference(text, rememberedHome, rememberedDigPosition, recentPoiPosition, null);
    }

    private BlockPos resolveRememberedReference(
        String text,
        BlockPos rememberedHome,
        BlockPos rememberedDigPosition,
        BlockPos recentPoiPosition,
        BlockPos farmPoiPosition
    ) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        if (RegistryLexicon.matchesHomeLocation(normalized)) {
            return immutableOrNull(rememberedHome);
        }
        if (RegistryLexicon.matchesFarmLocation(normalized)) {
            return immutableOrNull(farmPoiPosition);
        }
        if (RegistryLexicon.matchesMiningContext(normalized)) {
            BlockPos rememberedDig = this.recentPositionsByTag.get("dig");
            return immutableOrNull(rememberedDig == null ? rememberedDigPosition : rememberedDig);
        }
        if (RegistryLexicon.matchesBuildingContext(normalized)) {
            return immutableOrNull(this.recentPositionsByTag.get("build"));
        }
        if (refersToRecentLocation(normalized)) {
            return latestRecentPosition()
                .or(() -> Optional.ofNullable(immutableOrNull(recentPoiPosition)))
                .orElse(immutableOrNull(rememberedDigPosition));
        }
        return null;
    }

    public static BlockPos resolveLatestPointOfInterestPosition(List<PointOfInterestMemory> pointsOfInterest) {
        if (pointsOfInterest == null || pointsOfInterest.isEmpty()) {
            return null;
        }
        return pointsOfInterest.stream()
            .filter(ContextResolver::isUsablePointOfInterest)
            .max(Comparator.comparingLong(PointOfInterestMemory::lastSeenGameTime)
                .thenComparingInt(PointOfInterestMemory::sightings)
                .thenComparingLong(PointOfInterestMemory::firstSeenGameTime))
            .map(PointOfInterestMemory::position)
            .map(BlockPos::toImmutable)
            .orElse(null);
    }

    public static String recentLocationFallbackMessage(String text, List<PointOfInterestMemory> pointsOfInterest) {
        if (!refersToRecentLocation(text) && (text == null || !RegistryLexicon.matchesRecentLocationReference(text.toLowerCase(Locale.ROOT)))) {
            return "";
        }
        return resolveLatestPointOfInterestPosition(pointsOfInterest) == null ? "아직 기억하는 위치가 없어요" : "";
    }

    private static boolean isUsablePointOfInterest(PointOfInterestMemory poi) {
        return poi != null && poi.position() != null;
    }

    private BlockHitResult raycastBlock(CompanionEntity companion) {
        HitResult hit = companion.raycast(RESOLVE_RANGE, 0.0F, false);
        return hit instanceof BlockHitResult blockHit ? blockHit : null;
    }

    private BlockPos rememberedHomePosition(CompanionEntity companion) {
        return companion.getMemorySystem().findNearestPointOfInterest("home", companion.getBlockPos(), 128.0D)
            .map(PointOfInterestMemory::position)
            .or(() -> companion.getMemorySystem().findNearestPointOfInterest("shelter", companion.getBlockPos(), 128.0D)
                .map(PointOfInterestMemory::position))
            .map(BlockPos::toImmutable)
            .orElse(null);
    }

    private BlockPos lookedAtContainer(CompanionEntity companion, BlockHitResult blockHit) {
        if (blockHit == null) {
            return null;
        }
        BlockPos pos = blockHit.getBlockPos();
        BlockState state = companion.getWorld().getBlockState(pos);
        return isContainerBlock(state) ? pos.toImmutable() : null;
    }

    private BlockPos rememberedHomeContainer(CompanionEntity companion) {
        BlockPos anchor = companion.getMemorySystem().findNearestPointOfInterest("home", companion.getBlockPos(), 32.0D)
            .map(PointOfInterestMemory::position)
            .or(() -> companion.getMemorySystem().findNearestPointOfInterest("shelter", companion.getBlockPos(), 32.0D)
                .map(PointOfInterestMemory::position))
            .orElse(companion.getBlockPos());
        return companion.getMemorySystem().findNearestPointOfInterest("container", anchor, 10.0D)
            .map(PointOfInterestMemory::position)
            .map(BlockPos::toImmutable)
            .orElse(null);
    }

    private BlockPos rememberedTaskPosition(CompanionEntity companion, String taskHint) {
        String normalizedHint = taskHint == null ? "" : taskHint.toLowerCase(Locale.ROOT);
        return companion.getMemorySystem().snapshot().stream()
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .filter(event -> event.position() != null)
            .filter(event -> {
                String summary = event.summary().toLowerCase(Locale.ROOT);
                if (normalizedHint.equals("dig")) {
                    return summary.contains("terrain") || summary.contains("dig") || RegistryLexicon.matchesMiningContext(summary);
                }
                if (normalizedHint.equals("build")) {
                    return summary.contains("build") || summary.contains("structure") || RegistryLexicon.matchesBuildingContext(summary);
                }
                return false;
            })
            .map(MemoryEvent::position)
            .map(BlockPos::toImmutable)
            .findFirst()
            .orElse(null);
    }

    private BlockPos rememberedFarmPosition(CompanionEntity companion) {
        if (companion == null) {
            return null;
        }
        return companion.getMemorySystem().findPointsOfInterest("farm").stream()
            .findFirst()
            .map(PointOfInterestMemory::position)
            .map(BlockPos::toImmutable)
            .orElse(null);
    }

    private Entity findFocusedEntity(CompanionEntity companion) {
        Vec3d eyePos = companion.getEyePos();
        Vec3d look = companion.getRotationVec(1.0F).normalize();
        List<Entity> nearby = companion.getWorld().getOtherEntities(
            companion,
            companion.getBoundingBox().expand(RESOLVE_RANGE),
            entity -> entity.isAlive() && !entity.isSpectator()
        );
        return nearby.stream()
            .filter(entity -> isInFront(eyePos, look, entity))
            .min(Comparator.comparingDouble(companion::distanceTo))
            .orElse(null);
    }

    private boolean isInFront(Vec3d eyePos, Vec3d look, Entity entity) {
        Vec3d offset = entity.getBoundingBox().getCenter().subtract(eyePos);
        if (offset.lengthSquared() <= 0.001D) {
            return false;
        }
        return look.dotProduct(offset.normalize()) >= 0.94D;
    }

    private static boolean isContainerBlock(BlockState state) {
        return state != null && (state.isOf(Blocks.CHEST) || state.isOf(Blocks.BARREL) || state.isOf(Blocks.TRAPPED_CHEST));
    }

    private static BlockPos immutableOrNull(BlockPos pos) {
        return pos == null ? null : pos.toImmutable();
    }

    private Optional<BlockPos> latestRecentPosition() {
        return this.recentPositions.isEmpty() ? Optional.empty() : Optional.of(this.recentPositions.getFirst().toImmutable());
    }

    static GoalIntent parseGoalIntent(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        if (!RegistryLexicon.matchesGoalTrigger(normalized)) {
            return null;
        }
        Matcher matcher = GOAL_COUNT_PATTERN.matcher(normalized);
        int targetValue = matcher.find() ? Integer.parseInt(matcher.group(1)) : 1;
        String metric;
        if (RegistryLexicon.matchesGoalEmerald(normalized)) {
            metric = "emerald";
        } else if (RegistryLexicon.matchesGoalHouse(normalized)) {
            metric = "house";
            targetValue = 1;
        } else if (RegistryLexicon.matchesGoalWood(normalized)) {
            metric = "wood";
        } else {
            metric = "resource";
        }
        return new GoalIntent(metric, Math.max(1, targetValue));
    }

    record GoalIntent(String metric, int targetValue) {}

    public Optional<String> resolvePronoun(String input, String lastTaskType, String lastTarget) {
        if (!containsPronoun(input) || lastTaskType == null || lastTaskType.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(lastTarget == null || lastTarget.isBlank() ? lastTaskType : lastTaskType + ":" + lastTarget);
    }

    public boolean containsPronoun(String input) {
        return RegistryLexicon.matchesPronounsThat(input == null ? "" : input.trim());
    }

    public Optional<String> resolveLocationReference(String input, List<String> recentLocations) {
        if (!containsLocationReference(input) || recentLocations == null || recentLocations.isEmpty()) {
            return Optional.empty();
        }
        return recentLocations.stream().filter(location -> location != null && !location.isBlank()).findFirst();
    }

    public boolean containsLocationReference(String input) {
        return RegistryLexicon.matchesLocationPronouns(input == null ? "" : input.trim());
    }

    public Optional<String> resolveRepeatRequest(String input, String currentTask) {
        if (!isRepeatRequest(input) || currentTask == null || currentTask.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(currentTask);
    }

    public boolean isRepeatRequest(String input) {
        return RegistryLexicon.matchesRepeatKeywords(input == null ? "" : input.trim());
    }

    public boolean isStopCommand(String input) {
        return RegistryLexicon.matchesStopKeywords(input == null ? "" : input.trim());
    }

    public String emitStopCode() {
        return "command:stop_current_task";
    }

    public Optional<String> resolveRetryRequest(String input, String lastFailedTask) {
        if (!isRetryRequest(input) || lastFailedTask == null || lastFailedTask.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(lastFailedTask);
    }

    public boolean isRetryRequest(String input) {
        return RegistryLexicon.matchesRetryKeywords(input == null ? "" : input.trim());
    }

    public List<String> parseCompoundCommands(String input) {
        return CompoundCommandParser.splitSequential(input, SEQUENTIAL_CONJUNCTIONS);
    }

    public boolean isCompoundCommand(String input) {
        return parseCompoundCommands(input).size() > 1;
    }

    public Optional<ParallelCommand> parseParallelCommand(String input) {
        if (input == null || input.isBlank()) {
            return Optional.empty();
        }
        String normalized = input.trim();
        for (String keyword : PARALLEL_KEYWORDS) {
            if (!normalized.contains(keyword)) {
                continue;
            }
            String[] parts = normalized.split(Pattern.quote(keyword), 2);
            if (parts.length == 2 && !parts[0].isBlank() && !parts[1].isBlank()) {
                return Optional.of(new ParallelCommand(parts[0].trim(), parts[1].trim()));
            }
        }
        return Optional.empty();
    }

    public boolean isParallelCommand(String input) {
        return parseParallelCommand(input).isPresent();
    }

    public List<String> parseSequentialCommand(String input) {
        if (input == null || input.isBlank()) {
            return List.of();
        }
        if (!hasOrderKeywords(input)) {
            return List.of(input.trim());
        }
        String working = input.trim();
        working = working.replace("먼저", " ");
        working = working.replace("부터 하고", "|||");
        working = working.replace("그다음", "|||");
        working = working.replace("그 다음", "|||");
        working = working.replace("후에", "|||");
        working = working.replace("다음에", "|||");
        List<String> segments = CompoundCommandParser.splitSequential(working, List.of("|||"));
        return segments.stream()
            .map(segment -> segment.replaceAll("\\s+", " ").trim())
            .filter(segment -> !segment.isBlank())
            .toList();
    }

    public boolean hasOrderKeywords(String input) {
        return input != null && ORDER_KEYWORDS.stream().anyMatch(input::contains);
    }

    public Optional<SubstitutionCommand> parseSubstitution(String input) {
        if (input == null || input.isBlank()) {
            return Optional.empty();
        }
        CompoundCommandParser.ReplacementCommand replacement = CompoundCommandParser.parseReplacement(input);
        if (!replacement.cancelTarget().isBlank() && !replacement.replacementTarget().isBlank()) {
            return Optional.of(new SubstitutionCommand(replacement.cancelTarget().trim(), replacement.replacementTarget().trim()));
        }
        return Optional.empty();
    }

    public Optional<ExclusionCommand> parseExclusion(String input) {
        if (input == null || input.isBlank() || !RegistryLexicon.matchesCorrectionExclude(input)) {
            return Optional.empty();
        }
        if (parseSubstitution(input).isPresent()) {
            return Optional.empty();
        }
        String[] parts = input.split("말고", 2);
        if (parts.length < 2) {
            return Optional.empty();
        }
        return Optional.of(new ExclusionCommand(parts[0].trim(), parts[1].trim()));
    }

    public UrgencyLevel detectUrgency(String input) {
        String normalized = input == null ? "" : input.trim();
        if (RegistryLexicon.matchesCriticalUrgencyContext(normalized)) {
            return UrgencyLevel.CRITICAL;
        }
        if (RegistryLexicon.matchesHighUrgencyContext(normalized)) {
            return UrgencyLevel.HIGH;
        }
        return UrgencyLevel.NORMAL;
    }

    public SentimentResult analyzeSentiment(String input) {
        String normalized = input == null ? "" : input.trim().toLowerCase(Locale.ROOT);
        if (PraiseDetector.isPraise(normalized)) {
            return new SentimentResult("positive", 5.0D, 0.1D);
        }
        if (CriticismDetector.isCriticism(normalized)) {
            return new SentimentResult("negative", 0.0D, -0.05D);
        }
        return new SentimentResult("neutral", 0.0D, 0.0D);
    }

    public boolean isPraise(String input) {
        return analyzeSentiment(input).confidenceDelta() > 0.0D;
    }

    public boolean isCriticism(String input) {
        return analyzeSentiment(input).confidenceDelta() < 0.0D;
    }

    public boolean isRepeatEscalated(java.util.UUID playerId, String subaction, long nowMs, RepeatRequestDetector detector) {
        if (detector == null) {
            return false;
        }
        return detector.getConsecutiveCount(playerId, subaction, nowMs, 30_000L) >= 3;
    }

    public Optional<String> resolveLastTaskReference(String input, CompanionTaskQueue queue) {
        if (queue == null || !containsPronoun(input)) {
            return Optional.empty();
        }
        return queue.lastTerminalTask().map(CompanionTask::actionId);
    }

    public Optional<String> resolveLastFailedTaskReference(String input, CompanionTaskQueue queue) {
        if (queue == null || !isRetryRequest(input)) {
            return Optional.empty();
        }
        return queue.getTaskHistory().stream()
            .filter(task -> task.status() == dev.aicompanion.mod.task.TaskStatus.FAILED)
            .reduce((left, right) -> right)
            .map(CompanionTask::actionId);
    }

    public record ParallelCommand(String taskA, String taskB) {}
    public record SubstitutionCommand(String cancelTask, String newTask) {}
    public record ExclusionCommand(String excluded, String remainingCommand) {}
    public record SentimentResult(String sentiment, double cooperationDelta, double confidenceDelta) {}
    public enum UrgencyLevel { NORMAL, HIGH, CRITICAL }

    public List<BlockPos> resolveMultipleLocations(String text, CompanionEntity companion) {
        if (text == null || text.isBlank() || companion == null) {
            return List.of();
        }
        List<BlockPos> splitResolved = resolveMultiplePositions(text, companion.getBlockPos(), companion.getYaw());
        if (!splitResolved.isEmpty()) {
            return splitResolved;
        }
        List<BlockPos> resolved = new java.util.ArrayList<>();
        if (RegistryLexicon.matchesProximal(text)) {
            addUnique(resolved, companion.getBlockPos());
        }
        if (refersToLookDirection(text)) {
            BlockHitResult blockHit = raycastBlock(companion);
            addUnique(resolved, blockHit == null ? null : blockHit.getBlockPos());
        }
        if (RegistryLexicon.matchesPlayerKeyword(text)) {
            addUnique(resolved, companion.getOwnerPlayer() == null ? null : companion.getOwnerPlayer().getBlockPos());
        }
        return resolved.stream().limit(MAX_MULTI_LOCATIONS).map(BlockPos::toImmutable).toList();
    }

    public Optional<BlockPos> resolveBuildingReference(String text, CompanionEntity companion) {
        if (text == null || text.isBlank() || companion == null) {
            return Optional.empty();
        }
        return resolveBuildingReference(text, companion.getMemorySystem(), companion.getBlockPos());
    }

    public Optional<BlockPos> resolveBuildingReference(String text, MemorySystem memory, BlockPos origin) {
        if (text == null || text.isBlank() || memory == null || origin == null) {
            return Optional.empty();
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        if (RegistryLexicon.matchesVillage(normalized)) {
            return memory.findNearestPointOfInterest("village", origin, 256.0D).map(PointOfInterestMemory::position).map(BlockPos::toImmutable);
        }
        if (RegistryLexicon.matchesShelterLocation(normalized)) {
            return memory.findNearestPointOfInterest("shelter", origin, 256.0D).map(PointOfInterestMemory::position).map(BlockPos::toImmutable);
        }
        if (RegistryLexicon.matchesStructureTower(normalized)) {
            return memory.findNearestPointOfInterest("tower", origin, 256.0D).map(PointOfInterestMemory::position).map(BlockPos::toImmutable);
        }
        if (RegistryLexicon.matchesFarmLocation(normalized)) {
            return memory.findNearestPointOfInterest("farm", origin, 256.0D).map(PointOfInterestMemory::position).map(BlockPos::toImmutable);
        }
        return Optional.empty();
    }

    public Optional<BlockPos> resolveEntityLocation(String text, CompanionEntity companion) {
        if (text == null || text.isBlank() || companion == null) {
            return Optional.empty();
        }
        return resolveEntityLocation(text, companion.getWorld() instanceof ServerWorld world ? world : null, companion.getBlockPos());
    }

    public Optional<BlockPos> resolveEntityLocation(String text, ServerWorld world, BlockPos center) {
        if (text == null || text.isBlank() || world == null || center == null) {
            return Optional.empty();
        }
        String normalizedEntityId = RegistryLexicon.resolveEntity(text);
        if (normalizedEntityId.isBlank() || !RegistryLexicon.matchesEntityLocationContext(text)) {
            return Optional.empty();
        }
        return world.getOtherEntities(
            null,
            new Box(center).expand(32.0D),
            entity -> entity.isAlive() && normalizedEntityId.equals(Registries.ENTITY_TYPE.getId(entity.getType()).getPath())
        ).stream()
            .min(Comparator.comparingDouble(entity -> entity.getBlockPos().getSquaredDistance(center)))
            .map(Entity::getBlockPos)
            .map(BlockPos::toImmutable);
    }

    public Optional<BlockPos> resolveWithRecencyWeight(String text, CompanionEntity companion) {
        if (companion == null || text == null || text.isBlank()) {
            return Optional.empty();
        }
        List<BlockPos> candidates = new java.util.ArrayList<>();
        resolveBuildingReference(text, companion).ifPresent(candidates::add);
        resolveEntityLocation(text, companion).ifPresent(candidates::add);
        resolveFromConversationHistory(text, companion).ifPresent(candidates::add);
        resolveMultipleLocations(text, companion).forEach(candidates::add);
        if (candidates.isEmpty()) {
            return Optional.empty();
        }
        return candidates.stream()
            .map(BlockPos::toImmutable)
            .distinct()
            .max(Comparator.comparingDouble(pos -> recencyWeightedScore(pos, companion.getBlockPos())));
    }

    public String resolveLocationOrAmbiguous(String text, CompanionEntity companion) {
        if (text == null || text.isBlank() || companion == null) {
            return emitAmbiguousLocation(0);
        }
        List<BlockPos> candidates = new java.util.ArrayList<>();
        Optional<BlockPos> remembered = Optional.ofNullable(resolveLocation(text, companion));
        remembered.ifPresent(candidates::add);
        resolveWithRecencyWeight(text, companion).ifPresent(candidates::add);
        resolveBuildingReference(text, companion).ifPresent(candidates::add);
        resolveEntityLocation(text, companion).ifPresent(candidates::add);
        candidates = candidates.stream().map(BlockPos::toImmutable).distinct().toList();
        if (candidates.isEmpty()) {
            return emitAmbiguousLocation(0);
        }
        BlockPos resolved = candidates.stream()
            .min(Comparator.comparingDouble(pos -> companion.getBlockPos().getSquaredDistance(pos)))
            .orElse(candidates.get(0));
        return "x=" + resolved.getX() + ",y=" + resolved.getY() + ",z=" + resolved.getZ();
    }

    public Optional<BlockPos> resolveFromConversationHistory(String text, CompanionEntity companion) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        if (!RegistryLexicon.matchesConversationHistoryLocation(normalized)) {
            return Optional.empty();
        }
        return Optional.ofNullable(this.recentPositionsByTag.get("conversation")).map(BlockPos::toImmutable);
    }

    private double recencyWeightedScore(BlockPos pos, BlockPos origin) {
        if (pos == null || origin == null) {
            return Double.NEGATIVE_INFINITY;
        }
        double score = -origin.getSquaredDistance(pos);
        score += getRecentLocationWeight(pos);
        return score;
    }

    float getRecentLocationWeight(BlockPos pos) {
        if (pos == null) {
            return 0.0F;
        }
        int index = 0;
        for (BlockPos recent : this.recentPositions) {
            if (pos.equals(recent)) {
                return (float) Math.max(1.0D, RECENCY_WEIGHT_BONUS - (index * 2.0D));
            }
            index++;
        }
        return 0.0F;
    }

    static String emitAmbiguousLocation(int candidates) {
        return "context:location_ambiguous:candidates=" + Math.max(0, candidates);
    }

    private Map<String, String> buildContextSlots(String text, CompanionEntity companion) {
        java.util.LinkedHashMap<String, String> merged = new java.util.LinkedHashMap<>(extractMultipleSlots(text));
        if (companion == null) {
            return Map.copyOf(merged);
        }
        CompanionTaskQueue queue = companion.getTaskQueue();
        queue.peek().ifPresent(task -> merged.put("task_action", task.actionId()));
        queue.lastTerminalTask().ifPresent(task -> merged.putIfAbsent("last_task_action", task.actionId()));
        if (companion.getCompanionBrain() != null) {
            merged.put("path_status", companion.getCompanionBrain().getPathfindingEngine().runtimeStatusCode(companion));
            merged.put("action_loop_status", companion.getCompanionBrain().getCompanionActionLoop().runtimeStatusCode(companion));
            merged.put("command_status", companion.getCompanionBrain().getTaskController().runtimeStatusCode());
        }
        resolveConversationReferenceText(text, recentDialogueHistory()).ifPresent(reference -> merged.put("conversation_reference", reference));
        inferHabit(companion.getWorld().getTime()).ifPresent(habit -> merged.put("habit_action", habit));
        resolveAmbiguousVerb(text, companion).ifPresent(actionHint -> merged.put("action_hint", actionHint));
        String weather = companion.getWorld().isThundering() ? "thunder" : companion.getWorld().isRaining() ? "rain" : "clear";
        injectEnvironmentContext(Map.of(), "", companion.getWorld().getTime(), weather).forEach((key, value) -> {
            if (value != null && !value.isBlank()) {
                merged.put(key, value);
            }
        });
        if (resolveLocationType(text).isEmpty()) {
            inferLocationTypeFromMemory(text, companion).ifPresent(locationType -> merged.put("location_type", locationType));
        }
        int requestedQuantity = resolveRequestedQuantity(text, merged.getOrDefault("material", ""));
        if (requestedQuantity > 1) {
            merged.put("requested_quantity", Integer.toString(requestedQuantity));
        }
        return Map.copyOf(merged);
    }

    private Optional<String> resolveContextIntent(String text, CompanionEntity companion, Map<String, String> slots) {
        java.util.LinkedHashMap<String, java.util.List<String>> evidenceByIntent = new java.util.LinkedHashMap<>();
        addIntentCandidate(evidenceByIntent, resolveWeatherContext(text), "direct_weather");
        addIntentCandidate(evidenceByIntent, resolveTimeContext(text), "direct_time");
        addIntentCandidate(evidenceByIntent, resolveCombatContext(text), "direct_combat");
        addIntentCandidate(evidenceByIntent, resolveResourceContext(text), "direct_resource");
        addIntentCandidate(evidenceByIntent, resolveBuildContext(text), "direct_build");
        addIntentCandidate(evidenceByIntent, resolveExploreContext(text), "direct_explore");
        addIntentCandidate(evidenceByIntent, resolveTradeContext(text), "direct_trade");
        addIntentCandidate(evidenceByIntent, resolveFoodContext(text), "direct_food");
        addIntentCandidate(evidenceByIntent, resolveEquipmentContext(text), "direct_equipment");
        addIntentCandidate(evidenceByIntent, resolveAnimalContext(text), "direct_animal");
        addIntentCandidate(evidenceByIntent, resolveConversationIntent(text), "history_reference");
        addIntentCandidate(evidenceByIntent, resolveTaskContext(text, companion), "task_context");
        addIntentCandidate(evidenceByIntent, resolveEnvironmentIntent(text, companion), "environment_context");
        return evidenceByIntent.entrySet().stream()
            .map(entry -> Map.entry(entry.getKey(), scoreContextIntent(text, entry.getKey(), entry.getValue(), slots)))
            .filter(entry -> entry.getValue() >= DISAMBIGUATION_THRESHOLD)
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey);
    }

    private void addIntentCandidate(Map<String, java.util.List<String>> evidenceByIntent, Optional<String> intent, String evidence) {
        if (intent.isEmpty()) {
            return;
        }
        evidenceByIntent.computeIfAbsent(intent.get(), ignored -> new java.util.ArrayList<>()).add(evidence);
    }

    private double scoreContextIntent(String text, String intent, java.util.List<String> evidence, Map<String, String> slots) {
        double score = scoreContextConfidence(intent, evidence);
        if (slots.containsKey("type") && intent.contains("build")) {
            score += 0.2D;
        }
        if (slots.containsKey("material") && intent.contains("gather")) {
            score += 0.1D;
        }
        if ("mine".equals(slots.get("location_type")) && intent.contains("gather")) {
            score += 0.15D;
        }
        if ("house".equals(slots.get("type")) && intent.contains("build")) {
            score += 0.15D;
        }
        if (this.conversationReferenceResolver.containsReference(text)) {
            score += HISTORY_CONTEXT_WEIGHT * 0.25D;
        }
        if (slots.containsKey("task_action")) {
            score += TASK_CONTEXT_WEIGHT * 0.15D;
        }
        if (slots.containsKey("env_weather") || slots.containsKey("env_time")) {
            score += ENVIRONMENT_CONTEXT_WEIGHT * 0.1D;
        }
        return Math.max(0.0D, Math.min(1.0D, score));
    }

    private Optional<String> resolveConversationIntent(String text) {
        return resolveConversationReferenceText(text, recentDialogueHistory())
            .flatMap(reference -> resolveVerbHint(reference)
                .map(this::mapVerbToContextIntent)
                .or(() -> resolveLocationType(reference).map(this::mapLocationTypeToIntent)));
    }

    private Optional<String> resolveTaskContext(String text, CompanionEntity companion) {
        if (text == null || text.isBlank() || companion == null) {
            return Optional.empty();
        }
        CompanionTaskQueue queue = companion.getTaskQueue();
        Optional<CompanionTask> active = queue.peek().or(() -> queue.lastTerminalTask());
        if (active.isEmpty()) {
            return Optional.empty();
        }
        String actionId = active.get().actionId().toUpperCase(Locale.ROOT);
        if (actionId.contains("BUILD")) {
            return Optional.of("context:intent:build_here");
        }
        if (actionId.contains("ATTACK") || actionId.contains("PROTECT") || actionId.contains("COMBAT")) {
            return Optional.of("context:intent:combat_ready");
        }
        if (actionId.contains("TRADE")) {
            return Optional.of("context:intent:trade");
        }
        if (actionId.contains("BREED")) {
            return Optional.of("context:intent:breed_animals");
        }
        if (actionId.contains("GATHER") || actionId.contains("DIG") || actionId.contains("MINE")) {
            return Optional.of("context:intent:gather_resources");
        }
        return Optional.empty();
    }

    private Optional<String> resolveEnvironmentIntent(String text, CompanionEntity companion) {
        if (text == null || text.isBlank() || companion == null) {
            return Optional.empty();
        }
        boolean deicticReference = containsPronoun(text) || containsLocationReference(text) || refersToRecentLocation(text);
        if ((companion.getWorld().isRaining() || companion.getWorld().isThundering())
            && (deicticReference || RegistryLexicon.matchesShelterLocation(text))) {
            return Optional.of("context:intent:return_shelter");
        }
        if (companion.getWorld().getLightLevel(companion.getBlockPos()) < 7 && deicticReference) {
            return Optional.of("context:intent:prepare_night");
        }
        if (companion.getHealth() <= companion.getMaxHealth() * 0.4F && RegistryLexicon.matchesDangerContext(text)) {
            return Optional.of("context:intent:combat_ready");
        }
        return Optional.empty();
    }

    private Optional<String> inferLocationTypeFromMemory(String text, CompanionEntity companion) {
        if (text == null || text.isBlank() || companion == null) {
            return Optional.empty();
        }
        if (resolveBuildingReference(text, companion).isPresent()) {
            return Optional.of("build");
        }
        if (resolveEntityLocation(text, companion).isPresent()) {
            return Optional.of("entity");
        }
        if (resolveRememberedReference(text, rememberedHomePosition(companion), rememberedTaskPosition(companion, "dig")) != null) {
            return Optional.of("memory");
        }
        return Optional.empty();
    }

    Optional<String> resolveAmbiguousVerb(String text, CompanionEntity companion) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        Optional<String> explicit = resolveVerbHint(text);
        if (explicit.isPresent()) {
            return explicit;
        }
        if (companion != null) {
            Optional<String> taskVerb = resolveTaskContext(text, companion)
                .map(intent -> switch (intent) {
                    case "context:intent:build_here" -> "build";
                    case "context:intent:gather_resources" -> "gather";
                    case "context:intent:combat_ready" -> "fight";
                    case "context:intent:trade" -> "trade";
                    case "context:intent:breed_animals" -> "breed";
                    default -> "explore";
                });
            if (taskVerb.isPresent()) {
                return taskVerb;
            }
        }
        return resolveLocationType(text).map(locationType -> switch (locationType) {
            case "mine" -> "mine";
            case "farm" -> "farm";
            case "village" -> "trade";
            case "portal" -> "explore";
            default -> "move";
        });
    }

    int resolveRequestedQuantity(String text, String itemId) {
        if (text == null || text.isBlank()) {
            return 1;
        }
        int stackSize = stackSizeFor(itemId);
        if (RegistryLexicon.matchesMaximumModifier(text)) {
            return stackSize;
        }
        int[] explicitRange = resolveQuantityRange(text);
        if (explicitRange[0] > 1 || explicitRange[1] > 1) {
            return explicitRange[1] == Integer.MAX_VALUE ? explicitRange[0] : explicitRange[1];
        }
        int approximate = approximateQuantity(text);
        if (approximate > 1) {
            return approximate;
        }
        return 1;
    }

    String buildFallbackPrompt(String text, CompanionEntity companion, Map<String, String> slots) {
        java.util.List<String> fragments = new java.util.ArrayList<>();
        fragments.add("version=" + PROMPT_TEMPLATE_VERSION);
        fragments.add("utterance=" + sanitizeContextValue(sanitizePromptInput(text)));
        fragments.add("history=" + sanitizeContextValue(sanitizePromptInput(String.join("|", recentDialogueHistory()))));
        if (companion != null) {
            fragments.add("task=" + sanitizeContextValue(companion.getTaskQueue().peek().map(CompanionTask::actionId).orElse("")));
            fragments.add("world_time=" + companion.getWorld().getTime());
            fragments.add("weather=" + (companion.getWorld().isThundering() ? "thunder" : companion.getWorld().isRaining() ? "rain" : "clear"));
            fragments.add("pos=" + companion.getBlockPos().getX() + "," + companion.getBlockPos().getY() + "," + companion.getBlockPos().getZ());
        }
        if (slots != null && !slots.isEmpty()) {
            fragments.add("slots=" + sanitizeContextValue(slots.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .reduce((left, right) -> left + "|" + right)
                .orElse("")));
        }
        String prompt = fragments.stream().filter(value -> value != null && !value.isBlank()).reduce((left, right) -> left + "; " + right).orElse("");
        return prompt.length() <= MAX_CONTEXT_TOKENS ? prompt : prompt.substring(0, MAX_CONTEXT_TOKENS);
    }

    private String mapVerbToContextIntent(String verbHint) {
        return switch (verbHint) {
            case "build" -> "context:intent:build_here";
            case "mine", "gather", "dig" -> "context:intent:gather_resources";
            case "fight", "attack", "defend" -> "context:intent:combat_ready";
            case "trade" -> "context:intent:trade";
            case "breed", "farm" -> "context:intent:breed_animals";
            case "explore", "move" -> "context:intent:explore";
            default -> "context:intent:explore";
        };
    }

    private String mapLocationTypeToIntent(String locationType) {
        return switch (locationType) {
            case "mine" -> "context:intent:gather_resources";
            case "house", "build", "village" -> "context:intent:build_here";
            case "portal" -> "context:intent:explore";
            case "farm" -> "context:intent:gather_food";
            default -> "context:intent:explore";
        };
    }

    private int stackSizeFor(String itemId) {
        String normalized = itemId == null ? "" : itemId.toLowerCase(Locale.ROOT);
        if (normalized.contains("ender_pearl") || normalized.contains("egg") || normalized.contains("snowball")) {
            return 16;
        }
        return STACK_SIZE;
    }

    private String sanitizeContextValue(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.replace(':', '_').replace('\n', ' ').trim();
    }

    public String sanitizePlayerInput(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String sanitized = text;
        if (CONTROL_CHAR_FILTER) {
            StringBuilder filtered = new StringBuilder();
            for (int index = 0; index < sanitized.length(); index++) {
                char character = sanitized.charAt(index);
                if (Character.isISOControl(character) && !Character.isWhitespace(character)) {
                    filtered.append(' ');
                    continue;
                }
                filtered.append(character);
            }
            sanitized = filtered.toString();
        }
        if (SANITIZE_ANGLE_BRACKETS) {
            sanitized = sanitized.replace('<', '(').replace('>', ')');
        }
        sanitized = sanitized.replaceAll("\\s+", " ").trim();
        if (sanitized.length() <= MAX_INPUT_LENGTH) {
            return sanitized;
        }
        return sanitized.substring(0, MAX_INPUT_LENGTH - TRUNCATION_INDICATOR.length()) + TRUNCATION_INDICATOR;
    }

    public boolean shouldBlockPromptInjection(String text) {
        String normalized = sanitizePlayerInput(text).toLowerCase(Locale.ROOT);
        return PROMPT_INJECTION_MARKERS.stream().limit(INJECTION_PATTERNS_COUNT).anyMatch(normalized::contains);
    }

    private String sanitizePromptInput(String text) {
        String sanitized = sanitizePlayerInput(text);
        for (String marker : PROMPT_INJECTION_MARKERS) {
            sanitized = sanitized.replaceAll("(?i)" + Pattern.quote(marker), " ");
        }
        return sanitized.replaceAll("\\s+", " ").trim();
    }

    private static void addUnique(List<BlockPos> positions, BlockPos pos) {
        if (pos == null) {
            return;
        }
        BlockPos immutable = pos.toImmutable();
        if (!positions.contains(immutable)) {
            positions.add(immutable);
        }
    }

    private static Direction cardinalDirectionFromYaw(float yawDegrees) {
        float normalized = (yawDegrees % 360.0F + 360.0F) % 360.0F;
        if (normalized >= 45.0F && normalized < 135.0F) {
            return Direction.WEST;
        }
        if (normalized >= 135.0F && normalized < 225.0F) {
            return Direction.NORTH;
        }
        if (normalized >= 225.0F && normalized < 315.0F) {
            return Direction.EAST;
        }
        return Direction.SOUTH;
    }

    private static Optional<BlockPos> extractPositionFromText(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        Matcher matcher = POSITION_PATTERN.matcher(text);
        if (!matcher.find()) {
            return Optional.empty();
        }
        return Optional.of(new BlockPos(
            Integer.parseInt(matcher.group(1)),
            Integer.parseInt(matcher.group(2)),
            Integer.parseInt(matcher.group(3))
        ));
    }

    private static final class SharedRecentState {
        private final Deque<BlockPos> recentPositions = new ArrayDeque<>();
        private final Map<String, BlockPos> recentPositionsByTag = new HashMap<>();
    }

    public enum Direction8 {
        NORTH(0, -1, Direction.NORTH),
        SOUTH(0, 1, Direction.SOUTH),
        EAST(1, 0, Direction.EAST),
        WEST(-1, 0, Direction.WEST),
        NORTHEAST(1, -1, Direction.NORTH),
        NORTHWEST(-1, -1, Direction.NORTH),
        SOUTHEAST(1, 1, Direction.SOUTH),
        SOUTHWEST(-1, 1, Direction.SOUTH);

        private final int offsetX;
        private final int offsetZ;
        private final Direction primaryDirection;

        Direction8(int offsetX, int offsetZ, Direction primaryDirection) {
            this.offsetX = offsetX;
            this.offsetZ = offsetZ;
            this.primaryDirection = primaryDirection;
        }

        public int offsetX() {
            return this.offsetX;
        }

        public int offsetZ() {
            return this.offsetZ;
        }

        public Direction primaryDirection() {
            return this.primaryDirection;
        }
    }

    public record ConditionalIntent(String condition, String onTrue, String onFalse) {}

    public record ResolvedContext(
        String cleanedText,
        List<String> commandSegments,
        Direction8 direction,
        int distance,
        BlockPos resolvedLocation,
        int minQuantity,
        int maxQuantity,
        long[] timeRange,
        dev.aicompanion.mod.task.TaskPriority priority,
        boolean negated,
        Boolean confirmation,
        int formalityLevel,
        String inferredContextIntent,
        Map<String, String> slots
    ) {}
}
