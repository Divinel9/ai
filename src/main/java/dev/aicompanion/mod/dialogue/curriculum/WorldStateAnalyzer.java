package dev.aicompanion.mod.dialogue.curriculum;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

public final class WorldStateAnalyzer {
    public WorldState analyze(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return new WorldState("", 0L, List.of(), "", "", 0.0D, Map.of());
        }
        List<String> nearbyEnemies = companion.getWorld().getEntitiesByClass(HostileEntity.class, companion.getBoundingBox().expand(16.0D), hostile -> hostile.isAlive()).stream()
            .map(hostile -> Registries.ENTITY_TYPE.getId(hostile.getType()).getPath())
            .distinct()
            .toList();
        Map<String, Integer> resources = new LinkedHashMap<>();
        if (companion.getInventoryController() != null) {
            resources.putAll(companion.getInventoryController().snapshotStoredItemCounts());
        }
        String equipmentTier = companion.getMainHandStack().isEmpty() ? "empty" : Registries.ITEM.getId(companion.getMainHandStack().getItem()).getPath();
        String inventoryQuality = resources.isEmpty() ? "poor" : resources.size() >= 8 ? "rich" : "stable";
        String biome = companion.getWorld().getBiome(companion.getBlockPos()).getKey().map(key -> key.getValue().getPath()).orElse("");
        return new WorldState(
            biome,
            companion.getWorld().getTimeOfDay(),
            nearbyEnemies,
            inventoryQuality,
            equipmentTier,
            companion.getHealth(),
            resources
        );
    }
}
