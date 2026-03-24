package dev.aicompanion.mod.combat;

public final class CombatRaidDefender {
    public RaidPlan plan(int raiderCount, boolean villagersExposed, boolean bellNearby, boolean captainPresent) {
        String objective = villagersExposed ? "protect_villagers" : captainPresent ? "drop_captain" : bellNearby ? "regroup_bell" : "sweep";
        int pressure = raiderCount + (villagersExposed ? 2 : 0) + (captainPresent ? 2 : 0);
        return new RaidPlan(objective, pressure);
    }

    public record RaidPlan(String objective, int pressure) {
    }
}
