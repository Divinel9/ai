package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryTypeClassifierTest {

    @Test
    void testMemoryClassification() {
        MemoryTypeClassifier classifier = new MemoryTypeClassifier();
        MemoryEvent poi = new MemoryEvent(MemoryEventType.POINT_OF_INTEREST, "location shelter", 3, 10L, BlockPos.ORIGIN);
        MemoryEvent combat = new MemoryEvent(MemoryEventType.HAZARD, "combat danger", 4, 20L, BlockPos.ORIGIN);

        assertEquals(MemoryTypeClassifier.MemoryCategory.SEMANTIC, classifier.classify(poi));
        assertEquals(MemoryTypeClassifier.MemoryCategory.EPISODIC, classifier.classify(combat));
    }

    @Test
    void testSemanticStrengthening() {
        MemoryTypeClassifier classifier = new MemoryTypeClassifier();
        MemoryEvent poi = new MemoryEvent(MemoryEventType.POINT_OF_INTEREST, "location shelter", 3, 10L, BlockPos.ORIGIN);

        assertTrue(classifier.strengthenSemantic(poi, 3) > 0.0F);
    }
}
