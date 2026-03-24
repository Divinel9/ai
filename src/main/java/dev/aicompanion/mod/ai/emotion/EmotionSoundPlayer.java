package dev.aicompanion.mod.ai.emotion;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/**
 * Plays ambient sounds based on the companion's current emotion.
 * Enforces a cooldown between plays to avoid spam.
 */
public final class EmotionSoundPlayer {
    static final int COOLDOWN_TICKS = 200;

    private static final Map<EmotionState, SoundEvent> SOUND_MAP = buildSoundMap();
    private long lastPlayTick = -COOLDOWN_TICKS;

    public boolean tryPlaySound(CompanionEntity entity, EmotionState emotion, long currentTick) {
        if (entity == null || emotion == null) {
            return false;
        }
        if (currentTick - this.lastPlayTick < COOLDOWN_TICKS) {
            return false;
        }
        SoundEvent sound = SOUND_MAP.get(emotion);
        if (sound == null) {
            return false;
        }
        if (entity.getWorld() instanceof ServerWorld) {
            entity.getWorld().playSound(
                null,
                entity.getBlockPos(),
                sound,
                SoundCategory.NEUTRAL,
                0.6F,
                1.0F
            );
            this.lastPlayTick = currentTick;
            return true;
        }
        return false;
    }

    public long getLastPlayTick() {
        return this.lastPlayTick;
    }

    public boolean isOnCooldown(long currentTick) {
        return currentTick - this.lastPlayTick < COOLDOWN_TICKS;
    }

    private static Map<EmotionState, SoundEvent> buildSoundMap() {
        Map<EmotionState, SoundEvent> map = new EnumMap<>(EmotionState.class);
        map.put(EmotionState.HAPPY, SoundEvents.ENTITY_VILLAGER_CELEBRATE);
        map.put(EmotionState.SAD, SoundEvents.ENTITY_VILLAGER_NO);
        map.put(EmotionState.AFRAID, SoundEvents.ENTITY_VILLAGER_HURT);
        map.put(EmotionState.EXCITED, SoundEvents.ENTITY_PLAYER_LEVELUP);
        map.put(EmotionState.ALERT, SoundEvents.ENTITY_VILLAGER_AMBIENT);
        map.put(EmotionState.BORED, SoundEvents.ENTITY_VILLAGER_AMBIENT);
        map.put(EmotionState.TIRED, SoundEvents.ENTITY_FOX_SLEEP);
        return Map.copyOf(map);
    }
}
