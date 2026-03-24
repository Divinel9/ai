package dev.aicompanion.mod.dialogue.curriculum;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.dialogue.RegistryLexicon;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import dev.aicompanion.mod.dialogue.skill.SkillLibrary;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.PriorityQueue;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;

public final class AutoCurriculum {
    public static final long CURRICULUM_CHECK_INTERVAL_TICKS = 12000L;
    public static final double PRAISE_XP_MULTIPLIER = 1.5D;
    public static final int COMPLAINT_RELEARN_THRESHOLD = 3;
    public static final int SPEED_UP_STREAK = 3;
    public static final int SLOW_DOWN_STREAK = 3;
    public static final long SESSION_TIMEOUT_TICKS = 24000L;
    public static final int MAX_HISTORY = 50;
    public static final int SKIP_CONSECUTIVE_SUCCESS = 3;
    private static final int COMBAT_OBJECTIVE_TOTAL = 12;
    private static final int DIALOGUE_OBJECTIVE_TOTAL = 7;
    private static final String CONVERSATION_STAT_KEY = "stat.conversations";

    private final WorldStateAnalyzer worldStateAnalyzer = new WorldStateAnalyzer();
    private final CombatCurriculum combatCurriculum = new CombatCurriculum();
    private final DialogueCurriculum dialogueCurriculum = new DialogueCurriculum();
    private CurriculumProgress progress = new CurriculumProgress();
    private final PriorityQueue<RankedObjective> objectiveQueue = new PriorityQueue<>(Comparator.comparingDouble(RankedObjective::score).reversed());
    private final Deque<LearningRecord> history = new ArrayDeque<>();
    private LearningObjective currentObjective;
    private long sessionStartTick = -1L;
    private int sessionAttemptCount;
    private long lastCheckTick = Long.MIN_VALUE;
    private int praiseBoostStreak;
    private int complaintStreak;
    private int consecutiveSuccesses;
    private int consecutiveFailures;
    private String lastReportCode = "";
    private double dialogueFrequencyMultiplier = 1.0D;

    public AutoCurriculum() {
        this.progress.setTotals(SkillCategory.COMBAT, COMBAT_OBJECTIVE_TOTAL);
        this.progress.setTotals(SkillCategory.DIALOGUE, DIALOGUE_OBJECTIVE_TOTAL);
    }

    public LearningObjective nextObjective(CompanionEntity companion, SkillLibrary library) {
        WorldState state = this.worldStateAnalyzer.analyze(companion);
        LearningObjective preferred = selectCurriculum(companion, library, state);
        repopulatePriorityQueue(companion, library, state, preferred);
        RankedObjective ranked = this.objectiveQueue.peek();
        return ranked == null ? null : ranked.objective();
    }

    public void onPlayerFeedback(CompanionEntity companion, String text) {
        if (RegistryLexicon.matchesPraiseKeyword(text)) {
            this.praiseBoostStreak++;
            this.complaintStreak = 0;
            this.consecutiveSuccesses++;
            this.consecutiveFailures = 0;
            if (this.currentObjective != null) {
                this.progress.markCompleted(new LearningObjective(
                    this.currentObjective.name(),
                    this.currentObjective.category(),
                    this.currentObjective.requiredLevel(),
                    this.currentObjective.prerequisites(),
                    Math.max(1, (int) Math.round(this.currentObjective.estimatedAttempts() / PRAISE_XP_MULTIPLIER))
                ));
            }
            if (companion != null) {
                companion.getEmotionController().requestTransition(EmotionState.HAPPY, "curriculum.praise", companion.getWorld().getTime());
            }
        } else if (RegistryLexicon.matchesCriticismKeyword(text)) {
            this.complaintStreak++;
            this.praiseBoostStreak = 0;
            this.consecutiveFailures++;
            this.consecutiveSuccesses = 0;
            if (companion != null) {
                companion.getEmotionController().requestTransition(EmotionState.SAD, "curriculum.complaint", companion.getWorld().getTime());
            }
            if (this.complaintStreak >= COMPLAINT_RELEARN_THRESHOLD && this.currentObjective != null) {
                this.progress.recordFailure(this.currentObjective.name());
            }
        }
    }

    public void startSession(LearningObjective objective, long currentTick) {
        this.currentObjective = objective;
        this.sessionStartTick = Math.max(0L, currentTick);
        this.sessionAttemptCount = Math.max(1, this.sessionAttemptCount + 1);
    }

    public void finishSession(boolean success, String failureReason, long currentTick) {
        if (this.currentObjective == null) {
            return;
        }
        if (success) {
            this.progress.markCompleted(this.currentObjective);
            this.consecutiveSuccesses++;
            this.consecutiveFailures = 0;
        } else {
            this.progress.recordFailure(this.currentObjective.name());
            this.consecutiveFailures++;
            this.consecutiveSuccesses = 0;
        }
        this.history.addFirst(new LearningRecord(
            this.currentObjective.name(),
            this.currentObjective.category(),
            success,
            Math.max(1, this.sessionAttemptCount),
            Math.max(0L, currentTick - this.sessionStartTick),
            failureReason == null || failureReason.isBlank() ? List.of() : List.of(failureReason),
            currentTick
        ));
        while (this.history.size() > MAX_HISTORY) {
            this.history.removeLast();
        }
        this.currentObjective = null;
        this.sessionStartTick = -1L;
        this.sessionAttemptCount = 0;
    }

    public void tick(CompanionEntity companion, SkillLibrary library) {
        if (companion == null || library == null || companion.getWorld() == null) {
            return;
        }
        long now = companion.getWorld().getTime();
        if (isTimedOut(now)) {
            finishSession(false, "session_timeout", now);
        }
        if (now - this.lastCheckTick < CURRICULUM_CHECK_INTERVAL_TICKS) {
            return;
        }
        this.lastCheckTick = now;
        this.dialogueFrequencyMultiplier = this.dialogueCurriculum.preferredDialogueFrequency(
            (int) Math.round(companion.getRelationshipStatsTracker().getStat(CONVERSATION_STAT_KEY))
        );
        if (companion.getTarget() != null || companion.getEmotionController().getCurrent() == EmotionState.ALERT) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("curriculum:paused:combat");
            return;
        }
        LearningObjective objective = nextObjective(companion, library);
        if (objective != null) {
            startSession(objective, now);
            companion.getBehaviorSettings().setLastWorkCycleSummary("curriculum:objective:" + objective.name());
            companion.getBehaviorSettings().setLastDialogueContextSummary(report(companion, library));
        }
    }

    public String report(CompanionEntity companion, SkillLibrary library) {
        LearningObjective next = nextObjective(companion, library);
        String fallback = "dialogue:curriculum:current=" + (this.currentObjective == null ? "none" : this.currentObjective.name())
            + ":next=" + (next == null ? "none" : next.name())
            + ":combat=" + String.format(Locale.ROOT, "%.2f", this.progress.percent(SkillCategory.COMBAT))
            + ":dialogue=" + String.format(Locale.ROOT, "%.2f", this.progress.percent(SkillCategory.DIALOGUE))
            + ":freq=" + String.format(Locale.ROOT, "%.2f", this.dialogueFrequencyMultiplier);
        this.lastReportCode = ResponseTemplateLoader.get("curriculum_report", fallback);
        return this.lastReportCode;
    }

    public void resetCurriculum() {
        this.objectiveQueue.clear();
        this.lastCheckTick = Long.MIN_VALUE;
    }

    public NbtCompound writeNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.put("Progress", this.progress.toNbt());
        nbt.putString("CurrentObjective", this.currentObjective == null ? "" : this.currentObjective.name());
        nbt.putString("CurrentObjectiveCategory", this.currentObjective == null ? "" : this.currentObjective.category().name());
        nbt.putString("CurrentObjectiveLevel", this.currentObjective == null ? "" : this.currentObjective.requiredLevel().name());
        nbt.putInt("CurrentObjectiveAttempts", this.currentObjective == null ? 0 : this.currentObjective.estimatedAttempts());
        nbt.putLong("SessionStartTick", this.sessionStartTick);
        nbt.putInt("SessionAttempts", this.sessionAttemptCount);
        nbt.putLong("LastCheckTick", this.lastCheckTick);
        nbt.putInt("PraiseBoostStreak", this.praiseBoostStreak);
        nbt.putInt("ComplaintStreak", this.complaintStreak);
        nbt.putInt("ConsecutiveSuccesses", this.consecutiveSuccesses);
        nbt.putInt("ConsecutiveFailures", this.consecutiveFailures);
        nbt.putDouble("DialogueFrequencyMultiplier", this.dialogueFrequencyMultiplier);
        nbt.putString("LastReportCode", this.lastReportCode);
        NbtList historyNbt = new NbtList();
        for (LearningRecord record : this.history) {
            NbtCompound recordNbt = new NbtCompound();
            recordNbt.putString("Objective", record.objectiveName());
            recordNbt.putString("Category", record.category().name());
            recordNbt.putBoolean("Success", record.success());
            recordNbt.putInt("AttemptCount", record.attemptCount());
            recordNbt.putLong("Duration", record.durationTicks());
            recordNbt.putLong("Timestamp", record.timestamp());
            NbtList reasons = new NbtList();
            record.failureReasons().forEach(reason -> reasons.add(NbtString.of(reason)));
            recordNbt.put("FailureReasons", reasons);
            historyNbt.add(recordNbt);
        }
        nbt.put("History", historyNbt);
        NbtList queueNbt = new NbtList();
        List<RankedObjective> queued = new ArrayList<>(this.objectiveQueue);
        queued.sort(Comparator.comparingDouble(RankedObjective::score).reversed());
        for (RankedObjective ranked : queued) {
            NbtCompound objectiveNbt = new NbtCompound();
            writeObjective(objectiveNbt, ranked.objective());
            objectiveNbt.putDouble("Score", ranked.score());
            queueNbt.add(objectiveNbt);
        }
        nbt.put("Queue", queueNbt);
        return nbt;
    }

    public void readNbt(NbtCompound nbt) {
        this.progress = new CurriculumProgress();
        this.progress.setTotals(SkillCategory.COMBAT, COMBAT_OBJECTIVE_TOTAL);
        this.progress.setTotals(SkillCategory.DIALOGUE, DIALOGUE_OBJECTIVE_TOTAL);
        this.objectiveQueue.clear();
        this.history.clear();
        this.currentObjective = null;
        if (nbt == null) {
            return;
        }
        if (nbt.contains("Progress")) {
            this.progress = CurriculumProgress.fromNbt(nbt.getCompound("Progress"));
            this.progress.setTotals(SkillCategory.COMBAT, COMBAT_OBJECTIVE_TOTAL);
            this.progress.setTotals(SkillCategory.DIALOGUE, DIALOGUE_OBJECTIVE_TOTAL);
        }
        this.sessionStartTick = nbt.getLong("SessionStartTick");
        this.sessionAttemptCount = nbt.getInt("SessionAttempts");
        this.lastCheckTick = nbt.getLong("LastCheckTick");
        this.praiseBoostStreak = nbt.getInt("PraiseBoostStreak");
        this.complaintStreak = nbt.getInt("ComplaintStreak");
        this.consecutiveSuccesses = nbt.getInt("ConsecutiveSuccesses");
        this.consecutiveFailures = nbt.getInt("ConsecutiveFailures");
        this.dialogueFrequencyMultiplier = nbt.contains("DialogueFrequencyMultiplier") ? nbt.getDouble("DialogueFrequencyMultiplier") : 1.0D;
        this.lastReportCode = nbt.getString("LastReportCode");
        String currentName = nbt.getString("CurrentObjective");
        if (!currentName.isBlank()) {
            this.currentObjective = new LearningObjective(
                currentName,
                safeCategory(nbt.getString("CurrentObjectiveCategory")),
                safeLevel(nbt.getString("CurrentObjectiveLevel")),
                List.of(),
                Math.max(1, nbt.getInt("CurrentObjectiveAttempts"))
            );
        }
        NbtList historyNbt = nbt.getList("History", NbtElement.COMPOUND_TYPE);
        for (NbtElement element : historyNbt) {
            if (!(element instanceof NbtCompound recordNbt)) {
                continue;
            }
            List<String> reasons = new ArrayList<>();
            NbtList reasonsNbt = recordNbt.getList("FailureReasons", NbtElement.STRING_TYPE);
            for (int i = 0; i < reasonsNbt.size(); i++) {
                reasons.add(reasonsNbt.getString(i));
            }
            this.history.addLast(new LearningRecord(
                recordNbt.getString("Objective"),
                safeCategory(recordNbt.getString("Category")),
                recordNbt.getBoolean("Success"),
                Math.max(1, recordNbt.getInt("AttemptCount")),
                recordNbt.getLong("Duration"),
                reasons,
                recordNbt.getLong("Timestamp")
            ));
        }
        if (nbt.contains("Queue", NbtElement.LIST_TYPE)) {
            NbtList queueNbt = nbt.getList("Queue", NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < queueNbt.size(); i++) {
                NbtCompound objectiveNbt = queueNbt.getCompound(i);
                LearningObjective objective = readObjective(objectiveNbt);
                if (objective != null) {
                    this.objectiveQueue.add(new RankedObjective(objective, objectiveNbt.getDouble("Score")));
                }
            }
        }
    }

    public List<String> recentContextCodes(int limit) {
        int max = Math.max(1, limit);
        List<String> codes = new ArrayList<>();
        if (this.currentObjective != null) {
            codes.add("curriculum:current:" + this.currentObjective.name());
        }
        codes.add("curriculum:report:" + this.lastReportCode);
        for (LearningRecord record : this.history) {
            if (codes.size() >= max) {
                break;
            }
            codes.add("curriculum:history:" + record.objectiveName() + ":" + (record.success() ? "success" : "failure"));
        }
        return codes.stream().filter(c -> c != null && !c.isBlank()).limit(max).toList();
    }

    public CurriculumProgress progress() {
        return this.progress;
    }

    public List<LearningRecord> history() {
        return List.copyOf(this.history);
    }

    public LearningObjective currentObjective() {
        return this.currentObjective;
    }

    private LearningObjective selectCurriculum(CompanionEntity companion, SkillLibrary library, WorldState state) {
        LearningObjective combatObjective = this.combatCurriculum.nextObjective(library, state);
        LearningObjective dialogueObjective = this.dialogueCurriculum.nextObjective(library, companion == null ? "" : companion.getRelationshipState().relationshipLevel());
        LearningObjective longTermObjective = longTermObjective(companion, state);
        LearningObjective gapObjective = gapObjective(companion, library, state);
        if (state != null && (state.isDangerous() || state.timeOfDay() >= 13000L)) {
            return firstNonNull(adjustForBiomeAndEquipment(state, combatObjective), longTermObjective, gapObjective, dialogueObjective);
        }
        if (this.progress.percent(SkillCategory.DIALOGUE) < this.progress.percent(SkillCategory.COMBAT)) {
            return firstNonNull(dialogueObjective, gapObjective, combatObjective);
        }
        return firstNonNull(longTermObjective, gapObjective, adjustForBiomeAndEquipment(state, combatObjective), dialogueObjective);
    }

    private void repopulatePriorityQueue(CompanionEntity companion, SkillLibrary library, WorldState state, LearningObjective preferred) {
        this.objectiveQueue.clear();
        queueObjective(preferred, priorityScore(companion, library, state, preferred, true));
        LearningObjective dialogueObjective = this.dialogueCurriculum.nextObjective(library, companion == null ? "" : companion.getRelationshipState().relationshipLevel());
        queueObjective(dialogueObjective, priorityScore(companion, library, state, dialogueObjective, false));
        LearningObjective weaponObjective = this.combatCurriculum.weaponObjective(state);
        queueObjective(weaponObjective, priorityScore(companion, library, state, weaponObjective, false));
        LearningObjective teamCombat = this.combatCurriculum.teamCombatObjective();
        queueObjective(teamCombat, priorityScore(companion, library, state, teamCombat, false));
        LearningObjective environmentObjective = this.combatCurriculum.environmentObjective(state);
        queueObjective(environmentObjective, priorityScore(companion, library, state, environmentObjective, false));
        LearningObjective longTermObjective = longTermObjective(companion, state);
        queueObjective(longTermObjective, priorityScore(companion, library, state, longTermObjective, false));
        LearningObjective gapObjective = gapObjective(companion, library, state);
        queueObjective(gapObjective, priorityScore(companion, library, state, gapObjective, false));
    }

    private double priorityScore(CompanionEntity companion, SkillLibrary library, WorldState state, LearningObjective objective, boolean preferred) {
        if (objective == null) {
            return Double.NEGATIVE_INFINITY;
        }
        double score = preferred ? 5.0D : 0.0D;
        score += 2.0D - Math.min(2.0D, objective.estimatedAttempts() * 0.25D);
        score += (1.0D - this.progress.percent(objective.category())) * 2.0D;
        score += Math.max(0.0D, 0.5D - library.getSuccessRate(objective.name())) * 4.0D;
        if (state != null && state.isDangerous() && objective.category() == SkillCategory.COMBAT) {
            score += 3.0D;
        }
        if (state != null && state.timeOfDay() >= 13000L && objective.name().contains("night")) {
            score += 2.0D;
        }
        if (this.praiseBoostStreak > 0 && this.currentObjective != null && this.currentObjective.category() == objective.category()) {
            score += this.praiseBoostStreak;
        }
        if (this.complaintStreak > 0 && this.currentObjective != null && this.currentObjective.name().equals(objective.name())) {
            score += this.complaintStreak * 0.5D;
        }
        if (recentSuccessCount(objective.name()) >= SKIP_CONSECUTIVE_SUCCESS) {
            score -= 10.0D;
        }
        if (companion != null && objective.category() == SkillCategory.DIALOGUE) {
            score *= this.dialogueFrequencyMultiplier;
        }
        return score;
    }

    private void queueObjective(LearningObjective objective, double score) {
        if (objective == null || !shouldQueue(objective) || score == Double.NEGATIVE_INFINITY) {
            return;
        }
        this.objectiveQueue.add(new RankedObjective(applyAdaptiveDifficulty(objective), score));
    }

    private LearningObjective applyAdaptiveDifficulty(LearningObjective objective) {
        int adjustedAttempts = objective.estimatedAttempts();
        if (this.consecutiveSuccesses >= SPEED_UP_STREAK) {
            adjustedAttempts = Math.max(1, adjustedAttempts - 1);
        }
        if (this.consecutiveFailures >= SLOW_DOWN_STREAK) {
            adjustedAttempts += 2;
        }
        if (this.complaintStreak >= COMPLAINT_RELEARN_THRESHOLD) {
            adjustedAttempts += 1;
        }
        return new LearningObjective(objective.name(), objective.category(), objective.requiredLevel(), objective.prerequisites(), adjustedAttempts);
    }

    private LearningObjective adjustForBiomeAndEquipment(WorldState state, LearningObjective base) {
        if (state == null || base == null) {
            return base;
        }
        String biome = state.biome();
        if (biome.contains("desert")) {
            return new LearningObjective("zombie_combat", SkillCategory.COMBAT, SkillLevel.Level.BEGINNER, List.of(), base.estimatedAttempts());
        }
        if (biome.contains("forest")) {
            return new LearningObjective("creeper_combat", SkillCategory.COMBAT, SkillLevel.Level.BEGINNER, List.of("zombie_combat"), base.estimatedAttempts());
        }
        if (biome.contains("nether")) {
            return new LearningObjective("wither_boss", SkillCategory.COMBAT, SkillLevel.Level.ADVANCED, List.of("creeper_combat"), base.estimatedAttempts() + 1);
        }
        if (state.equipmentTier().contains("bow") || state.equipmentTier().contains("crossbow")) {
            return new LearningObjective("skeleton_combat", SkillCategory.COMBAT, SkillLevel.Level.BEGINNER, List.of("zombie_combat"), base.estimatedAttempts());
        }
        if (state.availableResources().containsKey("shield")) {
            return new LearningObjective("creeper_combat", SkillCategory.COMBAT, SkillLevel.Level.INTERMEDIATE, List.of("skeleton_combat"), base.estimatedAttempts());
        }
        return base;
    }

    private boolean shouldQueue(LearningObjective objective) {
        if (objective == null || objective.name().isBlank()) {
            return false;
        }
        if (this.currentObjective != null && this.currentObjective.name().equals(objective.name())) {
            return false;
        }
        if (recentSuccessCount(objective.name()) >= SKIP_CONSECUTIVE_SUCCESS) {
            return false;
        }
        if (objective.category() == SkillCategory.COMBAT && objective.requiredLevel() == SkillLevel.Level.EXPERT) {
            return false;
        }
        return true;
    }

    private int recentSuccessCount(String objectiveName) {
        int count = 0;
        for (LearningRecord record : this.history) {
            if (!record.objectiveName().equals(objectiveName)) {
                continue;
            }
            if (!record.success()) {
                break;
            }
            count++;
            if (count >= SKIP_CONSECUTIVE_SUCCESS) {
                return count;
            }
        }
        return count;
    }

    private boolean isTimedOut(long currentTick) {
        return this.currentObjective != null && this.sessionStartTick >= 0L && currentTick - this.sessionStartTick >= SESSION_TIMEOUT_TICKS;
    }

    private LearningObjective longTermObjective(CompanionEntity companion, WorldState state) {
        if (companion == null) {
            return null;
        }
        String goalContext = companion.getLongTermGoalManager().goalDialogueContextCode().toLowerCase(Locale.ROOT);
        if (goalContext.contains("nether")) {
            return new LearningObjective("wither_boss", SkillCategory.COMBAT, SkillLevel.Level.ADVANCED, List.of("creeper_combat"), 5);
        }
        if (goalContext.contains("dragon") || goalContext.contains("ender")) {
            return new LearningObjective("ender_dragon_boss", SkillCategory.COMBAT, SkillLevel.Level.ADVANCED, List.of("wither_boss"), 6);
        }
        if (goalContext.contains("village") || goalContext.contains("friend")) {
            return new LearningObjective("comfort_dialogue", SkillCategory.DIALOGUE, SkillLevel.Level.INTERMEDIATE, List.of("greeting_dialogue"), 3);
        }
        if (state != null && state.timeOfDay() >= 13000L) {
            return new LearningObjective("night_survival", SkillCategory.COMBAT, SkillLevel.Level.BEGINNER, List.of(), 2);
        }
        return null;
    }

    private LearningObjective gapObjective(CompanionEntity companion, SkillLibrary library, WorldState state) {
        LearningObjective longTerm = longTermObjective(companion, state);
        if (longTerm != null && library.getSuccessRate(longTerm.name()) < 0.5D) {
            return longTerm;
        }
        List<String> missing = new ArrayList<>();
        if (library.getSkill("group_combat").isEmpty()) {
            missing.add("group_combat");
        }
        if (library.getSkill("memory_reference_dialogue").isEmpty()) {
            missing.add("memory_reference_dialogue");
        }
        if (!missing.isEmpty()) {
            String name = missing.get(0);
            SkillCategory category = name.contains("dialogue") ? SkillCategory.DIALOGUE : SkillCategory.COMBAT;
            return new LearningObjective(name, category, SkillLevel.Level.BEGINNER, List.of(), 2);
        }
        return null;
    }

    private static void writeObjective(NbtCompound nbt, LearningObjective objective) {
        if (nbt == null || objective == null) {
            return;
        }
        nbt.putString("Name", objective.name());
        nbt.putString("Category", objective.category().name());
        nbt.putString("RequiredLevel", objective.requiredLevel().name());
        nbt.putInt("EstimatedAttempts", objective.estimatedAttempts());
        NbtList prerequisites = new NbtList();
        objective.prerequisites().forEach(entry -> prerequisites.add(NbtString.of(entry)));
        nbt.put("Prerequisites", prerequisites);
    }

    private static LearningObjective readObjective(NbtCompound nbt) {
        if (nbt == null || !nbt.contains("Name")) {
            return null;
        }
        List<String> prerequisites = new ArrayList<>();
        NbtList prerequisitesNbt = nbt.getList("Prerequisites", NbtElement.STRING_TYPE);
        for (int i = 0; i < prerequisitesNbt.size(); i++) {
            prerequisites.add(prerequisitesNbt.getString(i));
        }
        return new LearningObjective(
            nbt.getString("Name"),
            safeCategory(nbt.getString("Category")),
            safeLevel(nbt.getString("RequiredLevel")),
            prerequisites,
            Math.max(1, nbt.getInt("EstimatedAttempts"))
        );
    }

    @SafeVarargs
    private static <T> T firstNonNull(T... values) {
        if (values == null) {
            return null;
        }
        for (T value : values) {
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private static SkillCategory safeCategory(String raw) {
        try {
            return SkillCategory.valueOf(raw);
        } catch (IllegalArgumentException ignored) {
            return SkillCategory.UTILITY;
        }
    }

    private static SkillLevel.Level safeLevel(String raw) {
        try {
            return SkillLevel.Level.valueOf(raw);
        } catch (IllegalArgumentException ignored) {
            return SkillLevel.Level.NOVICE;
        }
    }

    private record RankedObjective(LearningObjective objective, double score) {
    }
}
