package dev.aicompanion.mod.gather;

public final class MiningDiamondOptimizer {
    public DiamondPlan plan(String query, int targetY, int oreMatches, boolean caveOpen, boolean lavaRisk) {
        boolean active = query != null && query.toLowerCase(java.util.Locale.ROOT).contains("diamond");
        String mode = active ? (lavaRisk ? "guarded" : oreMatches > 0 ? "extract" : "probe") : "standby";
        String statusCode = "gather:mining:diamond:active=" + active
            + ":target_y=" + targetY
            + ":mode=" + mode
            + ":cave=" + caveOpen;
        return new DiamondPlan(active, targetY, mode, statusCode);
    }

    public record DiamondPlan(boolean active, int targetY, String mode, String statusCode) {
        public DiamondPlan {
            mode = mode == null || mode.isBlank() ? "standby" : mode;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:diamond:active=false:target_y=-59:mode=standby:cave=false"
                : statusCode;
        }
    }
}
