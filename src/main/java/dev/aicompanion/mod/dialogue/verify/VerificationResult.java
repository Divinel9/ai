package dev.aicompanion.mod.dialogue.verify;

import java.util.List;

public record VerificationResult(
    boolean passed,
    List<String> failedCriteria,
    String analysis,
    SuggestedAction suggestedAction,
    FailureCause failureCause,
    double score
) {
    public VerificationResult {
        failedCriteria = failedCriteria == null ? List.of() : List.copyOf(failedCriteria);
        analysis = analysis == null ? "" : analysis;
        suggestedAction = suggestedAction == null ? new SuggestedAction(SuggestedAction.ActionType.RETRY, "", 0) : suggestedAction;
        failureCause = failureCause == null ? FailureCause.UNKNOWN : failureCause;
        score = Math.max(0.0D, Math.min(1.0D, score));
    }
}
