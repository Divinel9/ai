package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.ownership.OwnershipService;
import net.minecraft.server.network.ServerPlayerEntity;

public final class CompanionLocator {
    private CompanionLocator() {
    }

    public static CompanionEntity findOwnedCompanion(ServerPlayerEntity player) {
        return OwnershipService.INSTANCE.findCompanionFor(player);
    }

    public static String locateStatus(ServerPlayerEntity player) {
        CompanionEntity companion = findOwnedCompanion(player);
        if (companion == null) {
            return "dialogue:locator:none";
        }
        double distance = player == null ? 0.0D : companion.squaredDistanceTo(player);
        return distance <= 64.0D ? "dialogue:locator:near" : "dialogue:locator:far";
    }
}
