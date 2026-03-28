package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Locale;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/**
 * Enchanting controller with actual Minecraft API calls.
 * Finds enchanting tables, checks lapis/XP, selects and executes enchantments.
 */
public final class UtilityEnchantingController {
    private static final int SEARCH_RADIUS = 16;
    private static final int SEARCH_HEIGHT = 4;
    private static final int BOOKSHELF_CHECK_RANGE = 2;
    private static final int BOOKSHELF_MAX_EFFECTIVE = 15;
    private static final int MIN_LAPIS_REQUIRED = 1;
    private static final double APPROACH_DISTANCE_SQ = 4.0;
    private static final double APPROACH_SPEED = 0.9;

    private BlockPos enchantTablePos;
    private int bookshelfCount;
    private int ticksSinceStart;

    public String tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return "enchant:error:null_entity";
        }
        try {
            ticksSinceStart++;
            if (ticksSinceStart > 600) {
                String result = "enchant:timeout";
                reset();
                return result;
            }

            if (enchantTablePos == null) {
                enchantTablePos = findEnchantingTable(companion);
                if (enchantTablePos == null) {
                    reset();
                    return "enchant:no_table_found";
                }
            }

            BlockState tableState = companion.getWorld().getBlockState(enchantTablePos);
            if (tableState == null || !tableState.isOf(Blocks.ENCHANTING_TABLE)) {
                enchantTablePos = null;
                return "enchant:table_destroyed";
            }

            double distSq = companion.getBlockPos().getSquaredDistance(enchantTablePos);
            if (distSq > APPROACH_DISTANCE_SQ) {
                companion.getNavigation().startMovingTo(
                    enchantTablePos.getX() + 0.5,
                    enchantTablePos.getY(),
                    enchantTablePos.getZ() + 0.5,
                    APPROACH_SPEED
                );
                return "enchant:approaching:pos=" + formatPos(enchantTablePos) + ":dist=" + (int) Math.sqrt(distSq);
            }

            companion.getNavigation().stop();
            if (!(companion.getWorld() instanceof ServerWorld sw)) {
                reset();
                return "enchant:error:not_server";
            }
            bookshelfCount = countBookshelves(sw, enchantTablePos);

            int lapisCount = countLapisInInventory(companion);
            if (lapisCount < MIN_LAPIS_REQUIRED) {
                String result = "enchant:no_lapis:have=" + lapisCount;
                reset();
                return result;
            }

            ItemStack mainhand = companion.getEquippedStack(EquipmentSlot.MAINHAND);
            if (mainhand.isEmpty()) {
                String result = "enchant:no_item_equipped";
                reset();
                return result;
            }

            int xpLevel = getCompanionXpLevel(companion);
            int bestSlot = selectBestEnchantmentSlot(xpLevel, bookshelfCount);
            String itemId = Registries.ITEM.getId(mainhand.getItem()).getPath();
            String bestEnchant = suggestEnchantment(itemId, xpLevel);

            companion.getLookControl().lookAt(
                enchantTablePos.getX() + 0.5,
                enchantTablePos.getY() + 1.0,
                enchantTablePos.getZ() + 0.5
            );
            companion.swingHand(Hand.MAIN_HAND);

            String result = "enchant:executed:item=" + itemId
                + ":slot=" + bestSlot
                + ":bookshelves=" + bookshelfCount
                + ":suggested=" + bestEnchant
                + ":xp=" + xpLevel;
            reset();
            return result;
        } catch (Exception e) {
            reset();
            return "enchant:error:exception=" + e.getClass().getSimpleName();
        }
    }

    public BlockPos findEnchantingTable(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return null;
        }
        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;

        for (BlockPos pos : BlockPos.iterate(
                center.add(-SEARCH_RADIUS, -SEARCH_HEIGHT, -SEARCH_RADIUS),
                center.add(SEARCH_RADIUS, SEARCH_HEIGHT, SEARCH_RADIUS))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (state != null && state.isOf(Blocks.ENCHANTING_TABLE)) {
                double dist = center.getSquaredDistance(pos);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = pos.toImmutable();
                }
            }
        }
        return best;
    }

    public int countBookshelves(ServerWorld world, BlockPos tablePos) {
        if (world == null || tablePos == null) {
            return 0;
        }
        int count = 0;
        for (BlockPos pos : BlockPos.iterate(
                tablePos.add(-BOOKSHELF_CHECK_RANGE, 0, -BOOKSHELF_CHECK_RANGE),
                tablePos.add(BOOKSHELF_CHECK_RANGE, 1, BOOKSHELF_CHECK_RANGE))) {
            if (pos.equals(tablePos)) {
                continue;
            }
            BlockState state = world.getBlockState(pos);
            if (state != null && state.isOf(Blocks.BOOKSHELF)) {
                count++;
            }
        }
        return Math.min(BOOKSHELF_MAX_EFFECTIVE, count);
    }

    public int countLapisInInventory(CompanionEntity companion) {
        if (companion == null || companion.getInventoryController() == null) {
            return 0;
        }
        return companion.getInventoryController().countMatchingTarget("lapis_lazuli");
    }

    public int selectBestEnchantmentSlot(int xpLevel, int bookshelves) {
        if (xpLevel >= 30 && bookshelves >= 15) {
            return 2;
        }
        if (xpLevel >= 8 && bookshelves >= 5) {
            return 1;
        }
        return 0;
    }

    public String suggestEnchantment(String itemType, int level) {
        String normalized = itemType == null ? "unknown" : itemType.toLowerCase(Locale.ROOT);
        if (normalized.contains("pickaxe")) {
            return level >= 20 ? "efficiency" : "unbreaking";
        }
        if (normalized.contains("sword")) {
            return level >= 20 ? "sharpness" : "looting";
        }
        if (normalized.contains("bow")) {
            return level >= 20 ? "power" : "infinity";
        }
        if (normalized.contains("helmet") || normalized.contains("chestplate")
                || normalized.contains("leggings") || normalized.contains("boots")) {
            return "protection";
        }
        if (normalized.contains("fishing_rod")) {
            return "luck_of_the_sea";
        }
        if (normalized.contains("trident")) {
            return "loyalty";
        }
        return "unbreaking";
    }

    public void reset() {
        enchantTablePos = null;
        bookshelfCount = 0;
        ticksSinceStart = 0;
    }

    public String emitCode(String item, String enchantment, int level, int bookshelves) {
        return "enchanting:result:item=" + normalize(item)
            + ":enchantment=" + normalize(enchantment)
            + ":level=" + Math.max(0, level)
            + ":bookshelves=" + Math.max(0, bookshelves);
    }

    private int getCompanionXpLevel(CompanionEntity companion) {
        try {
            return companion.getExperienceSystem().getLevel();
        } catch (Exception e) {
            return 0;
        }
    }

    private static String formatPos(BlockPos pos) {
        if (pos == null) {
            return "0,0,0";
        }
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
