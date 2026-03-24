package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.WitchEntity;
import net.minecraft.registry.Registries;
import java.util.HashSet;
import java.util.Set;

/**
 * 희귀 몹/블록 발견 시 자동 보고.
 */
public final class RareDiscoveryReporter {
    private static final int SCAN_INTERVAL = 100;
    private static final double SCAN_RANGE = 16.0;
    private static final Set<Class<? extends Entity>> RARE_MOBS = Set.of(
        EndermanEntity.class, WitchEntity.class, WitherEntity.class
    );

    private final Set<Integer> reportedEntityIds = new HashSet<>();
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) {
            this.cooldown--;
            return;
        }
        this.cooldown = SCAN_INTERVAL;

        companion.getWorld().getOtherEntities(
            companion,
            companion.getBoundingBox().expand(SCAN_RANGE),
            e -> e.isAlive() && isRare(e) && !this.reportedEntityIds.contains(e.getId())
        ).forEach(entity -> {
            String mobId = Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
            companion.getBehaviorSettings().setLastWorkCycleSummary("discovery:rare_mob:" + mobId);
            companion.getMemorySystem().record(MemoryEventType.OBSERVATION,
                "Rare mob discovered: " + mobId, 5, companion.getWorld().getTime(), entity.getBlockPos());
            this.reportedEntityIds.add(entity.getId());
        });

        if (this.reportedEntityIds.size() > 100) {
            this.reportedEntityIds.clear();
        }
    }

    private static boolean isRare(Entity entity) {
        return RARE_MOBS.stream().anyMatch(cls -> cls.isInstance(entity));
    }
}
