package dev.aicompanion.mod.relationship;

public final class ApologyForgivenessCycle {
    static final String APOLOGY_DETECT_CODE = "rel.apology_detect";
    static final double FORGIVENESS_TRUST_RECOVERY = 5.0D;
    static final long FORGIVENESS_COOLDOWN_TICKS = 12000L;
    static final int MAX_FORGIVABLE_BETRAYALS = 3;

    public String detectApology(String playerMessage) {
        String normalized = playerMessage == null ? "" : playerMessage.trim().toLowerCase();
        if (normalized.contains("dialogue:social:apology") || normalized.contains(APOLOGY_DETECT_CODE)) {
            return APOLOGY_DETECT_CODE;
        }
        return "rel.apology_none";
    }

    public boolean canForgive(int betrayalCount, double currentTrust, long ticksSinceBetrayal) {
        return betrayalCount <= MAX_FORGIVABLE_BETRAYALS
            && currentTrust >= 10.0D
            && ticksSinceBetrayal >= FORGIVENESS_COOLDOWN_TICKS;
    }
}
