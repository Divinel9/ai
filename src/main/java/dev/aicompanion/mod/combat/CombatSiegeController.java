package dev.aicompanion.mod.combat;

public final class CombatSiegeController {
    public SiegePlan plan(int raiderCount, boolean captainPresent, boolean gateOpen, boolean rangedSupport) {
        String posture = captainPresent ? "focus_captain" : raiderCount >= 6 ? "contain" : "push";
        boolean breach = gateOpen && rangedSupport;
        int urgency = captainPresent ? 5 : raiderCount >= 6 ? 4 : 3;
        return new SiegePlan(posture, breach, urgency);
    }

    public record SiegePlan(String posture, boolean breachWindow, int urgency) {
    }
}
