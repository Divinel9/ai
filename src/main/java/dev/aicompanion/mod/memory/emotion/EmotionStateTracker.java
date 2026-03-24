package dev.aicompanion.mod.memory.emotion;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public final class EmotionStateTracker {
    public static final float EMOTION_DECAY_RATE = 0.95F;
    private static final float TICK_DECAY_RATE = 0.98F;
    private static final float MIN_INTENSITY = 0.01F;
    private static final String INTENSITIES_KEY = "EmotionIntensities";
    private final Map<String, Float> intensities = new HashMap<>();

    public void clear() {
        this.intensities.clear();
    }

    public void updateEmotion(String emotion, float intensity) {
        this.intensities.replaceAll((ignored, value) -> value * EMOTION_DECAY_RATE);
        if (emotion == null || emotion.isBlank()) {
            return;
        }
        this.intensities.merge(emotion, Math.max(0.0F, intensity), Float::sum);
    }

    public void tick() {
        this.intensities.replaceAll((ignored, value) -> value * TICK_DECAY_RATE);
        this.intensities.values().removeIf(value -> value < MIN_INTENSITY);
    }

    public String getCurrentMood() {
        return this.intensities.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("neutral");
    }

    public float getIntensity(String emotion) {
        if (emotion == null || emotion.isBlank()) {
            return 0.0F;
        }
        return this.intensities.getOrDefault(emotion, 0.0F);
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtCompound intensitiesNbt = new NbtCompound();
        this.intensities.forEach((emotion, intensity) -> {
            if (intensity >= MIN_INTENSITY) {
                intensitiesNbt.putFloat(emotion, intensity);
            }
        });
        nbt.put(INTENSITIES_KEY, intensitiesNbt);
        return nbt;
    }

    public void readNbt(NbtCompound nbt) {
        this.intensities.clear();
        if (nbt == null || !nbt.contains(INTENSITIES_KEY)) {
            return;
        }
        NbtCompound intensitiesNbt = nbt.getCompound(INTENSITIES_KEY);
        for (String key : intensitiesNbt.getKeys()) {
            float value = intensitiesNbt.getFloat(key);
            if (value >= MIN_INTENSITY) {
                this.intensities.put(key, value);
            }
        }
    }
}
