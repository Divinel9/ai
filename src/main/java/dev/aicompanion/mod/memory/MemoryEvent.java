package dev.aicompanion.mod.memory;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

public record MemoryEvent(
    MemoryEventType type,
    String summary,
    int importance,
    long gameTime,
    BlockPos position
) {
    private static final String TYPE_KEY = "Type";
    private static final String SUMMARY_KEY = "Summary";
    private static final String IMPORTANCE_KEY = "Importance";
    private static final String GAME_TIME_KEY = "GameTime";
    private static final String POSITION_KEY = "Position";

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString(TYPE_KEY, this.type.name());
        nbt.putString(SUMMARY_KEY, this.summary);
        nbt.putInt(IMPORTANCE_KEY, this.importance);
        nbt.putLong(GAME_TIME_KEY, this.gameTime);
        nbt.putLong(POSITION_KEY, this.position != null ? this.position.asLong() : 0L);
        return nbt;
    }

    public static MemoryEvent fromNbt(NbtCompound nbt) {
        return new MemoryEvent(
            MemoryEventType.valueOf(nbt.getString(TYPE_KEY)),
            nbt.getString(SUMMARY_KEY),
            nbt.getInt(IMPORTANCE_KEY),
            nbt.getLong(GAME_TIME_KEY),
            BlockPos.fromLong(nbt.getLong(POSITION_KEY))
        );
    }
}
