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
