package dev.aicompanion.mod.ai.emotion;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

/**
 * Particle configuration per emotion state.
 * Defines which particles to spawn, spawn rate, count, and spread radius.
 */
public final class EmotionParticleConfig {

    private static final Map<EmotionState, ParticleEntry> CONFIG = buildConfig();

    public record ParticleEntry(
        List<ParticleEffect> particles,
        int spawnIntervalTicks,
        int count,
        double spreadRadius
    ) {}

    public static ParticleEntry getConfig(EmotionState state) {
        return CONFIG.getOrDefault(state == null ? EmotionState.CALM : state, EMPTY);
    }

    public static List<ParticleEffect> getParticles(EmotionState state) {
        return getConfig(state).particles();
    }

    public static int getSpawnInterval(EmotionState state) {
        return getConfig(state).spawnIntervalTicks();
    }

    public static int getCount(EmotionState state) {
        return getConfig(state).count();
    }

    public static double getSpreadRadius(EmotionState state) {
        return getConfig(state).spreadRadius();
    }

    private static final ParticleEntry EMPTY = new ParticleEntry(List.of(), 0, 0, 0.0D);

    private static Map<EmotionState, ParticleEntry> buildConfig() {
        Map<EmotionState, ParticleEntry> map = new EnumMap<>(EmotionState.class);
        map.put(EmotionState.HAPPY, new ParticleEntry(
            List.of(ParticleTypes.HEART, ParticleTypes.HAPPY_VILLAGER),
            60, 2, 0.3D
        ));
        map.put(EmotionState.SAD, new ParticleEntry(
            List.of(ParticleTypes.FALLING_WATER),
            80, 3, 0.15D
        ));
        map.put(EmotionState.AFRAID, new ParticleEntry(
            List.of(ParticleTypes.SMOKE),
            40, 2, 0.4D
        ));
        map.put(EmotionState.EXCITED, new ParticleEntry(
            List.of(ParticleTypes.FIREWORK),
            20, 5, 0.5D
        ));
        map.put(EmotionState.ALERT, new ParticleEntry(
            List.of(ParticleTypes.CRIT),
            100, 1, 0.2D
        ));
        return Map.copyOf(map);
    }
}
