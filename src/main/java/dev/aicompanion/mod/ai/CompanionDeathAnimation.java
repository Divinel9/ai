package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

import java.util.Locale;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Death animation.
 * Fall, particles, item drop, fade out. Respawn animation.
 */
public final class CompanionDeathAnimation {

    public enum DeathPhase {
        NONE, FALLING, PARTICLES, FADE_OUT, RESPAWNING
    }

    private static final int FALL_TICKS = 10;
    private static final int PARTICLE_TICKS = 15;
    private static final int FADE_TICKS = 20;
    private static final int RESPAWN_TICKS = 30;

    private DeathPhase phase = DeathPhase.NONE;
    private int phaseTicks;

    public void trigger(CompanionEntity companion) {
        try {
            this.phase = DeathPhase.FALLING;
            this.phaseTicks = 0;

            if (companion.getWorld() instanceof ServerWorld sw) {
                sw.playSound(null, companion.getBlockPos(),
                        SoundEvents.ENTITY_PLAYER_DEATH, SoundCategory.NEUTRAL, 0.8F, 1.0F);
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionDeathAnimation] Swallowed exception", ignored); // safety
        }
    }

    public void triggerRespawn(CompanionEntity companion) {
        try {
            this.phase = DeathPhase.RESPAWNING;
            this.phaseTicks = 0;

            if (companion.getWorld() instanceof ServerWorld sw) {
                sw.spawnParticles(ParticleTypes.END_ROD,
                        companion.getX(), companion.getY() + 1.0, companion.getZ(),
                        15, 0.5, 1.0, 0.5, 0.05);
                sw.playSound(null, companion.getBlockPos(),
                        SoundEvents.ITEM_TOTEM_USE, SoundCategory.NEUTRAL, 0.6F, 1.2F);
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionDeathAnimation] Swallowed exception", ignored); // safety
        }
    }

    public void tick(CompanionEntity companion) {
        try {
            if (this.phase == DeathPhase.NONE) return;
            this.phaseTicks++;

            switch (this.phase) {
                case FALLING -> {
                    if (this.phaseTicks >= FALL_TICKS) {
                        this.phase = DeathPhase.PARTICLES;
                        this.phaseTicks = 0;
                        if (companion.getWorld() instanceof ServerWorld sw) {
                            sw.spawnParticles(ParticleTypes.LARGE_SMOKE,
                                    companion.getX(), companion.getY() + 0.5, companion.getZ(),
                                    10, 0.4, 0.3, 0.4, 0.02);
                        }
                    }
                }
                case PARTICLES -> {
                    if (companion.getWorld() instanceof ServerWorld sw && this.phaseTicks % 3 == 0) {
                        sw.spawnParticles(ParticleTypes.SOUL,
                                companion.getX(), companion.getY() + 0.5, companion.getZ(),
                                2, 0.3, 0.5, 0.3, 0.02);
                    }
                    if (this.phaseTicks >= PARTICLE_TICKS) {
                        this.phase = DeathPhase.FADE_OUT;
                        this.phaseTicks = 0;
                    }
                }
                case FADE_OUT -> {
                    if (this.phaseTicks >= FADE_TICKS) {
                        this.phase = DeathPhase.NONE;
                        this.phaseTicks = 0;
                    }
                }
                case RESPAWNING -> {
                    if (companion.getWorld() instanceof ServerWorld sw && this.phaseTicks % 5 == 0) {
                        sw.spawnParticles(ParticleTypes.END_ROD,
                                companion.getX(), companion.getY() + 1.0, companion.getZ(),
                                3, 0.3, 0.8, 0.3, 0.02);
                    }
                    if (this.phaseTicks >= RESPAWN_TICKS) {
                        this.phase = DeathPhase.NONE;
                        this.phaseTicks = 0;
                    }
                }
                default -> { /* NONE */ }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionDeathAnimation] Swallowed exception", ignored); // safety
        }
    }

    public DeathPhase phase() {
        return this.phase;
    }

    public boolean isActive() {
        return this.phase != DeathPhase.NONE;
    }

    public float fadeProgress() {
        if (this.phase == DeathPhase.FADE_OUT) {
            return (float) this.phaseTicks / FADE_TICKS;
        }
        return this.phase == DeathPhase.NONE ? 0.0F : 0.0F;
    }

    public boolean isComplete() {
        return this.phase == DeathPhase.NONE && this.phaseTicks == 0;
    }

    public String statusCode() {
        return "death_anim:phase=" + this.phase.name().toLowerCase(Locale.ROOT)
                + ",ticks=" + this.phaseTicks;
    }
}
