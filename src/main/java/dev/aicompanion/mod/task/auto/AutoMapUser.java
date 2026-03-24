package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Optional;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

public final class AutoMapUser {
    public static final int MAP_USE_COOLDOWN_TICKS = 600;
    private static final String MAP_CENTER_X_KEY = "MapCenterX";
    private static final String MAP_CENTER_Z_KEY = "MapCenterZ";

    public boolean hasMap(CompanionEntity companion) {
        return companion != null
            && companion.getInventoryController() != null
            && companion.getInventoryController().countMatchingTarget("map") > 0;
    }

    public Optional<BlockPos> getMapCenter(ItemStack mapItem) {
        if (mapItem == null || mapItem.isEmpty()) {
            return Optional.empty();
        }
        NbtComponent customData = mapItem.get(DataComponentTypes.CUSTOM_DATA);
        if (customData == null) {
            return Optional.empty();
        }
        NbtCompound nbt = customData.copyNbt();
        if (!nbt.contains(MAP_CENTER_X_KEY) || !nbt.contains(MAP_CENTER_Z_KEY)) {
            return Optional.empty();
        }
        return Optional.of(new BlockPos(nbt.getInt(MAP_CENTER_X_KEY), 0, nbt.getInt(MAP_CENTER_Z_KEY)));
    }
}
