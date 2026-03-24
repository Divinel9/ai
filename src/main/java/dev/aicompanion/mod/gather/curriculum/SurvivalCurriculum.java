package dev.aicompanion.mod.gather.curriculum;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.curriculum.CurriculumGoal;
import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;

public final class SurvivalCurriculum {
    public enum Stage {
        NAKED,
        WOODEN,
        STONE,
        IRON,
        DIAMOND,
        NETHER,
        END
    }

    private Stage currentStage = Stage.NAKED;
    private String lastAdvanceCode = "curriculum:survival:stage=naked";
    private int lastGearScore;
    private int lastFoodSecurity;
    private int lastBaseSafety;

    public List<CurriculumGoal> goalsFor(Stage stage) {
        return switch (stage == null ? Stage.NAKED : stage) {
            case NAKED -> generateNakedStage();
            case WOODEN -> generateWoodenStage();
            case STONE -> generateStoneStage();
            case IRON -> generateIronStage();
            case DIAMOND -> generateDiamondStage();
            case NETHER -> generateNetherStage();
            case END -> generateEndStage();
        };
    }

    public List<CurriculumGoal> generateNakedStage() {
        return List.of(
            goal("survival_naked_wood", SkillRegistry.SkillCategory.MINING, 1, List.of(), List.of("gather_wood")),
            goal("survival_naked_shelter", SkillRegistry.SkillCategory.UTILITY, 2, List.of("gather_wood"), List.of("build_shelter")),
            goal("survival_naked_food", SkillRegistry.SkillCategory.FARMING, 2, List.of(), List.of("gather_food"))
        );
    }

    public List<CurriculumGoal> generateWoodenStage() {
        return List.of(
            goal("survival_wooden_stone_tools", SkillRegistry.SkillCategory.CRAFTING, 2, List.of("gather_wood"), List.of("stone_tools")),
            goal("survival_wooden_torch", SkillRegistry.SkillCategory.UTILITY, 3, List.of("stone_tools"), List.of("place_torch")),
            goal("survival_wooden_farm", SkillRegistry.SkillCategory.FARMING, 3, List.of("gather_food"), List.of("wheat_farm_cycle"))
        );
    }

    public List<CurriculumGoal> generateStoneStage() {
        return List.of(
            goal("survival_stone_iron", SkillRegistry.SkillCategory.MINING, 4, List.of("stone_tools"), List.of("iron_tools")),
            goal("survival_stone_ranch", SkillRegistry.SkillCategory.UTILITY, 4, List.of("wheat_farm_cycle"), List.of("breeding_program_manager")),
            goal("survival_stone_shield", SkillRegistry.SkillCategory.CRAFTING, 4, List.of("iron_tools"), List.of("shield_ready"))
        );
    }

    public List<CurriculumGoal> generateIronStage() {
        return List.of(
            goal("survival_iron_diamond", SkillRegistry.SkillCategory.MINING, 5, List.of("iron_tools"), List.of("diamond_route")),
            goal("survival_iron_enchant", SkillRegistry.SkillCategory.UTILITY, 5, List.of("diamond_route"), List.of("enchanting_strategy")),
            goal("survival_iron_portal_prep", SkillRegistry.SkillCategory.UTILITY, 6, List.of("diamond_route"), List.of("nether_portal_build"))
        );
    }

    public List<CurriculumGoal> generateDiamondStage() {
        return List.of(
            goal("survival_diamond_portal", SkillRegistry.SkillCategory.UTILITY, 6, List.of("nether_portal_build"), List.of("nether_entry")),
            goal("survival_diamond_blaze", SkillRegistry.SkillCategory.COMBAT, 7, List.of("nether_entry"), List.of("brew_potion")),
            goal("survival_diamond_eyes", SkillRegistry.SkillCategory.UTILITY, 7, List.of("brew_potion"), List.of("end_prep"))
        );
    }

    public List<CurriculumGoal> generateNetherStage() {
        return List.of(
            goal("survival_nether_upgrade", SkillRegistry.SkillCategory.UTILITY, 8, List.of("nether_entry"), List.of("smithing_upgrade")),
            goal("survival_nether_potions", SkillRegistry.SkillCategory.UTILITY, 8, List.of("brew_potion"), List.of("combat_potions")),
            goal("survival_nether_end_portal", SkillRegistry.SkillCategory.UTILITY, 9, List.of("end_prep"), List.of("activate_end_portal"))
        );
    }

    public List<CurriculumGoal> generateEndStage() {
        return List.of(
            goal("survival_end_dragon", SkillRegistry.SkillCategory.COMBAT, 10, List.of("activate_end_portal"), List.of("dragon_clear")),
            goal("survival_end_city", SkillRegistry.SkillCategory.MOVEMENT, 10, List.of("dragon_clear"), List.of("end_city_route")),
            goal("survival_end_elytra", SkillRegistry.SkillCategory.UTILITY, 10, List.of("end_city_route"), List.of("elytra_ready"))
        );
    }

    public Stage detectCurrentStage(CompanionEntity companion) {
        int gearScore = calculateGearScore(companion);
        int foodSecurity = evaluateFoodSecurity(companion);
        int baseSafety = evaluateBaseSafety(companion);
        Stage detected;
        if (hasAny(companion, "elytra", "dragon_breath", "end_stone")) {
            detected = Stage.END;
        } else if (hasAny(companion, "ancient_debris", "netherite_ingot", "blaze_rod", "ender_eye")) {
            detected = Stage.NETHER;
        } else if (gearScore >= 16) {
            detected = Stage.DIAMOND;
        } else if (gearScore >= 11 || hasAny(companion, "iron_ingot", "iron_pickaxe", "iron_chestplate")) {
            detected = Stage.IRON;
        } else if (gearScore >= 6 || hasAny(companion, "stone_pickaxe", "stone_axe", "coal")) {
            detected = Stage.STONE;
        } else if (gearScore >= 2 || hasAny(companion, "wooden_pickaxe", "wooden_axe", "crafting_table")) {
            detected = Stage.WOODEN;
        } else {
            detected = Stage.NAKED;
        }
        this.lastGearScore = gearScore;
        this.lastFoodSecurity = foodSecurity;
        this.lastBaseSafety = baseSafety;
        if (detected != this.currentStage) {
            onStageAdvance(this.currentStage, detected);
            this.currentStage = detected;
        }
        return detected;
    }

    public String onStageAdvance(Stage from, Stage to) {
        this.lastAdvanceCode = "curriculum:survival:advance:from=" + normalize(from) + ":to=" + normalize(to);
        return this.lastAdvanceCode;
    }

    public int calculateGearScore(CompanionEntity companion) {
        if (companion == null) {
            return 0;
        }
        int score = 0;
        for (ItemStack stack : List.of(
            companion.getMainHandStack(),
            companion.getOffHandStack(),
            companion.getEquippedStack(net.minecraft.entity.EquipmentSlot.HEAD),
            companion.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST),
            companion.getEquippedStack(net.minecraft.entity.EquipmentSlot.LEGS),
            companion.getEquippedStack(net.minecraft.entity.EquipmentSlot.FEET)
        )) {
            score += materialScore(stack);
        }
        return score;
    }

    public int evaluateFoodSecurity(CompanionEntity companion) {
        if (companion == null) {
            return 0;
        }
        Map<String, Integer> inventory = companion.getInventoryController().snapshotStoredItemCounts();
        int cooked = sumMatching(inventory, "bread", "baked_potato", "cooked_beef", "cooked_porkchop", "cooked_chicken", "golden_carrot");
        int raw = sumMatching(inventory, "beef", "porkchop", "chicken", "potato", "carrot", "wheat");
        int foodLevel = companion.getFoodLevel();
        int score = Math.min(100, cooked * 4 + raw * 2 + foodLevel * 3);
        if (inventory.containsKey("bucket")) {
            score += 4;
        }
        return Math.max(0, Math.min(100, score));
    }

    public int evaluateBaseSafety(CompanionEntity companion) {
        if (companion == null || companion.getPerceptionSnapshot() == null) {
            return 0;
        }
        List<String> blocks = companion.getPerceptionSnapshot().nearbyInteractableBlocks();
        int score = 0;
        if (matchesBlock(blocks, "bed")) {
            score += 25;
        }
        if (matchesBlock(blocks, "chest") || matchesBlock(blocks, "barrel")) {
            score += 20;
        }
        if (matchesBlock(blocks, "furnace") || matchesBlock(blocks, "blast_furnace")) {
            score += 15;
        }
        if (matchesBlock(blocks, "torch") || matchesBlock(blocks, "lantern")) {
            score += 20;
        }
        if (matchesBlock(blocks, "oak_fence") || matchesBlock(blocks, "spruce_fence")) {
            score += 10;
        }
        if (companion.getPerceptionSnapshot().nearbyHostileCount() == 0) {
            score += 10;
        }
        return Math.max(0, Math.min(100, score));
    }

    public Map<String, String> snapshot() {
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("survival_stage", normalize(this.currentStage));
        snapshot.put("survival_stage_event", this.lastAdvanceCode);
        snapshot.put("survival_gear_score", String.valueOf(this.lastGearScore));
        snapshot.put("survival_food_security", String.valueOf(this.lastFoodSecurity));
        snapshot.put("survival_base_safety", String.valueOf(this.lastBaseSafety));
        return Map.copyOf(snapshot);
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putString("SurvivalStage", this.currentStage.name());
        nbt.putString("SurvivalStageEvent", this.lastAdvanceCode);
        nbt.putInt("SurvivalGearScore", this.lastGearScore);
        nbt.putInt("SurvivalFoodSecurity", this.lastFoodSecurity);
        nbt.putInt("SurvivalBaseSafety", this.lastBaseSafety);
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        try {
            this.currentStage = Stage.valueOf(nbt.getString("SurvivalStage"));
        } catch (IllegalArgumentException ignored) {
            this.currentStage = Stage.NAKED;
        }
        this.lastAdvanceCode = nbt.getString("SurvivalStageEvent");
        this.lastGearScore = nbt.getInt("SurvivalGearScore");
        this.lastFoodSecurity = nbt.getInt("SurvivalFoodSecurity");
        this.lastBaseSafety = nbt.getInt("SurvivalBaseSafety");
    }

    public Stage currentStage() {
        return this.currentStage;
    }

    private CurriculumGoal goal(String description, SkillRegistry.SkillCategory category, int difficulty, List<String> required, List<String> rewards) {
        return new CurriculumGoal(description, category, difficulty, required, rewards, CurriculumGoal.GoalStatus.PENDING);
    }

    private static boolean matchesBlock(List<String> blocks, String token) {
        if (blocks == null || token == null || token.isBlank()) {
            return false;
        }
        for (String block : blocks) {
            if (block != null && block.toLowerCase(Locale.ROOT).contains(token)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasAny(CompanionEntity companion, String... itemIds) {
        if (companion == null || itemIds == null) {
            return false;
        }
        Map<String, Integer> inventory = companion.getInventoryController().snapshotStoredItemCounts();
        for (String itemId : itemIds) {
            if (inventory.getOrDefault(itemId, 0) > 0) {
                return true;
            }
        }
        return false;
    }

    private static int sumMatching(Map<String, Integer> inventory, String... itemIds) {
        int total = 0;
        if (inventory == null || itemIds == null) {
            return 0;
        }
        for (String itemId : itemIds) {
            total += inventory.getOrDefault(itemId, 0);
        }
        return total;
    }

    private static int materialScore(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        if (stack.isOf(Items.NETHERITE_SWORD) || stack.isOf(Items.NETHERITE_PICKAXE) || stack.isOf(Items.NETHERITE_CHESTPLATE) || stack.isOf(Items.NETHERITE_HELMET) || stack.isOf(Items.NETHERITE_LEGGINGS) || stack.isOf(Items.NETHERITE_BOOTS)) {
            return 5 + EnchantmentHelper.getEnchantments(stack).getEnchantmentEntries().size();
        }
        if (stack.isOf(Items.DIAMOND_SWORD) || stack.isOf(Items.DIAMOND_PICKAXE) || stack.isOf(Items.DIAMOND_CHESTPLATE) || stack.isOf(Items.DIAMOND_HELMET) || stack.isOf(Items.DIAMOND_LEGGINGS) || stack.isOf(Items.DIAMOND_BOOTS)) {
            return 4 + EnchantmentHelper.getEnchantments(stack).getEnchantmentEntries().size();
        }
        if (stack.isOf(Items.IRON_SWORD) || stack.isOf(Items.IRON_PICKAXE) || stack.isOf(Items.IRON_CHESTPLATE) || stack.isOf(Items.IRON_HELMET) || stack.isOf(Items.IRON_LEGGINGS) || stack.isOf(Items.IRON_BOOTS) || stack.isOf(Items.SHIELD)) {
            return 3 + EnchantmentHelper.getEnchantments(stack).getEnchantmentEntries().size();
        }
        if (stack.isOf(Items.STONE_SWORD) || stack.isOf(Items.STONE_PICKAXE) || stack.isOf(Items.STONE_AXE)) {
            return 2;
        }
        if (stack.isOf(Items.WOODEN_SWORD) || stack.isOf(Items.WOODEN_PICKAXE) || stack.isOf(Items.WOODEN_AXE)) {
            return 1;
        }
        return 0;
    }

    private static String normalize(Stage stage) {
        return (stage == null ? Stage.NAKED : stage).name().toLowerCase(Locale.ROOT);
    }
}
