package dev.aicompanion.mod.learning;

import com.google.gson.JsonObject;
import net.minecraft.nbt.NbtCompound;

public record DemonstrationSample(
    String actionId,
    String target,
    boolean success,
    long gameTime,
    String source,
    JsonObject params
) {
    private static final String ACTION_ID_KEY = "ActionId";
    private static final String TARGET_KEY = "Target";
    private static final String SUCCESS_KEY = "Success";
    private static final String GAME_TIME_KEY = "GameTime";
    private static final String SOURCE_KEY = "Source";
    private static final String PARAMS_KEY = "Params";

    public DemonstrationSample {
        actionId = actionId == null ? "" : actionId;
        target = target == null ? "" : target;
        source = source == null ? "" : source;
        params = params == null ? new JsonObject() : params.deepCopy();
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString(ACTION_ID_KEY, this.actionId);
        nbt.putString(TARGET_KEY, this.target);
        nbt.putBoolean(SUCCESS_KEY, this.success);
        nbt.putLong(GAME_TIME_KEY, this.gameTime);
        nbt.putString(SOURCE_KEY, this.source);
        nbt.putString(PARAMS_KEY, this.params.toString());
        return nbt;
    }

    public static DemonstrationSample fromNbt(NbtCompound nbt) {
        JsonObject params;
        try {
            params = com.google.gson.JsonParser.parseString(nbt.getString(PARAMS_KEY)).getAsJsonObject();
        } catch (RuntimeException exception) {
            params = new JsonObject();
        }
        return new DemonstrationSample(
            nbt.getString(ACTION_ID_KEY),
            nbt.getString(TARGET_KEY),
            nbt.getBoolean(SUCCESS_KEY),
            nbt.getLong(GAME_TIME_KEY),
            nbt.getString(SOURCE_KEY),
            params
        );
    }
}
