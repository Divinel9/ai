package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * 의도적 실수 시뮬레이션. AI가 가끔 실수해서 인간처럼 보이게.
 * 실수 후 같은 종류 실수 확률 감소 (학습).
 */
public final class MistakeSimulator {
    static final double MINE_MISTAKE_RATE = 0.02D;
    static final double BUILD_MISTAKE_RATE = 0.01D;
    static final String MISTAKE_STATUS = "mistake:oops";
    static final int MISTAKE_CORRECTION_DELAY = 20;
    static final double MISTAKE_LEARNING_FACTOR = 0.5D;
    static final double FATIGUE_MISTAKE_MULTIPLIER = 2.0D;
    static final double HIGH_CONFIDENCE_MISTAKE_REDUCTION = 0.7D;
    static final int DEEP_HESITATION_TICKS = 40;
    static final int DEEP_Y_THRESHOLD = 0;
    static final int NEW_MOB_HESITATION_TICKS = 30;
    static final double HESITATION_LOOK_MULTIPLIER = 3.0D;
    static final int HESITATION_EXPERIENCE_THRESHOLD = 5;
    static final int CONSECUTIVE_MISTAKE_SAD_THRESHOLD = 3;
    private static final double BASE_MISTAKE_CHANCE = 0.02;
    private static final double LEARNING_REDUCTION = 0.005;
    private static final int HESITATION_TICKS_MIN = 20;
    private static final int HESITATION_TICKS_MAX = 60;
    private static final int FIRST_ENCOUNTER_DELAY_MIN = 20;
    private static final int FIRST_ENCOUNTER_DELAY_MAX = 60;

    private final Random random;
    private final Map<String, Double> learnedMistakes = new HashMap<>();
    private int mistakeCount;
    private int successStreak;

    public MistakeSimulator() {
        this(new Random());
    }

    MistakeSimulator(Random random) {
        this.random = random;
    }

    public boolean shouldMakeMistake(double fatigueMultiplier) {
        double adjustedChance = Math.max(0.001,
            (BASE_MISTAKE_CHANCE - mistakeCount * LEARNING_REDUCTION) * fatigueMultiplier);
        return random.nextDouble() < adjustedChance;
    }

    public boolean shouldMineAdjacentBlock() {
        return this.random.nextDouble() < MINE_MISTAKE_RATE;
    }

    public boolean shouldMisplaceBlock() {
        return this.random.nextDouble() < BUILD_MISTAKE_RATE;
    }

    public void recordMistake() {
        this.mistakeCount++;
        this.successStreak = 0;
    }

    public void recordMistake(String type) {
        recordMistake();
        String key = type == null || type.isBlank() ? "unknown" : type.toLowerCase(Locale.ROOT);
        this.learnedMistakes.put(key, this.learnedMistakes.getOrDefault(key, 1.0D) * MISTAKE_LEARNING_FACTOR);
    }

    public void recordSuccess() {
        this.successStreak++;
    }

    public int hesitationTicks() {
        return HESITATION_TICKS_MIN + random.nextInt(HESITATION_TICKS_MAX - HESITATION_TICKS_MIN + 1);
    }

    public int firstEncounterDelay() {
        return FIRST_ENCOUNTER_DELAY_MIN + random.nextInt(FIRST_ENCOUNTER_DELAY_MAX - FIRST_ENCOUNTER_DELAY_MIN + 1);
    }

    public boolean isExperienced(int actionCount) {
        return actionCount >= 10;
    }

    public double confidenceFromStreak() {
        return Math.min(1.0, 0.5 + successStreak * 0.05);
    }

    public String statusCode() {
        return "mistake:total=" + mistakeCount + ":streak=" + successStreak
            + ":confidence=" + String.format(java.util.Locale.ROOT, "%.2f", confidenceFromStreak());
    }

    public String onMistake() {
        return MISTAKE_STATUS;
    }

    public int getCorrectionDelayTicks() {
        return MISTAKE_CORRECTION_DELAY;
    }

    public double getFatigueMultiplier(boolean isTired) {
        return isTired ? FATIGUE_MISTAKE_MULTIPLIER : 1.0D;
    }

    public double getConfidenceMultiplier(double confidence) {
        return confidence >= 0.9D ? HIGH_CONFIDENCE_MISTAKE_REDUCTION : 1.0D;
    }

    public int getHesitationTicks(int yLevel) {
        return yLevel < DEEP_Y_THRESHOLD ? DEEP_HESITATION_TICKS : 0;
    }

    public int getNewMobHesitationTicks(boolean isNewMob) {
        return isNewMob ? NEW_MOB_HESITATION_TICKS : 0;
    }

    public double getLookAroundFrequency(boolean isHesitating) {
        return isHesitating ? HESITATION_LOOK_MULTIPLIER : 1.0D;
    }

    public boolean shouldHesitate(String situationType, int experience) {
        return experience < HESITATION_EXPERIENCE_THRESHOLD;
    }

    public EmotionState checkConsecutiveMistakes(int count) {
        return count >= CONSECUTIVE_MISTAKE_SAD_THRESHOLD ? EmotionState.SAD : EmotionState.CALM;
    }

    public double getLearnedMistakeMultiplier(String type) {
        String key = type == null || type.isBlank() ? "unknown" : type.toLowerCase(Locale.ROOT);
        return this.learnedMistakes.getOrDefault(key, 1.0D);
    }

    public void reset() {
        this.mistakeCount = 0;
        this.successStreak = 0;
        this.learnedMistakes.clear();
    }
}
