package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;

/**
 * 감정 상태에 따라 파티클을 주기적으로 스폰.
 * HAPPY → 하트, ALERT → 분노 마을주민, EXCITED → 행복 마을주민, SAD → 비 파티클
 */
public final class EmotionParticleEmitter {
    private static final int HAPPY_INTERVAL = 200;
    private static final int ALERT_INTERVAL = 100;
    private static final int EXCITED_INTERVAL = 80;
    private static final int SAD_INTERVAL = 300;
    private static final int AFRAID_INTERVAL = 60;

    private int cooldown;

    public void tick(CompanionEntity companion, EmotionState emotion) {
        if (emotion == null || emotion == EmotionState.CALM || emotion == EmotionState.TIRED || emotion == EmotionState.BORED) {
            return;
        }

        if (this.cooldown > 0) {
            this.cooldown--;
            return;
        }

        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }

        double x = companion.getX();
        double y = companion.getY() + companion.getHeight() + 0.3;
        double z = companion.getZ();

        switch (emotion) {
            case HAPPY -> {
                serverWorld.spawnParticles(ParticleTypes.HEART, x, y, z, 1, 0.2, 0.2, 0.2, 0.0);
                this.cooldown = HAPPY_INTERVAL;
            }
            case ALERT -> {
                serverWorld.spawnParticles(ParticleTypes.ANGRY_VILLAGER, x, y, z, 1, 0.2, 0.1, 0.2, 0.0);
                this.cooldown = ALERT_INTERVAL;
            }
            case EXCITED -> {
                serverWorld.spawnParticles(ParticleTypes.HAPPY_VILLAGER, x, y, z, 3, 0.3, 0.3, 0.3, 0.0);
                this.cooldown = EXCITED_INTERVAL;
            }
            case SAD -> {
                serverWorld.spawnParticles(ParticleTypes.SPLASH, x, y, z, 2, 0.1, 0.0, 0.1, 0.0);
                this.cooldown = SAD_INTERVAL;
            }
            case AFRAID -> {
                serverWorld.spawnParticles(ParticleTypes.SMOKE, x, y, z, 2, 0.1, 0.2, 0.1, 0.01);
                this.cooldown = AFRAID_INTERVAL;
            }
            default -> {}
        }
    }
}
