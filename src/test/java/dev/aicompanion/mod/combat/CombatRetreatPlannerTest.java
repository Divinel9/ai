package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.CombatRetreatPlanner;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

final class CombatRetreatPlannerTest {
    @Test
    void testDangerZoneRecording() {
        CombatRetreatPlanner planner = new CombatRetreatPlanner();
        planner.recordDangerZone(new BlockPos(0, 64, 0), "danger.creeper", 10L);
        assertEquals(1, planner.getDangerZones().size());
    }

    @Test
    void testRetreatDirectionCalculation() {
        CombatRetreatPlanner planner = new CombatRetreatPlanner();
        Vec3d retreat = planner.calculateRetreatDirection(
            new BlockPos(0, 64, 0),
            List.of(new BlockPos(2, 64, 0)),
            new BlockPos(-10, 64, 0)
        );
        assertTrue(retreat.x < 0.0D);
    }

    @Test
    void testRetreatTrigger() {
        CombatRetreatPlanner planner = new CombatRetreatPlanner();
        assertTrue(planner.shouldRetreat(0.2D, 1, false));
        assertTrue(planner.shouldRetreat(0.8D, 5, true));
    }

    @Test
    void testDangerZoneExpiry() {
        CombatRetreatPlanner planner = new CombatRetreatPlanner();
        planner.recordDangerZone(new BlockPos(0, 64, 0), "danger.creeper", 0L);
        planner.expireDangerZones(7000L);
        assertTrue(planner.getDangerZones().isEmpty());
    }

    @Test
    void pressureAwareRetreatAddsCoverBiasAndLongDistance() {
        CombatRetreatPlanner planner = new CombatRetreatPlanner();
        Vec3d rangedRetreat = planner.calculateRetreatDirection(
            new BlockPos(0, 64, 0),
            List.of(new BlockPos(2, 64, 0)),
            new BlockPos(-10, 64, 0),
            "pillager",
            3,
            4
        );
        assertTrue(rangedRetreat.z > 0.0D);

        Vec3d explosiveRetreat = planner.calculateRetreatDirection(
            new BlockPos(0, 64, 0),
            List.of(new BlockPos(3, 64, 0)),
            new BlockPos(-10, 64, 0),
            "creeper",
            1,
            1
        );
        assertTrue(explosiveRetreat.distanceTo(Vec3d.ofCenter(new BlockPos(0, 64, 0))) > CombatRetreatPlanner.RETREAT_DISTANCE);
        assertTrue(planner.shouldRetreat(0.45D, 2, true, "creeper", 1, 1));
    }
}
