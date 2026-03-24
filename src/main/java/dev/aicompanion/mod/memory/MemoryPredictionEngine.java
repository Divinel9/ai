package dev.aicompanion.mod.memory;

public final class MemoryPredictionEngine {
    public PredictionReport build(MemorySystem memorySystem, long currentTick) {
        if (memorySystem == null) {
            return new PredictionReport("none", "none", "none", "memory:prediction:next=none:prep=none:request=none");
        }
        String next = normalize(memorySystem.predictNextMemoryAction());
        String prep = normalize(memorySystem.predictPreparationAction());
        String request = normalize(memorySystem.predictRequest("", currentTick));
        String statusCode = "memory:prediction:next=" + next
            + ":prep=" + prep
            + ":request=" + request;
        return new PredictionReport(next, prep, request, statusCode);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        return value.replace(':', '_');
    }

    public record PredictionReport(String nextAction, String preparationAction, String requestPrediction, String statusCode) {
        public PredictionReport {
            nextAction = nextAction == null || nextAction.isBlank() ? "none" : nextAction;
            preparationAction = preparationAction == null || preparationAction.isBlank() ? "none" : preparationAction;
            requestPrediction = requestPrediction == null || requestPrediction.isBlank() ? "none" : requestPrediction;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:prediction:next=none:prep=none:request=none"
                : statusCode;
        }
    }
}
