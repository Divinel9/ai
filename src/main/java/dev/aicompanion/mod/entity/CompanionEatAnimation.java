package dev.aicompanion.mod.entity;

import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

import java.util.Locale;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Eating animation.
 * Hold food, bring to mouth, chewing particles, satisfaction sound.
 */
public final class CompanionEatAnimation {

    public enum EatPhase {
        NONE, HOLDING, EATING, CHEWING, SATISFIED
    }

    private static final int HOLDING_TICKS = 10;
    private static final int EATING_TICKS = 20;
    private static final int CHEWING_TICKS = 15;
    private static final int SATISFIED_TICKS = 10;
    private static final int CHEW_PARTICLE_INTERVAL = 5;

    private EatPhase phase = EatPhase.NONE;
    private int phaseTicks;
    private int chewCooldown;

    public void trigger() {
        try {
            this.phase = EatPhase.HOLDING;
            this.phaseTicks = 0;
            this.chewCooldown = 0;
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionEatAnimation] Swallowed exception", ignored); // safety
        }
    }

    public void tick(CompanionEntity companion) {
        try {
            if (this.phase == EatPhase.NONE) return;
            this.phaseTicks++;

            switch (this.phase) {
                case HOLDING -> {
                    if (this.phaseTicks >= HOLDING_TICKS) {
                        this.phase = EatPhase.EATING;
                        this.phaseTicks = 0;
                    }
                }
                case EATING -> {
                    if (companion.getWorld() instanceof ServerWorld sw) {
                        this.chewCooldown--;
                        if (this.chewCooldown <= 0) {
                            sw.spawnParticles(ParticleTypes.ITEM_SLIME,
                                    companion.getX(), companion.getY() + companion.getHeight() * 0.8,
                                    companion.getZ(), 2, 0.1, 0.05, 0.1, 0.01);
                            this.chewCooldown = CHEW_PARTICLE_INTERVAL;
                        }
                    }
                    if (this.phaseTicks >= EATING_TICKS) {
                        this.phase = EatPhase.CHEWING;
                        this.phaseTicks = 0;
                    }
                }
                case CHEWING -> {
                    if (this.phaseTicks >= CHEWING_TICKS) {
                        this.phase = EatPhase.SATISFIED;
                        this.phaseTicks = 0;
                        if (companion.getWorld() instanceof ServerWorld sw) {
                            sw.playSound(null, companion.getBlockPos(),
                                    SoundEvents.ENTITY_PLAYER_BURP, SoundCategory.NEUTRAL, 0.5F, 1.0F);
                        }
                    }
                }
                case SATISFIED -> {
                    if (this.phaseTicks >= SATISFIED_TICKS) {
                        this.phase = EatPhase.NONE;
                        this.phaseTicks = 0;
                    }
                }
                default -> { /* NONE */ }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionEatAnimation] Swallowed exception", ignored); // safety
        }
    }

    public EatPhase phase() {
        return this.phase;
    }

    public boolean isActive() {
        return this.phase != EatPhase.NONE;
    }

    public float progress() {
        int total = HOLDING_TICKS + EATING_TICKS + CHEWING_TICKS + SATISFIED_TICKS;
        int elapsed = switch (this.phase) {
            case HOLDING -> this.phaseTicks;
            case EATING -> HOLDING_TICKS + this.phaseTicks;
            case CHEWING -> HOLDING_TICKS + EATING_TICKS + this.phaseTicks;
            case SATISFIED -> HOLDING_TICKS + EATING_TICKS + CHEWING_TICKS + this.phaseTicks;
            default -> 0;
        };
        return Math.min(1.0F, (float) elapsed / total);
    }

    public String statusCode() {
        return "eat:phase=" + this.phase.name().toLowerCase(Locale.ROOT)
                + ",ticks=" + this.phaseTicks;
    }
}
