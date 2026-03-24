package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.dialogue.ConversationStateMachine;
import dev.aicompanion.mod.dialogue.SocialStyleDialogueIntegrator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class EmotionVoiceModifier {
    public static final double MIN_SCALE = 0.5D;
    public static final double MAX_SCALE = 2.0D;
    public static final double PLAYFUL_PITCH_BONUS = 0.05D;
    public static final double QUIET_VOLUME_PENALTY = -0.1D;
    public static final double COMBAT_MIN_SPEED = 1.3D;
    public static final double ALERT_WHISPER_SPEED = 0.9D;
    public static final double ALERT_WHISPER_VOLUME = 0.5D;
    public static final double COMMAND_ACKNOWLEDGE_SPEED = 1.05D;
    public static final double COMMAND_ACKNOWLEDGE_VOLUME = 0.95D;
    public static final long TRANSITION_FADE_TICKS = 200L;
    public static final double WHISPER_VOLUME = 0.4D;
    public static final double SHOUT_VOLUME = 1.5D;
    private static final double DEFAULT_SPEED_DEVIATION = 0.1D;
    private static final double DEFAULT_PITCH_DEVIATION = 0.1D;
    private static final double DEFAULT_VOLUME_DEVIATION = 0.1D;
    private static final String SEGMENT_DELIMITER_REGEX = "\\|";
    private static final String SEGMENT_DELIMITER = "|";
    private static final String VOICE_SPEED_PREFIX = "voice:speed=";
    private static final String VOICE_PITCH_PREFIX = "voice:pitch=";
    private static final String VOICE_VOLUME_PREFIX = "voice:volume=";
    private static final String VOICE_HINT_PREFIX = "voice:hint=";
    private static final String VOICE_INSTRUCTION_PREFIX = "voice:instruction=";
    private static final String VOICE_PAUSE_PREFIX = "voice:pause_ms=";
    private static final double GREETING_PITCH_BONUS = 0.03D;
    private static final double ACTIVE_SPEED_BONUS = 1.05D;
    private static final double IDLE_VOLUME_PENALTY = -0.08D;
    private static final double CLARIFY_SPEED_PENALTY = 0.92D;
    private static final double CLARIFY_PAUSE_MULTIPLIER = 1.4D;
    private static final String INSTRUCTION_GREETING = "warm greeting";
    private static final String INSTRUCTION_CLARIFY = "clear clarification";
    private static final String INSTRUCTION_IDLE = "brief calm";
    private static final String INSTRUCTION_ALERT_WHISPER = "quiet alert";
    private static final String INSTRUCTION_COMMAND_ACKNOWLEDGE = "brief acknowledgement";

    public VoiceReplyRequest modify(VoiceReplyRequest request, EmotionState emotion, double intensity) {
        if (request == null) {
            return null;
        }
        EmotionState resolvedEmotion = emotion == null ? request.emotionState() : emotion;
        double normalizedIntensity = Math.max(0.0D, Math.min(1.0D, intensity));
        double speed = scaleByIntensity(VoiceEmotionToneMapper.mapSpeed(resolvedEmotion), normalizedIntensity, DEFAULT_SPEED_DEVIATION);
        double pitch = scaleByIntensity(VoiceEmotionToneMapper.mapPitch(resolvedEmotion), normalizedIntensity, DEFAULT_PITCH_DEVIATION);
        double volume = scaleByIntensity(VoiceEmotionToneMapper.mapVolume(resolvedEmotion), normalizedIntensity, DEFAULT_VOLUME_DEVIATION);
        int pauseMillis = VoiceEmotionToneMapper.mapPauseDuration(resolvedEmotion);
        return rebuildRequest(
            request,
            resolvedEmotion,
            toneForEmotion(resolvedEmotion),
            speed,
            pitch,
            volume,
            VoiceEmotionToneMapper.mapVoiceHint(resolvedEmotion),
            VoiceEmotionToneMapper.buildTtsInstruction(resolvedEmotion, normalizedIntensity),
            pauseMillis
        );
    }

    public double scaleByIntensity(double baseValue, double intensity, double maxDeviation) {
        double normalizedIntensity = Math.max(0.0D, Math.min(1.0D, intensity));
        double scaled = baseValue * (1.0D + ((normalizedIntensity - 0.5D) * maxDeviation));
        return Math.max(MIN_SCALE, Math.min(MAX_SCALE, scaled));
    }

    public VoiceReplyRequest adjustForStyle(VoiceReplyRequest request, SocialStyle style) {
        if (request == null || style == null) {
            return request;
        }
        double pitch = request.suggestedPitch();
        double volume = request.suggestedVolume();
        double speed = request.suggestedSpeed();
        double exclamationRate = new SocialStyleDialogueIntegrator().adjustExclamationRate(style);
        if (style == SocialStyle.PLAYFUL) {
            pitch += PLAYFUL_PITCH_BONUS;
        }
        if (style == SocialStyle.QUIET) {
            volume += QUIET_VOLUME_PENALTY;
        }
        if (style == SocialStyle.QUIET) {
            speed = Math.max(MIN_SCALE, speed * 0.9D);
        } else if (style == SocialStyle.PLAYFUL || exclamationRate >= 0.3D) {
            speed = Math.min(MAX_SCALE, speed * 1.1D);
        }
        return rebuildRequest(
            request,
            request.emotionState(),
            request.emotionTone(),
            speed,
            pitch,
            volume,
            request.suggestedVoice(),
            request.suggestedInstruction(),
            request.suggestedPauseMillis()
        );
    }

    public VoiceReplyRequest overrideForCombat(VoiceReplyRequest request) {
        if (request == null) {
            return null;
        }
        return rebuildRequest(
            request,
            EmotionState.ALERT,
            VoiceEmotionTone.URGENT,
            Math.max(COMBAT_MIN_SPEED, request.suggestedSpeed()),
            request.suggestedPitch(),
            request.suggestedVolume(),
            request.suggestedVoice(),
            request.suggestedInstruction(),
            request.suggestedPauseMillis()
        );
    }

    public VoiceReplyRequest overrideForAlertWhisper(VoiceReplyRequest request) {
        if (request == null) {
            return null;
        }
        return rebuildRequest(
            request,
            EmotionState.ALERT,
            VoiceEmotionTone.WORRIED,
            Math.min(request.suggestedSpeed(), ALERT_WHISPER_SPEED),
            request.suggestedPitch(),
            Math.min(request.suggestedVolume(), ALERT_WHISPER_VOLUME),
            request.suggestedVoice(),
            appendInstruction(request.suggestedInstruction(), INSTRUCTION_ALERT_WHISPER),
            request.suggestedPauseMillis()
        );
    }

    public VoiceReplyRequest overrideForCommandAcknowledge(VoiceReplyRequest request) {
        if (request == null) {
            return null;
        }
        return rebuildRequest(
            request,
            request.emotionState(),
            request.emotionTone(),
            Math.max(request.suggestedSpeed(), COMMAND_ACKNOWLEDGE_SPEED),
            request.suggestedPitch(),
            Math.max(request.suggestedVolume(), COMMAND_ACKNOWLEDGE_VOLUME),
            request.suggestedVoice(),
            appendInstruction(request.suggestedInstruction(), INSTRUCTION_COMMAND_ACKNOWLEDGE),
            request.suggestedPauseMillis()
        );
    }

    public double calculateTransitionFade(EmotionState prev, EmotionState current, long ticksSinceTransition) {
        if ((prev == null ? EmotionState.CALM : prev) == (current == null ? EmotionState.CALM : current)) {
            return 1.0D;
        }
        double normalized = Math.max(0.0D, Math.min(1.0D, ticksSinceTransition / (double) TRANSITION_FADE_TICKS));
        return normalized;
    }

    public VoiceReplyRequest applyVolumeMode(VoiceReplyRequest request, EmotionState emotion) {
        if (request == null) {
            return null;
        }
        EmotionState resolved = emotion == null ? request.emotionState() : emotion;
        double speed = request.suggestedSpeed();
        double volume = request.suggestedVolume();
        if (resolved == EmotionState.AFRAID) {
            speed = 0.8D;
            volume = WHISPER_VOLUME;
        } else if (resolved == EmotionState.EXCITED) {
            speed = 1.4D;
            volume = SHOUT_VOLUME;
        }
        return rebuildRequest(
            request,
            resolved,
            toneForEmotion(resolved),
            speed,
            request.suggestedPitch(),
            volume,
            request.suggestedVoice(),
            request.suggestedInstruction(),
            request.suggestedPauseMillis()
        );
    }

    public VoiceReplyRequest adjustForConversationState(
        VoiceReplyRequest request,
        ConversationStateMachine.ConversationState state,
        SocialStyle style
    ) {
        if (request == null) {
            return null;
        }
        ConversationStateMachine.ConversationState resolvedState = state == null
            ? ConversationStateMachine.ConversationState.ACTIVE
            : state;
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        double speed = request.suggestedSpeed();
        double pitch = request.suggestedPitch();
        double volume = request.suggestedVolume();
        int pauseMillis = request.suggestedPauseMillis();
        String instruction = request.suggestedInstruction();
        switch (resolvedState) {
            case GREETING -> {
                pitch = Math.min(MAX_SCALE, pitch + GREETING_PITCH_BONUS);
                instruction = appendInstruction(instruction, INSTRUCTION_GREETING);
            }
            case ACTIVE -> {
                if (resolvedStyle == SocialStyle.PLAYFUL || resolvedStyle == SocialStyle.FREEBIRD) {
                    speed = Math.min(MAX_SCALE, speed * ACTIVE_SPEED_BONUS);
                }
            }
            case CLARIFYING -> {
                speed = Math.max(MIN_SCALE, speed * CLARIFY_SPEED_PENALTY);
                pauseMillis = (int) Math.round(pauseMillis * CLARIFY_PAUSE_MULTIPLIER);
                instruction = appendInstruction(instruction, INSTRUCTION_CLARIFY);
            }
            case IDLE, FAREWELL -> {
                volume = Math.max(MIN_SCALE, volume + IDLE_VOLUME_PENALTY);
                instruction = appendInstruction(instruction, INSTRUCTION_IDLE);
            }
        }
        return rebuildRequest(
            request,
            request.emotionState(),
            request.emotionTone(),
            speed,
            pitch,
            volume,
            request.suggestedVoice(),
            instruction,
            pauseMillis
        );
    }

    private VoiceReplyRequest rebuildRequest(
        VoiceReplyRequest request,
        EmotionState emotion,
        VoiceEmotionTone tone,
        double speed,
        double pitch,
        double volume,
        String voiceHint,
        String instruction,
        int pauseMillis
    ) {
        String text = mergeVoiceSegments(request.text(), speed, pitch, volume, voiceHint, instruction, pauseMillis);
        return new VoiceReplyRequest(
            request.companion(),
            request.player(),
            text,
            request.locale(),
            request.lowLatencyPreferred(),
            tone,
            emotion
        );
    }

    private String mergeVoiceSegments(
        String text,
        double speed,
        double pitch,
        double volume,
        String voiceHint,
        String instruction,
        int pauseMillis
    ) {
        List<String> segments = new ArrayList<>();
        if (text != null && !text.isBlank()) {
            for (String raw : text.split(SEGMENT_DELIMITER_REGEX)) {
                String segment = raw == null ? "" : raw.trim();
                if (segment.isBlank()) {
                    continue;
                }
                if (segment.startsWith(VOICE_SPEED_PREFIX)
                    || segment.startsWith(VOICE_PITCH_PREFIX)
                    || segment.startsWith(VOICE_VOLUME_PREFIX)
                    || segment.startsWith(VOICE_HINT_PREFIX)
                    || segment.startsWith(VOICE_INSTRUCTION_PREFIX)
                    || segment.startsWith(VOICE_PAUSE_PREFIX)) {
                    continue;
                }
                segments.add(segment);
            }
        }
        segments.add(VOICE_SPEED_PREFIX + speed);
        segments.add(VOICE_PITCH_PREFIX + pitch);
        segments.add(VOICE_VOLUME_PREFIX + volume);
        segments.add(VOICE_HINT_PREFIX + (voiceHint == null ? "" : voiceHint));
        segments.add(VOICE_INSTRUCTION_PREFIX + sanitizeInstruction(instruction));
        segments.add(VOICE_PAUSE_PREFIX + pauseMillis);
        return String.join(SEGMENT_DELIMITER, segments);
    }

    private String sanitizeInstruction(String instruction) {
        if (instruction == null || instruction.isBlank()) {
            return "";
        }
        return instruction.trim().replace('|', ' ').replace('\n', ' ');
    }

    private String appendInstruction(String baseInstruction, String suffix) {
        String base = sanitizeInstruction(baseInstruction);
        String extra = sanitizeInstruction(suffix);
        if (base.isBlank()) {
            return extra;
        }
        if (extra.isBlank() || base.contains(extra)) {
            return base;
        }
        return base + "; " + extra;
    }

    private VoiceEmotionTone toneForEmotion(EmotionState emotion) {
        return switch (emotion == null ? EmotionState.CALM : emotion) {
            case ALERT -> VoiceEmotionTone.URGENT;
            case HAPPY -> VoiceEmotionTone.CHEERFUL;
            case AFRAID -> VoiceEmotionTone.WORRIED;
            case TIRED -> VoiceEmotionTone.TIRED;
            case SAD -> VoiceEmotionTone.SAD;
            case EXCITED -> VoiceEmotionTone.EXCITED;
            case BORED, CALM -> VoiceEmotionTone.CALM;
        };
    }
}
