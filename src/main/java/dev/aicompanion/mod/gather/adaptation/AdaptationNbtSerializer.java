package dev.aicompanion.mod.gather.adaptation;

import net.minecraft.nbt.NbtCompound;

public final class AdaptationNbtSerializer {
    public NbtCompound serialize(SkillAdaptationEngine engine) {
        NbtCompound nbt = new NbtCompound();
        if (engine != null) {
            engine.writeNbt(nbt);
        }
        return nbt;
    }

    public void deserialize(NbtCompound nbt, SkillAdaptationEngine engine) {
        if (engine == null || nbt == null) {
            return;
        }
        engine.readNbt(nbt);
    }
}
