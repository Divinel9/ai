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
 * React to taking damage.
 * Flinch animation, stagger back, pain sound, red flash.
 */
public final class CompanionDamageReaction {

    public enum ReactionPhase {
        NONE, FLINCH, STAGGER, RECOVERING
    }

    private static final int FLINCH_TICKS = 4;
    private static final int STAGGER_TICKS = 8;
    private static final int RECOVERY_TICKS = 12;
    private static final double STAGGER_FORCE = 0.35;

    private ReactionPhase phase = ReactionPhase.NONE;
    private int phaseTicks;
    private Vec3d knockbackDirection;

    public void trigger(CompanionEntity companion, Vec3d damageSource) {
        try {
            this.phase = ReactionPhase.FLINCH;
            this.phaseTicks = 0;

            if (damageSource != null) {
                this.knockbackDirection = companion.getPos().subtract(damageSource).normalize();
            } else {
                this.knockbackDirection = Vec3d.ZERO;
            }

            if (companion.getWorld() instanceof ServerWorld sw) {
                sw.playSound(null, companion.getBlockPos(),
                        SoundEvents.ENTITY_PLAYER_HURT, SoundCategory.NEUTRAL, 0.7F, 1.0F);
                sw.spawnParticles(ParticleTypes.DAMAGE_INDICATOR,
                        companion.getX(), companion.getY() + companion.getHeight() * 0.5,
                        companion.getZ(), 3, 0.2, 0.3, 0.2, 0.1);
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionDamageReaction] Swallowed exception", ignored); // safety
        }
    }

    public void tick(CompanionEntity companion) {
        try {
            if (this.phase == ReactionPhase.NONE) return;
            this.phaseTicks++;

            switch (this.phase) {
                case FLINCH -> {
                    if (this.phaseTicks >= FLINCH_TICKS) {
                        this.phase = ReactionPhase.STAGGER;
                        this.phaseTicks = 0;
                        if (this.knockbackDirection != null) {
                            companion.setVelocity(companion.getVelocity().add(
                                    this.knockbackDirection.multiply(STAGGER_FORCE)));
                        }
                    }
                }
                case STAGGER -> {
                    if (this.phaseTicks >= STAGGER_TICKS) {
                        this.phase = ReactionPhase.RECOVERING;
                        this.phaseTicks = 0;
                    }
                }
                case RECOVERING -> {
                    if (this.phaseTicks >= RECOVERY_TICKS) {
                        this.phase = ReactionPhase.NONE;
                        this.phaseTicks = 0;
                        this.knockbackDirection = null;
                    }
                }
                default -> { /* NONE */ }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionDamageReaction] Swallowed exception", ignored); // safety
        }
    }

    public ReactionPhase phase() {
        return this.phase;
    }

    public boolean isReacting() {
        return this.phase != ReactionPhase.NONE;
    }

    public float flinchIntensity() {
        if (this.phase == ReactionPhase.FLINCH) {
            return 1.0F - ((float) this.phaseTicks / FLINCH_TICKS);
        }
        return 0.0F;
    }

    public String statusCode() {
        return "damage_reaction:phase=" + this.phase.name().toLowerCase(Locale.ROOT)
                + ",ticks=" + this.phaseTicks;
    }
}
