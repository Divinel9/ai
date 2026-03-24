package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class VoiceEmotionVariant {
    static final double WHISPER_VOLUME = 0.3D;
    static final double WHISPER_SPEED = 0.8D;
    static final double WHISPER_PITCH = 0.9D;
    static final double WHISPER_HOSTILE_DISTANCE = 10.0D;
    static final int WHISPER_AUTO_ENABLE_COUNT = 1;
    private final Map<EmotionState, List<String>> variants = buildVariants();

    public String getVariant(EmotionState state, int seed) {
        List<String> options = this.variants.getOrDefault(state == null ? EmotionState.CALM : state, List.of("basic"));
        int index = Math.floorMod(seed, options.size());
        return options.get(index);
    }

    public String getCombatVariant(EmotionState state, int seed) {
        List<String> options = List.of("긴박한", "공격적");
        return options.get(Math.floorMod(seed, options.size()));
    }

    public String getDiscoveryVariant(int seed) {
        List<String> options = List.of("놀란", "감탄");
        return options.get(Math.floorMod(seed, options.size()));
    }

    private Map<EmotionState, List<String>> buildVariants() {
        Map<EmotionState, List<String>> map = new EnumMap<>(EmotionState.class);
        map.put(EmotionState.CALM, List.of("기본", "차분", "평온"));
        map.put(EmotionState.HAPPY, List.of("밝은", "활기찬", "즐거운"));
        map.put(EmotionState.SAD, List.of("슬픈", "우울한", "조용한"));
        map.put(EmotionState.ALERT, List.of("경계", "긴장", "날카로운"));
        map.put(EmotionState.AFRAID, List.of("두려운", "공포"));
        map.put(EmotionState.EXCITED, List.of("신난", "흥분", "열정"));
        map.put(EmotionState.BORED, List.of("지루한", "무관심"));
        map.put(EmotionState.TIRED, List.of("피곤한", "졸린"));
        return map;
    }

    public VoiceWhisperParams applyWhisperMode(boolean isStealth) {
        if (!isStealth) {
            return new VoiceWhisperParams(1.0D, 1.0D, 1.0D);
        }
        return new VoiceWhisperParams(WHISPER_VOLUME, WHISPER_SPEED, WHISPER_PITCH);
    }

    public boolean shouldWhisper(int nearbyHostileCount, double closestHostileDistance) {
        return nearbyHostileCount >= WHISPER_AUTO_ENABLE_COUNT && closestHostileDistance <= WHISPER_HOSTILE_DISTANCE;
    }

    public record VoiceWhisperParams(double volume, double speed, double pitch) {
    }
}
