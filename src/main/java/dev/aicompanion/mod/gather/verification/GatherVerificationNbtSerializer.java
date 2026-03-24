package dev.aicompanion.mod.gather.verification;

import net.minecraft.nbt.NbtCompound;

public final class GatherVerificationNbtSerializer {
    public NbtCompound serialize(GatherVerificationIntegrator integrator) {
        NbtCompound nbt = new NbtCompound();
        if (integrator == null) {
            return nbt;
        }
        integrator.writeNbt(nbt);
        return nbt;
    }

    public void deserialize(NbtCompound nbt, GatherVerificationIntegrator integrator) {
        if (integrator == null || nbt == null) {
            return;
        }
        integrator.readNbt(nbt);
    }
}
