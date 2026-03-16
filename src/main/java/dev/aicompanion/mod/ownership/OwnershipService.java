package dev.aicompanion.mod.ownership;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.entity.ModEntities;
import java.util.UUID;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

public final class OwnershipService {
    public static final OwnershipService INSTANCE = new OwnershipService();

    private OwnershipService() {
    }

    public OwnershipPolicy policy(ServerWorld world) {
        return world.getGameRules().getBoolean(OwnershipRules.SHARED_OWNERSHIP) ? OwnershipPolicy.SHARED : OwnershipPolicy.PERSONAL;
    }

    public boolean replaceOnSummon(ServerWorld world) {
        return world.getGameRules().getBoolean(OwnershipRules.REPLACE_ON_SUMMON);
    }

    public CompanionEntity findCompanionFor(ServerPlayerEntity player) {
        var companions = player.getServerWorld().getEntitiesByType(
            ModEntities.COMPANION,
            entity -> player.getUuid().equals(entity.getOwnerUuid())
        );
        return companions.isEmpty() ? null : companions.getFirst();
    }

    public boolean canPlayerInteract(CompanionEntity companion, ServerPlayerEntity player) {
        if (this.policy(player.getServerWorld()) == OwnershipPolicy.SHARED) {
            return true;
        }
        UUID ownerUuid = companion.getOwnerUuid();
        return ownerUuid != null && ownerUuid.equals(player.getUuid());
    }

    public CompanionEntity prepareExistingCompanionForSummon(ServerPlayerEntity player) {
        CompanionEntity existing = this.findCompanionFor(player);
        if (existing == null || this.policy(player.getServerWorld()) == OwnershipPolicy.SHARED) {
            return null;
        }
        if (!this.replaceOnSummon(player.getServerWorld())) {
            return existing;
        }

        existing.discard();
        return null;
    }
}
