package dev.aicompanion.mod.entity;

import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Locale;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Sleep behavior.
 * Find bed, lie down, close eyes, dream particles, wake up.
 */
public final class CompanionSleepController {

    public enum SleepPhase {
        AWAKE, FINDING_BED, LYING_DOWN, SLEEPING, WAKING_UP
    }

    private static final int LIE_DOWN_TICKS = 20;
    private static final int WAKE_UP_TICKS = 15;
    private static final int DREAM_PARTICLE_INTERVAL = 60;
    private static final double BED_SEARCH_RADIUS = 10.0;

    private SleepPhase phase = SleepPhase.AWAKE;
    private BlockPos bedPos;
    private int phaseTicks;
    private int dreamCooldown;

    public void startSleep() {
        try {
            this.phase = SleepPhase.FINDING_BED;
            this.phaseTicks = 0;
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionSleepController] Swallowed exception", ignored); // safety
        }
    }

    public void wakeUp() {
        try {
            if (this.phase == SleepPhase.SLEEPING || this.phase == SleepPhase.LYING_DOWN) {
                this.phase = SleepPhase.WAKING_UP;
                this.phaseTicks = 0;
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionSleepController] Swallowed exception", ignored); // safety
        }
    }

    public void tick(CompanionEntity companion) {
        try {
            this.phaseTicks++;

            switch (this.phase) {
                case FINDING_BED -> {
                    this.bedPos = findNearbyBed(companion);
                    if (this.bedPos != null) {
                        this.phase = SleepPhase.LYING_DOWN;
                        this.phaseTicks = 0;
                    } else if (this.phaseTicks > 100) {
                        // No bed found, sleep on ground
                        this.phase = SleepPhase.LYING_DOWN;
                        this.phaseTicks = 0;
                    }
                }
                case LYING_DOWN -> {
                    if (this.phaseTicks >= LIE_DOWN_TICKS) {
                        this.phase = SleepPhase.SLEEPING;
                        this.phaseTicks = 0;
                    }
                }
                case SLEEPING -> {
                    this.dreamCooldown--;
                    if (this.dreamCooldown <= 0) {
                        emitDreamParticles(companion);
                        this.dreamCooldown = DREAM_PARTICLE_INTERVAL;
                    }
                }
                case WAKING_UP -> {
                    if (this.phaseTicks >= WAKE_UP_TICKS) {
                        this.phase = SleepPhase.AWAKE;
                        this.bedPos = null;
                        this.phaseTicks = 0;
                    }
                }
                default -> { /* AWAKE */ }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionSleepController] Swallowed exception", ignored); // safety
        }
    }

    private BlockPos findNearbyBed(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        int radius = (int) BED_SEARCH_RADIUS;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos check = center.add(dx, dy, dz);
                    BlockState state = companion.getWorld().getBlockState(check);
                    if (state.getBlock() instanceof BedBlock) {
                        return check;
                    }
                }
            }
        }
        return null;
    }

    private void emitDreamParticles(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) return;
        serverWorld.spawnParticles(ParticleTypes.NOTE,
                companion.getX(), companion.getY() + 1.5, companion.getZ(),
                1, 0.2, 0.1, 0.2, 0.0);
    }

    public SleepPhase phase() {
        return this.phase;
    }

    public boolean isSleeping() {
        return this.phase == SleepPhase.SLEEPING;
    }

    public boolean isInBed() {
        return this.bedPos != null && (this.phase == SleepPhase.SLEEPING || this.phase == SleepPhase.LYING_DOWN);
    }

    public BlockPos bedPos() {
        return this.bedPos;
    }

    public String statusCode() {
        return "sleep:phase=" + this.phase.name().toLowerCase(Locale.ROOT)
                + ",ticks=" + this.phaseTicks;
    }
}
