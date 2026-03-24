package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.memory.debug.MemoryDumper;
import dev.aicompanion.mod.memory.migration.MemoryMigrator;
import dev.aicompanion.mod.memory.narrative.AchievementTracker;
import dev.aicompanion.mod.memory.narrative.AdventureSummarizer;
import dev.aicompanion.mod.memory.narrative.DiaryGenerator;
import dev.aicompanion.mod.memory.query.MemoryQueryBuilder;
import dev.aicompanion.mod.memory.report.MemoryGrandReport;
import dev.aicompanion.mod.memory.sharing.MemoryExchanger;
import dev.aicompanion.mod.memory.sharing.PoiSharer;
import dev.aicompanion.mod.memory.social.PlayerRelationship;
import dev.aicompanion.mod.memory.social.TrustBasedBehavior;
import java.util.List;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

class MemorySocialNarrativeSuiteTest {
    @Test
    void sharesAndRestoresMemory() {
        MemorySystem memory = new MemorySystem();
        memory.record(MemoryEventType.OBSERVATION, "build:complete", 3, 10L, BlockPos.ORIGIN);
        NbtCompound exported = MemoryExchanger.exportSharedMemory(memory, "agent_b");
        MemorySystem imported = new MemorySystem();
        assertEquals(1, MemoryExchanger.importSharedMemory(imported, exported));
        assertEquals(1, imported.snapshot().size());
    }

    @Test
    void tracksRelationshipAndNarrative() {
        PlayerRelationship relationship = new PlayerRelationship();
        relationship.updateRelationship("p1", 0.4F);
        assertEquals("memory:trust:accept_all", TrustBasedBehavior.decideTrustAction(relationship.getRelationship("p1"), "build"));
        MemorySystem memory = new MemorySystem();
        memory.record(MemoryEventType.OBSERVATION, "build:complete", 3, 100L, BlockPos.ORIGIN);
        memory.rememberPointOfInterest("shelter", "home", BlockPos.ORIGIN, 100L);
        assertTrue(DiaryGenerator.generateDailyDiary(memory.snapshot(), 0L, 24000L).contains("build="));
        assertFalse(AchievementTracker.checkAchievements(memory.snapshot(), memory.snapshotPointsOfInterest(), 1000).isEmpty());
        assertTrue(AdventureSummarizer.summarizeAdventure(memory.snapshot(), 1, 24000L).contains("events="));
    }

    @Test
    void queriesMigratesAndReports() {
        MemorySystem memory = new MemorySystem();
        memory.record(MemoryEventType.POINT_OF_INTEREST, "poi:shelter", 3, 10L, BlockPos.ORIGIN);
        List<MemoryEvent> results = new MemoryQueryBuilder(memory).type("point_of_interest").after(0L).limit(10).execute();
        assertEquals(1, results.size());
        assertTrue(MemoryMigrator.migrate(new NbtCompound(), 1, 2).getInt("MemoryVersion") >= 2);
        assertTrue(MemoryDumper.dumpMemory(memory).contains("POINT_OF_INTEREST"));
        assertTrue(MemoryGrandReport.generateGrandReport(memory, "memory:health:good", List.of("first_house"), "joy").contains("grand_report"));
        assertEquals(1, PoiSharer.receivePois(List.of(), PoiSharer.sharePois(memory.snapshotPointsOfInterest())).size());
    }
}
