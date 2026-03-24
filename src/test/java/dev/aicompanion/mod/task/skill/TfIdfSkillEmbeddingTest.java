package dev.aicompanion.mod.task.skill;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class TfIdfSkillEmbeddingTest {
    @Test
    void similarSkillsAreRankedFirst() {
        TfIdfSkillEmbedding embedding = new TfIdfSkillEmbedding();
        List<SkillRecord> skills = List.of(
            new SkillRecord("mine_diamond", "mine diamond ore safely", "status:ok", Map.of(), 0.8D, 1, 1L, 1L),
            new SkillRecord("farm_wheat", "farm wheat and harvest crops", "status:ok", Map.of(), 0.8D, 1, 1L, 1L)
        );
        List<TfIdfSkillEmbedding.SimilarSkill> matches = embedding.findSimilar("diamond mining", skills, 2);
        assertEquals("mine_diamond", matches.get(0).skill().name());
        assertTrue(matches.get(0).similarity() >= matches.get(1).similarity());
    }

    @Test
    void cosineSimilarityNormalizesVectorSpace() {
        TfIdfSkillEmbedding embedding = new TfIdfSkillEmbedding();
        double[] left = embedding.embed("mine diamond ore");
        double[] right = embedding.embed("mine diamond");
        assertTrue(embedding.similarity(left, right) > 0.5D);
    }
}
