package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.observation.hazard.TrapDetector;
import dev.aicompanion.mod.observation.resource.ResourceDepletionPredictor;
import dev.aicompanion.mod.observation.scanner.ChestContentScanner;
import dev.aicompanion.mod.observation.scanner.EndermanGazeDetector;
import dev.aicompanion.mod.observation.scanner.PortalDetector;
import dev.aicompanion.mod.observation.scanner.RedstoneSignalDetector;
import dev.aicompanion.mod.observation.scanner.StructureEntranceDetector;
import dev.aicompanion.mod.observation.scanner.TerrainProfiler;
import dev.aicompanion.mod.observation.scanner.WeatherForecast;
import dev.aicompanion.mod.observation.threat.PhantomSpawnRiskCalculator;
import dev.aicompanion.mod.observation.threat.SpawnerTracker;
import dev.aicompanion.mod.observation.threat.WardenProximityAlert;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ObservationWorldUtilityMasterplanTest {
    @Test
    void endermanTrapResourceAndEntranceSignalsAreStructured() {
        EndermanGazeDetector gaze = new EndermanGazeDetector();
        TrapDetector trap = new TrapDetector();
        ResourceDepletionPredictor depletion = new ResourceDepletionPredictor();
        StructureEntranceDetector entrance = new StructureEntranceDetector();

        assertEquals("observation:enderman_gaze_warning:distance=8.0", gaze.detect(8.0D, true).orElseThrow());
        assertTrue(trap.detect(Map.of(new BlockPos(1, 64, 1), "tripwire")).orElseThrow().startsWith("observation:trap_detected:type=tripwire"));
        assertEquals("observation:resource_depletion:item=torch:remaining_ticks=20",
            depletion.predict("torch", 40, List.of(2, 2, 2, 2)).orElseThrow());
        assertEquals("observation:entrance_found:pos=2,64,2:direction=north",
            entrance.detect(new BlockPos(2, 64, 2), "north", true, true).orElseThrow());
    }

    @Test
    void spawnerForecastChestTerrainRedstoneAndPortalSignalsWork() {
        SpawnerTracker spawner = new SpawnerTracker();
        WeatherForecast forecast = new WeatherForecast();
        ChestContentScanner chest = new ChestContentScanner();
        TerrainProfiler terrain = new TerrainProfiler();
        RedstoneSignalDetector redstone = new RedstoneSignalDetector();
        PortalDetector portal = new PortalDetector();
        PhantomSpawnRiskCalculator phantom = new PhantomSpawnRiskCalculator();
        WardenProximityAlert warden = new WardenProximityAlert();

        assertEquals("observation:spawner_found:type=zombie:pos=1,20,1",
            spawner.detect("zombie", new BlockPos(1, 20, 1)).orElseThrow());
        assertEquals(
            "observation:spawner_threat:count=1:active=1:severity=51:type=zombie:action=disable:pos=1,20,1:retreat=none:path_len=0:path_score=0.0",
            spawner.emitThreatCode(spawner.assessNearbyThreat(new BlockPos(1, 20, 1), 4, true))
        );
        assertEquals("observation:weather_forecast:current=rain:change_in=1200", forecast.forecast("rain", 1200L));
        assertEquals("observation:chest_contents:pos=3,64,3:items=5",
            chest.summarize(new BlockPos(3, 64, 3), 5).orElseThrow());
        assertEquals("uphill", terrain.classify(List.of(64, 65, 67, 68)));
        assertEquals("observation:redstone_active:pos=4,64,4:power=12",
            redstone.detect(new BlockPos(4, 64, 4), 12).orElseThrow());
        assertEquals("observation:portal_found:type=nether:pos=5,64,5",
            portal.detect("nether", new BlockPos(5, 64, 5)).orElseThrow());
        assertEquals(
            "observation:phantom_risk:level=danger:severity=100:cover=16:sky=true:retreat=none:path_len=0:path_score=0.0",
            phantom.emitRiskCode(phantom.assessThreat(PhantomSpawnRiskCalculator.PHANTOM_INSOMNIA_THRESHOLD, true, 16, true))
        );
        assertEquals(
            "observation:warden_alert:level=critical:severity=80:sensors=2:shriekers=1:distance=8:retreat=none:path_len=0:path_score=0.0",
            warden.emitAlertCode(new WardenProximityAlert.WardenAlert(new BlockPos(2, 10, 2), 2, 1, true, 8))
        );
    }
}
