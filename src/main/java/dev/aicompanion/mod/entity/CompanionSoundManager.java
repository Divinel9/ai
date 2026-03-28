package dev.aicompanion.mod.entity;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

import java.util.Locale;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Manage companion sounds.
 * Footsteps, breathing, combat grunts, happy hums.
 */
public final class CompanionSoundManager {

    public enum SoundType {
        NONE(0),
        FOOTSTEP(8),
        BREATHING(100),
        COMBAT_GRUNT(20),
        HAPPY_HUM(200),
        PAIN(5),
        EAT(10),
        CRAFT_COMPLETE(0);

        private final int cooldownTicks;

        SoundType(int cooldownTicks) {
            this.cooldownTicks = cooldownTicks;
        }

        public int cooldownTicks() {
            return this.cooldownTicks;
        }
    }

    private SoundType lastPlayed = SoundType.NONE;
    private int cooldown;

    public void play(CompanionEntity companion, SoundType type) {
        try {
            if (companion == null || type == null || type == SoundType.NONE) return;
            if (this.cooldown > 0) return;
            if (!(companion.getWorld() instanceof ServerWorld serverWorld)) return;

            float volume = 0.6F;
            float pitch = 0.9F + (float) (Math.random() * 0.2);

            switch (type) {
                case FOOTSTEP -> serverWorld.playSound(null, companion.getBlockPos(),
                        SoundEvents.BLOCK_STONE_STEP, SoundCategory.NEUTRAL, 0.3F, pitch);
                case BREATHING -> serverWorld.playSound(null, companion.getBlockPos(),
                        SoundEvents.ENTITY_PLAYER_BREATH, SoundCategory.NEUTRAL, 0.15F, pitch);
                case COMBAT_GRUNT -> serverWorld.playSound(null, companion.getBlockPos(),
                        SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, SoundCategory.NEUTRAL, volume, pitch);
                case HAPPY_HUM -> serverWorld.playSound(null, companion.getBlockPos(),
                        SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.NEUTRAL, 0.3F, pitch);
                case PAIN -> serverWorld.playSound(null, companion.getBlockPos(),
                        SoundEvents.ENTITY_PLAYER_HURT, SoundCategory.NEUTRAL, volume, pitch);
                case EAT -> serverWorld.playSound(null, companion.getX(), companion.getY(), companion.getZ(),
                        SoundEvents.ENTITY_GENERIC_EAT, SoundCategory.NEUTRAL, volume, pitch);
                case CRAFT_COMPLETE -> serverWorld.playSound(null, companion.getBlockPos(),
                        SoundEvents.BLOCK_ANVIL_USE, SoundCategory.NEUTRAL, 0.5F, 1.2F);
                default -> { /* NONE */ }
            }

            this.lastPlayed = type;
            this.cooldown = type.cooldownTicks();
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionSoundManager] Swallowed exception", ignored); // safety
        }
    }

    public void tick() {
        try {
            if (this.cooldown > 0) this.cooldown--;
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionSoundManager] Swallowed exception", ignored); // safety
        }
    }

    public SoundType lastPlayed() {
        return this.lastPlayed;
    }

    public boolean isOnCooldown() {
        return this.cooldown > 0;
    }

    public String statusCode() {
        return "sound:last=" + this.lastPlayed.name().toLowerCase(Locale.ROOT)
                + ",cooldown=" + this.cooldown;
    }
}
