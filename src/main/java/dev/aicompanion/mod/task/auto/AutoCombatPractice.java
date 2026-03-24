package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class AutoCombatPractice {
    public static final int PRACTICE_COOLDOWN_TICKS = 6000;
    private static final double PRACTICE_RANGE = 16.0D;

    public Optional<PracticePlan> planPractice(CompanionEntity companion, ServerWorld world) {
        if (companion == null || world == null || companion.isInCombat()) {
            return Optional.empty();
        }
        BlockPos origin = companion.getBlockPos();
        Box searchBox = new Box(origin).expand(PRACTICE_RANGE);
        List<AnimalEntity> candidates = world.getEntitiesByClass(AnimalEntity.class, searchBox, AnimalEntity::isAlive);
        return candidates.stream()
            .min(Comparator.comparingDouble(animal -> animal.getBlockPos().getSquaredDistance(origin)))
            .map(animal -> new PracticePlan(animal.getBlockPos().toImmutable(), "passive_target", 3));
    }

    public record PracticePlan(BlockPos targetPos, String targetType, int approachDistance) {
        public PracticePlan {
            targetPos = targetPos == null ? BlockPos.ORIGIN : targetPos.toImmutable();
            targetType = targetType == null ? "" : targetType;
            approachDistance = Math.max(0, approachDistance);
        }
    }
}
