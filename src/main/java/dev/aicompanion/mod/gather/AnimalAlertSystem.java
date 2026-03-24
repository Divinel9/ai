package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

final class AnimalAlertSystem {
    static final int ALERT_HOSTILE_RADIUS = 20;
    static final int FOOD_CRITICAL_LEVEL = 4;

    String birthCode(String animalType, int count) {
        return "animal:alert:birth:type=" + normalize(animalType) + ":count=" + Math.max(0, count);
    }

    String escapeCode(String animalType, int count) {
        return "animal:alert:escape:type=" + normalize(animalType) + ":count=" + Math.max(0, count);
    }

    String slaughterCode(String animalType, int count) {
        return "animal:alert:slaughter:type=" + normalize(animalType) + ":count=" + Math.max(0, count);
    }

    int checkHostileNearPen(BlockPos penCenter, int radius, ServerWorld world) {
        if (penCenter == null || world == null) {
            return 0;
        }
        int normalizedRadius = Math.max(0, radius);
        return world.getEntitiesByClass(
            HostileEntity.class,
            new Box(penCenter).expand(normalizedRadius),
            entity -> entity != null && entity.isAlive()
        ).size();
    }

    String hostileCode(BlockPos penCenter, int hostileCount, int radius) {
        BlockPos origin = penCenter == null ? BlockPos.ORIGIN : penCenter;
        return "animal:alert:hostile:pos="
            + origin.getX() + "," + origin.getY() + "," + origin.getZ()
            + ":count=" + Math.max(0, hostileCount)
            + ":radius=" + Math.max(0, radius);
    }

    String checkAlerts(int animalCount, int previousCount, boolean hostileNearby, int foodLevel) {
        int countDiff = Math.max(0, previousCount) - Math.max(0, animalCount);
        if (hostileNearby) {
            return "hostile";
        }
        if (countDiff > 0) {
            return "population_drop";
        }
        if (Math.max(0, foodLevel) <= FOOD_CRITICAL_LEVEL) {
            return "food_low";
        }
        return "none";
    }

    String getAlertLevel(int countDiff, boolean hostile) {
        if (hostile || Math.max(0, countDiff) >= 2) {
            return "critical";
        }
        if (Math.max(0, countDiff) >= 1) {
            return "warning";
        }
        return "none";
    }

    String getAlertMessage(String alertType, int value) {
        return "animal:alert_message:type=" + normalize(alertType) + ":value=" + Math.max(0, value);
    }

    boolean shouldEmergencyAction(String alertLevel) {
        return "critical".equalsIgnoreCase(alertLevel);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "animal" : value.toLowerCase(Locale.ROOT);
    }
}
