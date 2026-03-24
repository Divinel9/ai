package dev.aicompanion.mod.observation;

public final class CombatStyleObserver {
    private int meleeHits;
    private int rangedHits;
    private int shieldBlocks;
    private int retreats;
    private int rushes;

    public String observe(String actionType) {
        try {
            if (actionType == null || actionType.isBlank()) {
                return statusCode("idle");
            }
            switch (actionType.toLowerCase(java.util.Locale.ROOT)) {
                case "melee_hit" -> this.meleeHits++;
                case "ranged_hit" -> this.rangedHits++;
                case "shield_block" -> this.shieldBlocks++;
                case "retreat" -> this.retreats++;
                case "rush" -> this.rushes++;
                default -> { /* unrecognized action */ }
            }
            return statusCode("observed");
        } catch (Exception e) {
            return statusCode("error");
        }
    }

    public String detectStyle() {
        int total = this.meleeHits + this.rangedHits + this.shieldBlocks + this.retreats + this.rushes;
        if (total == 0) {
            return "unknown";
        }
        if (this.rangedHits > this.meleeHits && this.rangedHits > this.shieldBlocks) {
            return "ranged";
        }
        if (this.shieldBlocks > this.meleeHits && this.retreats > this.rushes) {
            return "defensive";
        }
        if (this.rushes > this.retreats && this.meleeHits > this.rangedHits) {
            return "aggressive";
        }
        return "balanced";
    }

    public int getTotalActions() {
        return this.meleeHits + this.rangedHits + this.shieldBlocks + this.retreats + this.rushes;
    }

    public String statusCode(String state) {
        return "observation:combat_style:state=" + state
            + ":style=" + detectStyle()
            + ":melee=" + this.meleeHits
            + ":ranged=" + this.rangedHits
            + ":blocks=" + this.shieldBlocks
            + ":total=" + getTotalActions();
    }
}
