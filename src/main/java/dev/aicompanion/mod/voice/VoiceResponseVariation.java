package dev.aicompanion.mod.voice;

public final class VoiceResponseVariation {
    private static final int VARIATION_COUNT = 3;

    private VoiceResponseVariation() {
    }

    public static String vary(String baseStatusCode, long seed) {
        if (baseStatusCode == null || baseStatusCode.isBlank()) {
            return "voice:unknown:1";
        }
        int variant = (int) (Math.abs(seed) % VARIATION_COUNT) + 1;
        return baseStatusCode + ":" + variant;
    }

    public static String vary(String baseStatusCode, long seed, int maxVariations) {
        if (baseStatusCode == null || baseStatusCode.isBlank()) {
            return "voice:unknown:1";
        }
        int count = Math.max(1, maxVariations);
        int variant = (int) (Math.abs(seed) % count) + 1;
        return baseStatusCode + ":" + variant;
    }

    public static int variantIndex(long seed, int maxVariations) {
        int count = Math.max(1, maxVariations);
        return (int) (Math.abs(seed) % count) + 1;
    }
}
