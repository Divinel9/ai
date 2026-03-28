package dev.aicompanion.mod.skill.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.AxeItem;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MiningToolItem;
import net.minecraft.item.SwordItem;
import net.minecraft.item.TridentItem;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Equips the best weapon/armor/tool from the companion inventory.
 * - Weapon scoring based on enemy type (bow for creeper/ghast, sword for melee)
 * - Armor scoring by material tier (netherite > diamond > iron > ...)
 * - Tool scoring for mining (isSuitableFor + getMiningSpeedMultiplier)
 * - Low durability warning/swap (threshold 10%)
 */
public final class EquipBestWeaponSkill implements Skill {

    private static final double LOW_DURABILITY_THRESHOLD = 0.10D;

    private String context; // "combat", "mining", "armor", or null (general)

    public EquipBestWeaponSkill() {
        this(null);
    }

    public EquipBestWeaponSkill(String context) {
        this.context = context;
    }

    @Override
    public String name() {
        return "equip_best_weapon";
    }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("equip_best_weapon")
            .controls(ControlLane.HAND)
            .timeoutTicks(60)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        // Read context override from args (e.g. "combat", "mining", "armor")
        if (ctx != null && ctx.args() != null) {
            JsonObject args = ctx.args();
            if (args.has("context")) {
                String ctxOverride = args.get("context").getAsString();
                if (ctxOverride != null && !ctxOverride.isBlank()) {
                    this.context = ctxOverride;
                }
            } else if (args.has("type")) {
                String typeOverride = args.get("type").getAsString();
                if (typeOverride != null && !typeOverride.isBlank()) {
                    this.context = typeOverride;
                }
            }
        }
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof net.minecraft.server.world.ServerWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }
        if (companion.getInventoryController() == null) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_inventory", false);
        }

        // Check current weapon durability first
        ItemStack mainHand = companion.getStackInHand(Hand.MAIN_HAND);
        if (!mainHand.isEmpty() && isLowDurability(mainHand)) {
            // Stash the worn weapon and find a replacement
            companion.getInventoryController().returnStack(mainHand.copy());
            companion.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            mainHand = ItemStack.EMPTY;
        }

        // Determine what to equip based on context
        if ("armor".equals(this.context)) {
            return equipBestArmor(companion);
        }

        if ("mining".equals(this.context)) {
            return equipBestTool(companion);
        }

        // Default: equip best weapon for combat
        return equipBestWeapon(companion, mainHand);
    }

    // ═══════════════════════════════════════════════════════════
    //  Weapon selection (combat)
    // ═══════════════════════════════════════════════════════════

    private SkillResult equipBestWeapon(CompanionEntity companion, ItemStack currentMainHand) {
        // Receipt: 장착 전 메인핸드 기록
        String beforeItem = currentMainHand.isEmpty()
            ? "empty"
            : Registries.ITEM.getId(currentMainHand.getItem()).getPath();

        // Already holding a good weapon with durability? Done.
        if (!currentMainHand.isEmpty() && isWeapon(currentMainHand) && !isLowDurability(currentMainHand)) {
            return SkillResult.success("already equipped: " + beforeItem);
        }

        // Scan inventory for weapons and score them
        List<ScoredItem> candidates = new ArrayList<>();
        String enemyHint = this.context != null ? this.context : "combat";

        var inventory = companion.getCompanionInventory();
        if (inventory == null) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_inventory", false);
        }
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty() || !isWeapon(stack)) continue;
            if (isLowDurability(stack)) continue;

            int score = scoreWeapon(stack, enemyHint);
            candidates.add(new ScoredItem(slot, stack, score));
        }

        if (candidates.isEmpty()) {
            return SkillResult.failed(FailureCode.NO_ITEM, "no_weapon_available", true);
        }

        // Pick highest-scoring weapon
        ScoredItem best = candidates.stream()
            .max(Comparator.comparingInt(s -> s.score))
            .orElse(candidates.getFirst());

        // Swap: stash current hand item, equip new weapon
        if (!currentMainHand.isEmpty()) {
            companion.getInventoryController().returnStack(currentMainHand.copy());
        }

        List<ItemStack> extracted = companion.getInventoryController().extractMatchingStacks(
            best.stack.getItem().toString(), 1);

        if (extracted.isEmpty()) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "extract_failed", false);
        }

        companion.equipStack(EquipmentSlot.MAINHAND, extracted.getFirst().copy());
        String afterItem = Registries.ITEM.getId(extracted.getFirst().getItem()).getPath();
        return SkillResult.success("equipped: " + afterItem
            + " (이전: " + beforeItem + " -> 이후: " + afterItem + ")");
    }

    /**
     * Score a weapon based on enemy type.
     * Higher score = better match.
     */
    private int scoreWeapon(ItemStack stack, String enemyHint) {
        String name = stack.getItem().toString().toLowerCase();
        String target = enemyHint == null ? "" : enemyHint.toLowerCase();

        // Creeper/ghast: prefer ranged
        if (target.contains("creeper") || target.contains("ghast") || target.contains("phantom")) {
            if (name.contains("bow")) return 95;
            if (name.contains("crossbow")) return 90;
            if (name.contains("sword")) return 40;
        }

        // Undead (zombie, skeleton): axe is effective
        if (target.contains("zombie") || target.contains("skeleton") || target.contains("undead")) {
            if (name.contains("axe") && !name.contains("pickaxe")) return 100;
            if (name.contains("bow")) return 60;
        }

        // Spider: sword preferred
        if (target.contains("spider")) {
            if (name.contains("sword")) return 100;
        }

        // Ranged mobs: bow counters
        if (target.contains("blaze") || target.contains("witch")) {
            if (name.contains("bow")) return 100;
        }

        // Armored targets: axe
        if (target.contains("armored")) {
            if (name.contains("axe") && !name.contains("pickaxe")) return 90;
        }

        // Material tier bonus
        int tierBonus = materialTier(name);

        // Base weapon type scores
        if (name.contains("sword")) return 80 + tierBonus;
        if (name.contains("axe") && !name.contains("pickaxe")) return 70 + tierBonus;
        if (name.contains("bow")) return 60;
        if (name.contains("crossbow")) return 55;
        if (name.contains("trident")) return 75 + tierBonus;

        return 10;
    }

    // ═══════════════════════════════════════════════════════════
    //  Armor equipping by material tier
    // ═══════════════════════════════════════════════════════════

    private SkillResult equipBestArmor(CompanionEntity companion) {
        boolean equipped = false;
        StringBuilder receipt = new StringBuilder();

        for (EquipmentSlot armorSlot : new EquipmentSlot[]{
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        }) {
            ItemStack current = companion.getEquippedStack(armorSlot);
            String slotFilter = armorSlotFilter(armorSlot);

            ItemStack best = findBestArmorPiece(companion, slotFilter);
            if (best.isEmpty()) continue;

            double currentScore = scoreArmor(current);
            double bestScore = scoreArmor(best);

            if (bestScore > currentScore) {
                String beforeArmor = current.isEmpty()
                    ? "empty"
                    : Registries.ITEM.getId(current.getItem()).getPath();
                // Stash current piece
                if (!current.isEmpty()) {
                    companion.getInventoryController().returnStack(current.copy());
                }
                // Extract and equip
                List<ItemStack> extracted = companion.getInventoryController().extractMatchingStacks(
                    best.getItem().toString(), 1);
                if (!extracted.isEmpty()) {
                    companion.equipStack(armorSlot, extracted.getFirst().copy());
                    String afterArmor = Registries.ITEM.getId(extracted.getFirst().getItem()).getPath();
                    equipped = true;
                    if (!receipt.isEmpty()) receipt.append(", ");
                    receipt.append(armorSlot.getName()).append(": ")
                        .append(beforeArmor).append("->").append(afterArmor);
                }
            }
        }

        return equipped
            ? SkillResult.success("armor_upgraded (" + receipt + ")")
            : SkillResult.success("armor_optimal");
    }

    private ItemStack findBestArmorPiece(CompanionEntity companion, String slotFilter) {
        ItemStack best = ItemStack.EMPTY;
        double bestScore = 0.0D;

        var inventory = companion.getCompanionInventory();
        if (inventory == null) return ItemStack.EMPTY;
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty()) continue;

            String name = stack.getItem().toString().toLowerCase();
            if (!name.contains(slotFilter)) continue;
            if (isLowDurability(stack)) continue;

            double score = scoreArmor(stack);
            if (score > bestScore) {
                bestScore = score;
                best = stack;
            }
        }
        return best;
    }

    /**
     * Score armor by material tier + durability.
     */
    private double scoreArmor(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0.0D;
        String name = stack.getItem().toString().toLowerCase();

        double defense = armorDefense(name);
        double durability = remainingDurability(stack);

        return defense * 1.0D + durability * 0.3D;
    }

    private static double armorDefense(String name) {
        if (name.contains("netherite")) return 10.0D;
        if (name.contains("diamond")) return 8.0D;
        if (name.contains("iron")) return 6.0D;
        if (name.contains("gold")) return 4.0D;
        if (name.contains("chainmail")) return 3.0D;
        if (name.contains("leather")) return 2.0D;
        return 1.0D;
    }

    private static String armorSlotFilter(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> "helmet";
            case CHEST -> "chestplate";
            case LEGS -> "leggings";
            case FEET -> "boots";
            default -> "";
        };
    }

    // ═══════════════════════════════════════════════════════════
    //  Tool selection (mining)
    // ═══════════════════════════════════════════════════════════

    private SkillResult equipBestTool(CompanionEntity companion) {
        ItemStack currentMainHand = companion.getStackInHand(Hand.MAIN_HAND);
        String beforeTool = currentMainHand.isEmpty()
            ? "empty"
            : Registries.ITEM.getId(currentMainHand.getItem()).getPath();

        if (!currentMainHand.isEmpty() && currentMainHand.getItem() instanceof MiningToolItem
            && !isLowDurability(currentMainHand)) {
            return SkillResult.success("tool_already_equipped: " + beforeTool);
        }

        ItemStack bestTool = ItemStack.EMPTY;
        int bestScore = 0;

        var inventory = companion.getCompanionInventory();
        if (inventory == null) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_inventory", false);
        }
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty()) continue;
            if (!(stack.getItem() instanceof MiningToolItem)) continue;
            if (isLowDurability(stack)) continue;

            int score = materialTier(stack.getItem().toString().toLowerCase()) + 10;
            if (score > bestScore) {
                bestScore = score;
                bestTool = stack;
            }
        }

        if (bestTool.isEmpty()) {
            return SkillResult.failed(FailureCode.NO_ITEM, "no_tool_available", true);
        }

        if (!currentMainHand.isEmpty()) {
            companion.getInventoryController().returnStack(currentMainHand.copy());
        }

        List<ItemStack> extracted = companion.getInventoryController().extractMatchingStacks(
            bestTool.getItem().toString(), 1);
        if (extracted.isEmpty()) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "extract_failed", false);
        }

        companion.equipStack(EquipmentSlot.MAINHAND, extracted.getFirst().copy());
        String afterTool = Registries.ITEM.getId(extracted.getFirst().getItem()).getPath();
        return SkillResult.success("tool_equipped: " + afterTool
            + " (이전: " + beforeTool + " -> 이후: " + afterTool + ")");
    }

    // ═══════════════════════════════════════════════════════════
    //  Utility
    // ═══════════════════════════════════════════════════════════

    private static boolean isWeapon(ItemStack stack) {
        return stack.getItem() instanceof SwordItem
            || stack.getItem() instanceof AxeItem
            || stack.getItem() instanceof BowItem
            || stack.getItem() instanceof CrossbowItem
            || stack.getItem() instanceof TridentItem;
    }

    private static boolean isLowDurability(ItemStack stack) {
        if (stack == null || stack.isEmpty() || stack.getMaxDamage() <= 0) return false;
        return remainingDurability(stack) <= LOW_DURABILITY_THRESHOLD;
    }

    private static double remainingDurability(ItemStack stack) {
        if (stack == null || stack.getMaxDamage() <= 0) return 1.0D;
        return 1.0D - (stack.getDamage() / (double) stack.getMaxDamage());
    }

    private static int materialTier(String name) {
        if (name.contains("netherite")) return 20;
        if (name.contains("diamond")) return 15;
        if (name.contains("iron")) return 10;
        if (name.contains("gold")) return 5;
        if (name.contains("stone")) return 3;
        if (name.contains("wood")) return 1;
        return 0;
    }

    private record ScoredItem(int slot, ItemStack stack, int score) {}
}
