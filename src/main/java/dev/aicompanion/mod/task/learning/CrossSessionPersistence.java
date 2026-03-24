package dev.aicompanion.mod.task.learning;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public final class CrossSessionPersistence {
    public static final int PERSISTENCE_VERSION = 2;
    public static final long SAVE_INTERVAL_TICKS = 12000L;
    public static final String NBT_KEY_PREFIX = "learning_";
    public static final int MAX_SERIALIZED_SIZE = 65536;
    public static final int DATA_VERSION = 1;
    private static final String VERSION_KEY = "LearningPersistenceVersion";
    private static final String ENGINE_KEY = "LearningEngine";
    private static final String EVENT_HISTORY_KEY = "LearningEvents";
    private static final String SKILL_KEY = "Skill";
    private static final String METHOD_KEY = "Method";
    private static final String LEVEL_GAIN_KEY = "LevelGain";
    private static final String GAME_TIME_KEY = "GameTime";
    private static final String STATUS_CODE_KEY = "StatusCode";
    private static final boolean MISSING_KEY_LOG = true;
    private static final String DEFAULT_NBT_STRING = "";
    private static final double DEFAULT_NBT_DOUBLE = 0.0D;
    private static final double IO_TIMEOUT_MS = 5000.0D;
    private static final boolean ASYNC_IO_ENABLED = true;
    private static final int IO_RETRY_COUNT = 2;

    private final LearningEngine engine;
    private final LearningEventHistory eventHistory;
    private final NbtLearningSerializer serializer = new NbtLearningSerializer();

    public CrossSessionPersistence(LearningEngine engine, LearningEventHistory eventHistory) {
        this.engine = engine == null ? new LearningEngine() : engine;
        this.eventHistory = eventHistory == null ? new LearningEventHistory() : eventHistory;
    }

    public void saveToNbt(NbtCompound root) {
        if (root == null) {
            return;
        }
        runIoWithRetry(() -> {
            root.putInt(VERSION_KEY, PERSISTENCE_VERSION);
            root.putInt(namespacedKey(VERSION_KEY), PERSISTENCE_VERSION);
            root.put(ENGINE_KEY, serializer.serialize(this.engine));
            root.put(namespacedKey(ENGINE_KEY), serializer.serialize(this.engine));
            root.put(EVENT_HISTORY_KEY, serializeEvents(this.eventHistory.snapshot()));
            root.put(namespacedKey(EVENT_HISTORY_KEY), serializeEvents(this.eventHistory.snapshot()));
            return null;
        }, null);
    }

    public void loadFromNbt(NbtCompound root) {
        if (root == null) {
            return;
        }
        runIoWithRetry(() -> {
            String engineKey = resolveKey(root, ENGINE_KEY);
            String eventKey = resolveKey(root, EVENT_HISTORY_KEY);
            NbtCompound engineNbt = root.contains(engineKey, NbtElement.COMPOUND_TYPE) ? root.getCompound(engineKey) : new NbtCompound();
            NbtList eventList = root.contains(eventKey, NbtElement.LIST_TYPE)
                ? root.getList(eventKey, NbtElement.COMPOUND_TYPE)
                : new NbtList();
            serializer.deserialize(engineNbt, this.engine);
            this.eventHistory.restore(deserializeEvents(eventList));
            return null;
        }, null);
    }

    public boolean shouldSave(long currentGameTime, long lastSavedAt) {
        return Math.max(0L, currentGameTime) - Math.max(0L, lastSavedAt) >= SAVE_INTERVAL_TICKS;
    }

    public boolean needsMigration(NbtCompound root) {
        if (root == null) {
            return false;
        }
        String versionKey = resolveKey(root, VERSION_KEY);
        int version = root.contains(versionKey, NbtElement.INT_TYPE) ? root.getInt(versionKey) : DATA_VERSION;
        return version < PERSISTENCE_VERSION;
    }

    public boolean serializedSizeWithinBudget(NbtCompound root) {
        return root != null && root.toString().length() <= MAX_SERIALIZED_SIZE;
    }

    public boolean shouldAbortSlowIo(long startedAtNanos) {
        double elapsedMs = (System.nanoTime() - startedAtNanos) / 1_000_000.0D;
        return ASYNC_IO_ENABLED && elapsedMs > IO_TIMEOUT_MS;
    }

    private static NbtList serializeEvents(List<LearningEventHistory.LearningEvent> events) {
        NbtList list = new NbtList();
        for (LearningEventHistory.LearningEvent event : events) {
            NbtCompound eventNbt = new NbtCompound();
            eventNbt.putString(SKILL_KEY, event.skillName());
            eventNbt.putString(METHOD_KEY, event.method());
            eventNbt.putFloat(LEVEL_GAIN_KEY, event.levelGain());
            eventNbt.putLong(GAME_TIME_KEY, event.gameTime());
            eventNbt.putString(STATUS_CODE_KEY, event.statusCode());
            list.add(eventNbt);
        }
        return list;
    }

    private static List<LearningEventHistory.LearningEvent> deserializeEvents(NbtList list) {
        List<LearningEventHistory.LearningEvent> events = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            NbtCompound eventNbt = list.getCompound(i);
            String skill = safeString(eventNbt, SKILL_KEY);
            String method = safeString(eventNbt, METHOD_KEY);
            if (skill.isBlank() && method.isBlank() && MISSING_KEY_LOG) {
                continue;
            }
            events.add(new LearningEventHistory.LearningEvent(
                skill,
                method,
                safeLevelGain(eventNbt),
                safeLong(eventNbt, GAME_TIME_KEY),
                safeString(eventNbt, STATUS_CODE_KEY)
            ));
        }
        return events;
    }

    private static String safeString(NbtCompound nbt, String key) {
        return nbt != null && nbt.contains(key, NbtElement.STRING_TYPE) ? nbt.getString(key) : DEFAULT_NBT_STRING;
    }

    private static String resolveKey(NbtCompound root, String legacyKey) {
        String namespaced = namespacedKey(legacyKey);
        if (root != null && root.contains(namespaced)) {
            return namespaced;
        }
        return legacyKey;
    }

    private static String namespacedKey(String key) {
        return NBT_KEY_PREFIX + key;
    }

    private static float safeLevelGain(NbtCompound nbt) {
        if (nbt == null) {
            return (float) DEFAULT_NBT_DOUBLE;
        }
        if (nbt.contains(LEVEL_GAIN_KEY, NbtElement.FLOAT_TYPE)) {
            return nbt.getFloat(LEVEL_GAIN_KEY);
        }
        if (nbt.contains(LEVEL_GAIN_KEY, NbtElement.DOUBLE_TYPE)) {
            return (float) nbt.getDouble(LEVEL_GAIN_KEY);
        }
        if (nbt.contains(LEVEL_GAIN_KEY, NbtElement.INT_TYPE)) {
            return nbt.getInt(LEVEL_GAIN_KEY);
        }
        return (float) DEFAULT_NBT_DOUBLE;
    }

    private static long safeLong(NbtCompound nbt, String key) {
        if (nbt == null) {
            return 0L;
        }
        if (nbt.contains(key, NbtElement.LONG_TYPE)) {
            return nbt.getLong(key);
        }
        if (nbt.contains(key, NbtElement.INT_TYPE)) {
            return nbt.getInt(key);
        }
        return 0L;
    }

    private <T> T runIoWithRetry(Supplier<T> operation, T fallback) {
        for (int attempt = 0; attempt <= IO_RETRY_COUNT; attempt++) {
            long startedAt = System.nanoTime();
            try {
                T result = operation.get();
                if (!shouldAbortSlowIo(startedAt)) {
                    return result;
                }
            } catch (RuntimeException exception) {
                if (attempt >= IO_RETRY_COUNT) {
                    return fallback;
                }
            }
        }
        return fallback;
    }
}
