package dev.aicompanion.mod.relationship;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Tracks attackers and manages revenge targeting.
 * Remembers who hurt the companion, expresses anger/grudge toward specific mobs,
 * and prioritizes revenge targets in combat.
 */
public final class RevengeSystem {
    private static final int MAX_TRACKED = 20;
    private static final long GRUDGE_DECAY_TICKS = 72000L; // 1 hour

    private final Map<String, AttackerRecord> attackers = new LinkedHashMap<>();

    public String recordAttacker(String attackerId, String attackerType, double damage) {
        try {
            if (attackerId == null || attackerId.isBlank()) {
                return "revenge:error:no_attacker";
            }
            AttackerRecord existing = attackers.get(attackerId);
            if (existing != null) {
                attackers.put(attackerId, new AttackerRecord(
                    attackerId, attackerType,
                    existing.totalDamage() + damage,
                    existing.attackCount() + 1,
                    System.currentTimeMillis()
                ));
            } else {
                attackers.put(attackerId, new AttackerRecord(
                    attackerId, attackerType, damage, 1, System.currentTimeMillis()
                ));
            }
            while (attackers.size() > MAX_TRACKED) {
                String oldest = attackers.keySet().iterator().next();
                attackers.remove(oldest);
            }
            return "revenge:recorded:attacker=" + attackerType + ":damage=" + String.format("%.1f", damage);
        } catch (Exception e) {
            return "revenge:error:" + e.getMessage();
        }
    }

    public boolean hasGrudgeAgainst(String attackerId) {
        try {
            return attackers.containsKey(attackerId);
        } catch (Exception e) {
            return false;
        }
    }

    public double getGrudgeLevel(String attackerId) {
        try {
            AttackerRecord record = attackers.get(attackerId);
            if (record == null) return 0.0;
            return record.totalDamage() * record.attackCount();
        } catch (Exception e) {
            return 0.0;
        }
    }

    public List<AttackerRecord> getPriorityTargets() {
        try {
            return attackers.values().stream()
                .sorted(Comparator.comparingDouble(
                    (AttackerRecord r) -> r.totalDamage() * r.attackCount()).reversed())
                .toList();
        } catch (Exception e) {
            return List.of();
        }
    }

    public String expressAnger(String attackerId) {
        try {
            AttackerRecord record = attackers.get(attackerId);
            if (record == null) return "revenge:no_grudge";
            if (record.totalDamage() > 20.0) {
                return "revenge:anger:intense:target=" + record.attackerType();
            }
            return "revenge:anger:mild:target=" + record.attackerType();
        } catch (Exception e) {
            return "revenge:error:" + e.getMessage();
        }
    }

    public void clearGrudge(String attackerId) {
        try {
            attackers.remove(attackerId);
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[RevengeSystem] Swallowed exception", ignored);
        }
    }

    public String statusCode() {
        return "revenge:tracked=" + attackers.size();
    }

    public record AttackerRecord(String attackerId, String attackerType, double totalDamage,
                                 int attackCount, long lastAttackTime) {}
}
