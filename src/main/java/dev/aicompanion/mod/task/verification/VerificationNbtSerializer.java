package dev.aicompanion.mod.task.verification;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.util.math.BlockPos;

public final class VerificationNbtSerializer {
    public static final int RECENT_RESULTS_TO_SAVE = 10;

    public NbtCompound serialize(SelfVerificationEngine engine) {
        NbtCompound root = new NbtCompound();
        if (engine == null) {
            return root;
        }
        SelfVerificationEngine.VerificationStats stats = engine.stats();
        root.putInt("Total", stats.totalVerifications());
        root.putInt("Pass", stats.passCount());
        root.putInt("Fail", stats.failCount());
        root.putInt("Partial", stats.partialCount());
        root.putInt("ConsecutiveFail", stats.consecutiveFailures());
        root.putDouble("AverageRetries", stats.averageRetries());
        NbtCompound categories = new NbtCompound();
        stats.categorySuccessRates().forEach((category, value) -> categories.putDouble(category.name(), value));
        root.put("CategoryRates", categories);
        NbtList results = new NbtList();
        List<VerificationResult> recent = engine.recentResults();
        int fromIndex = Math.max(0, recent.size() - RECENT_RESULTS_TO_SAVE);
        for (int index = fromIndex; index < recent.size(); index++) {
            results.add(serializeResult(recent.get(index)));
        }
        root.put("RecentResults", results);
        root.put("RetryCounts", serializeRetryCounts(engine.retryCounts()));
        root.put("FailurePatterns", serializeFailurePatterns(engine.failurePatterns()));
        return root;
    }

    public void deserialize(NbtCompound nbt, SelfVerificationEngine engine) {
        if (nbt == null || engine == null) {
            return;
        }
        List<VerificationResult> recentResults = new ArrayList<>();
        if (nbt.contains("RecentResults", NbtElement.LIST_TYPE)) {
            NbtList results = nbt.getList("RecentResults", NbtElement.COMPOUND_TYPE);
            for (int index = 0; index < results.size(); index++) {
                recentResults.add(deserializeResult(results.getCompound(index)));
            }
        }
        engine.restoreState(
            new SelfVerificationEngine.VerificationStats(
                nbt.getInt("Total"),
                nbt.getInt("Pass"),
                nbt.getInt("Fail"),
                nbt.getInt("Partial"),
                nbt.getInt("ConsecutiveFail"),
                nbt.contains("AverageRetries", NbtElement.DOUBLE_TYPE) ? nbt.getDouble("AverageRetries") : 0.0D,
                SelfVerificationEngine.deserializeCategoryRates(nbt.getCompound("CategoryRates"))
            ),
            recentResults,
            deserializeRetryCounts(nbt.getCompound("RetryCounts")),
            deserializeFailurePatterns(nbt.getCompound("FailurePatterns"))
        );
    }

    private static NbtCompound serializeResult(VerificationResult result) {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("Status", result.status().name());
        nbt.putDouble("Confidence", result.confidence());
        nbt.putString("Reason", result.reason());
        nbt.put("Env", serializeEnvironmentFeedback(result.envFeedback()));
        nbt.put("Error", serializeErrorAnalysis(result.errorAnalysis()));
        nbt.put("Llm", serializeLlmEvaluation(result.llmEval()));
        return nbt;
    }

    private static VerificationResult deserializeResult(NbtCompound nbt) {
        VerificationResult.VerificationStatus status;
        try {
            status = VerificationResult.VerificationStatus.valueOf(nbt.getString("Status"));
        } catch (RuntimeException exception) {
            status = VerificationResult.VerificationStatus.FAIL;
        }
        return new VerificationResult(
            status,
            nbt.contains("Confidence", NbtElement.DOUBLE_TYPE) ? nbt.getDouble("Confidence") : 0.0D,
            nbt.getString("Reason"),
            deserializeEnvironmentFeedback(nbt.getCompound("Env")),
            deserializeErrorAnalysis(nbt.getCompound("Error")),
            deserializeLlmEvaluation(nbt.getCompound("Llm"))
        );
    }

    private static NbtCompound serializeEnvironmentFeedback(SelfVerificationEngine.EnvironmentFeedback feedback) {
        NbtCompound nbt = new NbtCompound();
        nbt.putDouble("InventoryMatch", feedback.inventoryMatchScore());
        nbt.putDouble("PositionMatch", feedback.positionMatchScore());
        nbt.putDouble("BlockMatch", feedback.blockMatchScore());
        nbt.putDouble("HealthMatch", feedback.healthMatchScore());
        nbt.put("Changes", feedback.snapshotDiff().toNbt());
        return nbt;
    }

    private static SelfVerificationEngine.EnvironmentFeedback deserializeEnvironmentFeedback(NbtCompound nbt) {
        return new SelfVerificationEngine.EnvironmentFeedback(
            nbt.contains("InventoryMatch", NbtElement.DOUBLE_TYPE) ? nbt.getDouble("InventoryMatch") : 0.0D,
            nbt.contains("PositionMatch", NbtElement.DOUBLE_TYPE) ? nbt.getDouble("PositionMatch") : 0.0D,
            nbt.contains("BlockMatch", NbtElement.DOUBLE_TYPE) ? nbt.getDouble("BlockMatch") : 0.0D,
            nbt.contains("HealthMatch", NbtElement.DOUBLE_TYPE) ? nbt.getDouble("HealthMatch") : 0.0D,
            SelfVerificationEngine.SnapshotDiff.fromNbt(nbt.getCompound("Changes"))
        );
    }

    private static NbtCompound serializeErrorAnalysis(SelfVerificationEngine.ErrorAnalysis analysis) {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("Category", analysis.category().name());
        nbt.putString("Reason", analysis.reason());
        nbt.putBoolean("Timeout", analysis.timeoutLikely());
        return nbt;
    }

    private static SelfVerificationEngine.ErrorAnalysis deserializeErrorAnalysis(NbtCompound nbt) {
        SelfVerificationEngine.ErrorCategory category;
        try {
            category = SelfVerificationEngine.ErrorCategory.valueOf(nbt.getString("Category"));
        } catch (RuntimeException exception) {
            category = SelfVerificationEngine.ErrorCategory.UNKNOWN;
        }
        return new SelfVerificationEngine.ErrorAnalysis(category, nbt.getString("Reason"), nbt.getBoolean("Timeout"));
    }

    private static NbtCompound serializeLlmEvaluation(SelfVerificationEngine.LlmEvaluation evaluation) {
        NbtCompound nbt = new NbtCompound();
        nbt.putBoolean("Used", evaluation.used());
        nbt.putDouble("Confidence", evaluation.confidence());
        nbt.putBoolean("Success", evaluation.success());
        nbt.putString("Reason", evaluation.reason());
        return nbt;
    }

    private static SelfVerificationEngine.LlmEvaluation deserializeLlmEvaluation(NbtCompound nbt) {
        return new SelfVerificationEngine.LlmEvaluation(
            nbt.getBoolean("Used"),
            nbt.contains("Confidence", NbtElement.DOUBLE_TYPE) ? nbt.getDouble("Confidence") : 0.0D,
            nbt.getBoolean("Success"),
            nbt.getString("Reason")
        );
    }

    private static NbtCompound serializeRetryCounts(java.util.Map<String, Integer> retryCounts) {
        NbtCompound nbt = new NbtCompound();
        retryCounts.forEach(nbt::putInt);
        return nbt;
    }

    private static java.util.Map<String, Integer> deserializeRetryCounts(NbtCompound nbt) {
        java.util.Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        for (String key : nbt.getKeys()) {
            counts.put(key, nbt.getInt(key));
        }
        return counts;
    }

    private static NbtCompound serializeFailurePatterns(java.util.Map<String, List<String>> patterns) {
        NbtCompound root = new NbtCompound();
        patterns.forEach((key, values) -> {
            NbtList list = new NbtList();
            for (String value : values) {
                list.add(NbtString.of(value));
            }
            root.put(key, list);
        });
        return root;
    }

    private static java.util.Map<String, List<String>> deserializeFailurePatterns(NbtCompound nbt) {
        java.util.Map<String, List<String>> patterns = new java.util.LinkedHashMap<>();
        for (String key : nbt.getKeys()) {
            NbtList list = nbt.getList(key, NbtElement.STRING_TYPE);
            List<String> values = new ArrayList<>();
            for (int index = 0; index < list.size(); index++) {
                values.add(list.getString(index));
            }
            patterns.put(key, List.copyOf(values));
        }
        return patterns;
    }
}
