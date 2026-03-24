package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class AnimalPhase52Test {
    @Test
    void herdAndFeedManagementHelpersStayStable() {
        HerdManager herdManager = new HerdManager();
        FeedStockManager feedStockManager = new FeedStockManager();

        herdManager.updateCount("cow", 5);
        assertTrue(herdManager.needsBreeding("cow"));
        assertFalse(herdManager.needsCulling("cow"));

        herdManager.updateCount("cow", 20);
        assertTrue(herdManager.needsCulling("cow"));
        assertEquals("animal:herd:type=cow:count=20", herdManager.emitCode("cow"));

        FeedStockManager.FeedStatus sufficient = feedStockManager.checkFeedStock("cow", 5, Map.of("wheat", 30));
        assertTrue(sufficient.sufficient());
        FeedStockManager.FeedStatus insufficient = feedStockManager.checkFeedStock("cow", 10, Map.of("wheat", 10));
        assertFalse(insufficient.sufficient());
        assertEquals("animal:feed:type=cow:item=wheat:available=10:required=40", feedStockManager.emitCode("cow", insufficient));
    }

    @Test
    void farmReportHelperStaysStable() {
        FarmReportGenerator generator = new FarmReportGenerator();

        FarmReportGenerator.FarmReport report = generator.generate(Map.of("cow", 10, "pig", 5), 13);
        assertEquals(15, report.totalAnimals());
        assertEquals("animal:farm_report:total=15:healthy=13:status=watch", generator.toStatusCode(report));
    }

    @Test
    void healthSlaughterAndProductHelpersStayStable() {
        AnimalHealthTracker healthTracker = new AnimalHealthTracker();
        AutoSlaughterDecider slaughterDecider = new AutoSlaughterDecider();
        ProductCollector productCollector = new ProductCollector();

        assertEquals(AnimalHealthTracker.HealthStatus.HEALTHY, healthTracker.checkHealth(0.8D));
        assertEquals(AnimalHealthTracker.HealthStatus.INJURED, healthTracker.checkHealth(0.3D));
        assertEquals("animal:health:type=cow:status=critical", healthTracker.emitCode("cow", AnimalHealthTracker.HealthStatus.CRITICAL));

        assertTrue(slaughterDecider.shouldSlaughter("cow", 20));
        assertEquals(12, slaughterDecider.selectForSlaughter("cow", 20, 8));
        assertEquals("animal:slaughter:type=cow:count=12", slaughterDecider.emitCode("cow", 12));

        assertTrue(productCollector.shouldCollect("wool", 0L, 6000L));
        assertEquals("wool", productCollector.getProductForAnimal("sheep"));
        assertEquals("animal:product:collect:milk_bucket", productCollector.emitCode("milk_bucket"));
    }
}
