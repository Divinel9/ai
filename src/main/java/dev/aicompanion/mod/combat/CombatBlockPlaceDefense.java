package dev.aicompanion.mod.combat;

public final class CombatBlockPlaceDefense {
    public BlockDefensePlan plan(String threatType, int blockCount, double threatDistance) {
        boolean buildWall = blockCount > 0 && threatDistance <= 6.0D;
        String structure = "projectile".equals(threatType) ? "shield_wall" : "panic_pillar";
        return new BlockDefensePlan(buildWall, buildWall ? structure : "none", Math.max(0, blockCount - 1));
    }

    public record BlockDefensePlan(boolean placeBlock, String structure, int remainingEstimate) {
    }
}
