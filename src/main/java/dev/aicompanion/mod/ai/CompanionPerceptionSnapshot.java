package dev.aicompanion.mod.ai;

import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;

public record CompanionPerceptionSnapshot(
    List<String> nearbyEntities,
    List<String> nearbyInteractableBlocks,
    int nearbyHostileCount,
    int nearbyPassiveCount,
    int nearbyVillagerCount,
    int nearbyDroppedItemCount,
    int nearbyHazardBlocks,
    int nearbyCropBlocks,
    int nearbyFarmlandBlocks,
    int nearbyContainerBlocks,
    int nearbyWorkstationBlocks,
    String weather,
    boolean isNight,
    float companionHealth,
    int companionFoodLevel,
    double ownerDistance,
    boolean ownerVisible,
    Optional<PlayerStateSnapshot> playerState,
    Optional<BlockPos> nearestCropPos,
    Optional<BlockPos> nearestContainerPos,
    Optional<BlockPos> nearestWorkstationPos,
    Optional<BlockPos> nearestHazardPos,
    Optional<BlockPos> nearestPassiveAnimalPos,
    Optional<BlockPos> nearestDroppedItemPos,
    BlockPos anchorPos
) {
    public boolean isCompanionLowHealth() {
        return this.companionHealth <= 8.0F;
    }

    public boolean isCompanionHungry() {
        return this.companionFoodLevel <= 8;
    }

    public boolean isOwnerFarAway() {
        return this.ownerDistance > 18.0D;
    }

    public boolean isDangerous() {
        return this.nearbyHostileCount > 0 || this.nearbyHazardBlocks > 2;
    }

    public boolean isCriticallyDangerous() {
        return this.nearbyHostileCount >= 3 || (isCompanionLowHealth() && this.nearbyHostileCount > 0);
    }

    public boolean hasNearbyResources() {
        return this.nearbyDroppedItemCount > 0 || this.nearbyCropBlocks > 0;
    }

    public boolean isStormy() {
        return "thunder".equalsIgnoreCase(this.weather);
    }

    public int dangerLevel() {
        int level = 0;
        level += this.nearbyHazardBlocks;
        if (isCompanionLowHealth()) level += 3;
        if (isNight()) level += 1;
        if (isStormy()) level += 1;
        return level;
    }

    public static CompanionPerceptionSnapshot empty() {
        return new CompanionPerceptionSnapshot(
            List.of(),
            List.of(),
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            "clear",
            false,
            20.0F,
            20,
            0.0D,
            false,
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            BlockPos.ORIGIN
        );
    }
}
