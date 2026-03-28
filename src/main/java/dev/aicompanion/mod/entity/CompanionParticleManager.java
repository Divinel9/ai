package dev.aicompanion.mod.entity;

import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;

import java.util.Locale;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Manage particle effects around companion.
 * Emotion particles, work particles, combat particles.
 */
public final class CompanionParticleManager {

    public enum ParticleCategory {
        NONE, EMOTION, WORK, COMBAT, HEAL, TELEPORT
    }

    private static final int EMIT_COOLDOWN = 10;

    private ParticleCategory activeCategory = ParticleCategory.NONE;
    private int cooldown;
    private int burstCount;

    public void emit(CompanionEntity companion, ParticleCategory category, int count) {
        try {
            if (companion == null || category == null) return;
            if (this.cooldown > 0) return;
            if (!(companion.getWorld() instanceof ServerWorld serverWorld)) return;

            double x = companion.getX();
            double y = companion.getY() + companion.getHeight() * 0.75;
            double z = companion.getZ();

            switch (category) {
                case EMOTION -> serverWorld.spawnParticles(
                        ParticleTypes.HEART, x, y + 0.5, z, count, 0.3, 0.2, 0.3, 0.0);
                case WORK -> serverWorld.spawnParticles(
                        ParticleTypes.HAPPY_VILLAGER, x, y, z, count, 0.4, 0.3, 0.4, 0.0);
                case COMBAT -> serverWorld.spawnParticles(
                        ParticleTypes.CRIT, x, y, z, count, 0.3, 0.3, 0.3, 0.1);
                case HEAL -> serverWorld.spawnParticles(
                        ParticleTypes.HEART, x, y, z, count, 0.2, 0.4, 0.2, 0.0);
                case TELEPORT -> serverWorld.spawnParticles(
                        ParticleTypes.PORTAL, x, y, z, count, 0.5, 0.8, 0.5, 0.2);
                default -> { /* NONE */ }
            }

            this.activeCategory = category;
            this.burstCount = count;
            this.cooldown = EMIT_COOLDOWN;
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionParticleManager] Swallowed exception", ignored); // safety
        }
    }

    public void tick() {
        try {
            if (this.cooldown > 0) {
                this.cooldown--;
                if (this.cooldown <= 0) {
                    this.activeCategory = ParticleCategory.NONE;
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionParticleManager] Swallowed exception", ignored); // safety
        }
    }

    public ParticleCategory activeCategory() {
        return this.activeCategory;
    }

    public boolean isOnCooldown() {
        return this.cooldown > 0;
    }

    public String statusCode() {
        return "particles:category=" + this.activeCategory.name().toLowerCase(Locale.ROOT)
                + ",cooldown=" + this.cooldown;
    }
}
