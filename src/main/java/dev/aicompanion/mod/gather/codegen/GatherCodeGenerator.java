package dev.aicompanion.mod.gather.codegen;

import dev.aicompanion.mod.dialogue.RegistryLexicon;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.verification.AnimalVerifier;
import dev.aicompanion.mod.gather.verification.FarmingVerifier;
import dev.aicompanion.mod.task.codegen.CodeGenerationEngine;
import dev.aicompanion.mod.task.codegen.GeneratedCode;
import dev.aicompanion.mod.task.skill.SkillExecutionResult;
import dev.aicompanion.mod.task.skill.SkillLibrary;
import dev.aicompanion.mod.task.skill.SkillRecord;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.VillagerProfession;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.biome.Biome;

public final class GatherCodeGenerator {
    public static final double GATHER_HOURLY_COST_LIMIT = 0.20D;
    public static final int MAX_TRADES_PER_CYCLE = 100;
    public static final int MAX_BREED_PER_CYCLE = 20;
    public static final int MAX_REDSTONE_SIGNAL = 15;
    public static final long TICK_INTERVAL = 40L;

    private final CodeGenerationEngine engine;
    private final GatherCodeGenNbtSerializer serializer = new GatherCodeGenNbtSerializer();
    private final List<String> pendingTasks = new ArrayList<>();
    private final List<String> generationLog = new ArrayList<>();
    private String lastStatus = "gather:codegen:idle";
    private long lastTick = Long.MIN_VALUE;

    public GatherCodeGenerator(CodeGenerationEngine engine) {
        this.engine = engine == null ? new CodeGenerationEngine() : engine;
    }

    public String generateAutoFarmCode(FarmingVerifier.CropType crop, int size, CompanionEntity companion) {
        return generateWithPrompt(buildFarmingPrompt(crop, size, biome(companion)), Map.of("task_family", "auto_farm"));
    }

    public String generateAutoHarvesterCode(FarmingVerifier.CropType crop, CompanionEntity companion) {
        return generateWithPrompt(buildFarmingPrompt(crop, 9, biome(companion)) + "\nautomation=harvester", Map.of("task_family", "harvester"));
    }

    public String generateTradeOptimizationCode(List<TradeOffer> offers, CompanionEntity companion) {
        return generateWithPrompt(buildTradePrompt(offers, emeralds(companion)), Map.of("task_family", "trade_route"));
    }

    public String generateVillagerFarmCode() {
        return generateWithPrompt("villager_farm_layout=farmer_collection_loop", Map.of("task_family", "villager_farm"));
    }

    public String generateBreedingFacilityCode(AnimalVerifier.AnimalType type) {
        return generateWithPrompt(buildAnimalPrompt(type, 8), Map.of("task_family", "breeding_facility"));
    }

    public String generateSlaughterhouseCode(AnimalVerifier.AnimalType type) {
        return generateWithPrompt(buildAnimalPrompt(type, 12) + "\nfacility=slaughterhouse", Map.of("task_family", "slaughterhouse"));
    }

    public String generateFishingFacilityCode() {
        return generateWithPrompt("utility=fishing_facility\nloop=afk_safe", Map.of("task_family", "fishing"));
    }

    public String generateBrewingAutomationCode(String targetPotion) {
        return generateWithPrompt(buildUtilityPrompt("brewing", Map.of("target_potion", normalize(targetPotion))), Map.of("task_family", "brewing"));
    }

    public String generateEnchantOptimizationCode(Item target, RegistryEntry<Enchantment> desired) {
        String itemId = target == null ? "none" : net.minecraft.registry.Registries.ITEM.getId(target).getPath();
        String enchantId = desired == null ? "none" : desired.getKey().map(k -> k.getValue().getPath()).orElse("unknown");
        return generateWithPrompt("utility=enchant\nitem=" + itemId + "\nenchant=" + enchantId, Map.of("task_family", "enchant"));
    }

    public String buildFarmingPrompt(FarmingVerifier.CropType crop, int size, RegistryEntry<Biome> biome) {
        String biomeId = biome == null ? "plains" : biome.toString().toLowerCase(Locale.ROOT);
        String cropId = crop == null ? "wheat" : crop.name().toLowerCase(Locale.ROOT);
        return enrichWithRegistry(
            "domain=farming\ncrop=" + cropId
                + "\nsize=" + Math.max(3, size)
                + "\nbiome=" + biomeId
                + "\nconstraints=water_layout,harvest_cycle,replant"
        );
    }

    public String buildTradePrompt(List<TradeOffer> offers, int emeralds) {
        int offerCount = offers == null ? 0 : offers.size();
        return enrichWithRegistry(
            "domain=trade\noffers=" + offerCount
                + "\nemeralds=" + Math.max(0, emeralds)
                + "\nconstraints=profit_route,restock,inventory_budget"
        );
    }

    public String buildAnimalPrompt(AnimalVerifier.AnimalType type, int population) {
        return enrichWithRegistry(
            "domain=animal\ntype=" + (type == null ? "cow" : type.name().toLowerCase(Locale.ROOT))
                + "\npopulation=" + Math.max(0, population)
                + "\nconstraints=feed,breed,collect,pen_safety"
        );
    }

    public String buildUtilityPrompt(String utilityType, Map<String, Object> context) {
        StringBuilder builder = new StringBuilder();
        builder.append("domain=utility\nutility=").append(normalize(utilityType)).append('\n');
        Map<String, Object> safeContext = context == null ? Map.of() : context;
        safeContext.forEach((key, value) -> builder.append(normalize(key)).append('=').append(normalize(String.valueOf(value))).append('\n'));
        builder.append("constraints=station_access,safe_runtime,inventory_checks");
        return enrichWithRegistry(builder.toString());
    }

    public String enrichWithRegistry(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            return "";
        }
        String item = RegistryLexicon.resolveItem(prompt);
        String block = RegistryLexicon.resolveBlock(prompt);
        String entity = RegistryLexicon.resolveEntity(prompt);
        StringBuilder builder = new StringBuilder(prompt.trim());
        if (item != null && !item.isBlank()) {
            builder.append("\nregistry_item=").append(item);
        }
        if (block != null && !block.isBlank()) {
            builder.append("\nregistry_block=").append(block);
        }
        if (entity != null && !entity.isBlank()) {
            builder.append("\nregistry_entity=").append(entity);
        }
        return builder.toString();
    }

    public String generateNewCropStrategy(FarmingVerifier.CropType crop, CompanionEntity companion) {
        return generateWithPrompt(buildFarmingPrompt(crop, 9, biome(companion)) + "\nmode=new_crop_strategy", Map.of("task_family", "new_crop"));
    }

    public String generateNewAnimalStrategy(AnimalVerifier.AnimalType type) {
        return generateWithPrompt(buildAnimalPrompt(type, 4) + "\nmode=new_animal_strategy", Map.of("task_family", "new_animal"));
    }

    public String generateNewTradeStrategy(VillagerProfession profession) {
        String professionId = profession == null ? "villager" : net.minecraft.registry.Registries.VILLAGER_PROFESSION.getId(profession).getPath();
        return generateWithPrompt("domain=trade\nprofession=" + normalize(professionId) + "\nmode=new_trade_strategy", Map.of("task_family", "new_trade"));
    }

    public boolean validateGatherCode(String code) {
        String normalized = normalize(code);
        if (normalized.isBlank()) {
            return false;
        }
        if (normalized.contains("increment:trade_count=101") || normalized.contains("increment:breed_count=21")) {
            return false;
        }
        return !normalized.contains("destroy_everything")
            && !normalized.contains("slaughter_all")
            && !normalized.contains("breed_forever")
            && !normalized.contains("trade_forever");
    }

    public boolean validateRedstoneCode(String code) {
        String normalized = normalize(code);
        if (!validateGatherCode(code)) {
            return false;
        }
        int wireSegments = normalized.split("redstone").length - 1;
        return wireSegments <= MAX_REDSTONE_SIGNAL + 4 && !normalized.contains("loop=unbounded");
    }

    public SkillExecutionResult testExecution(String code, Map<String, Object> mockContext) {
        if (!validateGatherCode(code)) {
            return SkillExecutionResult.failure("gather:codegen:invalid", 0L, Map.of("code", normalize(code)));
        }
        return this.engine.executeSandboxed(code, mockContext == null ? Map.of() : mockContext);
    }

    public SkillRecord autoRegisterSkill(String code, String taskDescription) {
        SkillExecutionResult result = testExecution(code, Map.of("query", normalize(taskDescription)));
        return result.success() ? this.engine.saveAsSkill(taskDescription, code, result) : null;
    }

    public void improveExistingSkill(SkillRecord skill) {
        if (skill == null) {
            return;
        }
        this.engine.requestGeneration(skill.description(), Map.of("failed_skill", skill.name(), "skill_library", this.engine.skillLibrary()));
        this.lastStatus = "gather:codegen:improve:" + skill.name();
    }

    public String generateSeasonalAdaptation(FarmingVerifier.CropType crop, RegistryEntry<Biome> currentBiome) {
        return generateWithPrompt(buildFarmingPrompt(crop, 9, currentBiome) + "\nmode=seasonal_adaptation", Map.of("task_family", "seasonal"));
    }

    public String generateMultiCropFarm(List<FarmingVerifier.CropType> crops, int totalSize, CompanionEntity companion) {
        StringBuilder builder = new StringBuilder("domain=farming\nmode=multi_crop");
        for (FarmingVerifier.CropType crop : crops == null ? List.<FarmingVerifier.CropType>of() : crops) {
            builder.append("\ncrop=").append(crop.name().toLowerCase(Locale.ROOT));
        }
        builder.append("\nsize=").append(Math.max(9, totalSize)).append("\nbiome=").append(biome(companion));
        return generateWithPrompt(builder.toString(), Map.of("task_family", "multi_crop"));
    }

    public String generateFoodSelfSufficiency() {
        return generateWithPrompt("domain=food\nmode=self_sufficiency\nsources=farm,ranch,fishing,cooking", Map.of("task_family", "food_loop"));
    }

    public boolean checkCostBudget() {
        return this.engine.costTracker().hourlyCost() <= GATHER_HOURLY_COST_LIMIT;
    }

    public void tick(CompanionEntity companion, long currentTick, SkillLibrary skillLibrary) {
        if (this.lastTick != Long.MIN_VALUE && currentTick - this.lastTick < TICK_INTERVAL) {
            return;
        }
        this.lastTick = currentTick;
        if (companion != null) {
            this.engine.attach(companion, skillLibrary);
            this.engine.tick();
        }
        if (!checkCostBudget()) {
            this.lastStatus = "gather:codegen:budget_limited";
            return;
        }
        if (!this.pendingTasks.isEmpty()) {
            String task = this.pendingTasks.remove(0);
            String code = generateWithPrompt(task, Map.of("task_family", "queued"));
            if (validateGatherCode(code)) {
                SkillRecord saved = autoRegisterSkill(code, task);
                this.lastStatus = saved == null ? "gather:codegen:queue_failed" : "gather:codegen:queue_saved:" + saved.name();
            } else {
                this.lastStatus = "gather:codegen:queue_invalid";
            }
        } else if (this.engine.lastStatus() != null && !this.engine.lastStatus().isBlank()) {
            this.lastStatus = this.engine.lastStatus();
        }
    }

    public void queue(String task) {
        String normalized = normalize(task);
        if (!normalized.isBlank()) {
            this.pendingTasks.add(normalized);
        }
    }

    public Map<String, String> snapshot() {
        Map<String, String> snapshot = new LinkedHashMap<>(this.engine.statusSnapshot());
        snapshot.put("gather_codegen_status", this.lastStatus);
        snapshot.put("gather_codegen_pending", String.valueOf(this.pendingTasks.size()));
        snapshot.put("gather_codegen_log_size", String.valueOf(this.generationLog.size()));
        return Map.copyOf(snapshot);
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putString("LastStatus", this.lastStatus);
        nbt.putLong("LastTick", this.lastTick);
        nbt.putString("PendingTasks", String.join(",", this.pendingTasks));
        nbt.putString("GenerationLog", String.join(",", this.generationLog));
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        this.lastStatus = nbt.getString("LastStatus");
        this.lastTick = nbt.getLong("LastTick");
        this.pendingTasks.clear();
        addTokens(this.pendingTasks, nbt.getString("PendingTasks"));
        this.generationLog.clear();
        addTokens(this.generationLog, nbt.getString("GenerationLog"));
    }

    public GatherCodeGenNbtSerializer serializer() {
        return this.serializer;
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    private String generateWithPrompt(String prompt, Map<String, Object> context) {
        Map<String, Object> safeContext = new LinkedHashMap<>(context == null ? Map.of() : context);
        safeContext.put("skill_library", this.engine.skillLibrary());
        GeneratedCode generated = this.engine.generateWithRetry(prompt, safeContext);
        this.generationLog.add((generated.validated() ? "success:" : "fail:") + normalize(generated.taskDescription()));
        while (this.generationLog.size() > 40) {
            this.generationLog.remove(0);
        }
        this.lastStatus = generated.validated() ? "gather:codegen:generated:" + normalize(generated.taskDescription()) : "gather:codegen:failed:" + normalize(generated.taskDescription());
        return generated.code();
    }

    private static int emeralds(CompanionEntity companion) {
        return companion == null ? 0 : companion.getInventoryController().snapshotStoredItemCounts().getOrDefault("emerald", 0);
    }

    private static RegistryEntry<Biome> biome(CompanionEntity companion) {
        return companion == null || companion.getWorld() == null ? null : companion.getWorld().getBiome(companion.getBlockPos());
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static void addTokens(List<String> target, String csv) {
        if (target == null || csv == null || csv.isBlank()) {
            return;
        }
        for (String token : csv.split(",")) {
            String normalized = normalize(token);
            if (!normalized.isBlank()) {
                target.add(normalized);
            }
        }
    }
}
