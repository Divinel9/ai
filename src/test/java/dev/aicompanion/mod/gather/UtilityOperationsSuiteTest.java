package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityOperationsSuiteTest {
    @Test
    void utilityWrapperHelpersStayStable() {
        assertEquals("utility:portal_build:dimension=the_nether:obsidian=14:ignite=true", new UtilityPortalBuilder().emitCode("the_nether", 14, true));
        assertEquals("utility:grindstone:item=iron_sword:xp=11:action=disenchant", new UtilityGrindstoneController().emitCode("iron_sword", List.of("sharpness", "knockback")));
        assertEquals("utility:smithing:tool=pickaxe:upgrade=true:template_cost=1:priority=0.80", new UtilitySmithingController().emitCode("pickaxe", "diamond", "netherite", true));
        assertEquals("utility:loom:patterns=2:first=flower", new UtilityLoomController().emitCode("flower", "stripe"));
        assertEquals("utility:cartography:center=10,64,10:zoom=4:action=lock", new UtilityCartographyController().emitCode(new BlockPos(10, 64, 10), 4));
        assertEquals("utility:stonecutter:input=stone:output=stone_bricks:recipes=50", new UtilityStonecutterController().emitCode("stone", "stone_bricks"));
        assertEquals("utility:composter:item=wheat:efficiency=0.85", new UtilityComposerController().emitCode("wheat", 8));
        assertEquals("utility:beacon:layers=4:effect=haste", new UtilityBeaconController().emitCode(164, "haste"));
        assertEquals("utility:shulker:category=ores:boxes=3:dyed=true", new UtilityShulkerBoxManager().emitCode("ores", 3, true));
        assertEquals("utility:boat:from=0,0,0:to=16,0,8:distance=24:speed=8", new UtilityBoatController().emitCode(BlockPos.ORIGIN, new BlockPos(16, 0, 8)));
        assertEquals("utility:minecart:from=0,0,0:to=20,64,0:waypoints=1:powered=8", new UtilityMinecartController().emitCode(BlockPos.ORIGIN, new BlockPos(20, 64, 0), List.of(new BlockPos(10, 64, 0))));
        assertEquals("utility:map_track:id=1:percent=4", new UtilityMapExplorer().emitCode(1, BlockPos.ORIGIN));
        assertEquals("utility:repair_economy:item=iron_pickaxe:score=0.20:action=replace", new UtilityRepairManager().emitCode("iron_pickaxe", 80, 4, 1));
        assertEquals("gather:fuel:item=coal:smelt=12:waste=4", new UtilityFuelManager().emitCode(Map.of("coal", 2, "oak_planks", 20), 12));
    }
}
