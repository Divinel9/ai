package dev.aicompanion.mod.relationship;

public final class RelationshipTrustTest {
    public TrustTestResult evaluate(int trust, double riskLevel, boolean obeyed) {
        double resolvedRisk = Math.max(0.0D, Math.min(1.0D, riskLevel));
        boolean passed = obeyed && trust >= Math.round(resolvedRisk * 100.0D * 0.6D);
        return new TrustTestResult(passed, resolvedRisk, passed ? "passed" : "failed");
    }

    public record TrustTestResult(boolean passed, double riskLevel, String verdict) {
    }
}
