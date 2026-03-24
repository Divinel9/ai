package dev.aicompanion.mod.task.quality;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.NbtCompound;

public final class NbtIntegrityChecker {
    public static final int NBT_MAX_SIZE_BYTES = 65536;

    public List<String> checkIntegrity(NbtCompound data, List<String> requiredKeys) {
        List<String> issues = new ArrayList<>();
        if (data == null) {
            issues.add("quality:nbt:missing_root");
            return List.copyOf(issues);
        }
        if (data.toString().length() > NBT_MAX_SIZE_BYTES) {
            issues.add("quality:nbt:size_exceeded");
        }
        if (requiredKeys != null) {
            for (String key : requiredKeys) {
                if (key == null || key.isBlank()) {
                    continue;
                }
                if (!data.contains(key)) {
                    issues.add("quality:nbt:missing_key=" + key);
                }
            }
        }
        return List.copyOf(issues);
    }
}
