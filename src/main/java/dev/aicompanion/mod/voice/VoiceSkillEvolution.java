package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.dialogue.DialogueIntent;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public final class VoiceSkillEvolution {
    public static final int MISRECOGNITION_THRESHOLD = 3;

    private static final String NBT_CORRECTIONS = "Corrections";
    private static final String NBT_COMMAND_PATTERNS = "CommandPatterns";
    private static final String NBT_TONE = "ToneAdjustments";
    private static final String NBT_LAST_STATUS = "LastStatus";

    private final Map<String, Integer> misrecognitions = new LinkedHashMap<>();
    private final Map<String, String> transcriptCorrections = new LinkedHashMap<>();
    private final Map<String, String> commandIntentMappings = new LinkedHashMap<>();
    private final Map<String, TtsAdjustment> toneAdjustments = new LinkedHashMap<>();
    private String lastStatus = "voice.evolution:idle";

    public record TtsAdjustment(double speed, double pitch, double volume) {
        public TtsAdjustment {
            speed = clamp(speed, 0.6D, 1.6D);
            pitch = clamp(pitch, 0.6D, 1.6D);
            volume = clamp(volume, 0.4D, 1.4D);
        }
    }

    public void observeTranscript(SpeechInput input) {
        if (input == null || !input.hasTranscript()) {
            return;
        }
        String transcript = normalize(input.transcript());
        if (transcript.isBlank()) {
            return;
        }
        if (input.confidence() < 0.55D) {
            this.misrecognitions.merge(transcript, 1, Integer::sum);
            if (this.misrecognitions.getOrDefault(transcript, 0) >= MISRECOGNITION_THRESHOLD) {
                this.transcriptCorrections.put(transcript, transcript);
                this.lastStatus = "voice.evolution:stt_correction=" + transcript;
            }
        } else {
            this.lastStatus = "voice.evolution:heard";
        }
    }

    public void observeCommandPattern(String transcript, DialogueIntent intent) {
        String normalizedTranscript = normalize(transcript);
        if (normalizedTranscript.isBlank() || intent == null) {
            return;
        }
        String canonical = intent.intentFamily().orElse(intent.type().name().toLowerCase(Locale.ROOT));
        if (!canonical.isBlank()) {
            this.commandIntentMappings.put(normalizedTranscript, canonical);
            this.lastStatus = "voice.evolution:command=" + canonical;
        }
    }

    public String remapCommand(String transcript) {
        return this.commandIntentMappings.getOrDefault(normalize(transcript), "");
    }

    public VoiceReplyRequest optimizeTts(VoiceReplyRequest request) {
        if (request == null) {
            return null;
        }
        EmotionState emotion = request.emotionState();
        String key = (emotion == null ? EmotionState.CALM : emotion).name().toLowerCase(Locale.ROOT);
        TtsAdjustment adjustment = this.toneAdjustments.getOrDefault(key, defaultAdjustment(emotion));
        String baseText = request.text() == null ? "" : request.text();
        String adjustedText = appendVoiceHints(baseText, adjustment);
        this.lastStatus = "voice.evolution:tts=" + key;
        return new VoiceReplyRequest(
            request.companion(),
            request.player(),
            adjustedText,
            request.locale(),
            request.lowLatencyPreferred(),
            request.emotionTone(),
            request.emotionState()
        );
    }

    public void recordTtsOutcome(EmotionState emotion, boolean positive) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        String key = resolved.name().toLowerCase(Locale.ROOT);
        TtsAdjustment current = this.toneAdjustments.getOrDefault(key, defaultAdjustment(resolved));
        double delta = positive ? 0.03D : -0.03D;
        TtsAdjustment updated = switch (resolved) {
            case HAPPY, EXCITED -> new TtsAdjustment(current.speed() + delta, current.pitch() + delta, current.volume() + (delta * 0.5D));
            case SAD, TIRED -> new TtsAdjustment(current.speed() - delta, current.pitch() - delta, current.volume());
            default -> new TtsAdjustment(current.speed(), current.pitch(), current.volume() + (delta * 0.25D));
        };
        this.toneAdjustments.put(key, updated);
        this.lastStatus = "voice.evolution:tone=" + key;
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public Map<String, String> snapshot() {
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("voice_evolution_corrections", String.valueOf(this.transcriptCorrections.size()));
        snapshot.put("voice_evolution_command_patterns", String.valueOf(this.commandIntentMappings.size()));
        snapshot.put("voice_evolution_status", this.lastStatus);
        return snapshot;
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtCompound corrections = new NbtCompound();
        this.transcriptCorrections.forEach(corrections::putString);
        nbt.put(NBT_CORRECTIONS, corrections);
        NbtCompound commands = new NbtCompound();
        this.commandIntentMappings.forEach(commands::putString);
        nbt.put(NBT_COMMAND_PATTERNS, commands);
        NbtCompound tone = new NbtCompound();
        this.toneAdjustments.forEach((key, value) -> {
            NbtCompound entry = new NbtCompound();
            entry.putDouble("Speed", value.speed());
            entry.putDouble("Pitch", value.pitch());
            entry.putDouble("Volume", value.volume());
            tone.put(key, entry);
        });
        nbt.put(NBT_TONE, tone);
        nbt.putString(NBT_LAST_STATUS, this.lastStatus);
    }

    public void readNbt(NbtCompound nbt) {
        this.transcriptCorrections.clear();
        this.commandIntentMappings.clear();
        this.toneAdjustments.clear();
        if (nbt == null) {
            return;
        }
        if (nbt.contains(NBT_CORRECTIONS)) {
            NbtCompound corrections = nbt.getCompound(NBT_CORRECTIONS);
            for (String key : corrections.getKeys()) {
                this.transcriptCorrections.put(key, corrections.getString(key));
            }
        }
        if (nbt.contains(NBT_COMMAND_PATTERNS)) {
            NbtCompound commands = nbt.getCompound(NBT_COMMAND_PATTERNS);
            for (String key : commands.getKeys()) {
                this.commandIntentMappings.put(key, commands.getString(key));
            }
        }
        if (nbt.contains(NBT_TONE)) {
            NbtCompound tone = nbt.getCompound(NBT_TONE);
            for (String key : tone.getKeys()) {
                NbtCompound entry = tone.getCompound(key);
                this.toneAdjustments.put(key, new TtsAdjustment(entry.getDouble("Speed"), entry.getDouble("Pitch"), entry.getDouble("Volume")));
            }
        }
        this.lastStatus = nbt.contains(NBT_LAST_STATUS) ? normalize(nbt.getString(NBT_LAST_STATUS)) : "voice.evolution:idle";
    }

    private static String appendVoiceHints(String baseText, TtsAdjustment adjustment) {
        String normalized = baseText == null ? "" : baseText.trim();
        return normalized
            + "|voice:speed=" + formatDouble(adjustment.speed())
            + "|voice:pitch=" + formatDouble(adjustment.pitch())
            + "|voice:volume=" + formatDouble(adjustment.volume());
    }

    private static TtsAdjustment defaultAdjustment(EmotionState emotion) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        return switch (resolved) {
            case HAPPY -> new TtsAdjustment(1.10D, 1.10D, 1.00D);
            case EXCITED -> new TtsAdjustment(1.18D, 1.16D, 1.06D);
            case SAD -> new TtsAdjustment(0.84D, 0.88D, 0.92D);
            case TIRED -> new TtsAdjustment(0.80D, 0.90D, 0.88D);
            default -> new TtsAdjustment(1.0D, 1.0D, 1.0D);
        };
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String formatDouble(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
