package dev.aicompanion.mod.ai.emotion;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.particle.ParticleType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;

public final class EmotionParticleSpawner {
    static final int HAPPY_PARTICLE_INTERVAL = 200;
    static final int ALERT_PARTICLE_INTERVAL = 100;
    private static final int EXCITED_PARTICLE_INTERVAL = 80;
    private static final int SAD_PARTICLE_INTERVAL = 300;
    private static final int AFRAID_PARTICLE_INTERVAL = 60;

    private final Map<EmotionState, ParticleType<?>> particleMap = buildParticleMap();
    private final Map<EmotionState, Integer> intervalMap = buildIntervalMap();

    public String selectParticle(EmotionState emotion) {
        return switch (emotion == null ? EmotionState.CALM : emotion) {
            case HAPPY -> "HEART";
            case ALERT -> "ANGRY_VILLAGER";
            case EXCITED -> "HAPPY_VILLAGER";
            case SAD -> "RAIN";
            case BORED, AFRAID -> "SMOKE";
            default -> "NONE";
        };
    }

    public String selectCompoundParticle(CompoundEmotionState.CompoundEmotion compound) {
        return switch (compound == null ? CompoundEmotionState.CompoundEmotion.PEACEFUL : compound) {
            case BATTLE_READY -> "FLAME";
            case CONTENT -> "NOTE";
            case MELANCHOLY -> "RAIN";
            case ANXIOUS -> "SMOKE";
            case RELIEVED -> "CLOUD";
            case PEACEFUL -> "NONE";
        };
    }

    public Optional<String> getParticleTypeName(EmotionState state) {
        return getParticleType(state).map(type -> type == ParticleTypes.HEART ? "heart"
            : type == ParticleTypes.ANGRY_VILLAGER ? "angry_villager"
            : type == ParticleTypes.HAPPY_VILLAGER ? "happy_villager"
            : type == ParticleTypes.SPLASH ? "splash"
            : "smoke");
    }

    public Optional<ParticleType<?>> getParticleType(EmotionState state) {
        return Optional.ofNullable(this.particleMap.get(state == null ? EmotionState.CALM : state));
    }

    public int getSpawnInterval(EmotionState state) {
        return getSpawnIntervalTicks(state);
    }

    public int getSpawnIntervalTicks(EmotionState state) {
        return this.intervalMap.getOrDefault(state == null ? EmotionState.CALM : state, 0);
    }

    public boolean shouldSpawnNow(EmotionState state, long tickCount) {
        int interval = getSpawnIntervalTicks(state);
        return interval > 0 && tickCount >= 0L && tickCount % interval == 0L;
    }

    public boolean spawnParticle(ServerWorld world, CompanionEntity entity) {
        if (world == null || entity == null) {
            return false;
        }
        return spawnParticle(world, entity, entity.getEmotionController().getCurrent());
    }

    public boolean spawnParticle(ServerWorld world, CompanionEntity entity, EmotionState state) {
        Optional<ParticleType<?>> particleType = getParticleType(state);
        if (world == null || entity == null || particleType.isEmpty()) {
            return false;
        }
        double x = entity.getX();
        double y = entity.getY() + entity.getHeight() + 0.3D;
        double z = entity.getZ();
        if (particleType.get() instanceof net.minecraft.particle.ParticleEffect effect) {
            world.spawnParticles(effect, x, y, z, 1, 0.2D, 0.2D, 0.2D, 0.0D);
        }
        return true;
    }

    private Map<EmotionState, ParticleType<?>> buildParticleMap() {
        Map<EmotionState, ParticleType<?>> map = new EnumMap<>(EmotionState.class);
        map.put(EmotionState.HAPPY, ParticleTypes.HEART);
        map.put(EmotionState.ALERT, ParticleTypes.ANGRY_VILLAGER);
        map.put(EmotionState.EXCITED, ParticleTypes.HAPPY_VILLAGER);
        map.put(EmotionState.SAD, ParticleTypes.SPLASH);
        map.put(EmotionState.AFRAID, ParticleTypes.SMOKE);
        return map;
    }

    private Map<EmotionState, Integer> buildIntervalMap() {
        Map<EmotionState, Integer> map = new EnumMap<>(EmotionState.class);
        map.put(EmotionState.HAPPY, HAPPY_PARTICLE_INTERVAL);
        map.put(EmotionState.ALERT, ALERT_PARTICLE_INTERVAL);
        map.put(EmotionState.EXCITED, EXCITED_PARTICLE_INTERVAL);
        map.put(EmotionState.SAD, SAD_PARTICLE_INTERVAL);
        map.put(EmotionState.AFRAID, AFRAID_PARTICLE_INTERVAL);
        return map;
    }
}
