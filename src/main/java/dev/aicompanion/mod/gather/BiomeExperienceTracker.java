package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public final class BiomeExperienceTracker {
    static final int MAX_BIOME_RECORDS = 30;
    static final long FAMILIAR_THRESHOLD_TICKS = 24000L;
    static final long EXPERT_THRESHOLD_TICKS = 72000L;
    private static final String FAMILIARITY_CAUTIOUS = "env:biome_familiarity:cautious";
    private static final String FAMILIARITY_FAMILIAR = "env:biome_familiarity:familiar";
    private static final String FAMILIARITY_EXPERT = "env:biome_familiarity:expert";

    private final Map<String, Long> biomeDurations = new LinkedHashMap<>();

    public void recordBiomeVisit(String biomeId, long durationTicks) {
        if (biomeId == null || biomeId.isBlank() || durationTicks <= 0L) {
            return;
        }
        if (!this.biomeDurations.containsKey(biomeId) && this.biomeDurations.size() >= MAX_BIOME_RECORDS) {
            String oldest = this.biomeDurations.keySet().iterator().next();
            this.biomeDurations.remove(oldest);
        }
        this.biomeDurations.merge(biomeId, durationTicks, Long::sum);
    }

    public String getFamiliarity(String biomeId) {
        long duration = this.biomeDurations.getOrDefault(biomeId, 0L);
        if (duration >= EXPERT_THRESHOLD_TICKS) {
            return FAMILIARITY_EXPERT;
        }
        if (duration >= FAMILIAR_THRESHOLD_TICKS) {
            return FAMILIARITY_FAMILIAR;
        }
        return FAMILIARITY_CAUTIOUS;
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtCompound durations = new NbtCompound();
        for (Map.Entry<String, Long> entry : this.biomeDurations.entrySet()) {
            durations.putLong(entry.getKey(), entry.getValue());
        }
        nbt.put("durations", durations);
    }

    public void readNbt(NbtCompound nbt) {
        this.biomeDurations.clear();
        if (nbt == null || !nbt.contains("durations")) {
            return;
        }
        NbtCompound durations = nbt.getCompound("durations");
        for (String key : durations.getKeys()) {
            this.biomeDurations.put(key, durations.getLong(key));
        }
    }
}
