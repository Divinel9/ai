package dev.aicompanion.mod.memory;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;

public final class PlayerHabitAnalyzer {
    private static final String SPRINT_TICKS_KEY = "SprintTicks";
    private static final String SNEAK_TICKS_KEY = "SneakTicks";
    private static final String COMMAND_COUNT_KEY = "CommandCount";
    private static final String OBSERVATION_TICKS_KEY = "ObservationTicks";
    private static final String COMBAT_TICKS_KEY = "CombatTicks";
    private static final String BASE_PROXIMITY_TICKS_KEY = "BaseProximityTicks";

    private int sprintTicks;
    private int sneakTicks;
    private int commandCount;
    private int observationTicks;
    private int combatTicks;
    private int baseProximityTicks;

    public void tick(ServerPlayerEntity player) {
        this.observationTicks++;
        if (player.isSprinting()) {
            this.sprintTicks++;
        }
        if (player.isSneaking()) {
            this.sneakTicks++;
        }
        if (player.getAttacking() != null || player.hurtTime > 0) {
            this.combatTicks++;
        }
        if (player.getSpawnPointPosition() != null && player.getBlockPos().isWithinDistance(player.getSpawnPointPosition(), 20.0D)) {
            this.baseProximityTicks++;
        }
    }

    public void recordCommand() {
        this.commandCount++;
    }

    public HabitProfile snapshot() {
        float sprintRatio = this.observationTicks == 0 ? 0.0F : (float) this.sprintTicks / this.observationTicks;
        float sneakRatio = this.observationTicks == 0 ? 0.0F : (float) this.sneakTicks / this.observationTicks;
        float combatRatio = this.observationTicks == 0 ? 0.0F : (float) this.combatTicks / this.observationTicks;
        float baseAffinity = this.observationTicks == 0 ? 0.0F : (float) this.baseProximityTicks / this.observationTicks;
        String explorationStyle = sprintRatio > 0.35F ? "mobile" : "steady";
        String autonomyPreference = this.commandCount > 20 ? "high-guidance" : "adaptive";
        String combatConfidence = combatRatio > 0.18F ? "battle-tested" : "cautious";
        String homeStyle = baseAffinity > 0.45F ? "settled" : "roaming";
        return new HabitProfile(explorationStyle, autonomyPreference, combatConfidence, homeStyle, sprintRatio, sneakRatio, combatRatio, baseAffinity, this.commandCount);
    }

    public void writeNbt(NbtCompound nbt) {
        nbt.putInt(SPRINT_TICKS_KEY, this.sprintTicks);
        nbt.putInt(SNEAK_TICKS_KEY, this.sneakTicks);
        nbt.putInt(COMMAND_COUNT_KEY, this.commandCount);
        nbt.putInt(OBSERVATION_TICKS_KEY, this.observationTicks);
        nbt.putInt(COMBAT_TICKS_KEY, this.combatTicks);
        nbt.putInt(BASE_PROXIMITY_TICKS_KEY, this.baseProximityTicks);
    }

    public void readNbt(NbtCompound nbt) {
        this.sprintTicks = nbt.getInt(SPRINT_TICKS_KEY);
        this.sneakTicks = nbt.getInt(SNEAK_TICKS_KEY);
        this.commandCount = nbt.getInt(COMMAND_COUNT_KEY);
        this.observationTicks = nbt.getInt(OBSERVATION_TICKS_KEY);
        this.combatTicks = nbt.getInt(COMBAT_TICKS_KEY);
        this.baseProximityTicks = nbt.getInt(BASE_PROXIMITY_TICKS_KEY);
    }
}
