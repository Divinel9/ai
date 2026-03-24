package dev.aicompanion.mod.ai.confidence;

import net.minecraft.nbt.NbtCompound;

public final class ConfidenceNbtSerializer {
    static final String NBT_KEY_CONFIDENCE = "Confidence";
    static final String NBT_KEY_MASTERY = "MasteryData";

    public void writeNbt(NbtCompound nbt, double confidence) {
        if (nbt == null) {
            return;
        }
        nbt.putDouble(NBT_KEY_CONFIDENCE, clamp(confidence));
    }

    public double readNbt(NbtCompound nbt) {
        if (nbt == null || !nbt.contains(NBT_KEY_CONFIDENCE)) {
            return 0.5D;
        }
        return clamp(nbt.getDouble(NBT_KEY_CONFIDENCE));
    }

    public void writeNbt(NbtCompound nbt, ConfidenceTracker tracker) {
        writeNbt(nbt, tracker == null ? ConfidenceTracker.INITIAL_CONFIDENCE : tracker.getConfidence());
    }

    public void readNbt(NbtCompound nbt, ConfidenceTracker tracker) {
        if (tracker == null) {
            return;
        }
        tracker.restore(readNbt(nbt));
    }

    public void writeMasteryNbt(NbtCompound nbt, MasteryTracker tracker) {
        if (nbt == null || tracker == null) {
            return;
        }
        NbtCompound masteryNbt = new NbtCompound();
        tracker.getExperienceMap().forEach(masteryNbt::putInt);
        nbt.put(NBT_KEY_MASTERY, masteryNbt);
    }

    public void readMasteryNbt(NbtCompound nbt, MasteryTracker tracker) {
        if (nbt == null || tracker == null || !nbt.contains(NBT_KEY_MASTERY)) {
            return;
        }
        NbtCompound masteryNbt = nbt.getCompound(NBT_KEY_MASTERY);
        for (String key : masteryNbt.getKeys()) {
            tracker.restoreExperience(key, masteryNbt.getInt(key));
        }
    }

    private double clamp(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }
}
