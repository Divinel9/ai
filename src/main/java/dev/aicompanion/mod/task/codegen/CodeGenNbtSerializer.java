package dev.aicompanion.mod.task.codegen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public final class CodeGenNbtSerializer {
    public NbtCompound serialize(CodeGenerationEngine engine) {
        NbtCompound root = new NbtCompound();
        if (engine == null) {
            return root;
        }
        root.put("Cache", serializeCache(engine.cacheSnapshot()));
        root.put("Logs", serializeLogs(engine.logs()));
        root.putDouble("HourlyCost", engine.costTracker().hourlyCost());
        root.putDouble("DailyCost", engine.costTracker().dailyCost());
        root.putLong("HourlyStart", engine.costTracker().hourlyWindowStartedAt());
        root.putLong("DailyStart", engine.costTracker().dailyWindowStartedAt());
        root.putString("LastStatus", engine.lastStatus());
        return root;
    }

    public void deserialize(NbtCompound nbt, CodeGenerationEngine engine) {
        if (nbt == null || engine == null) {
            return;
        }
        engine.restoreState(
            deserializeCache(nbt.getCompound("Cache")),
            deserializeLogs(nbt.getList("Logs", NbtElement.COMPOUND_TYPE)),
            new CodeGenerationEngine.CostTracker(
                nbt.contains("HourlyCost", NbtElement.DOUBLE_TYPE) ? nbt.getDouble("HourlyCost") : 0.0D,
                nbt.contains("DailyCost", NbtElement.DOUBLE_TYPE) ? nbt.getDouble("DailyCost") : 0.0D,
                nbt.contains("HourlyStart", NbtElement.LONG_TYPE) ? nbt.getLong("HourlyStart") : 0L,
                nbt.contains("DailyStart", NbtElement.LONG_TYPE) ? nbt.getLong("DailyStart") : 0L
            ),
            nbt.getString("LastStatus")
        );
    }

    private static NbtCompound serializeCache(java.util.Map<String, CodeGenerationEngine.CachedCode> cache) {
        NbtCompound root = new NbtCompound();
        cache.forEach((key, value) -> {
            NbtCompound entry = new NbtCompound();
            entry.putString("Code", value.code());
            entry.putLong("CreatedAt", value.createdAt());
            root.put(key, entry);
        });
        return root;
    }

    private static java.util.Map<String, CodeGenerationEngine.CachedCode> deserializeCache(NbtCompound nbt) {
        java.util.Map<String, CodeGenerationEngine.CachedCode> cache = new java.util.LinkedHashMap<>();
        for (String key : nbt.getKeys()) {
            NbtCompound entry = nbt.getCompound(key);
            cache.put(key, new CodeGenerationEngine.CachedCode(entry.getString("Code"), entry.getLong("CreatedAt")));
        }
        return cache;
    }

    private static NbtList serializeLogs(List<CodeGenerationEngine.CodeGenerationLog> logs) {
        NbtList list = new NbtList();
        for (CodeGenerationEngine.CodeGenerationLog log : logs) {
            NbtCompound entry = new NbtCompound();
            entry.putString("Task", log.taskDescription());
            entry.putString("Prompt", log.prompt());
            entry.putString("Result", log.resultCode());
            entry.putDouble("Cost", log.cost());
            entry.putBoolean("Success", log.success());
            entry.putLong("Tick", log.tick());
            list.add(entry);
        }
        return list;
    }

    private static List<CodeGenerationEngine.CodeGenerationLog> deserializeLogs(NbtList list) {
        List<CodeGenerationEngine.CodeGenerationLog> logs = new ArrayList<>();
        for (int index = 0; index < list.size(); index++) {
            NbtCompound entry = list.getCompound(index);
            logs.add(new CodeGenerationEngine.CodeGenerationLog(
                entry.getString("Task"),
                entry.getString("Prompt"),
                entry.getString("Result"),
                entry.contains("Cost", NbtElement.DOUBLE_TYPE) ? entry.getDouble("Cost") : 0.0D,
                entry.getBoolean("Success"),
                entry.getLong("Tick")
            ));
        }
        return List.copyOf(logs);
    }
}
