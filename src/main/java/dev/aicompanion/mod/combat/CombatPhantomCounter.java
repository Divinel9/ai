package dev.aicompanion.mod.combat;

public final class CombatPhantomCounter {
    public PhantomPlan plan(int phantomCount, int insomniaDays, boolean openSky, boolean rangedReady) {
        String response = rangedReady ? "ranged_pickoff" : openSky ? "roof_up" : "melee_guard";
        int urgency = phantomCount + Math.max(0, insomniaDays - 2);
        return new PhantomPlan(response, urgency);
    }

    public record PhantomPlan(String response, int urgency) {
    }
}
