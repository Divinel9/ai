package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Locale;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/**
 * Fishing controller with actual Minecraft API calls.
 * Equips rod, casts, waits for bite, reels in, tracks stats.
 */
public final class UtilityFishingController {
    private static final int WATER_SEARCH_RADIUS = 12;
    private static final int WATER_SEARCH_HEIGHT = 3;
    private static final double APPROACH_DISTANCE_SQ = 9.0;
    private static final double APPROACH_SPEED = 1.0;
    private static final long BASE_BITE_DELAY = 120L;
    private static final long MAX_BITE_DELAY = 300L;
    private static final long CAST_TIMEOUT = 400L;
    private static final int SESSION_TIMEOUT_TICKS = 1200;

    enum State { IDLE, EQUIPPING, APPROACHING, CASTING, WAITING, REELING }

    private State state = State.IDLE;
    private BlockPos waterPos;
    private long castTick;
    private long biteDelay;
    private int totalCasts;
    private int totalCatches;
    private int totalTreasures;
    private int totalJunk;
    private int ticksSinceStart;

    public String tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return "fishing:error:null_entity";
        }
        try {
            ticksSinceStart++;
            if (ticksSinceStart > SESSION_TIMEOUT_TICKS) {
                String result = "fishing:timeout:catches=" + totalCatches + ":casts=" + totalCasts;
                reset();
                return result;
            }

            if (!(companion.getWorld() instanceof ServerWorld world)) {
                return "fishing:error:not_server";
            }
            long currentTick = world.getTime();

            return switch (state) {
                case IDLE -> tickIdle(companion);
                case EQUIPPING -> tickEquip(companion);
                case APPROACHING -> tickApproach(companion);
                case CASTING -> tickCast(companion, currentTick);
                case WAITING -> tickWait(companion, currentTick);
                case REELING -> tickReel(companion, currentTick);
            };
        } catch (Exception e) {
            reset();
            return "fishing:error:exception=" + e.getClass().getSimpleName();
        }
    }

    private String tickIdle(CompanionEntity companion) {
        waterPos = findFishableWater(companion);
        if (waterPos == null) {
            reset();
            return "fishing:no_water";
        }
        state = State.EQUIPPING;
        return "fishing:found_water:pos=" + formatPos(waterPos);
    }

    private String tickEquip(CompanionEntity companion) {
        if (hasFishingRodEquipped(companion)) {
            state = State.APPROACHING;
            return "fishing:rod_equipped";
        }
        boolean equipped = equipFishingRod(companion);
        if (!equipped) {
            reset();
            return "fishing:no_rod";
        }
        state = State.APPROACHING;
        return "fishing:rod_equipped";
    }

    private String tickApproach(CompanionEntity companion) {
        if (waterPos == null) {
            reset();
            return "fishing:lost_target";
        }
        double distSq = companion.getBlockPos().getSquaredDistance(waterPos);
        if (distSq > APPROACH_DISTANCE_SQ) {
            companion.getNavigation().startMovingTo(
                waterPos.getX() + 0.5,
                waterPos.getY(),
                waterPos.getZ() + 0.5,
                APPROACH_SPEED
            );
            return "fishing:approaching:dist=" + (int) Math.sqrt(distSq);
        }
        companion.getNavigation().stop();
        state = State.CASTING;
        return "fishing:arrived:pos=" + formatPos(waterPos);
    }

    private String tickCast(CompanionEntity companion, long currentTick) {
        if (!isFishableWater(companion, waterPos)) {
            reset();
            return "fishing:water_gone";
        }
        companion.getLookControl().lookAt(
            waterPos.getX() + 0.5,
            waterPos.getY() + 0.25,
            waterPos.getZ() + 0.5
        );
        companion.swingHand(Hand.MAIN_HAND);
        castTick = currentTick;
        biteDelay = calculateBiteDelay(companion, waterPos);
        totalCasts++;
        state = State.WAITING;
        return "fishing:cast:pos=" + formatPos(waterPos) + ":timeout=" + biteDelay;
    }

    private String tickWait(CompanionEntity companion, long currentTick) {
        long elapsed = currentTick - castTick;
        if (elapsed >= biteDelay) {
            state = State.REELING;
            return "fishing:bite:elapsed=" + elapsed;
        }
        if (elapsed > CAST_TIMEOUT) {
            state = State.CASTING;
            return "fishing:recast:no_bite:elapsed=" + elapsed;
        }
        companion.getLookControl().lookAt(
            waterPos.getX() + 0.5,
            waterPos.getY() + 0.25,
            waterPos.getZ() + 0.5
        );
        return "fishing:waiting:elapsed=" + elapsed + ":target=" + biteDelay;
    }

    private String tickReel(CompanionEntity companion, long currentTick) {
        companion.swingHand(Hand.MAIN_HAND);
        ItemStack catchStack = createCatch(companion, waterPos, currentTick);
        if (catchStack.isEmpty()) {
            state = State.CASTING;
            return "fishing:empty_reel";
        }

        String catchId = Registries.ITEM.getId(catchStack.getItem()).getPath();
        totalCatches++;
        boolean isTreasure = isTreasureItem(catchId);
        boolean isJunk = isJunkItem(catchId);
        if (isTreasure) {
            totalTreasures++;
        }
        if (isJunk) {
            totalJunk++;
        }

        if (companion.getInventoryController() != null) {
            companion.getInventoryController().add(catchStack);
        }
        state = State.CASTING;
        return "fishing:caught=" + catchId
            + ":count=" + catchStack.getCount()
            + ":total=" + totalCatches
            + ":treasure=" + isTreasure
            + ":junk=" + isJunk;
    }

    public void setWaterTarget(BlockPos pos) {
        this.waterPos = pos == null ? null : pos.toImmutable();
    }

    public String getStatsSummary() {
        return "fishing:stats:casts=" + totalCasts
            + ":catches=" + totalCatches
            + ":treasures=" + totalTreasures
            + ":junk=" + totalJunk;
    }

    public boolean isActive() {
        return state != State.IDLE;
    }

    public void reset() {
        state = State.IDLE;
        waterPos = null;
        castTick = 0;
        biteDelay = 0;
        ticksSinceStart = 0;
    }

    public BlockPos findFishableWater(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return null;
        }
        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(
                center.add(-WATER_SEARCH_RADIUS, -WATER_SEARCH_HEIGHT, -WATER_SEARCH_RADIUS),
                center.add(WATER_SEARCH_RADIUS, WATER_SEARCH_HEIGHT, WATER_SEARCH_RADIUS))) {
            if (isFishableWater(companion, pos)) {
                double dist = center.getSquaredDistance(pos);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = pos.toImmutable();
                }
            }
        }
        return best;
    }

    private boolean isFishableWater(CompanionEntity companion, BlockPos pos) {
        if (companion == null || companion.getWorld() == null || pos == null) {
            return false;
        }
        return companion.getWorld().getBlockState(pos).isOf(Blocks.WATER)
            && companion.getWorld().getBlockState(pos.up()).isAir();
    }

    private boolean hasFishingRodEquipped(CompanionEntity companion) {
        ItemStack mainhand = companion.getEquippedStack(EquipmentSlot.MAINHAND);
        return !mainhand.isEmpty()
            && Registries.ITEM.getId(mainhand.getItem()).getPath().contains("fishing_rod");
    }

    private boolean equipFishingRod(CompanionEntity companion) {
        if (companion.getInventoryController() == null) {
            return false;
        }
        if (companion.getInventoryController().countMatchingTarget("fishing_rod") <= 0) {
            return false;
        }
        java.util.List<ItemStack> rods = companion.getInventoryController().extractMatchingStacks("fishing_rod", 1);
        if (rods.isEmpty()) {
            return false;
        }
        companion.equipStack(EquipmentSlot.MAINHAND, rods.get(0));
        return true;
    }

    private long calculateBiteDelay(CompanionEntity companion, BlockPos water) {
        long base = BASE_BITE_DELAY + Math.floorMod(
            (long) water.getX() * 11L + (long) water.getY() * 7L + (long) water.getZ() * 13L, 160L);
        if (companion.getWorld().isRaining()) {
            base -= 20L;
        }
        if (companion.getWorld().isThundering()) {
            base -= 30L;
        }
        return Math.max(40L, Math.min(MAX_BITE_DELAY, base));
    }

    private ItemStack createCatch(CompanionEntity companion, BlockPos water, long currentTick) {
        int safeCount = companion.getWorld().isRaining() ? 2 : 1;
        int roll = Math.floorMod((int) (currentTick + water.asLong() + companion.getId() * 31L), 100);
        if (roll >= 94) {
            return switch (Math.floorMod((int) (currentTick + companion.getId()), 3)) {
                case 0 -> new ItemStack(Items.NAME_TAG);
                case 1 -> new ItemStack(Items.NAUTILUS_SHELL);
                default -> new ItemStack(Items.ENCHANTED_BOOK);
            };
        }
        if (roll >= 82) {
            return switch (Math.floorMod((int) (currentTick + water.getX()), 3)) {
                case 0 -> new ItemStack(Items.BOWL);
                case 1 -> new ItemStack(Items.LEATHER);
                default -> new ItemStack(Items.STICK);
            };
        }
        return switch (Math.floorMod((int) (currentTick + water.getZ()), 4)) {
            case 0 -> new ItemStack(Items.COD, safeCount);
            case 1 -> new ItemStack(Items.SALMON, safeCount);
            case 2 -> new ItemStack(Items.TROPICAL_FISH, 1);
            default -> new ItemStack(Items.PUFFERFISH, 1);
        };
    }

    private boolean isTreasureItem(String itemId) {
        return "name_tag".equals(itemId) || "nautilus_shell".equals(itemId)
            || "enchanted_book".equals(itemId) || "saddle".equals(itemId);
    }

    private boolean isJunkItem(String itemId) {
        return "bowl".equals(itemId) || "leather".equals(itemId)
            || "stick".equals(itemId) || "string".equals(itemId);
    }

    public String emitCode(String status, int catches, int casts) {
        return "fishing:status=" + normalize(status)
            + ":catches=" + Math.max(0, catches)
            + ":casts=" + Math.max(0, casts);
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
