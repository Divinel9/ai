package dev.aicompanion.mod.gather;

import net.minecraft.nbt.NbtCompound;

public final class EnvironmentDataSerializer {
    static final String ENV_NBT_KEY = "environment_data";
    static final int ENV_NBT_VERSION = 1;

    private final BiomeExperienceTracker biomeExperienceTracker;
    private String lastSeason = "";
    private int lastTemperature;

    public EnvironmentDataSerializer(BiomeExperienceTracker biomeExperienceTracker) {
        this.biomeExperienceTracker = biomeExperienceTracker == null ? new BiomeExperienceTracker() : biomeExperienceTracker;
    }

    public void updateSnapshot(String season, int temperature) {
        this.lastSeason = season == null ? "" : season;
        this.lastTemperature = temperature;
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtCompound root = new NbtCompound();
        root.putInt("version", ENV_NBT_VERSION);
        root.putString("last_season", this.lastSeason);
        root.putInt("last_temperature", this.lastTemperature);
        NbtCompound biomeNbt = new NbtCompound();
        this.biomeExperienceTracker.writeNbt(biomeNbt);
        root.put("biome_experience", biomeNbt);
        nbt.put(ENV_NBT_KEY, root);
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt == null || !nbt.contains(ENV_NBT_KEY)) {
            return;
        }
        NbtCompound root = nbt.getCompound(ENV_NBT_KEY);
        this.lastSeason = root.getString("last_season");
        this.lastTemperature = root.getInt("last_temperature");
        this.biomeExperienceTracker.readNbt(root.getCompound("biome_experience"));
    }
}
