package dev.aicompanion.mod.task.skill;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public final class SkillLifecycleNbtSerializer {
    private final SkillNbtSerializer skillSerializer = new SkillNbtSerializer();

    public NbtCompound serialize(SkillLifecycleManager manager) {
        NbtCompound root = new NbtCompound();
        if (manager == null) {
            return root;
        }
        NbtCompound usage = new NbtCompound();
        manager.usageCount().forEach(usage::putInt);
        root.put("Usage", usage);
        NbtCompound retired = new NbtCompound();
        manager.retiredSkills().forEach((name, skill) -> retired.put(name, this.skillSerializer.serialize(skill)));
        root.put("Retired", retired);
        root.putString("LastStatus", manager.lastStatus());
        return root;
    }

    public void deserialize(NbtCompound nbt, SkillLifecycleManager manager) {
        if (nbt == null || manager == null) {
            return;
        }
        Map<String, Integer> usage = new LinkedHashMap<>();
        NbtCompound usageNbt = nbt.getCompound("Usage");
        for (String key : usageNbt.getKeys()) {
            usage.put(key, usageNbt.getInt(key));
        }
        Map<String, SkillRecord> retired = new LinkedHashMap<>();
        NbtCompound retiredNbt = nbt.getCompound("Retired");
        for (String key : retiredNbt.getKeys()) {
            SkillRecord record = this.skillSerializer.deserialize(retiredNbt.getCompound(key));
            if (record != null) {
                retired.put(key, record);
            }
        }
        manager.restoreState(usage, retired, nbt.getString("LastStatus"));
    }
}
