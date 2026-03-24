package dev.aicompanion.mod.gather.curriculum;

import net.minecraft.nbt.NbtCompound;

public final class GatherCurriculumNbtSerializer {
    public NbtCompound serialize(SurvivalCurriculum survival, EconomyCurriculum economy, FarmingCurriculum farming, CurriculumIntegrator integrator) {
        NbtCompound root = new NbtCompound();
        NbtCompound survivalNbt = new NbtCompound();
        if (survival != null) {
            survival.writeNbt(survivalNbt);
        }
        root.put("Survival", survivalNbt);
        NbtCompound economyNbt = new NbtCompound();
        if (economy != null) {
            economy.writeNbt(economyNbt);
        }
        root.put("Economy", economyNbt);
        NbtCompound farmingNbt = new NbtCompound();
        if (farming != null) {
            farming.writeNbt(farmingNbt);
        }
        root.put("Farming", farmingNbt);
        if (integrator != null) {
            NbtCompound integratorNbt = new NbtCompound();
            integrator.writeNbt(integratorNbt);
            root.put("Integrator", integratorNbt);
        }
        return root;
    }

    public void deserialize(NbtCompound nbt, SurvivalCurriculum survival, EconomyCurriculum economy, FarmingCurriculum farming, CurriculumIntegrator integrator) {
        if (nbt == null) {
            return;
        }
        if (survival != null && nbt.contains("Survival")) {
            survival.readNbt(nbt.getCompound("Survival"));
        }
        if (economy != null && nbt.contains("Economy")) {
            economy.readNbt(nbt.getCompound("Economy"));
        }
        if (farming != null && nbt.contains("Farming")) {
            farming.readNbt(nbt.getCompound("Farming"));
        }
        if (integrator != null && nbt.contains("Integrator")) {
            integrator.readNbt(nbt.getCompound("Integrator"));
        }
    }
}
