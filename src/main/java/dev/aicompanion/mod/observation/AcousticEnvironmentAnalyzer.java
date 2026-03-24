package dev.aicompanion.mod.observation;

public record AcousticEnvironmentAnalyzer(String profile, int echoStrength, int noiseLevel, int dampening) {
    public static AcousticEnvironmentAnalyzer analyze(int echoStrength, int noiseLevel, int dampening) {
        String profile = echoStrength >= 70 ? "cavernous" : (noiseLevel >= 60 ? "noisy" : (dampening >= 60 ? "muted" : "balanced"));
        return new AcousticEnvironmentAnalyzer(profile, Math.max(0, echoStrength), Math.max(0, noiseLevel), Math.max(0, dampening));
    }

    public String statusCode() {
        return "observation:acoustic_environment:profile=" + this.profile + ":echo=" + this.echoStrength + ":noise=" + this.noiseLevel + ":dampening=" + this.dampening;
    }

    public String summary() {
        return "profile=" + this.profile + ",echo=" + this.echoStrength + ",noise=" + this.noiseLevel;
    }
}
