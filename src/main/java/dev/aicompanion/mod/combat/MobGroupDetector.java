package dev.aicompanion.mod.combat;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class MobGroupDetector {
    static final int GROUP_DANGER_THRESHOLD = 3;
    static final String GROUP_WARNING_CODE = "combat.group_warning";
    static final int GROUP_SMALL = 3;
    static final int GROUP_LARGE = 6;
    static final int GROUP_HORDE = 10;

    private MobGroupDetector() {
    }

    public static int countNearbyHostiles(ServerWorld world, Vec3d center, double radius) {
        if (world == null || center == null || radius <= 0.0D) {
            return 0;
        }
        Box bounds = new Box(center, center).expand(radius);
        List<MobEntity> hostiles = world.getEntitiesByClass(MobEntity.class, bounds, hostile -> hostile.isAlive() && CombatController.isCombatThreatForTest(hostile));
        return hostiles.size();
    }

    public static boolean isGroupDanger(int hostileCount) {
        return hostileCount >= GROUP_DANGER_THRESHOLD;
    }

    public static boolean isGroupDanger(ServerWorld world, CompanionEntity companion, double radius) {
        if (companion == null) {
            return false;
        }
        return isGroupDanger(countNearbyHostiles(world, companion.getPos(), radius));
    }

    public static String emitGroupWarning(int groupSize, String primaryType) {
        String scale = groupSize >= GROUP_HORDE ? "horde" : groupSize >= GROUP_LARGE ? "large" : groupSize >= GROUP_SMALL ? "small" : "none";
        return GROUP_WARNING_CODE + ":" + scale + ":" + (primaryType == null ? "unknown" : primaryType);
    }
}
