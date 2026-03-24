package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class NluPipelineTest {
    @Test void testFullPipeline() {
        NluPipeline.PipelineResult result = new NluPipeline().process("빨리 나무 캐줘");
        assertTrue(result.withinBudget());
        assertTrue(result.resolvedIntent().task().contains("빨리 나무 캐줘"));
    }

    @Test
    void testV2Pipeline() {
        NluPipeline.PipelineV2Result result = new NluPipeline().processMessageV2("옵시 캐고 빨리 와", null);
        assertEquals(2, result.version());
        assertTrue(result.commands().get(0).contains("흑요석"));
        assertEquals(UrgencyExtractor.PRIORITY_HIGH, result.priority());
    }
}
