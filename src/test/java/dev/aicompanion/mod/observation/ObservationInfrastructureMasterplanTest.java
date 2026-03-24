package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.observation.config.ObservationConfig;
import dev.aicompanion.mod.observation.filter.ObservationFilter;
import dev.aicompanion.mod.observation.hazard.NetherHazardDetector;
import dev.aicompanion.mod.observation.log.ObservationLogger;
import dev.aicompanion.mod.observation.scanner.GameDayTracker;
import dev.aicompanion.mod.observation.sound.AmbientNoiseLevel;
import dev.aicompanion.mod.observation.stats.KillCounter;
import dev.aicompanion.mod.observation.stats.ObservationStats;
import dev.aicompanion.mod.observation.visibility.LineOfSightChecker;
import java.util.UUID;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ObservationInfrastructureMasterplanTest {
    @Test
    void configFilterAndLoggerBehaveAsGlobalObservationControls() {
        ObservationConfig config = new ObservationConfig();
        ObservationFilter filter = new ObservationFilter();
        ObservationLogger logger = new ObservationLogger();

        config.setEnabled("autonomous", false);
        assertFalse(config.isEnabled("autonomous"));
        assertTrue(config.isEnabled("calendar"));
        assertTrue(config.isSharedType("weather"));
        assertTrue(config.isPrivateType("inventory"));

        UUID owner = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        config.setPlayerEnabled(owner, "inventory", false);
        assertFalse(config.isEnabledForPlayer(owner, "inventory"));
        assertTrue(config.isEnabledForPlayer(other, "inventory"));
        assertTrue(config.shouldShareObservation(owner, other, "weather"));
        assertFalse(config.shouldShareObservation(owner, other, "inventory"));
        assertTrue(config.cacheScopeKey("scanner", owner, "inventory").contains(owner.toString()));
        assertEquals("scanner:scope=shared", config.cacheScopeKey("scanner", owner, "weather"));
        assertTrue(config.shouldIsolationCheck(100L));
        assertTrue(config.isolationSummary().startsWith("observation:isolation:shared="));
        assertFalse(config.canObserveOtherPlayer(1, false, 1));
        assertTrue(config.canObserveOtherPlayer(2, true, 3));
        assertTrue(config.canRegisterCompanion(9, 0));
        assertFalse(config.canRegisterCompanion(10, 0));
        assertTrue(config.shouldPerformanceCheck(1200L));
        assertEquals("observation:memory_pressure:level=warning", config.applyMemoryPressure(220.0D));
        assertTrue(config.cacheShrinkFactor(450.0D) < 1.0D);
        assertTrue(config.shouldSyncServerConfig(6000L));
        config.applyServerConfig(java.util.Map.of("max_autonomy", "2", "pvp_enabled", "false"), true);
        assertEquals("2", config.serverConfigValue("max_autonomy", "4"));

        assertTrue(filter.shouldReport("observation:test:event", 100L));
        assertFalse(filter.shouldReport("observation:test:event", 120L));
        assertTrue(filter.shouldReport("observation:test:event", 200L));
        assertEquals(0.0D, filter.applyPrivacy(java.util.Map.of("inventory", 1.0D, "weather", 0.5D), false).get("inventory"));
        for (int index = 0; index < 250; index++) {
            filter.shouldReport("observation:test:" + index, 2000L + index);
        }
        assertTrue(filter.cacheSize() <= 200);
        assertTrue(filter.shouldCleanup(2400L));
        assertTrue(filter.cleanup(4000L) >= 0);

        logger.append("observation:test:event", 100L);
        logger.append("observation:test:event2", 120L);
        assertEquals(2, logger.getLog(10).size());
        assertEquals("observation:test:event2", logger.getLog(1).get(0).eventCode());
    }

    @Test
    void statsNoiseNetherDayAndKillHelpersEmitStructuredSignals() {
        ObservationStats stats = new ObservationStats();
        AmbientNoiseLevel noise = new AmbientNoiseLevel();
        NetherHazardDetector netherHazardDetector = new NetherHazardDetector();
        GameDayTracker dayTracker = new GameDayTracker();
        KillCounter killCounter = new KillCounter();

        stats.record("observation");
        stats.record("observation");
        stats.record("hazard");
        assertEquals(2, stats.getStats().get("observation"));
        assertEquals("observation", stats.getMostFrequent(1).get(0));

        assertEquals(AmbientNoiseLevel.NoiseLevel.QUIET, noise.classify(1));
        assertEquals(AmbientNoiseLevel.NoiseLevel.MODERATE, noise.classify(4));
        assertEquals(AmbientNoiseLevel.NoiseLevel.LOUD, noise.classify(9));
        assertEquals(
            "observation:nether_hazard:type=ghast:severity=high",
            netherHazardDetector.detect(true, "ghast", "high").orElseThrow()
        );
        assertTrue(dayTracker.update(0L).isEmpty());
        assertEquals("observation:new_day:day=1", dayTracker.update(24000L).orElseThrow());
        for (int i = 0; i < 9; i++) {
            assertTrue(killCounter.recordKill("zombie").isEmpty());
        }
        assertEquals("observation:kill_milestone:type=zombie:total=10", killCounter.recordKill("zombie").orElseThrow());
    }

    @Test
    void lineOfSightCheckerRejectsMissingInputs() {
        LineOfSightChecker checker = new LineOfSightChecker();
        assertFalse(checker.hasLineOfSight(new BlockPos(0, 64, 0), new BlockPos(1, 64, 1), null));
    }

    @Test
    void managerTracksRecentSignalsPressureAndSpecificCategories() {
        ObservationManager manager = new ObservationManager();

        manager.captureSignal("observation:forecast:danger:radius=12:reason=night:severity=72", 100L, "autonomous");
        manager.captureSignal("observation:movement_hazard:level=caution:risk=58:pos=1,64,1", 120L, "autonomous");
        manager.captureSignal("observation:scan_area:filter=hostile:count=3:top=zombie", 140L, "autonomous");

        assertEquals(1, manager.stats().getStats().get("forecast"));
        assertEquals(1, manager.stats().getStats().get("movement_hazard"));
        assertEquals(1, manager.stats().getStats().get("scan_area"));
        assertTrue(manager.dangerPressure() >= 0.72D);
        assertEquals("observation:scan_area:filter=hostile:count=3:top=zombie", manager.recentSignals(1).get(0));
    }
}
