package dev.aicompanion.mod.entity;

import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

import java.util.Locale;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Crafting animation.
 * Stand at table, arm movements, progress particles, completion sound.
 */
public final class CompanionCraftAnimation {

    public enum CraftPhase {
        NONE, APPROACHING, CRAFTING, COMPLETING
    }

    private static final int APPROACH_TICKS = 15;
    private static final int CRAFT_TICKS = 40;
    private static final int COMPLETE_TICKS = 10;
    private static final int ARM_SWING_INTERVAL = 8;

    private CraftPhase phase = CraftPhase.NONE;
    private int phaseTicks;
    private int armSwingCooldown;

    public void trigger() {
        try {
            this.phase = CraftPhase.APPROACHING;
            this.phaseTicks = 0;
            this.armSwingCooldown = 0;
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionCraftAnimation] Swallowed exception", ignored); // safety
        }
    }

    public void tick(CompanionEntity companion) {
        try {
            if (this.phase == CraftPhase.NONE) return;
            this.phaseTicks++;

            switch (this.phase) {
                case APPROACHING -> {
                    if (this.phaseTicks >= APPROACH_TICKS) {
                        this.phase = CraftPhase.CRAFTING;
                        this.phaseTicks = 0;
                    }
                }
                case CRAFTING -> {
                    this.armSwingCooldown--;
                    if (this.armSwingCooldown <= 0) {
                        if (companion.getWorld() instanceof ServerWorld sw) {
                            sw.spawnParticles(ParticleTypes.SMOKE,
                                    companion.getX(), companion.getY() + 1.0,
                                    companion.getZ(), 1, 0.15, 0.1, 0.15, 0.005);
                        }
                        this.armSwingCooldown = ARM_SWING_INTERVAL;
                    }
                    if (this.phaseTicks >= CRAFT_TICKS) {
                        this.phase = CraftPhase.COMPLETING;
                        this.phaseTicks = 0;
                        if (companion.getWorld() instanceof ServerWorld sw) {
                            sw.playSound(null, companion.getBlockPos(),
                                    SoundEvents.BLOCK_ANVIL_USE, SoundCategory.NEUTRAL, 0.5F, 1.2F);
                            sw.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                                    companion.getX(), companion.getY() + 1.2,
                                    companion.getZ(), 5, 0.3, 0.3, 0.3, 0.0);
                        }
                    }
                }
                case COMPLETING -> {
                    if (this.phaseTicks >= COMPLETE_TICKS) {
                        this.phase = CraftPhase.NONE;
                        this.phaseTicks = 0;
                    }
                }
                default -> { /* NONE */ }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionCraftAnimation] Swallowed exception", ignored); // safety
        }
    }

    public CraftPhase phase() {
        return this.phase;
    }

    public boolean isActive() {
        return this.phase != CraftPhase.NONE;
    }

    public boolean isCrafting() {
        return this.phase == CraftPhase.CRAFTING;
    }

    public float progress() {
        int total = APPROACH_TICKS + CRAFT_TICKS + COMPLETE_TICKS;
        int elapsed = switch (this.phase) {
            case APPROACHING -> this.phaseTicks;
            case CRAFTING -> APPROACH_TICKS + this.phaseTicks;
            case COMPLETING -> APPROACH_TICKS + CRAFT_TICKS + this.phaseTicks;
            default -> 0;
        };
        return Math.min(1.0F, (float) elapsed / total);
    }

    public String statusCode() {
        return "craft:phase=" + this.phase.name().toLowerCase(Locale.ROOT)
                + ",ticks=" + this.phaseTicks;
    }
}
