package dev.aicompanion.mod.memory.runtime;

import static org.junit.jupiter.api.Assertions.*;

import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.memory.runtime.MemoryFacade.FailureEntry;
import dev.aicompanion.mod.memory.runtime.MemoryFacade.PromiseEntry;
import dev.aicompanion.mod.memory.runtime.MemoryFacade.RouteRecord;
import dev.aicompanion.mod.memory.runtime.MemoryFacade.SkillStatsEntry;
import dev.aicompanion.mod.memory.runtime.MemoryFacade.UnfinishedTask;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for MemoryFacade NBT persistence roundtrip (write -> read).
 * Verifies that all data types survive serialization and deserialization.
 */
final class MemoryFacadePersistenceTest {

    private MemoryFacade writer;
    private MemoryFacade reader;

    @BeforeEach
    void setUp() {
        writer = new MemoryFacade(new MemorySystem());
        reader = new MemoryFacade(new MemorySystem());
    }

    private NbtCompound roundtrip() {
        NbtCompound nbt = new NbtCompound();
        writer.writeNbt(nbt);
        reader.readNbt(nbt);
        return nbt;
    }

    // ═══════════════════════════════════════════════════════════════════════
    // 1. Promises
    // ═══════════════════════════════════════════════════════════════════════

    @Test
    void promises_surviveRoundtrip() {
        writer.recordPromise("gather wood", 100L);
        writer.recordPromise("build house", 200L);
        writer.fulfillPromise("gather wood", 300L);

        roundtrip();

        var unfulfilled = reader.unfulfilledPromises();
        assertEquals(1, unfulfilled.size());
        assertEquals("build house", unfulfilled.get(0).text());
        assertFalse(unfulfilled.get(0).fulfilled());

        // Verify the fulfilled promise is also persisted
        var hot = reader.getForHotPath();
        // Only "build house" should be active
        assertEquals(1, hot.activePromises().size());
        assertTrue(hot.activePromises().contains("build house"));
    }

    // ═══════════════════════════════════════════════════════════════════════
    // 2. Skill Stats
    // ═══════════════════════════════════════════════════════════════════════

    @Test
    void skillStats_surviveRoundtrip() {
        writer.recordSkillOutcome("mining", true, 100);
        writer.recordSkillOutcome("mining", true, 200);
        writer.recordSkillOutcome("mining", false, 150);
        writer.recordSkillOutcome("building", true, 300);

        roundtrip();

        // mining: 2 successes / 3 total = 0.6667
        assertEquals(2.0f / 3.0f, reader.skillSuccessRate("mining"), 0.001f);
        // mining avg duration: (100+200+150)/3 = 150
        assertEquals(150, reader.skillAvgDuration("mining"));
        // building: 1 success / 1 total = 1.0
        assertEquals(1.0f, reader.skillSuccessRate("building"), 0.001f);
        assertEquals(300, reader.skillAvgDuration("building"));
    }

    // ═══════════════════════════════════════════════════════════════════════
    // 3. Failure Atlas
    // ═══════════════════════════════════════════════════════════════════════

    @Test
    void failureAtlas_survivesRoundtrip() {
        BlockPos pos = new BlockPos(10, 64, 20);
        writer.recordFailure("mining", "too dark", pos, 500L);
        writer.recordFailure("building", "no materials", null, 600L);

        roundtrip();

        var auto = reader.getForAutonomy();
        assertEquals(2, auto.recentFailures().size());

        // Check the most recent failure first (sorted by tick descending)
        FailureEntry first = auto.recentFailures().get(0);
        assertEquals("building", first.skill());
        assertEquals("no materials", first.reason());
        assertEquals(600L, first.tick());

        FailureEntry second = auto.recentFailures().get(1);
        assertEquals("mining", second.skill());
        assertEquals("too dark", second.reason());
        assertEquals(pos, second.location());
        assertEquals(500L, second.tick());
    }

    // ═══════════════════════════════════════════════════════════════════════
    // 4. Preferences
    // ═══════════════════════════════════════════════════════════════════════

    @Test
    void preferences_surviveRoundtrip() {
        writer.recordPreference("tone", "polite");
        writer.recordPreference("verbosity", "brief");
        writer.recordPreference("report_style", "detailed");

        roundtrip();

        assertEquals("polite", reader.getPreference("tone").orElse(null));
        assertEquals("brief", reader.getPreference("verbosity").orElse(null));
        assertEquals("detailed", reader.getPreference("report_style").orElse(null));
    }

    // ═══════════════════════════════════════════════════════════════════════
    // 5. Route Records
    // ═══════════════════════════════════════════════════════════════════════

    @Test
    void routeRecords_surviveRoundtrip() {
        BlockPos from = new BlockPos(0, 64, 0);
        BlockPos to = new BlockPos(100, 64, 100);
        writer.recordRouteSuccess(from, to, 1L);
        writer.recordRouteFailure(new BlockPos(50, 64, 50), "obstacle");

        roundtrip();

        // Verify via getForAutonomy or similar — routes are internal.
        // Write again from reader and compare NBT to confirm data was loaded.
        NbtCompound rewritten = new NbtCompound();
        reader.writeNbt(rewritten);

        NbtCompound original = new NbtCompound();
        writer.writeNbt(original);

        // Both should contain the same route data
        assertEquals(original.toString(), rewritten.toString());
    }

    // ═══════════════════════════════════════════════════════════════════════
    // 6. POI Confidence
    // ═══════════════════════════════════════════════════════════════════════

    @Test
    void poiConfidence_survivesRoundtrip() {
        writer.updatePoiConfidence("home_base", 100L);
        writer.updatePoiConfidence("home_base", 200L); // second verification

        roundtrip();

        float confidence = reader.poiConfidence("home_base");
        assertTrue(confidence > 0.0f, "POI confidence should be positive after roundtrip");

        // Unknown label should return default 0.5
        assertEquals(0.5f, reader.poiConfidence("nonexistent"), 0.001f);
    }

    // ═══════════════════════════════════════════════════════════════════════
    // 7. Failure Confidence
    // ═══════════════════════════════════════════════════════════════════════

    @Test
    void failureConfidence_survivesRoundtrip() {
        BlockPos pos = new BlockPos(16, 64, 16);
        // Record multiple failures to build confidence
        writer.recordFailureConfidence("mining", pos, 100L);
        writer.recordFailureConfidence("mining", pos, 200L);
        writer.recordFailureConfidence("mining", pos, 300L);

        roundtrip();

        // After roundtrip, write again from reader and compare NBT
        NbtCompound rewritten = new NbtCompound();
        reader.writeNbt(rewritten);

        NbtCompound original = new NbtCompound();
        writer.writeNbt(original);

        assertEquals(original.toString(), rewritten.toString());
    }

    // ═══════════════════════════════════════════════════════════════════════
    // 8. Unfinished Tasks
    // ═══════════════════════════════════════════════════════════════════════

    @Test
    void unfinishedTasks_surviveRoundtrip() {
        writer.recordUnfinishedTask("mining", "dig tunnel", "depth=20", 100L, 500L, 0.6f);
        writer.recordUnfinishedTask("building", "wall section", "height=5", 200L, 600L, 0.3f);

        roundtrip();

        var tasks = reader.unfinishedTasks();
        assertEquals(2, tasks.size());

        UnfinishedTask mining = tasks.stream()
            .filter(t -> t.skillName().equals("mining")).findFirst().orElseThrow();
        assertEquals("dig tunnel", mining.description());
        assertEquals("depth=20", mining.args());
        assertEquals(100L, mining.startedTick());
        assertEquals(500L, mining.suspendedTick());
        assertEquals(0.6f, mining.progress(), 0.001f);

        UnfinishedTask building = tasks.stream()
            .filter(t -> t.skillName().equals("building")).findFirst().orElseThrow();
        assertEquals("wall section", building.description());
        assertEquals(0.3f, building.progress(), 0.001f);
    }

    // ═══════════════════════════════════════════════════════════════════════
    // 9. Full Roundtrip — all data types combined
    // ═══════════════════════════════════════════════════════════════════════

    @Test
    void fullRoundtrip_allDataTypesPreserved() {
        // Promises
        writer.recordPromise("find diamonds", 100L);
        writer.recordPromise("deliver iron", 200L);
        writer.fulfillPromise("find diamonds", 300L);

        // Skill stats
        writer.recordSkillOutcome("combat", true, 80);
        writer.recordSkillOutcome("combat", false, 120);

        // Failures
        BlockPos failPos = new BlockPos(5, 60, 10);
        writer.recordFailure("combat", "mob too strong", failPos, 400L);

        // Preferences
        writer.recordPreference("tone", "casual");
        writer.recordPreference("verbosity", "verbose");

        // Routes
        writer.recordRouteSuccess(new BlockPos(0, 64, 0), new BlockPos(50, 64, 50), 1L);

        // POI confidence
        writer.updatePoiConfidence("village_well", 500L);

        // Failure confidence
        writer.recordFailureConfidence("combat", failPos, 600L);

        // Unfinished tasks
        writer.recordUnfinishedTask("exploration", "map area", "radius=100", 100L, 700L, 0.4f);

        // Borrowed items
        writer.recordBorrowed("diamond", 3, 100L);

        // Perform roundtrip
        roundtrip();

        // Verify promises
        var unfulfilled = reader.unfulfilledPromises();
        assertEquals(1, unfulfilled.size());
        assertEquals("deliver iron", unfulfilled.get(0).text());

        // Verify skill stats
        assertEquals(0.5f, reader.skillSuccessRate("combat"), 0.001f);
        assertEquals(100, reader.skillAvgDuration("combat"));

        // Verify failures
        var auto = reader.getForAutonomy();
        assertEquals(1, auto.recentFailures().size());
        assertEquals("combat", auto.recentFailures().get(0).skill());

        // Verify preferences
        assertEquals("casual", reader.getPreference("tone").orElse(null));
        assertEquals("verbose", reader.getPreference("verbosity").orElse(null));

        // Verify POI confidence
        assertTrue(reader.poiConfidence("village_well") > 0.0f);

        // Verify unfinished tasks
        assertEquals(1, reader.unfinishedTasks().size());
        assertEquals("exploration", reader.unfinishedTasks().get(0).skillName());
        assertEquals(0.4f, reader.unfinishedTasks().get(0).progress(), 0.001f);

        // Verify borrowed items
        assertEquals(3, auto.borrowedItems().get("diamond"));

        // Verify full NBT equality via double-write
        NbtCompound original = new NbtCompound();
        writer.writeNbt(original);
        NbtCompound rewritten = new NbtCompound();
        reader.writeNbt(rewritten);
        assertEquals(original.toString(), rewritten.toString());
    }
}
