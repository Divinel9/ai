package dev.aicompanion.mod.combat;

public final class CombatAggroManager {
    public AggroPlan evaluate(String hostileType, double damageDealt, double distance, boolean ownerThreatened) {
        double score = Math.max(0.0D, damageDealt * 0.4D + (ownerThreatened ? 3.0D : 0.0D) + Math.max(0.0D, 12.0D - distance) * 0.2D);
        boolean taunt = ownerThreatened || score >= 5.0D;
        String reason = ownerThreatened ? "protect_owner" : score >= 5.0D ? "hold_target" : "observe";
        return new AggroPlan(hostileType == null ? "unknown" : hostileType, score, taunt, reason);
    }

    public record AggroPlan(String hostileType, double priorityScore, boolean shouldTaunt, String reason) {
    }
}
