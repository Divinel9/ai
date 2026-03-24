package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.dialogue.ContextResolver;
import dev.aicompanion.mod.memory.MemorySystem;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ConditionalChainAndFarmResolverTest {
    @Test
    void completedTaskEnqueuesOnCompleteChain() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        queue.registerConditionalChain(
            "BUILD_STRUCTURE",
            new CompanionTask("REPAIR_SCAN", "repair_scan", "auto_chain", new JsonObject(), 0L, ""),
            new CompanionTask("OBSERVE_WORLD", "observe", "auto_chain", new JsonObject(), 0L, "")
        );
        queue.offer(new CompanionTask("BUILD_STRUCTURE", "build", "user", new JsonObject(), 10L, ""));

        queue.markHeadActive(11L);
        queue.completeHead(12L, "done");

        assertEquals("REPAIR_SCAN", queue.peek().orElseThrow().actionId());
    }

    @Test
    void failedTaskEnqueuesOnFailChain() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        queue.registerConditionalChain(
            "BUILD_STRUCTURE",
            new CompanionTask("REPAIR_SCAN", "repair_scan", "auto_chain", new JsonObject(), 0L, ""),
            new CompanionTask("OBSERVE_WORLD", "observe", "auto_chain", new JsonObject(), 0L, "")
        );
        queue.offer(new CompanionTask("BUILD_STRUCTURE", "build", "user", new JsonObject(), 10L, ""));

        queue.markHeadActive(11L);
        queue.failHead(12L, "blocked");

        assertEquals("OBSERVE_WORLD", queue.peek().orElseThrow().actionId());
    }

    @Test
    void nullOnFailIsIgnored() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        queue.registerConditionalChain(
            "BUILD_STRUCTURE",
            new CompanionTask("REPAIR_SCAN", "repair_scan", "auto_chain", new JsonObject(), 0L, ""),
            null
        );
        queue.offer(new CompanionTask("BUILD_STRUCTURE", "build", "user", new JsonObject(), 10L, ""));

        queue.markHeadActive(11L);
        queue.failHead(12L, "blocked");

        assertTrue(queue.peek().isEmpty());
    }

    @Test
    void nullOnCompleteIsIgnored() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        queue.registerConditionalChain(
            "BUILD_STRUCTURE",
            null,
            new CompanionTask("OBSERVE_WORLD", "observe", "auto_chain", new JsonObject(), 0L, "")
        );
        queue.offer(new CompanionTask("BUILD_STRUCTURE", "build", "user", new JsonObject(), 10L, ""));

        queue.markHeadActive(11L);
        queue.completeHead(12L, "done");

        assertTrue(queue.peek().isEmpty());
    }

    @Test
    void legacyRegisterChainStillWorks() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        queue.registerChain(
            "BUILD_STRUCTURE",
            new CompanionTask("REPAIR_SCAN", "repair_scan", "auto_chain", new JsonObject(), 0L, "")
        );
        queue.offer(new CompanionTask("BUILD_STRUCTURE", "build", "user", new JsonObject(), 10L, ""));

        queue.markHeadActive(11L);
        queue.completeHead(12L, "done");

        assertEquals("REPAIR_SCAN", queue.peek().orElseThrow().actionId());
    }

    @Test
    void chainOnlyTriggeredForMatchingActionId() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        queue.registerConditionalChain(
            "BUILD_STRUCTURE",
            new CompanionTask("REPAIR_SCAN", "repair_scan", "auto_chain", new JsonObject(), 0L, ""),
            new CompanionTask("OBSERVE_WORLD", "observe", "auto_chain", new JsonObject(), 0L, "")
        );
        queue.offer(new CompanionTask("DIG_TERRAIN", "dig", "user", new JsonObject(), 10L, ""));

        queue.markHeadActive(11L);
        queue.completeHead(12L, "done");

        assertTrue(queue.peek().isEmpty());
        assertEquals("DIG_TERRAIN", queue.lastTerminalTask().orElseThrow().actionId());
    }

    @Test
    void chainsResetAfterReplaceWith() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        queue.registerConditionalChain(
            "BUILD_STRUCTURE",
            new CompanionTask("REPAIR_SCAN", "repair_scan", "auto_chain", new JsonObject(), 0L, ""),
            null
        );

        queue.replaceWith(List.of(), 20L, "reset");
        queue.offer(new CompanionTask("BUILD_STRUCTURE", "build", "user", new JsonObject(), 30L, ""));
        queue.markHeadActive(31L);
        queue.completeHead(32L, "done");

        assertTrue(queue.peek().isEmpty());
        assertEquals("BUILD_STRUCTURE", queue.lastTerminalTask().orElseThrow().actionId());
    }

    @Test
    void farmKeywordResolvesToFarmPoi() throws Exception {
        ContextResolver resolver = new ContextResolver();
        BlockPos farm = invokeRememberedReferenceWithFarm(resolver, "밭으로 가", null, null, null, new BlockPos(5, 64, 5));

        assertEquals(new BlockPos(5, 64, 5), farm);
    }

    @Test
    void farmKoreanKeywordResolvesToFarmPoi() throws Exception {
        ContextResolver resolver = new ContextResolver();
        BlockPos farm = invokeRememberedReferenceWithFarm(resolver, "농장으로 가", null, null, null, new BlockPos(9, 65, 9));

        assertEquals(new BlockPos(9, 65, 9), farm);
    }

    @Test
    void missingFarmPoiReturnsNull() throws Exception {
        ContextResolver resolver = new ContextResolver();

        assertNull(invokeRememberedReferenceWithFarm(resolver, "밭으로 가", null, null, null, null));
    }

    @Test
    void mostRecentFarmPoiSelected() throws Exception {
        MemorySystem memorySystem = new MemorySystem();
        memorySystem.rememberPointOfInterest("farm", "old-farm", new BlockPos(2, 64, 2), 10L);
        memorySystem.rememberPointOfInterest("farm", "new-farm", new BlockPos(20, 64, 20), 40L);
        BlockPos recentFarm = memorySystem.findPointsOfInterest("farm").getFirst().position();

        ContextResolver resolver = new ContextResolver();
        BlockPos resolved = invokeRememberedReferenceWithFarm(resolver, "농장 쪽으로 가", null, null, null, recentFarm);

        assertEquals(new BlockPos(20, 64, 20), resolved);
    }

    @Test
    void homeKeywordStillWorks() {
        ContextResolver resolver = new ContextResolver();

        assertEquals(
            new BlockPos(12, 64, 12),
            resolver.resolveRememberedReference("집으로 가", new BlockPos(12, 64, 12), null)
        );
    }

    private BlockPos invokeRememberedReferenceWithFarm(
        ContextResolver resolver,
        String text,
        BlockPos rememberedHome,
        BlockPos rememberedDig,
        BlockPos recentPoi,
        BlockPos farmPoi
    ) throws Exception {
        Method method = ContextResolver.class.getDeclaredMethod(
            "resolveRememberedReference",
            String.class,
            BlockPos.class,
            BlockPos.class,
            BlockPos.class,
            BlockPos.class
        );
        method.setAccessible(true);
        return (BlockPos) method.invoke(resolver, text, rememberedHome, rememberedDig, recentPoi, farmPoi);
    }
}
