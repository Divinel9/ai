package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.observation.hazard.WeatherRiskAssessor;
import dev.aicompanion.mod.observation.player.NearbyPlayerDetector;
import dev.aicompanion.mod.observation.queue.ObservationEventQueue;
import dev.aicompanion.mod.observation.report.CompanionStatusReport;
import dev.aicompanion.mod.observation.scanner.BossMobDetector;
import dev.aicompanion.mod.observation.scanner.LightLevelAnalyzer;
import dev.aicompanion.mod.observation.scanner.OreDetector;
import dev.aicompanion.mod.observation.scanner.StructureClassifier;
import dev.aicompanion.mod.observation.scanner.TraversabilityAnalyzer;
import dev.aicompanion.mod.observation.threat.HostileClusterDetector;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ObservationAdvancedSignalsMasterplanTest {
    @Test
    void clusterBossOreAndLightSignalsAreStructured() {
        HostileClusterDetector cluster = new HostileClusterDetector();
        BossMobDetector boss = new BossMobDetector();
        OreDetector ore = new OreDetector();
        LightLevelAnalyzer light = new LightLevelAnalyzer();

        assertEquals(
            "observation:hostile_cluster:count=3:center=1,64,1",
            cluster.detect(List.of(new BlockPos(0, 64, 0), new BlockPos(1, 64, 1), new BlockPos(2, 64, 2))).orElseThrow()
        );
        assertEquals(0.0D, cluster.safeThreatScore(null, BlockPos.ORIGIN));
        assertEquals("observation:boss_detected:type=wither:distance=12.0", boss.detect("wither", 12.0D).orElseThrow());
        assertEquals(
            "observation:ore_spotted:type=diamond_ore:count=2:pos=1,12,1",
            ore.detect(Map.of(new BlockPos(1, 12, 1), "diamond_ore", new BlockPos(2, 12, 2), "diamond_ore")).orElseThrow()
        );
        assertEquals("observation:dark_area:pct=50:mob_spawn_risk=high",
            light.emitDarkAreaCode(Map.of(new BlockPos(0, 64, 0), 0, new BlockPos(1, 64, 1), 15)).orElseThrow());
    }

    @Test
    void traversalWeatherQueueAndNearbyPlayerHelpersWork() {
        TraversabilityAnalyzer traversability = new TraversabilityAnalyzer();
        WeatherRiskAssessor weatherRisk = new WeatherRiskAssessor();
        NearbyPlayerDetector playerDetector = new NearbyPlayerDetector();
        ObservationEventQueue queue = new ObservationEventQueue();

        traversability.put(new BlockPos(0, 64, 0), "lava");
        assertEquals(0.0D, traversability.getTraversability(new BlockPos(0, 64, 0)));
        assertEquals("observation:weather_risk:level=high:type=thunder", weatherRisk.assess("thunder"));
        assertEquals("observation:other_player:name=alex:distance=10.0", playerDetector.detect("Alex", 10.0D).orElseThrow());

        queue.enqueue(new ObservationEventQueue.ObservationEvent("normal", 10));
        queue.enqueue(new ObservationEventQueue.ObservationEvent("critical", 100));
        assertEquals("critical", queue.dequeueNext().orElseThrow().code());
    }

    @Test
    void structureClassifierDetectsKnownPatterns() {
        StructureClassifier classifier = new StructureClassifier();
        assertEquals(
            StructureClassifier.StructureType.DUNGEON,
            classifier.classify(List.of("mossy_cobblestone", "chest", "spawner"))
        );
        assertEquals(
            StructureClassifier.StructureType.MINESHAFT,
            classifier.classify(List.of("rail", "oak_planks"))
        );
    }

    @Test
    void statusBroadcastStaysWithinRangeAndPayloadLimit() {
        CompanionStatusReport report = new CompanionStatusReport();
        assertTrue(report.shouldBroadcast(200L, 16.0D));
        assertEquals(10, report.trimStatusData(java.util.stream.IntStream.range(0, 20).mapToObj(i -> "v" + i).toList()).size());
    }
}
