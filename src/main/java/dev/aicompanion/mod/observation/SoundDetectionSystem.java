package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class SoundDetectionSystem {
    private static final int MAX_SOUND_EVENTS = 20;
    private static final double DIRECTION_ACCURACY_DEGREES = 30.0D;
    private static final double WALL_ATTENUATION_FACTOR = 0.5D;
    private static final double MAX_SOUND_RANGE = 24.0D;
    private static final double EXPLOSION_DETECT_RANGE = 32.0D;
    private static final double UNDERWATER_SOUND_PENALTY = 0.9D;

    private final Deque<SoundEvent> recentEvents = new ArrayDeque<>();

    public List<SoundEvent> captureWorldSounds(CompanionEntity companion, List<Entity> allEntities, List<Entity> visibleEntities) {
        if (companion == null || companion.getWorld() == null) {
            return List.of();
        }
        Set<Integer> visibleIds = new HashSet<>();
        for (Entity entity : visibleEntities) {
            visibleIds.add(entity.getId());
        }
        long tick = companion.getWorld().getTime();
        ArrayList<SoundEvent> captured = new ArrayList<>();
        for (Entity entity : allEntities) {
            if (entity == null || visibleIds.contains(entity.getId())) {
                continue;
            }
            double attenuation = calculateAttenuation(companion, entity.getBlockPos());
            if (attenuation <= 0.01D) {
                continue;
            }
            SoundCategory category = classify(companion, entity);
            if (category == SoundCategory.AMBIENT && companion.squaredDistanceTo(entity) > 36.0D) {
                continue;
            }
            SoundEvent event = new SoundEvent(
                category,
                entity.getBlockPos().toImmutable(),
                tick,
                attenuation,
                estimateDirection(companion, entity.getBlockPos()),
                confidenceFor(companion, entity.getBlockPos(), attenuation)
            );
            remember(event);
            captured.add(event);
        }
        return List.copyOf(captured);
    }

    public String estimateDirection(CompanionEntity companion, BlockPos source) {
        if (companion == null || source == null) {
            return "unknown";
        }
        Vec3d delta = Vec3d.ofCenter(source).subtract(companion.getPos());
        double baseAngle = Math.toDegrees(Math.atan2(-delta.x, delta.z));
        double offset = (companion.getRandom().nextDouble() * 2.0D - 1.0D) * DIRECTION_ACCURACY_DEGREES;
        return directionFromAngleForTest(baseAngle + offset);
    }

    public double calculateAttenuation(CompanionEntity companion, BlockPos source) {
        if (companion == null || source == null) {
            return 0.0D;
        }
        double distance = Math.sqrt(source.getSquaredDistance(companion.getBlockPos()));
        if (distance > MAX_SOUND_RANGE && distance > EXPLOSION_DETECT_RANGE) {
            return 0.0D;
        }
        double normalizedDistance = 1.0D - Math.min(1.0D, distance / MAX_SOUND_RANGE);
        int walls = wallCount(companion, source);
        double attenuation = normalizedDistance * Math.pow(WALL_ATTENUATION_FACTOR, walls);
        if (companion.isSubmergedInWater()) {
            attenuation *= (1.0D - UNDERWATER_SOUND_PENALTY);
        }
        return Math.max(0.0D, attenuation);
    }

    public Optional<SoundPattern> analyzeSoundPattern(long currentTick) {
        List<SoundEvent> recent = getRecentSounds(null, null, currentTick, 80L);
        if (recent.isEmpty()) {
            return Optional.empty();
        }
        return recent.stream()
            .collect(java.util.stream.Collectors.groupingBy(event -> event.category() + ":" + event.directionHint(), java.util.stream.Collectors.toList()))
            .values().stream()
            .max(Comparator.comparingInt(List::size))
            .map(events -> {
                SoundEvent first = events.get(0);
                double confidence = events.stream().mapToDouble(SoundEvent::confidence).average().orElse(0.0D);
                return new SoundPattern(first.category(), first.directionHint(), events.size(), confidence);
            });
    }

    public List<SoundEvent> getRecentSounds(SoundCategory category, String directionHint, long currentTick, long maxAgeTicks) {
        return this.recentEvents.stream()
            .filter(event -> category == null || event.category() == category)
            .filter(event -> directionHint == null || directionHint.isBlank() || directionHint.equals(event.directionHint()))
            .filter(event -> maxAgeTicks <= 0L || currentTick - event.tick() <= maxAgeTicks)
            .sorted(Comparator.comparingLong(SoundEvent::tick).reversed())
            .toList();
    }

    static String directionFromAngleForTest(double angleDegrees) {
        double normalized = (angleDegrees % 360.0D + 360.0D) % 360.0D;
        if (normalized >= 45.0D && normalized < 135.0D) {
            return "east";
        }
        if (normalized >= 135.0D && normalized < 225.0D) {
            return "south";
        }
        if (normalized >= 225.0D && normalized < 315.0D) {
            return "west";
        }
        return "north";
    }

    private SoundCategory classify(CompanionEntity companion, Entity entity) {
        if (entity instanceof CreeperEntity creeper) {
            if (creeper.getTarget() != null && creeper.squaredDistanceTo(companion) <= 49.0D) {
                return SoundCategory.EXPLOSION;
            }
            return SoundCategory.HOSTILE_FOOTSTEP;
        }
        if (entity instanceof HostileEntity hostile) {
            return hostile.getTarget() != null ? SoundCategory.HOSTILE_ATTACK : SoundCategory.HOSTILE_FOOTSTEP;
        }
        if (entity instanceof PlayerEntity) {
            return SoundCategory.PLAYER;
        }
        if (entity instanceof AnimalEntity) {
            return SoundCategory.AMBIENT;
        }
        return SoundCategory.AMBIENT;
    }

    private double confidenceFor(CompanionEntity companion, BlockPos source, double attenuation) {
        double distance = Math.sqrt(source.getSquaredDistance(companion.getBlockPos()));
        return Math.max(0.1D, Math.min(1.0D, attenuation + Math.max(0.0D, 1.0D - distance / MAX_SOUND_RANGE) * 0.4D));
    }

    private int wallCount(CompanionEntity companion, BlockPos source) {
        Vec3d start = new Vec3d(companion.getX(), companion.getEyeY(), companion.getZ());
        Vec3d end = Vec3d.ofCenter(source);
        double distance = start.distanceTo(end);
        int steps = Math.max(4, (int) Math.ceil(distance * 2.0D));
        int walls = 0;
        for (int i = 1; i < steps; i++) {
            Vec3d sample = start.lerp(end, i / (double) steps);
            BlockPos samplePos = BlockPos.ofFloored(sample);
            BlockState state = companion.getWorld().getBlockState(samplePos);
            if (!state.isAir() && !state.isOf(Blocks.GLASS) && !state.isOf(Blocks.GLASS_PANE) && !state.isOf(Blocks.IRON_BARS)) {
                walls++;
            }
        }
        return walls;
    }

    private void remember(SoundEvent event) {
        this.recentEvents.addFirst(event);
        while (this.recentEvents.size() > MAX_SOUND_EVENTS) {
            this.recentEvents.removeLast();
        }
    }

    public enum SoundCategory {
        HOSTILE_FOOTSTEP,
        HOSTILE_ATTACK,
        EXPLOSION,
        AMBIENT,
        PLAYER
    }

    public record SoundEvent(
        SoundCategory category,
        BlockPos approxSource,
        long tick,
        double volume,
        String directionHint,
        double confidence
    ) {
    }

    public record SoundPattern(SoundCategory category, String directionHint, int repeatCount, double confidence) {
    }
}
