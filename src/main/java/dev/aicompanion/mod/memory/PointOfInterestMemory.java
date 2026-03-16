package dev.aicompanion.mod.memory;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

public record PointOfInterestMemory(
    String kind,
    String label,
    BlockPos position,
    long firstSeenGameTime,
    long lastSeenGameTime,
    int sightings
) {
    private static final String KIND_KEY = "Kind";
    private static final String LABEL_KEY = "Label";
    private static final String POSITION_KEY = "Position";
    private static final String FIRST_SEEN_GAME_TIME_KEY = "FirstSeenGameTime";
    private static final String LAST_SEEN_GAME_TIME_KEY = "LastSeenGameTime";
    private static final String SIGHTINGS_KEY = "Sightings";

    public PointOfInterestMemory refresh(long gameTime, String updatedLabel) {
        return new PointOfInterestMemory(
            this.kind,
            updatedLabel == null || updatedLabel.isBlank() ? this.label : updatedLabel,
            this.position,
            this.firstSeenGameTime,
            gameTime,
            this.sightings + 1
        );
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString(KIND_KEY, this.kind);
        nbt.putString(LABEL_KEY, this.label);
        nbt.putLong(POSITION_KEY, this.position.asLong());
        nbt.putLong(FIRST_SEEN_GAME_TIME_KEY, this.firstSeenGameTime);
        nbt.putLong(LAST_SEEN_GAME_TIME_KEY, this.lastSeenGameTime);
        nbt.putInt(SIGHTINGS_KEY, this.sightings);
        return nbt;
    }

    public static PointOfInterestMemory fromNbt(NbtCompound nbt) {
        return new PointOfInterestMemory(
            nbt.getString(KIND_KEY),
            nbt.getString(LABEL_KEY),
            BlockPos.fromLong(nbt.getLong(POSITION_KEY)),
            nbt.getLong(FIRST_SEEN_GAME_TIME_KEY),
            nbt.getLong(LAST_SEEN_GAME_TIME_KEY),
            nbt.getInt(SIGHTINGS_KEY)
        );
    }
}
