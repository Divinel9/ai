package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityAdvancedAutomationSuiteTest {
    @Test
    void placementAndStorageHelpersStayStable() {
        assertEquals("utility:light:placed=4:light_level=5:type=lantern", new UtilityLightSourcePlacer().emitCode(5, 81, false));
        assertEquals("utility:sign_plan:pos=1,64,2:lines=2:first=farm", new UtilitySignWriter().emitCode(new BlockPos(1, 64, 2), List.of("Farm", "North")));
        assertEquals("utility:banner:layers=2:pattern=flower:color=yellow", new UtilityBannerDesigner().emitCode(List.of("flower", "border"), List.of("yellow", "black")));
        assertEquals("utility:painting:type=painting_2x2:pos=0,64,0", new UtilityPaintingPlacer().emitCode(new BlockPos(0, 64, 0), 2, 3));
        assertEquals("utility:organize:chests=2:items_moved=16", new UtilityChestSorter().emitCode(Map.of("iron_ingot", 12, "bread", 4)));
    }

    @Test
    void combatAndRecoveryHelpersStayStable() {
        assertEquals("utility:hopper:throughput=32:jammed=false", new UtilityAdvancedCoordinator().hopperCode(4, 5));
        assertEquals("utility:respawn_anchor:charge=2:need=2", new UtilityRespawnAnchorManager().planRecharge(2));
        assertEquals("utility:trident:durability=200:max=250:enchant=loyalty", new UtilityTridentController().emitCode(200, List.of("loyalty", "channeling")));
        assertEquals("utility:recovery_compass:pos=7,70,-4:loaded=true", new UtilityRecoveryCompassTracker().emitCode(new BlockPos(7, 70, -4), true));
        assertEquals("utility:mace:durability=220:smash=true:fall_height=6", new UtilityMaceController().emitCode(220, true, 6));
    }
}
