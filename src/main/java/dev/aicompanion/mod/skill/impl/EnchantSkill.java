package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

import java.util.Locale;
import java.util.Optional;

/**
 * Finds an enchanting table, counts nearby bookshelves, checks lapis supply,
 * and enchants the currently held mainhand item.
 */
public final class EnchantSkill implements Skill {
    private static final int SCAN_RADIUS = 16;
    private static final int SCAN_HEIGHT = 4;
    private static final double REACH_SQ = 4.0D;
    private static final int BOOKSHELF_RANGE = 2;
    private static final int BOOKSHELF_MAX_EFFECTIVE = 15;
    private static final int SESSION_TIMEOUT = 600;

    private BlockPos tablePos;
    private State state = State.FIND_TABLE;
    private int ticksElapsed;

    private enum State {
        FIND_TABLE, APPROACH, ENCHANT
    }

    @Override
    public String name() { return "enchant"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("enchant")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(600)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        // V2 path: if ctx has a target position for the enchanting table, use it
        if (ctx != null && ctx.hasTargetPos() && this.tablePos == null && this.state == State.FIND_TABLE) {
            this.tablePos = ctx.targetPos();
            this.state = State.APPROACH;
        }
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        this.ticksElapsed++;
        if (this.ticksElapsed > SESSION_TIMEOUT) {
            return SkillResult.failed(FailureCode.TIMEOUT, "enchant_timeout", true);
        }

        return switch (this.state) {
            case FIND_TABLE -> {
                this.tablePos = findEnchantingTable(companion, serverWorld);
                if (this.tablePos == null) {
                    yield SkillResult.failed(FailureCode.NO_ITEM, "no_enchanting_table_found", true);
                }
                this.state = State.APPROACH;
                yield SkillResult.running("found enchanting table", 0.2f);
            }
            case APPROACH -> {
                double distSq = companion.squaredDistanceTo(
                    tablePos.getX() + 0.5, tablePos.getY(), tablePos.getZ() + 0.5);
                if (distSq > REACH_SQ) {
                    companion.getNavigation().startMovingTo(
                        tablePos.getX() + 0.5, tablePos.getY(), tablePos.getZ() + 0.5, 1.0);
                    yield SkillResult.running("moving to enchanting table", 0.4f);
                }
                companion.getNavigation().stop();
                this.state = State.ENCHANT;
                yield SkillResult.running("at enchanting table", 0.6f);
            }
            case ENCHANT -> {
                ItemStack mainhand = companion.getEquippedStack(EquipmentSlot.MAINHAND);
                if (mainhand.isEmpty()) {
                    yield SkillResult.failed(FailureCode.NO_ITEM, "no_item_equipped", true);
                }

                InventoryController inv = companion.getInventoryController();
                if (inv == null) {
                    yield SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_inventory", false);
                }
                int lapisCount = inv.countMatchingTarget("lapis_lazuli");
                if (lapisCount < 1) {
                    yield SkillResult.failed(FailureCode.NO_ITEM, "no_lapis_lazuli", true);
                }

                int bookshelves = countBookshelves(serverWorld, tablePos);
                int xpLevel = companion.getExperienceSystem().getLevel();
                int enchantSlot = selectSlot(xpLevel, bookshelves);
                String itemId = Registries.ITEM.getId(mainhand.getItem()).getPath();
                String enchantId = suggestEnchantment(itemId, xpLevel);

                // Required lapis = slot + 1
                int lapisRequired = enchantSlot + 1;
                if (lapisCount < lapisRequired) {
                    yield SkillResult.failed(FailureCode.NO_ITEM, "청금석 필요: " + lapisRequired + "개, 보유: " + lapisCount + "개", true);
                }

                // Required levels
                int levelRequired = switch (enchantSlot) {
                    case 0 -> 1;
                    case 1 -> 8;
                    default -> 30;
                };
                if (xpLevel < levelRequired) {
                    yield SkillResult.failed(FailureCode.PRECONDITION_FAILED, "경험치 필요: " + levelRequired + "레벨, 보유: " + xpLevel + "레벨", false);
                }

                // Consume resources
                inv.consume(Items.LAPIS_LAZULI, lapisRequired);
                companion.getExperienceSystem().spendLevels(levelRequired);
                companion.getLookControl().lookAt(
                    tablePos.getX() + 0.5, tablePos.getY() + 1.0, tablePos.getZ() + 0.5);
                companion.swingHand(Hand.MAIN_HAND);

                // Apply actual enchantment to the item
                RegistryKey<Enchantment> enchKey = selectEnchantmentKey(itemId, xpLevel);
                boolean enchantApplied = false;
                if (enchKey != null) {
                    Optional<RegistryEntry.Reference<Enchantment>> entryOpt =
                        serverWorld.getRegistryManager()
                            .getOrThrow(net.minecraft.registry.RegistryKeys.ENCHANTMENT)
                            .getOptional(enchKey);
                    if (entryOpt.isPresent()) {
                        RegistryEntry<Enchantment> enchEntry = entryOpt.get();
                        int existingLevel = EnchantmentHelper.getLevel(enchEntry, mainhand);
                        int newLevel = Math.min(existingLevel + 1, enchEntry.value().getMaxLevel());
                        final int applyLevel = newLevel;
                        EnchantmentHelper.apply(mainhand, builder -> builder.set(enchEntry, applyLevel));
                        enchantApplied = true;
                        enchantId = enchKey.getValue().getPath() + "_" + applyLevel;
                    }
                }

                yield SkillResult.success("enchanted " + itemId + " with " + enchantId
                    + " (slot=" + enchantSlot + ", bookshelves=" + bookshelves
                    + ", applied=" + enchantApplied + ")");
            }
        };
    }

    @Override
    public void cancel() {
        this.tablePos = null;
        this.state = State.FIND_TABLE;
        this.ticksElapsed = 0;
    }

    private BlockPos findEnchantingTable(CompanionEntity companion, ServerWorld world) {
        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(
                center.add(-SCAN_RADIUS, -SCAN_HEIGHT, -SCAN_RADIUS),
                center.add(SCAN_RADIUS, SCAN_HEIGHT, SCAN_RADIUS))) {
            if (world.getBlockState(pos).isOf(Blocks.ENCHANTING_TABLE)) {
                double dist = center.getSquaredDistance(pos);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = pos.toImmutable();
                }
            }
        }
        return best;
    }

    private int countBookshelves(ServerWorld world, BlockPos tablePos) {
        int count = 0;
        for (BlockPos pos : BlockPos.iterate(
                tablePos.add(-BOOKSHELF_RANGE, 0, -BOOKSHELF_RANGE),
                tablePos.add(BOOKSHELF_RANGE, 1, BOOKSHELF_RANGE))) {
            if (!pos.equals(tablePos) && world.getBlockState(pos).isOf(Blocks.BOOKSHELF)) {
                count++;
            }
        }
        return Math.min(BOOKSHELF_MAX_EFFECTIVE, count);
    }

    private int selectSlot(int xpLevel, int bookshelves) {
        if (xpLevel >= 30 && bookshelves >= 15) return 2;
        if (xpLevel >= 8 && bookshelves >= 5) return 1;
        return 0;
    }

    private String suggestEnchantment(String itemType, int level) {
        String n = itemType.toLowerCase(Locale.ROOT);
        if (n.contains("pickaxe")) return level >= 20 ? "efficiency" : "unbreaking";
        if (n.contains("sword")) return level >= 20 ? "sharpness" : "looting";
        if (n.contains("bow")) return level >= 20 ? "power" : "infinity";
        if (n.contains("helmet") || n.contains("chestplate") || n.contains("leggings") || n.contains("boots"))
            return "protection";
        if (n.contains("fishing_rod")) return "luck_of_the_sea";
        if (n.contains("trident")) return "loyalty";
        return "unbreaking";
    }

    /** Returns the RegistryKey of the enchantment to apply based on item type and XP level. */
    private RegistryKey<Enchantment> selectEnchantmentKey(String itemType, int level) {
        String n = itemType.toLowerCase(Locale.ROOT);
        if (n.contains("pickaxe") || n.contains("axe") || n.contains("shovel") || n.contains("hoe")) {
            return level >= 20 ? Enchantments.EFFICIENCY : Enchantments.UNBREAKING;
        }
        if (n.contains("sword")) {
            return level >= 20 ? Enchantments.SHARPNESS : Enchantments.UNBREAKING;
        }
        if (n.contains("bow")) {
            return level >= 20 ? Enchantments.POWER : Enchantments.UNBREAKING;
        }
        if (n.contains("helmet") || n.contains("chestplate") || n.contains("leggings") || n.contains("boots")) {
            return Enchantments.PROTECTION;
        }
        if (n.contains("fishing_rod")) {
            return Enchantments.LUCK_OF_THE_SEA;
        }
        if (n.contains("trident")) {
            return Enchantments.LOYALTY;
        }
        // Default: unbreaking works on most tools/weapons/armor
        return Enchantments.UNBREAKING;
    }
}
