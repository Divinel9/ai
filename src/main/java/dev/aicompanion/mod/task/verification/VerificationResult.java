package dev.aicompanion.mod.task.verification;

public record VerificationResult(
    VerificationStatus status,
    double confidence,
    String reason,
    SelfVerificationEngine.EnvironmentFeedback envFeedback,
    SelfVerificationEngine.ErrorAnalysis errorAnalysis,
    SelfVerificationEngine.LlmEvaluation llmEval
) {
    public VerificationResult {
        status = status == null ? VerificationStatus.FAIL : status;
        confidence = Math.max(0.0D, Math.min(1.0D, confidence));
        reason = reason == null ? "" : reason.trim();
        envFeedback = envFeedback == null ? SelfVerificationEngine.EnvironmentFeedback.empty() : envFeedback;
        errorAnalysis = errorAnalysis == null ? SelfVerificationEngine.ErrorAnalysis.none() : errorAnalysis;
        llmEval = llmEval == null ? SelfVerificationEngine.LlmEvaluation.none() : llmEval;
    }

    public enum VerificationStatus {
        PASS,
        FAIL,
        PARTIAL
    }
}
