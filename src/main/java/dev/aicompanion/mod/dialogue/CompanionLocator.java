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
}
