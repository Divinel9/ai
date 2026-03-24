package dev.aicompanion.mod.gather.codegen;

import net.minecraft.nbt.NbtCompound;

public final class GatherCodeGenNbtSerializer {
    public NbtCompound serialize(GatherCodeGenerator generator) {
        NbtCompound nbt = new NbtCompound();
        if (generator != null) {
            generator.writeNbt(nbt);
        }
        return nbt;
    }

    public void deserialize(NbtCompound nbt, GatherCodeGenerator generator) {
        if (generator == null || nbt == null) {
            return;
        }
        generator.readNbt(nbt);
    }
}
