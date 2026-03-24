package dev.aicompanion.mod.task.planning;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;

public final class EmergencyPlanActivator {
    public static final int EMERGENCY_PRIORITY_BOOST = 100;
    private static final double CRITICAL_HEALTH = 3.0D;
    private static final double CREEPER_EMERGENCY_RANGE = 5.0D;
    private static final double LAVA_EMERGENCY_RANGE = 3.0D;

    private final Map<CompanionEntity, ActivationRecord> activations = new IdentityHashMap<>();

    public void activateEmergency(CompanionEntity companion, EmergencyType type) {
        if (companion == null || type == null) {
            return;
        }
        this.activations.put(companion, new ActivationRecord(type, EMERGENCY_PRIORITY_BOOST, companion.age));
    }

    ActivationRecord lastActivationForTest(CompanionEntity companion) {
        return this.activations.get(companion);
    }

    public EmergencyType evaluate(CompanionEntity companion, double creeperDistance, double lavaDistance, double threatScore) {
        if (companion == null) {
            return null;
        }
        if (companion.getHealth() <= CRITICAL_HEALTH) {
            activateEmergency(companion, EmergencyType.LOW_HEALTH);
            return EmergencyType.LOW_HEALTH;
        }
        if (creeperDistance >= 0.0D && creeperDistance <= CREEPER_EMERGENCY_RANGE) {
            activateEmergency(companion, EmergencyType.COMBAT);
            return EmergencyType.COMBAT;
        }
        if (lavaDistance >= 0.0D && lavaDistance <= LAVA_EMERGENCY_RANGE) {
            activateEmergency(companion, EmergencyType.FIRE);
            return EmergencyType.FIRE;
        }
        if (companion.getWorld() != null && companion.getWorld().isNight() && threatScore >= 0.6D) {
            activateEmergency(companion, EmergencyType.NIGHTFALL);
            return EmergencyType.NIGHTFALL;
        }
        return null;
    }

    public String emitStatusCode(CompanionEntity companion) {
        ActivationRecord record = this.activations.get(companion);
        if (record == null) {
            return "task:emergency:none";
        }
        return "task:emergency:type="
            + record.type().name().toLowerCase(Locale.ROOT)
            + ":priority_boost="
            + record.priorityBoost()
            + ":tick="
            + record.activatedTick();
    }

    public enum EmergencyType {
        COMBAT,
        FIRE,
        LOW_HEALTH,
        NIGHTFALL
    }

    public record ActivationRecord(EmergencyType type, int priorityBoost, long activatedTick) {
        public ActivationRecord {
            type = type == null ? EmergencyType.COMBAT : type;
            priorityBoost = Math.max(0, priorityBoost);
            activatedTick = Math.max(0L, activatedTick);
        }
    }
}
