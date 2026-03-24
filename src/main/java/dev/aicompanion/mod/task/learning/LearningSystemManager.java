package dev.aicompanion.mod.task.learning;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.observation.ObservationManager;
import dev.aicompanion.mod.relationship.RelationshipLearningModifier;
import dev.aicompanion.mod.task.curriculum.AutoCurriculumEngine;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.observation.ObservationToSkillConverter;
import dev.aicompanion.mod.task.codegen.CodeGenerationEngine;
import dev.aicompanion.mod.task.skill.SkillLibrary;
import dev.aicompanion.mod.task.skill.SkillLifecycleManager;
import dev.aicompanion.mod.task.verification.SelfVerificationEngine;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public final class LearningSystemManager {
    private static final boolean LEARNING_OPTIONAL = true;
    private static final boolean DEGRADED_MODE_LOG = true;
    private static final long LEARNING_RECOVERY_INTERVAL = 2400L;
    private final LearningEngine engine = new LearningEngine();
    private final LearningReporter reporter = new LearningReporter();
    private final LearningHealthChecker healthChecker = new LearningHealthChecker();
    private final LearningLeaderboard leaderboard = new LearningLeaderboard();
    private final LearningContextProvider contextProvider = new LearningContextProvider();
    private final AutonomousLearningBridge autonomousLearningBridge = new AutonomousLearningBridge();
    private final DailyLearningSummaryV2 dailyLearningSummary = new DailyLearningSummaryV2();
    private final WeeklyLearningReport weeklyLearningReport = new WeeklyLearningReport();
    private final LearningVisualizationData visualizationData = new LearningVisualizationData();
    private final AdaptiveDifficultyTuner adaptiveDifficultyTuner = new AdaptiveDifficultyTuner();
    private final PlateauDetector plateauDetector = new PlateauDetector();
    private final NbtLearningSerializer serializer = new NbtLearningSerializer();
    private final SkillLibrary skillLibrary = new SkillLibrary();
    private final AutoCurriculumEngine curriculumEngine = new AutoCurriculumEngine();
    private final SelfVerificationEngine verificationEngine = new SelfVerificationEngine();
    private final CodeGenerationEngine codeGenerationEngine = new CodeGenerationEngine();
    private final ObservationToSkillConverter observationToSkillConverter = new ObservationToSkillConverter();
    private final SkillLifecycleManager skillLifecycleManager = new SkillLifecycleManager();
    private CompanionEntity boundCompanion;
    private boolean degradedMode;
    private long lastFailureTick = Long.MIN_VALUE;
    private long lastObservedTick = 0L;

    public void tick(CompanionEntity companion) {
        if (companion == null) {
            return;
        }
        this.boundCompanion = companion;
        this.lastObservedTick = companion.getWorld() == null ? this.lastObservedTick : Math.max(0L, companion.getWorld().getTime());
        dev.aicompanion.mod.ai.emotion.EmotionLearningModifier emotionLearningModifier = companion.getCompanionBrain().getEmotionLearningModifier();
        RelationshipLearningModifier relationshipLearningModifier = companion.getCompanionBrain().getRelationshipLearningModifier();
        this.engine.tick(this.lastObservedTick);
        this.curriculumEngine.tick(companion, this.skillLibrary, companion.getLongTermGoalManager());
        emotionLearningModifier.applyCurriculumInfluence(companion, this.curriculumEngine);
        relationshipLearningModifier.reevaluate(companion);
        this.codeGenerationEngine.attach(companion, this.skillLibrary);
        if (relationshipLearningModifier.allowsCodeGeneration() && emotionLearningModifier.canCreateNewGoal(companion.getEmotionController().getCurrent())) {
            this.codeGenerationEngine.tick();
        }
        this.verificationEngine.tick(companion, this.skillLibrary, this.curriculumEngine, this.codeGenerationEngine);
        this.observationToSkillConverter.tick(companion, this.skillLibrary);
        this.skillLifecycleManager.tick(companion, this.skillLibrary, this.codeGenerationEngine);
        companion.getBehaviorSettings().setLastWorkCycleSummary(getLearningReport());
    }

    public String getLearningReport() {
        if (isDegraded(currentTickReference())) {
            return DEGRADED_MODE_LOG ? "learning:system:degraded" : "learning:system:ready";
        }
        try {
            String topSkill = topSkill();
            return this.reporter.generateStatus(this.engine.successTracker())
                + ":" + this.healthChecker.check(this.engine)
                + ":" + this.engine.bootstrapStatus()
                + ":" + this.leaderboard.statusCode(3, this.engine.successTracker())
                + ":competency="
                + this.engine.competencyReport().averageLevel()
                + ":patterns="
                + this.engine.learnedSuccessPatterns().size()
                + ":experience="
                + this.engine.experienceCount()
                + ":deaths="
                + this.engine.totalDeathCount()
                + ":time_risk="
                + String.valueOf((int) Math.round(this.engine.timeRisk(this.lastObservedTick) * 100.0D))
                + ":focus="
                + focusSkill()
                + ":explore="
                + (this.engine.preferredExploreDirection().isBlank() ? "none" : this.engine.preferredExploreDirection())
                + ":combat_distance="
                + String.valueOf((int) Math.round(this.engine.recommendedCombatDistance("skeleton") * 10.0D))
                + ":recovery="
                + this.engine.preferredRecoveryAction(0.35D, true, true, true)
                + ":coop="
                + this.engine.preferredCooperationRole("skeleton", "melee")
                + ":inventory="
                + String.valueOf((int) Math.round(this.engine.inventoryKeepBias("torch") * 100.0D))
                + ":nether="
                + String.valueOf((int) Math.round(this.engine.dimensionReadiness("nether") * 100.0D))
                + ":skill_count="
                + this.skillLibrary.registry().size()
                + ":skill_top="
                + this.skillLibrary.statusSnapshot().getOrDefault("learning_skill_top", "none")
                + ":curriculum="
                + this.curriculumEngine.contextSnapshot().getOrDefault("learning_curriculum_goal", "none")
                + ":verification="
                + this.verificationEngine.lastStatus()
                + ":codegen="
                + this.codeGenerationEngine.lastStatus()
                + ":observation="
                + this.observationToSkillConverter.lastStatus()
                + ":lifecycle="
                + this.skillLifecycleManager.lastStatus()
                + ":difficulty="
                + difficultyCode(topSkill)
                + ":milestone="
                + this.engine.latestMilestoneStatus()
                + ":visual="
                + this.visualizationData.emitCode(this.engine);
        } catch (RuntimeException exception) {
            recordFailure(currentTickReference());
            return "learning:system:degraded";
        }
    }

    public LearningEngine engine() {
        return this.engine;
    }

    public SkillLibrary skillLibrary() {
        return this.skillLibrary;
    }

    public AutoCurriculumEngine curriculumEngine() {
        return this.curriculumEngine;
    }

    public SelfVerificationEngine verificationEngine() {
        return this.verificationEngine;
    }

    public CodeGenerationEngine codeGenerationEngine() {
        return this.codeGenerationEngine;
    }

    public ObservationToSkillConverter observationToSkillConverter() {
        return this.observationToSkillConverter;
    }

    public SkillLifecycleManager skillLifecycleManager() {
        return this.skillLifecycleManager;
    }

    public Map<String, String> contextSnapshot() {
        if (isDegraded(currentTickReference())) {
            return Map.of(
                "learning_report", "learning:system:degraded",
                "learning_health", "learning:health:degraded"
            );
        }
        return this.contextProvider.buildContext(this.engine, this.reporter, this.healthChecker, managementContext(), snapshotTick());
    }

    public CompanionTask chooseAutonomousTask(List<CompanionTask> candidates, ObservationManager observationManager) {
        if (isDegraded(currentTickReference())) {
            return candidates == null || candidates.isEmpty() ? null : candidates.get(0);
        }
        try {
            return this.autonomousLearningBridge.chooseBest(candidates, observationManager, this.engine);
        } catch (RuntimeException exception) {
            recordFailure(currentTickReference());
            return candidates == null || candidates.isEmpty() ? null : candidates.get(0);
        }
    }

    public String autonomousStatus(List<CompanionTask> candidates, ObservationManager observationManager) {
        if (isDegraded(currentTickReference())) {
            CompanionTask chosen = chooseAutonomousTask(candidates, observationManager);
            return "learning:autonomy:degraded:chosen=" + (chosen == null ? "none" : chosen.actionId());
        }
        return this.autonomousLearningBridge.emitBridgeStatus(chooseAutonomousTask(candidates, observationManager), observationManager);
    }

    public void recordFailure(long currentTick) {
        if (!LEARNING_OPTIONAL) {
            return;
        }
        this.degradedMode = true;
        this.lastFailureTick = Math.max(0L, currentTick);
    }

    public boolean isDegraded(long currentTick) {
        if (!this.degradedMode) {
            return false;
        }
        long safeTick = Math.max(0L, currentTick);
        if (this.lastFailureTick == Long.MIN_VALUE) {
            return true;
        }
        if (safeTick - this.lastFailureTick >= LEARNING_RECOVERY_INTERVAL) {
            this.degradedMode = false;
            return false;
        }
        return true;
    }

    private Map<String, String> managementContext() {
        Map<String, String> context = new LinkedHashMap<>();
        int totalSamples = this.engine.successTracker().actionIds().stream().mapToInt(this.engine.successTracker()::sampleCount).sum();
        String daily = this.dailyLearningSummary.generateForEngine(this.engine, totalSamples, this.lastObservedTick);
        String weekly = this.weeklyLearningReport.generateForEngine(this.engine, List.of(daily), this.lastObservedTick);
        String topSkill = topSkill();
        String focusSkill = focusSkill();
        context.put("learning_daily", daily);
        context.put("learning_weekly", weekly);
        context.put("learning_visualization", this.visualizationData.emitCode(this.engine));
        context.put("learning_focus", focusSkill);
        context.put("learning_priority", focusSkill);
        context.put("learning_difficulty", difficultyCode(topSkill));
        context.put("learning_plateau", plateauCode(focusSkill));
        context.put("learning_milestone", this.engine.latestMilestoneStatus());
        context.put("learning_experience", String.valueOf(this.engine.experienceCount()));
        context.put("learning_time_risk", String.valueOf((int) Math.round(this.engine.timeRisk(this.lastObservedTick) * 100.0D)));
        context.put("learning_explore_direction", this.engine.preferredExploreDirection().isBlank() ? "none" : this.engine.preferredExploreDirection());
        context.put("learning_combat_distance", String.valueOf((int) Math.round(this.engine.recommendedCombatDistance("skeleton") * 10.0D)));
        context.put("learning_recovery", this.engine.preferredRecoveryAction(0.35D, true, true, true));
        context.put("learning_resource_buffer", String.valueOf(this.engine.resourceBufferTarget("torch")));
        context.put("learning_cooperation", this.engine.preferredCooperationRole("skeleton", "melee"));
        context.put("learning_inventory", String.valueOf((int) Math.round(this.engine.inventoryKeepBias("torch") * 100.0D)));
        context.put("learning_nether", String.valueOf((int) Math.round(this.engine.dimensionReadiness("nether") * 100.0D)));
        context.put("learning_end", String.valueOf((int) Math.round(this.engine.dimensionReadiness("end") * 100.0D)));
        context.putAll(this.skillLibrary.statusSnapshot());
        context.putAll(this.curriculumEngine.contextSnapshot());
        context.putAll(this.verificationEngine.statusSnapshot());
        context.putAll(this.codeGenerationEngine.statusSnapshot());
        context.putAll(this.observationToSkillConverter.statusSnapshot());
        context.putAll(companionLearningSnapshot());
        Map<String, String> lifecycleSnapshot = this.skillLifecycleManager.statusSnapshot();
        context.putAll(lifecycleSnapshot);
        context.put("learning_lifecycle_health", this.skillLifecycleManager.generateHealthReport(this.skillLibrary));
        return context;
    }

    private Map<String, String> companionLearningSnapshot() {
        if (this.boundCompanion == null) {
            return Map.of();
        }
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.putAll(this.boundCompanion.getCompanionBrain().getEmotionLearningModifier().snapshot());
        snapshot.putAll(this.boundCompanion.getCompanionBrain().getRelationshipLearningModifier().snapshot());
        snapshot.putAll(this.boundCompanion.getCompanionBrain().getDialogueSkillEvolutionManager().snapshot());
        return snapshot;
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.put("LearningEngine", this.serializer.serialize(this.engine));
        nbt.put("SkillLibrary", this.skillLibrary.writeNbt());
        NbtCompound curriculumNbt = new NbtCompound();
        this.curriculumEngine.writeNbt(curriculumNbt);
        nbt.put("CurriculumEngine", curriculumNbt);
        NbtCompound verificationNbt = new NbtCompound();
        this.verificationEngine.writeNbt(verificationNbt);
        nbt.put("VerificationEngine", verificationNbt);
        NbtCompound codeGenerationNbt = new NbtCompound();
        this.codeGenerationEngine.writeNbt(codeGenerationNbt);
        nbt.put("CodeGenerationEngine", codeGenerationNbt);
        NbtCompound observationNbt = new NbtCompound();
        this.observationToSkillConverter.writeNbt(observationNbt);
        nbt.put("ObservationToSkillConverter", observationNbt);
        NbtCompound lifecycleNbt = new NbtCompound();
        this.skillLifecycleManager.writeNbt(lifecycleNbt);
        nbt.put("SkillLifecycleManager", lifecycleNbt);
        nbt.putBoolean("LearningDegradedMode", this.degradedMode);
        nbt.putLong("LearningLastFailureTick", this.lastFailureTick);
        nbt.putLong("LearningLastObservedTick", this.lastObservedTick);
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        if (nbt.contains("LearningEngine")) {
            this.serializer.deserialize(nbt.getCompound("LearningEngine"), this.engine);
        }
        if (nbt.contains("SkillLibrary")) {
            this.skillLibrary.readNbt(nbt.getCompound("SkillLibrary"));
        }
        if (nbt.contains("CurriculumEngine")) {
            this.curriculumEngine.readNbt(nbt.getCompound("CurriculumEngine"));
        }
        if (nbt.contains("VerificationEngine")) {
            this.verificationEngine.readNbt(nbt.getCompound("VerificationEngine"));
        }
        if (nbt.contains("CodeGenerationEngine")) {
            this.codeGenerationEngine.readNbt(nbt.getCompound("CodeGenerationEngine"));
        }
        if (nbt.contains("ObservationToSkillConverter")) {
            this.observationToSkillConverter.readNbt(nbt.getCompound("ObservationToSkillConverter"));
        }
        if (nbt.contains("SkillLifecycleManager")) {
            this.skillLifecycleManager.readNbt(nbt.getCompound("SkillLifecycleManager"));
        }
        this.degradedMode = nbt.getBoolean("LearningDegradedMode");
        this.lastFailureTick = nbt.contains("LearningLastFailureTick") ? nbt.getLong("LearningLastFailureTick") : Long.MIN_VALUE;
        this.lastObservedTick = nbt.contains("LearningLastObservedTick") ? nbt.getLong("LearningLastObservedTick") : 0L;
    }

    private String topSkill() {
        return this.engine.skillLevelTracker().skillNames().stream()
            .sorted((left, right) -> {
                int confidenceCompare = Double.compare(this.engine.skillConfidence(right), this.engine.skillConfidence(left));
                if (confidenceCompare != 0) {
                    return confidenceCompare;
                }
                int levelCompare = Integer.compare(
                    this.engine.skillLevelTracker().getSkillLevel(right),
                    this.engine.skillLevelTracker().getSkillLevel(left)
                );
                if (levelCompare != 0) {
                    return levelCompare;
                }
                return left.compareTo(right);
            })
            .findFirst()
            .orElse("none");
    }

    private String focusSkill() {
        return this.engine.skillLevelTracker().skillNames().stream()
            .sorted((left, right) -> {
                int confidenceCompare = Double.compare(this.engine.skillConfidence(left), this.engine.skillConfidence(right));
                if (confidenceCompare != 0) {
                    return confidenceCompare;
                }
                int levelCompare = Integer.compare(
                    this.engine.skillLevelTracker().getSkillLevel(left),
                    this.engine.skillLevelTracker().getSkillLevel(right)
                );
                if (levelCompare != 0) {
                    return levelCompare;
                }
                return left.compareTo(right);
            })
            .findFirst()
            .orElse("none");
    }

    private String difficultyCode(String skillName) {
        if (skillName == null || skillName.equals("none")) {
            return "100";
        }
        double successRate = familySuccessRate(skillName);
        int level = this.engine.skillLevelTracker().getSkillLevel(skillName);
        double difficulty = this.adaptiveDifficultyTuner.tuneDifficulty(skillName, level, successRate, this.engine.competencyReport());
        return String.valueOf((int) Math.round(difficulty * 100.0D));
    }

    private String plateauCode(String skillName) {
        if (skillName == null || skillName.equals("none")) {
            return "learning:plateau:skill=none:action=continue";
        }
        return this.plateauDetector.recommendStrategy(skillName, this.engine.skillLevelTracker().levelHistory(skillName));
    }

    private double familySuccessRate(String skillName) {
        return this.engine.successTracker().actionIds().stream()
            .filter(actionId -> actionId != null && actionId.startsWith(skillName + "_"))
            .mapToDouble(this.engine.successTracker()::getSuccessRate)
            .average()
            .orElse(this.engine.skillConfidence(skillName));
    }

    private long currentTickReference() {
        if (this.lastObservedTick > 0L) {
            return this.lastObservedTick;
        }
        return this.lastFailureTick == Long.MIN_VALUE ? 0L : Math.max(0L, this.lastFailureTick);
    }

    private long snapshotTick() {
        if (this.lastObservedTick > 0L) {
            return this.lastObservedTick;
        }
        int samples = this.engine.successTracker().actionIds().stream().mapToInt(this.engine.successTracker()::sampleCount).sum();
        return samples + this.engine.learnedSuccessPatterns().size() + this.engine.generalizedPatterns().size();
    }
}
