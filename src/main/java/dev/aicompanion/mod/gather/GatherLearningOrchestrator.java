package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.adaptation.SkillAdaptationEngine;
import dev.aicompanion.mod.gather.codegen.GatherCodeGenerator;
import dev.aicompanion.mod.gather.crossdomain.CrossDomainSkillEngine;
import dev.aicompanion.mod.gather.curriculum.CurriculumIntegrator;
import dev.aicompanion.mod.gather.verification.GatherVerificationIntegrator;
import dev.aicompanion.mod.task.codegen.CodeGenerationEngine;
import dev.aicompanion.mod.task.curriculum.AutoCurriculumEngine;
import dev.aicompanion.mod.task.curriculum.CurriculumGoal;
import dev.aicompanion.mod.task.learning.LearningSystemManager;
import dev.aicompanion.mod.task.skill.SkillExecutionResult;
import dev.aicompanion.mod.task.skill.SkillExecutor;
import dev.aicompanion.mod.task.skill.SkillLibrary;
import dev.aicompanion.mod.task.verification.SelfVerificationEngine;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

final class GatherLearningOrchestrator {
    private static final long TICK_INTERVAL = 20L;

    private final GatherSkillSetSupport support = new GatherSkillSetSupport();
    private final FarmingSkillSet farmingSkillSet = new FarmingSkillSet();
    private final AnimalSkillSet animalSkillSet = new AnimalSkillSet();
    private final TradeSkillSet tradeSkillSet = new TradeSkillSet();
    private final UtilitySkillSet utilitySkillSet = new UtilitySkillSet();
    private final CurriculumIntegrator curriculumIntegrator = new CurriculumIntegrator();
    private final GatherVerificationIntegrator verificationIntegrator = new GatherVerificationIntegrator();
    private final CrossDomainSkillEngine crossDomainSkillEngine = new CrossDomainSkillEngine();
    private final SkillAdaptationEngine adaptationEngine = new SkillAdaptationEngine();
    private GatherCodeGenerator codeGenerator;
    private long lastTick = Long.MIN_VALUE;
    private String lastSkillStatus = "memory:skill_library:count=0";
    private String lastCurriculumStatus = "memory:curriculum:focus=bootstrap_gather:queue=1";
    private String lastVerificationStatus = "verification:idle";
    private String lastCodegenStatus = "memory:codegen:count=0";
    private String lastCrossDomainStatus = "gather:crossdomain:idle";
    private String lastAdaptationStatus = "gather:adaptation:idle";

    void tick(CompanionEntity companion, long currentTick, Map<String, Object> dashboard, String query) {
        if (companion == null || companion.getLearningSystemManager() == null) {
            return;
        }
        if (this.lastTick != Long.MIN_VALUE && currentTick - this.lastTick < TICK_INTERVAL) {
            return;
        }
        this.lastTick = currentTick;
        LearningSystemManager manager = companion.getLearningSystemManager();
        SkillLibrary library = manager.skillLibrary();
        ensureCodeGenerator(manager.codeGenerationEngine());
        registerSkills(library);
        this.curriculumIntegrator.tick(companion, currentTick, dashboard, manager.curriculumEngine());
        this.crossDomainSkillEngine.registerAll(library);
        this.crossDomainSkillEngine.tick(currentTick, library, dashboard);
        maybeQueueGeneratedSkills(companion, dashboard, query);
        this.codeGenerator.tick(companion, currentTick, library);
        this.adaptationEngine.tick(companion, currentTick, library, this.codeGenerator, dashboard);
        SkillExecutionResult executionResult = executeBestSkill(companion, dashboard, query, library);
        runVerification(manager.verificationEngine(), manager.curriculumEngine(), companion, executionResult);
        this.verificationIntegrator.tick(companion, currentTick, dashboard, this.curriculumIntegrator);
        refreshStatuses(manager);
    }

    Map<String, String> snapshot() {
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("gather_learning_skill", this.lastSkillStatus);
        snapshot.put("gather_learning_curriculum", this.lastCurriculumStatus);
        snapshot.put("gather_learning_verification", this.lastVerificationStatus);
        snapshot.put("gather_learning_codegen", this.lastCodegenStatus);
        snapshot.put("gather_learning_crossdomain", this.lastCrossDomainStatus);
        snapshot.put("gather_learning_adaptation", this.lastAdaptationStatus);
        snapshot.putAll(this.curriculumIntegrator.snapshot());
        snapshot.putAll(this.verificationIntegrator.snapshot());
        snapshot.putAll(this.crossDomainSkillEngine.snapshot());
        snapshot.putAll(this.adaptationEngine.snapshot());
        if (this.codeGenerator != null) {
            snapshot.putAll(this.codeGenerator.snapshot());
        }
        return Map.copyOf(snapshot);
    }

    String skillStatus() {
        return this.lastSkillStatus;
    }

    String curriculumStatus() {
        return this.lastCurriculumStatus;
    }

    String verificationStatus() {
        return this.lastVerificationStatus;
    }

    String codegenStatus() {
        return this.lastCodegenStatus;
    }

    String crossDomainStatus() {
        return this.lastCrossDomainStatus;
    }

    String adaptationStatus() {
        return this.lastAdaptationStatus;
    }

    void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtCompound curriculumNbt = new NbtCompound();
        this.curriculumIntegrator.writeNbt(curriculumNbt);
        nbt.put("CurriculumIntegrator", curriculumNbt);
        NbtCompound verificationNbt = new NbtCompound();
        this.verificationIntegrator.writeNbt(verificationNbt);
        nbt.put("VerificationIntegrator", verificationNbt);
        NbtCompound crossDomainNbt = new NbtCompound();
        this.crossDomainSkillEngine.writeNbt(crossDomainNbt);
        nbt.put("CrossDomainEngine", crossDomainNbt);
        NbtCompound adaptationNbt = new NbtCompound();
        this.adaptationEngine.writeNbt(adaptationNbt);
        nbt.put("AdaptationEngine", adaptationNbt);
        if (this.codeGenerator != null) {
            NbtCompound codegenNbt = new NbtCompound();
            this.codeGenerator.writeNbt(codegenNbt);
            nbt.put("GatherCodeGenerator", codegenNbt);
        }
        nbt.putString("LastSkillStatus", this.lastSkillStatus);
        nbt.putString("LastCurriculumStatus", this.lastCurriculumStatus);
        nbt.putString("LastVerificationStatus", this.lastVerificationStatus);
        nbt.putString("LastCodegenStatus", this.lastCodegenStatus);
        nbt.putString("LastCrossDomainStatus", this.lastCrossDomainStatus);
        nbt.putString("LastAdaptationStatus", this.lastAdaptationStatus);
    }

    void readNbt(NbtCompound nbt, LearningSystemManager manager) {
        if (nbt == null) {
            return;
        }
        ensureCodeGenerator(manager == null ? new CodeGenerationEngine() : manager.codeGenerationEngine());
        if (nbt.contains("CurriculumIntegrator")) {
            this.curriculumIntegrator.readNbt(nbt.getCompound("CurriculumIntegrator"));
        }
        if (nbt.contains("VerificationIntegrator")) {
            this.verificationIntegrator.readNbt(nbt.getCompound("VerificationIntegrator"));
        }
        if (nbt.contains("CrossDomainEngine")) {
            this.crossDomainSkillEngine.readNbt(nbt.getCompound("CrossDomainEngine"));
        }
        if (nbt.contains("AdaptationEngine")) {
            this.adaptationEngine.readNbt(nbt.getCompound("AdaptationEngine"));
        }
        if (this.codeGenerator != null && nbt.contains("GatherCodeGenerator")) {
            this.codeGenerator.readNbt(nbt.getCompound("GatherCodeGenerator"));
        }
        this.lastSkillStatus = nbt.getString("LastSkillStatus");
        this.lastCurriculumStatus = nbt.getString("LastCurriculumStatus");
        this.lastVerificationStatus = nbt.getString("LastVerificationStatus");
        this.lastCodegenStatus = nbt.getString("LastCodegenStatus");
        this.lastCrossDomainStatus = nbt.getString("LastCrossDomainStatus");
        this.lastAdaptationStatus = nbt.getString("LastAdaptationStatus");
    }

    private void ensureCodeGenerator(CodeGenerationEngine engine) {
        if (this.codeGenerator == null) {
            this.codeGenerator = new GatherCodeGenerator(engine);
        }
    }

    private void registerSkills(SkillLibrary library) {
        this.farmingSkillSet.registerAll(library);
        this.animalSkillSet.registerAll(library);
        this.tradeSkillSet.registerAll(library);
        this.utilitySkillSet.registerAll(library);
        this.crossDomainSkillEngine.registerAll(library);
    }

    private void maybeQueueGeneratedSkills(CompanionEntity companion, Map<String, Object> dashboard, String query) {
        if (this.codeGenerator == null) {
            return;
        }
        String normalizedQuery = normalize(query);
        if (normalizedQuery.contains("sugar") || normalizedQuery.contains("cane")) {
            this.codeGenerator.queue(this.codeGenerator.buildFarmingPrompt(dev.aicompanion.mod.gather.verification.FarmingVerifier.CropType.SUGAR_CANE, 9, companion == null || companion.getWorld() == null ? null : companion.getWorld().getBiome(companion.getBlockPos())));
        } else if (normalizedQuery.contains("trade") || normalizedQuery.contains("emerald")) {
            this.codeGenerator.queue(this.codeGenerator.buildTradePrompt(List.of(), companion == null ? 0 : companion.getInventoryController().snapshotStoredItemCounts().getOrDefault("emerald", 0)));
        } else if (normalizedQuery.contains("ranch") || normalizedQuery.contains("animal")) {
            this.codeGenerator.queue(this.codeGenerator.buildAnimalPrompt(dev.aicompanion.mod.gather.verification.AnimalVerifier.AnimalType.COW, 8));
        } else if (containsRisk(String.valueOf(dashboard.getOrDefault("survival_health", "")))) {
            this.codeGenerator.queue(this.codeGenerator.buildUtilityPrompt("survival", dashboard));
        }
    }

    private SkillExecutionResult executeBestSkill(CompanionEntity companion, Map<String, Object> dashboard, String query, SkillLibrary library) {
        if (companion == null || library == null || shouldNotOverride(companion)) {
            return null;
        }
        String searchQuery = buildSearchQuery(companion, query);
        if (searchQuery.isBlank()) {
            return null;
        }
        SkillExecutor executor = library.executor();
        Map<String, Object> context = new LinkedHashMap<>(executor.buildContext(companion));
        context.put("query", searchQuery);
        context.put("dashboard", dashboard == null ? Map.of() : dashboard);
        context.put("curriculum", this.curriculumIntegrator.snapshot());
        context.put("crossdomain", this.crossDomainSkillEngine.snapshot());
        SkillExecutionResult result = library.findAndExecute(searchQuery, context);
        if (result != null && result.success()) {
            this.support.applyStateChanges(companion, result);
            this.lastSkillStatus = "learning:skill:executed:" + normalize(searchQuery);
        }
        return result;
    }

    private void runVerification(SelfVerificationEngine verificationEngine, AutoCurriculumEngine curriculumEngine, CompanionEntity companion, SkillExecutionResult result) {
        if (verificationEngine == null || result == null) {
            return;
        }
        CurriculumGoal goal = curriculumEngine == null ? null : curriculumEngine.currentGoal();
        verificationEngine.verify(result, goal, companion);
        this.lastVerificationStatus = verificationEngine.lastStatus();
    }

    private void refreshStatuses(LearningSystemManager manager) {
        if (manager == null) {
            return;
        }
        this.lastSkillStatus = firstNonBlank(this.lastSkillStatus, manager.skillLibrary().statusSnapshot().get("learning_skill_last_execute"));
        this.lastCurriculumStatus = firstNonBlank(
            this.curriculumIntegrator.lastStatus(),
            manager.curriculumEngine().contextSnapshot().get("learning_curriculum_progress"),
            manager.curriculumEngine().progressCode()
        );
        this.lastVerificationStatus = firstNonBlank(this.verificationIntegrator.lastStatus(), manager.verificationEngine().lastStatus());
        this.lastCodegenStatus = this.codeGenerator == null ? manager.codeGenerationEngine().lastStatus() : firstNonBlank(this.codeGenerator.lastStatus(), manager.codeGenerationEngine().lastStatus());
        this.lastCrossDomainStatus = this.crossDomainSkillEngine.lastStatus();
        this.lastAdaptationStatus = this.adaptationEngine.lastStatus();
    }

    private boolean shouldNotOverride(CompanionEntity companion) {
        if (companion == null) {
            return true;
        }
        CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();
        return directive != CompanionDirective.OBSERVE_WORLD
            && directive != CompanionDirective.FOLLOW_PLAYER
            && directive != CompanionDirective.GATHER_RESOURCE
            && directive != CompanionDirective.FARMING_ASSIST
            && directive != CompanionDirective.ANIMALS_ASSIST
            && directive != CompanionDirective.TRADE_ASSIST
            && directive != CompanionDirective.UTILITY_ASSIST;
    }

    private String buildSearchQuery(CompanionEntity companion, String query) {
        String normalizedQuery = normalize(query);
        if (!normalizedQuery.isBlank()) {
            if (normalizedQuery.contains("wheat") || normalizedQuery.contains("farm")) {
                return "wheat farm cycle";
            }
            if (normalizedQuery.contains("animal") || normalizedQuery.contains("milk") || normalizedQuery.contains("wool")) {
                return "auto ranch cycle";
            }
            if (normalizedQuery.contains("trade") || normalizedQuery.contains("emerald")) {
                return "emerald farming loop";
            }
            if (normalizedQuery.contains("torch") || normalizedQuery.contains("sleep") || normalizedQuery.contains("furnace")) {
                return "furnace management";
            }
        }
        CurriculumGoal activeGoal = this.curriculumIntegrator.activeGoal();
        if (activeGoal != null) {
            String goalDescription = normalize(activeGoal.description());
            if (goalDescription.contains("farm")) {
                return "harvest and replant";
            }
            if (goalDescription.contains("trade") || goalDescription.contains("economy")) {
                return "trade execution";
            }
            if (goalDescription.contains("animal") || goalDescription.contains("ranch")) {
                return "breeding program manager";
            }
            return "food security";
        }
        Map<String, Integer> inventory = companion == null ? Map.of() : companion.getInventoryController().snapshotStoredItemCounts();
        if (inventory.getOrDefault("emerald", 0) < 6) {
            return "villager search";
        }
        if (inventory.getOrDefault("bread", 0) < 6) {
            return "crop rotation";
        }
        return "torch management";
    }

    private static boolean containsRisk(String status) {
        String normalized = normalize(status);
        return normalized.contains("risk") || normalized.contains("degraded") || normalized.contains("watch") || normalized.contains("unsafe");
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }
}
