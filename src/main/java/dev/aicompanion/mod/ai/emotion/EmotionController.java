package dev.aicompanion.mod.ai.emotion;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class EmotionController {
    static final int MAX_EMOTION_HISTORY = 10;
    static final int DEFAULT_PLAYER_ALERT_DURATION = 200;
    static final int DEFAULT_PLAYER_DEATH_SAD_DURATION = 1200;
    static final int DESENSITIZE_THRESHOLD = 5;
    static final int EMOTION_COOLDOWN_TICKS = 100;
    static final double DESENSITIZE_DELAY_MULTIPLIER = 1.2D;
    static final double INTENSITY_DECAY_PER_TICK = 0.001D;
    public static final double SOUND_FEAR_INTENSITY = 0.3D;
    public static final double BEST_FRIEND_EMOTION_MULT = 1.5D;
    public static final double STRANGER_EMOTION_MULT = 0.5D;
    static final int EMOTION_V2_TICK_INTERVAL = 5;
    static final int TRANSITION_LOOP_THRESHOLD = 20;
    static final long HEALTH_CHECK_INTERVAL_TICKS = 1200L;
    private static final int DEFAULT_FORCED_DURATION = -1;

    private final EmotionStatusEmitter emitter = new EmotionStatusEmitter();
    private final CompoundEmotionState compoundEmotionState = new CompoundEmotionState();
    private final EmotionContagionSystem contagionSystem = new EmotionContagionSystem();
    private final EmotionalMemory emotionalMemory = new EmotionalMemory();
    private final EmotionIdleBehaviorSelector idleBehaviorSelector = new EmotionIdleBehaviorSelector();
    private final MoodCycleSimulator moodCycleSimulator = new MoodCycleSimulator();
    private final StressAccumulator stressAccumulator = new StressAccumulator();
    private final EmotionalStabilityIndex emotionalStabilityIndex = new EmotionalStabilityIndex();
    private final EmotionTransitionSmoother transitionSmoother = new EmotionTransitionSmoother();
    private final EmotionPerformanceModifier performanceModifier = new EmotionPerformanceModifier();
    private final WellbeingScoreAggregator wellbeingScoreAggregator = new WellbeingScoreAggregator();
    private final WeatherEmotionTrigger weatherEmotionTrigger = new WeatherEmotionTrigger();
    private final EmotionImpactWeightCalculator impactWeightCalculator = new EmotionImpactWeightCalculator();
    private final EmotionHistoryBuffer historyBuffer = new EmotionHistoryBuffer();
    private final EmotionalResilienceTracker resilienceTracker = new EmotionalResilienceTracker();
    private final EmotionSensitivityConfig sensitivityConfig = new EmotionSensitivityConfig();
    private final EmotionDebugLogger debugLogger = new EmotionDebugLogger();
    private final Deque<String> recentEmotionChanges = new ArrayDeque<>();
    private final Map<EmotionState, Integer> transitionCounts = new EnumMap<>(EmotionState.class);
    private EmotionState currentEmotion = EmotionState.CALM;
    private long emotionStartTick;
    private long lastObservedTick;
    private long lastTransitionTick = -EMOTION_COOLDOWN_TICKS;
    private int activeDurationTicks = DEFAULT_FORCED_DURATION;
    private String lastTransitionCode = this.emitter.emitCurrent(EmotionState.CALM);
    private int consecutiveAlertTransitions;
    private double reactionDelayMultiplier = 1.0D;
    private float intensity = 1.0F;
    private CompoundEmotionState.CompoundEmotion currentCompoundEmotion = CompoundEmotionState.CompoundEmotion.PEACEFUL;
    private long lastHealthCheckTick;
    private String lastHealthStatus = "emotion.health.ok";

    public void tick(long currentTick) {
        long resolvedTick = Math.max(0L, currentTick);
        decayIntensity(Math.max(0L, resolvedTick - this.lastObservedTick));
        this.lastObservedTick = resolvedTick;
        handleExpiry(currentTick);
    }

    public boolean requestTransition(EmotionState target, String trigger) {
        return requestTransition(target, trigger, this.lastObservedTick);
    }

    public boolean requestTransition(EmotionState target, String trigger, long currentTick) {
        EmotionState requested = target == null ? EmotionState.CALM : target;
        long resolvedTick = Math.max(0L, currentTick);
        this.lastObservedTick = resolvedTick;
        if (requested == this.currentEmotion) {
            this.lastTransitionCode = this.emitter.emitCurrent(this.currentEmotion) + ":trigger=" + sanitize(trigger);
            return false;
        }
        if (isOnCooldown(requested, resolvedTick)) {
            return false;
        }
        if (requested != EmotionState.CALM && requested.getPriority() < this.currentEmotion.getPriority()) {
            return false;
        }
        EmotionState previous = this.currentEmotion;
        this.currentEmotion = requested;
        this.emotionStartTick = resolvedTick;
        this.lastTransitionTick = this.emotionStartTick;
        this.activeDurationTicks = requested.getDurationTicks();
        this.intensity = 1.0F;
        this.lastTransitionCode = this.emitter.emitTransition(previous, requested) + ":trigger=" + sanitize(trigger);
        recordHistory(this.lastTransitionCode);
        recordTransitionStats(requested);
        updateDesensitizationCounters(requested);
        this.historyBuffer.record(requested, resolvedTick);
        this.currentCompoundEmotion = this.compoundEmotionState.resolve(previous, requested);
        this.debugLogger.logTransition(previous, requested, trigger, this.impactWeightCalculator.calculateImpact(trigger, this.stressAccumulator.getStress(), getStabilityIndex()));
        return true;
    }

    public void forceEmotion(EmotionState state, int durationTicks) {
        forceEmotion(state, durationTicks, this.lastObservedTick);
    }

    public void forceEmotion(EmotionState state, int durationTicks, long currentTick) {
        EmotionState forced = state == null ? EmotionState.CALM : state;
        long resolvedTick = Math.max(0L, currentTick);
        EmotionState previous = this.currentEmotion;
        this.currentEmotion = forced;
        this.emotionStartTick = resolvedTick;
        this.lastObservedTick = resolvedTick;
        this.lastTransitionTick = resolvedTick;
        this.activeDurationTicks = Math.max(0, durationTicks);
        this.intensity = 1.0F;
        this.lastTransitionCode = this.emitter.emitTransition(previous, forced) + ":trigger=force";
        recordHistory(this.lastTransitionCode + ":duration=" + Math.max(0, durationTicks));
        recordTransitionStats(forced);
        updateDesensitizationCounters(forced);
        this.historyBuffer.record(forced, resolvedTick);
    }

    public EmotionState getCurrent() {
        return this.currentEmotion;
    }

    public String getLastTransitionCode() {
        return this.lastTransitionCode;
    }

    public long getEmotionStartTick() {
        return this.emotionStartTick;
    }

    public void restore(EmotionState state, long startTick) {
        this.currentEmotion = state == null ? EmotionState.CALM : state;
        this.emotionStartTick = Math.max(0L, startTick);
        this.lastTransitionTick = this.emotionStartTick;
        this.lastObservedTick = this.emotionStartTick;
        this.activeDurationTicks = this.currentEmotion.getDurationTicks();
        this.lastTransitionCode = this.emitter.emitCurrent(this.currentEmotion);
    }

    public boolean isExpired(long currentTick) {
        int duration = getActiveDurationTicks();
        if (duration <= 0) {
            return false;
        }
        return currentTick - this.emotionStartTick >= duration;
    }

    public void handleExpiry(long currentTick) {
        if (!isExpired(currentTick)) {
            return;
        }
        EmotionState expired = this.currentEmotion;
        this.currentEmotion = EmotionState.CALM;
        this.emotionStartTick = currentTick;
        this.lastTransitionTick = currentTick;
        this.lastObservedTick = currentTick;
        this.activeDurationTicks = EmotionState.CALM.getDurationTicks();
        this.lastTransitionCode = this.emitter.emitExpired(expired);
        recordHistory(this.lastTransitionCode);
        recordTransitionStats(this.currentEmotion);
        updateDesensitizationCounters(this.currentEmotion);
        this.historyBuffer.record(this.currentEmotion, currentTick);
    }

    public void tickExpiry(long currentTick) {
        handleExpiry(currentTick);
    }

    public void onPlayerDamaged() {
        forceEmotion(EmotionState.ALERT, DEFAULT_PLAYER_ALERT_DURATION);
    }

    public void onPlayerDeath() {
        forceEmotion(EmotionState.SAD, DEFAULT_PLAYER_DEATH_SAD_DURATION);
    }

    public void onPlayerCommand(long currentTick) {
        long resolvedTick = Math.max(0L, currentTick);
        this.lastObservedTick = resolvedTick;
        if (this.currentEmotion == EmotionState.AFRAID || this.currentEmotion == EmotionState.SAD || this.currentEmotion == EmotionState.ALERT) {
            forceEmotion(EmotionState.CALM, 0, resolvedTick);
            return;
        }
        if (this.currentEmotion == EmotionState.BORED || this.currentEmotion == EmotionState.TIRED) {
            this.currentEmotion = EmotionState.CALM;
            this.emotionStartTick = resolvedTick;
            this.lastTransitionTick = resolvedTick;
            this.activeDurationTicks = EmotionState.CALM.getDurationTicks();
            this.intensity = 0.6F;
            this.lastTransitionCode = this.emitter.emitCurrent(EmotionState.CALM) + ":trigger=player_command";
            recordHistory(this.lastTransitionCode);
            this.historyBuffer.record(this.currentEmotion, resolvedTick);
        }
    }

    public void onDangerSound(String soundStatus, long currentTick) {
        String normalized = soundStatus == null ? "" : soundStatus.trim().toLowerCase(java.util.Locale.ROOT);
        long resolvedTick = Math.max(0L, currentTick);
        this.lastObservedTick = resolvedTick;
        if (normalized.isBlank()) {
            return;
        }
        if (normalized.contains("danger") || normalized.contains("explosion") || normalized.contains("creeper")) {
            requestTransition(EmotionState.AFRAID, "sound_alert_danger", resolvedTick);
            this.intensity = Math.max(this.intensity, (float) Math.min(1.0D, SOUND_FEAR_INTENSITY + 0.35D));
            return;
        }
        requestTransition(EmotionState.ALERT, "sound_alert_generic", resolvedTick);
        this.intensity = Math.max(this.intensity, (float) SOUND_FEAR_INTENSITY);
    }

    public double getEmotionIntensityMultiplier(String relationshipLevel) {
        String normalized = relationshipLevel == null ? "" : relationshipLevel.trim().toLowerCase(java.util.Locale.ROOT);
        return switch (normalized) {
            case "best_friend" -> BEST_FRIEND_EMOTION_MULT;
            case "stranger" -> STRANGER_EMOTION_MULT;
            default -> 1.0D;
        };
    }

    public double checkDesensitization(EmotionState state) {
        if (state == EmotionState.ALERT && this.consecutiveAlertTransitions >= DESENSITIZE_THRESHOLD) {
            this.reactionDelayMultiplier = DESENSITIZE_DELAY_MULTIPLIER;
        } else if (state != EmotionState.ALERT) {
            this.reactionDelayMultiplier = 1.0D;
        }
        return this.reactionDelayMultiplier;
    }

    public List<String> getRecentEmotionChanges(int limit) {
        if (limit <= 0 || this.recentEmotionChanges.isEmpty()) {
            return List.of();
        }
        List<String> entries = new ArrayList<>(this.recentEmotionChanges);
        int fromIndex = Math.max(0, entries.size() - limit);
        return List.copyOf(entries.subList(fromIndex, entries.size()));
    }

    public double getReactionDelayMultiplier() {
        return this.reactionDelayMultiplier;
    }

    public boolean isOnCooldown(EmotionState state) {
        return isOnCooldown(state, this.lastTransitionTick + EMOTION_COOLDOWN_TICKS - 1);
    }

    public boolean isOnCooldown(EmotionState state, long currentTick) {
        EmotionState requested = state == null ? EmotionState.CALM : state;
        return requested == this.currentEmotion && currentTick - this.lastTransitionTick < EMOTION_COOLDOWN_TICKS;
    }

    public float getIntensity() {
        return this.intensity;
    }

    public void setIntensity(float value) {
        this.intensity = Math.max(0.0F, Math.min(1.0F, value));
    }

    public EmotionState resolveConflict(EmotionState a, EmotionState b) {
        EmotionState left = a == null ? EmotionState.CALM : a;
        EmotionState right = b == null ? EmotionState.CALM : b;
        return left.priority() >= right.priority() ? left : right;
    }

    public Map<EmotionState, Float> getEmotionStats() {
        int total = this.transitionCounts.values().stream().mapToInt(Integer::intValue).sum();
        if (total <= 0) {
            return Map.of(EmotionState.CALM, 1.0F);
        }
        Map<EmotionState, Float> stats = new EnumMap<>(EmotionState.class);
        this.transitionCounts.forEach((state, count) -> stats.put(state, count / (float) total));
        return Map.copyOf(stats);
    }

    public String tickEmotionEngineV2(CompanionEntity companion, long gameTick) {
        if (gameTick % EMOTION_V2_TICK_INTERVAL != 0L) {
            return this.lastTransitionCode;
        }
        EmotionState baseline = this.moodCycleSimulator.getBaselineMood(gameTick);
        EmotionState smoothed = this.transitionSmoother.smoothTransition(this.currentEmotion, baseline, Math.max(0L, gameTick - this.lastTransitionTick));
        if (smoothed != this.currentEmotion) {
            requestTransition(smoothed, "emotion.v2.baseline", gameTick);
        }
        this.currentCompoundEmotion = this.compoundEmotionState.resolve(this.currentEmotion, baseline);
        this.stressAccumulator.decayStress(EMOTION_V2_TICK_INTERVAL);
        this.lastHealthCheckTick = gameTick;
        this.lastHealthStatus = checkEmotionSystemHealth();
        return this.emitter.emitEmotionStatusCode(this.currentEmotion, this.currentCompoundEmotion);
    }

    public String checkEmotionSystemHealth() {
        if (this.recentEmotionChanges.size() >= TRANSITION_LOOP_THRESHOLD) {
            return "emotion.health.loop";
        }
        if (this.stressAccumulator.getStress() >= StressAccumulator.MAX_STRESS) {
            return "emotion.health.stressed";
        }
        return "emotion.health.ok";
    }

    public StressAccumulator getStressAccumulator() {
        return this.stressAccumulator;
    }

    public EmotionalResilienceTracker getResilienceTracker() {
        return this.resilienceTracker;
    }

    public EmotionHistoryBuffer getHistoryBuffer() {
        return this.historyBuffer;
    }

    public double getStabilityIndex() {
        return this.emotionalStabilityIndex.calculateStability(this.historyBuffer.getHistory(EmotionHistoryBuffer.MAX_HISTORY_SIZE).stream().map(EmotionHistoryBuffer.EmotionRecord::state).toList());
    }

    public CompoundEmotionState.CompoundEmotion getCurrentCompoundEmotion() {
        return this.currentCompoundEmotion;
    }

    public EmotionSensitivityConfig getSensitivityConfig() {
        return this.sensitivityConfig;
    }

    public EmotionDebugLogger getDebugLogger() {
        return this.debugLogger;
    }

    public WellbeingScoreAggregator getWellbeingScoreAggregator() {
        return this.wellbeingScoreAggregator;
    }

    public EmotionIdleBehaviorSelector getIdleBehaviorSelector() {
        return this.idleBehaviorSelector;
    }

    public EmotionContagionSystem getContagionSystem() {
        return this.contagionSystem;
    }

    public EmotionalMemory getEmotionalMemory() {
        return this.emotionalMemory;
    }

    public MoodCycleSimulator getMoodCycleSimulator() {
        return this.moodCycleSimulator;
    }

    public EmotionPerformanceModifier getPerformanceModifier() {
        return this.performanceModifier;
    }

    public WeatherEmotionTrigger getWeatherEmotionTrigger() {
        return this.weatherEmotionTrigger;
    }

    public long getLastHealthCheckTick() {
        return this.lastHealthCheckTick;
    }

    public String getLastHealthStatus() {
        return this.lastHealthStatus;
    }

    private String sanitize(String trigger) {
        return trigger == null || trigger.isBlank() ? "none" : trigger;
    }

    private void recordHistory(String transitionCode) {
        if (transitionCode == null || transitionCode.isBlank()) {
            return;
        }
        if (this.recentEmotionChanges.size() >= MAX_EMOTION_HISTORY) {
            this.recentEmotionChanges.removeFirst();
        }
        this.recentEmotionChanges.addLast(transitionCode);
    }

    private void updateDesensitizationCounters(EmotionState state) {
        if (state == EmotionState.ALERT) {
            this.consecutiveAlertTransitions++;
        }
        checkDesensitization(state);
    }

    private void decayIntensity(long elapsedTicks) {
        if (elapsedTicks <= 0L) {
            return;
        }
        this.intensity = (float) Math.max(0.0D, this.intensity - (elapsedTicks * INTENSITY_DECAY_PER_TICK));
    }

    private void recordTransitionStats(EmotionState state) {
        EmotionState resolved = state == null ? EmotionState.CALM : state;
        this.transitionCounts.put(resolved, this.transitionCounts.getOrDefault(resolved, 0) + 1);
    }

    private int getActiveDurationTicks() {
        return this.activeDurationTicks >= 0 ? this.activeDurationTicks : this.currentEmotion.getDurationTicks();
    }
}
