package dev.aicompanion.mod.gather.crossdomain;

import net.minecraft.nbt.NbtCompound;

public final class CrossDomainNbtSerializer {
    public NbtCompound serialize(CrossDomainSkillEngine engine) {
        NbtCompound nbt = new NbtCompound();
        if (engine != null) {
            engine.writeNbt(nbt);
        }
        return nbt;
    }

    public void deserialize(NbtCompound nbt, CrossDomainSkillEngine engine) {
        if (engine == null || nbt == null) {
            return;
        }
        engine.readNbt(nbt);
    }
}
