package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

import java.util.Locale;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Teleport visual effect.
 * Particle burst at origin, trail, arrival burst at destination.
 */
public final class CompanionTeleportAnimation {

    public enum TeleportPhase {
        NONE, DEPARTURE_BURST, ARRIVAL_BURST
    }

    private static final int DEPARTURE_TICKS = 5;
    private static final int ARRIVAL_TICKS = 8;
    private static final int DEPARTURE_PARTICLES = 20;
    private static final int ARRIVAL_PARTICLES = 25;

    private TeleportPhase phase = TeleportPhase.NONE;
    private int phaseTicks;
    private Vec3d origin;

    public void trigger(CompanionEntity companion, Vec3d originPos) {
        try {
            this.origin = originPos;
            this.phase = TeleportPhase.DEPARTURE_BURST;
            this.phaseTicks = 0;

            if (companion.getWorld() instanceof ServerWorld sw && originPos != null) {
                sw.spawnParticles(ParticleTypes.PORTAL,
                        originPos.x, originPos.y + 1.0, originPos.z,
                        DEPARTURE_PARTICLES, 0.5, 1.0, 0.5, 0.2);
                sw.playSound(null, companion.getBlockPos(),
                        SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.NEUTRAL, 0.8F, 1.0F);
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionTeleportAnimation] Swallowed exception", ignored); // safety
        }
    }

    public void tick(CompanionEntity companion) {
        try {
            if (this.phase == TeleportPhase.NONE) return;
            this.phaseTicks++;

            switch (this.phase) {
                case DEPARTURE_BURST -> {
                    if (this.phaseTicks >= DEPARTURE_TICKS) {
                        this.phase = TeleportPhase.ARRIVAL_BURST;
                        this.phaseTicks = 0;
                        if (companion.getWorld() instanceof ServerWorld sw) {
                            sw.spawnParticles(ParticleTypes.PORTAL,
                                    companion.getX(), companion.getY() + 1.0, companion.getZ(),
                                    ARRIVAL_PARTICLES, 0.5, 1.0, 0.5, 0.2);
                            sw.spawnParticles(ParticleTypes.REVERSE_PORTAL,
                                    companion.getX(), companion.getY() + 1.0, companion.getZ(),
                                    10, 0.3, 0.8, 0.3, 0.05);
                        }
                    }
                }
                case ARRIVAL_BURST -> {
                    if (this.phaseTicks >= ARRIVAL_TICKS) {
                        this.phase = TeleportPhase.NONE;
                        this.phaseTicks = 0;
                        this.origin = null;
                    }
                }
                default -> { /* NONE */ }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionTeleportAnimation] Swallowed exception", ignored); // safety
        }
    }

    public TeleportPhase phase() {
        return this.phase;
    }

    public boolean isActive() {
        return this.phase != TeleportPhase.NONE;
    }

    public Vec3d origin() {
        return this.origin;
    }

    public String statusCode() {
        return "teleport_anim:phase=" + this.phase.name().toLowerCase(Locale.ROOT)
                + ",ticks=" + this.phaseTicks;
    }
}
