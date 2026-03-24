package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.CompanionTaskQueue;
import java.util.List;
import org.junit.jupiter.api.Test;

class ContextResolverPhase51Test {
    @Test
    void pronounLocationRepeatStopAndRetryResolversWork() {
        ContextResolver resolver = new ContextResolver();

        assertEquals("mining:diamond", resolver.resolvePronoun("그거 더 해", "mining", "diamond").orElseThrow());
        assertEquals("mine_entrance", resolver.resolveLocationReference("거기 가", List.of("mine_entrance")).orElseThrow());
        assertEquals("mining", resolver.resolveRepeatRequest("더 해", "mining").orElseThrow());
        assertTrue(resolver.isStopCommand("이제 그만해"));
        assertEquals("build_house", resolver.resolveRetryRequest("다시 해봐", "build_house").orElseThrow());
    }

    @Test
    void compoundParallelSequentialSubstitutionAndExclusionParsersWork() {
        ContextResolver resolver = new ContextResolver();

        assertEquals(List.of("광석 캐", "집 지어줘"), resolver.parseCompoundCommands("광석 캐하고 집 지어줘"));
        assertTrue(resolver.parseParallelCommand("캐면서 경계해").isPresent());
        assertEquals(List.of("광석 캐고", "집 지어"), resolver.parseSequentialCommand("광석 먼저 캐고 그다음 집 지어"));
        assertTrue(resolver.parseSubstitution("광석 대신 나무 해줘").isPresent());
        assertEquals("다이아", resolver.parseExclusion("다이아 말고 광석 캐").orElseThrow().excluded());
    }

    @Test
    void urgencySentimentAndTaskHistoryReferencesWork() {
        ContextResolver resolver = new ContextResolver();
        CompanionTaskQueue queue = new CompanionTaskQueue();
        queue.enqueue(new CompanionTask("build_house", "", "test", null, 0L, ""));
        queue.markHeadActive(1L);
        queue.failHead(2L, "fail");

        assertEquals(ContextResolver.UrgencyLevel.HIGH, resolver.detectUrgency("빨리 캐줘!"));
        assertEquals(ContextResolver.UrgencyLevel.CRITICAL, resolver.detectUrgency("지금 당장 도망쳐!"));
        assertTrue(resolver.isPraise("잘했어!"));
        assertTrue(resolver.isCriticism("못했네"));
        assertEquals("build_house", resolver.resolveLastFailedTaskReference("다시 해봐", queue).orElseThrow());
    }
}
