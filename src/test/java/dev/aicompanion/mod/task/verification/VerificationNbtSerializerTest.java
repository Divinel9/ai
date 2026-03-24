package dev.aicompanion.mod.task.verification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class VerificationNbtSerializerTest {
    @Test
    void roundTripRestoresStatsRecentResultsAndFailures() {
        SelfVerificationEngine engine = new SelfVerificationEngine();
        engine.restoreState(
            new SelfVerificationEngine.VerificationStats(
                3,
                1,
                1,
                1,
                2,
                1.5D,
                Map.of(SelfVerificationEngine.ErrorCategory.RESOURCE_MISSING, 0.5D)
            ),
            List.of(new VerificationResult(
                VerificationResult.VerificationStatus.PARTIAL,
                0.6D,
                "verification:partial",
                SelfVerificationEngine.EnvironmentFeedback.empty(),
                SelfVerificationEngine.ErrorAnalysis.none(),
                SelfVerificationEngine.LlmEvaluation.none()
            )),
            Map.of("mine_iron", 2),
            Map.of("mine_iron", List.of("verification:fail:missing_tool"))
        );

        VerificationNbtSerializer serializer = new VerificationNbtSerializer();
        NbtCompound nbt = serializer.serialize(engine);
        SelfVerificationEngine restored = new SelfVerificationEngine();
        serializer.deserialize(nbt, restored);

        assertEquals(3, restored.stats().totalVerifications());
        assertEquals(1, restored.recentResults().size());
        assertEquals(2, restored.retryCounts().get("mine_iron"));
        assertFalse(restored.failurePatterns().get("mine_iron").isEmpty());
        assertTrue(restored.stats().categorySuccessRates().containsKey(SelfVerificationEngine.ErrorCategory.RESOURCE_MISSING));
    }
}
