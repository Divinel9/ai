package dev.aicompanion.mod.gather;

public final class MiningNetheriteExtractor {
    public NetheritePlan plan(String query, boolean inNether, int targetY, int oreMatches, String dangerLevel) {
        boolean active = inNether && (query != null && (query.contains("netherite") || query.contains("ancient_debris")));
        String mode = active ? (oreMatches > 0 ? "extract" : "survey") : "standby";
        String statusCode = "gather:mining:netherite:active=" + active
            + ":target_y=" + targetY
            + ":mode=" + mode
            + ":danger=" + (dangerLevel == null || dangerLevel.isBlank() ? "low" : dangerLevel);
        return new NetheritePlan(active, targetY, mode, statusCode);
    }

    public record NetheritePlan(boolean active, int targetY, String mode, String statusCode) {
        public NetheritePlan {
            mode = mode == null || mode.isBlank() ? "standby" : mode;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:netherite:active=false:target_y=15:mode=standby:danger=low"
                : statusCode;
        }
    }
}
