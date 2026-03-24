package dev.aicompanion.mod.observation.report;

public record EmotionReport(String dominantEmotion, int intensity, int stability, String expression) {
    public static EmotionReport compile(String dominantEmotion, int intensity, int stability) {
        int safeIntensity = Math.max(0, Math.min(100, intensity));
        String expression = safeIntensity >= 70 ? "strong" : (safeIntensity >= 35 ? "noticeable" : "subtle");
        return new EmotionReport(ObservationReportSupport.normalize(dominantEmotion), safeIntensity, Math.max(0, Math.min(100, stability)), expression);
    }

    public String statusCode() {
        return "observation:report:emotion:emotion=" + this.dominantEmotion + ":intensity=" + this.intensity + ":stability=" + this.stability + ":expression=" + this.expression;
    }

    public String summary() {
        return "emotion=" + this.dominantEmotion + ",intensity=" + this.intensity + ",expression=" + this.expression;
    }
}
