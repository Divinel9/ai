package dev.aicompanion.mod.gather;

import java.util.Map;
import net.minecraft.nbt.NbtCompound;

final class AnimalSystemCodec {
    NbtCompound encode(Map<String, Integer> populations, Map<String, Integer> targets, String lastEvent) {
        NbtCompound root = new NbtCompound();
        NbtCompound herd = new NbtCompound();
        NbtCompound goal = new NbtCompound();
        if (populations != null) {
            populations.forEach((key, value) -> herd.putInt(normalizeKey(key), Math.max(0, value)));
        }
        if (targets != null) {
            targets.forEach((key, value) -> goal.putInt(normalizeKey(key), Math.max(0, value)));
        }
        root.put("herd", herd);
        root.put("goal", goal);
        root.putString("event", lastEvent == null || lastEvent.isBlank() ? "none" : lastEvent);
        return root;
    }

    String emitCode(NbtCompound root) {
        int herdEntries = root != null && root.contains("herd") ? root.getCompound("herd").getKeys().size() : 0;
        int goalEntries = root != null && root.contains("goal") ? root.getCompound("goal").getKeys().size() : 0;
        return "animal:codec:herd=" + Math.max(0, herdEntries) + ":goal=" + Math.max(0, goalEntries);
    }

    private String normalizeKey(String key) {
        return key == null || key.isBlank() ? "animal" : key;
    }
}
