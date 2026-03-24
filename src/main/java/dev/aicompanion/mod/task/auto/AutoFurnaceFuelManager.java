package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class AutoFurnaceFuelManager {
    public static final int FUEL_LOW_THRESHOLD = 1;
    private static final Map<String, ItemStack> FUEL_PRIORITY = createFuelPriority();

    public boolean shouldRefuel(ServerWorld world, BlockPos furnacePos) {
        if (world == null || furnacePos == null || !(world.getBlockState(furnacePos).getBlock() instanceof AbstractFurnaceBlock)) {
            return false;
        }
        BlockEntity blockEntity = world.getBlockEntity(furnacePos);
        if (!(blockEntity instanceof Inventory inventory) || inventory.size() < 2) {
            return true;
        }
        return inventory.getStack(1).getCount() <= FUEL_LOW_THRESHOLD;
    }

    public Optional<ItemStack> selectFuel(CompanionEntity companion) {
        if (companion == null || companion.getInventoryController() == null) {
            return Optional.empty();
        }
        for (Map.Entry<String, ItemStack> entry : FUEL_PRIORITY.entrySet()) {
            if (companion.getInventoryController().countMatchingTarget(entry.getKey()) > 0) {
                return Optional.of(entry.getValue().copy());
            }
        }
        return Optional.empty();
    }

    private static Map<String, ItemStack> createFuelPriority() {
        Map<String, ItemStack> priority = new LinkedHashMap<>();
        priority.put("coal", new ItemStack(Items.COAL));
        priority.put("charcoal", new ItemStack(Items.CHARCOAL));
        priority.put("lava_bucket", new ItemStack(Items.LAVA_BUCKET));
        priority.put("planks", new ItemStack(Items.OAK_PLANKS));
        return Map.copyOf(priority);
    }
}
