package dev.aicompanion.mod.voice;

public final class VoiceNoiseFilter {
    static final double NOISE_THRESHOLD_DB = -40.0D;
    private static final double MIN_LINEAR_RMS = 1.0D / 32768.0D;
    static final double WORD_CONFIDENCE_MIN = 0.4D;
    static final String NOISE_PATTERN_CODE = "noise.filter";

    private VoiceNoiseFilter() {
    }

    public static double computeRmsDb(byte[] pcm16le) {
        if (pcm16le == null || pcm16le.length < 2) {
            return Double.NEGATIVE_INFINITY;
        }
        int sampleCount = pcm16le.length / 2;
        if (sampleCount == 0) {
            return Double.NEGATIVE_INFINITY;
        }

        double sumSquares = 0.0D;
        for (int i = 0; i + 1 < pcm16le.length; i += 2) {
            int sample = (pcm16le[i] & 0xFF) | (pcm16le[i + 1] << 8);
            short signed = (short) sample;
            double normalized = signed / 32768.0D;
            sumSquares += normalized * normalized;
        }

        double rms = Math.sqrt(sumSquares / sampleCount);
        if (rms <= 0.0D) {
            return Double.NEGATIVE_INFINITY;
        }
        return 20.0D * Math.log10(Math.max(rms, MIN_LINEAR_RMS));
    }

    private static final double DEFAULT_SILENCE_THRESHOLD_DB = NOISE_THRESHOLD_DB;

    public static boolean isSilent(byte[] pcm16le, VoiceRuntimeConfig config) {
        return isSilent(pcm16le, config != null ? config.audioMinRmsDb() : DEFAULT_SILENCE_THRESHOLD_DB);
    }

    public static boolean isSilent(byte[] pcm16le, double thresholdDb) {
        return computeRmsDb(pcm16le) < thresholdDb;
    }

    public static boolean isSilent(byte[] pcm16le) {
        return isSilent(pcm16le, DEFAULT_SILENCE_THRESHOLD_DB);
    }

    public static byte[] filterNoise(byte[] rawAudio) {
        if (rawAudio == null) {
            return new byte[0];
        }
        return isSilent(rawAudio, DEFAULT_SILENCE_THRESHOLD_DB) ? new byte[0] : rawAudio.clone();
    }

    public static String filterNoise(String transcription, double confidence) {
        if (transcription == null || transcription.isBlank()) {
            return NOISE_PATTERN_CODE;
        }
        if (confidence < WORD_CONFIDENCE_MIN) {
            return NOISE_PATTERN_CODE;
        }
        String[] tokens = transcription.trim().split("\\s+");
        StringBuilder filtered = new StringBuilder();
        for (String token : tokens) {
            if (token.length() <= 1 && confidence < 0.6D) {
                continue;
            }
            if (filtered.length() > 0) {
                filtered.append(' ');
            }
            filtered.append(token);
        }
        return filtered.length() == 0 ? NOISE_PATTERN_CODE : filtered.toString();
    }
}
