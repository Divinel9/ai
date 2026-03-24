package dev.aicompanion.mod.gather.safety;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.gather.automation.AutoFisher;
import dev.aicompanion.mod.gather.automation.CactusHarvester;
import dev.aicompanion.mod.gather.automation.HoneyHarvester;
import dev.aicompanion.mod.gather.automation.KelpHarvester;
import java.util.List;
import java.util.Map;
import net.minecraft.block.BeehiveBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class GatherSafetyAutomationSurfaceTest {
    @Test
    void cliffCheckerFlagsDangerousDropHeight() {
        CliffSafetyChecker.CliffAssessment assessment = CliffSafetyChecker.checkCliff(
            new BlockPos(0, 10, 0),
            pos -> 5
        );

        assertTrue(assessment.caution());
        assertEquals("gather:safety:cliff_caution:drop=5", assessment.statusCode());
    }

    @Test
    void hazardCheckerReturnsDetourForCactus() {
        HazardBlockChecker.HazardAssessment assessment = HazardBlockChecker.checkHazardBlocks(
            List.of(BlockPos.ORIGIN, new BlockPos(1, 0, 0)),
            pos -> pos.equals(new BlockPos(1, 0, 0)) ? Blocks.CACTUS.getDefaultState() : Blocks.AIR.getDefaultState()
        );

        assertTrue(assessment.shouldDetour());
        assertEquals("cactus", assessment.hazardType());
    }

    @Test
    void endermanAvoidanceOnlyTriggersNearCardinalGaze() {
        EndermanAvoidance.AvoidancePlan direct = EndermanAvoidance.avoidEndermanGaze(BlockPos.ORIGIN, new BlockPos(0, 0, 5));
        EndermanAvoidance.AvoidancePlan diagonal = EndermanAvoidance.avoidEndermanGaze(BlockPos.ORIGIN, new BlockPos(5, 0, 5));

        assertTrue(direct.requiresAvoidance());
        assertFalse(diagonal.requiresAvoidance());
    }

    @Test
    void autoFisherRejectsNonWaterAndStartsOnWater() {
        String ready = AutoFisher.startFishing(BlockPos.ORIGIN, pos -> Blocks.WATER.getDefaultState());
        String reject = AutoFisher.startFishing(BlockPos.ORIGIN, pos -> Blocks.STONE.getDefaultState());

        assertTrue(ready.startsWith("gather:auto:fishing:start"));
        assertEquals("", reject);
    }

    @Test
    void honeyHarvestRequiresFullHiveAndCampfire() {
        BlockPos hive = new BlockPos(0, 64, 0);
        Map<BlockPos, BlockState> states = Map.of(
            hive, Blocks.BEEHIVE.getDefaultState().with(BeehiveBlock.HONEY_LEVEL, 5),
            hive.down(), Blocks.CAMPFIRE.getDefaultState()
        );
        HoneyHarvester.HoneyHarvestPlan ready = HoneyHarvester.harvestHoney(hive, pos -> states.getOrDefault(pos, Blocks.AIR.getDefaultState()));
        HoneyHarvester.HoneyHarvestPlan waiting = HoneyHarvester.harvestHoney(hive, pos -> Blocks.BEEHIVE.getDefaultState().with(BeehiveBlock.HONEY_LEVEL, 3));

        assertTrue(ready.ready());
        assertEquals("gather:auto:honey:wait:level=3", waiting.statusCode());
    }

    @Test
    void kelpHarvesterFindsAquaticTargets() {
        BlockPos center = new BlockPos(0, 62, 0);
        List<BlockPos> targets = KelpHarvester.harvestKelp(
            center,
            4,
            pos -> pos.equals(center) ? Blocks.KELP.getDefaultState() : Blocks.WATER.getDefaultState()
        );

        assertEquals(List.of(center), targets);
    }

    @Test
    void cactusHarvesterKeepsBaseAndReturnsUpperBlocks() {
        BlockPos base = new BlockPos(0, 64, 0);
        List<BlockPos> targets = CactusHarvester.harvestCactus(
            base,
            pos -> pos.getY() >= 64 && pos.getY() <= 66 ? Blocks.CACTUS.getDefaultState() : Blocks.SAND.getDefaultState()
        );

        assertEquals(List.of(base.up(), base.up(2)), targets);
    }
}
